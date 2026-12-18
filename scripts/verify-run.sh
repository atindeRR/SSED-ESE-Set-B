#!/usr/bin/env bash
set -euo pipefail

k=(kubectl --kubeconfig .tools/kubeconfig -n food-ordering)
mkdir -p evidence

declare -a forwards=()
drill_pid=
cleanup() {
  if [[ -n "$drill_pid" ]] && kill -0 "$drill_pid" 2>/dev/null; then
    wait "$drill_pid" || true
  fi
  for pid in "${forwards[@]}"; do
    kill "$pid" 2>/dev/null || true
  done
}
trap cleanup EXIT

for mapping in prometheus:9090:9090 grafana:3000:3000 backend:8082:8080; do
  IFS=: read -r name host_port service_port <<< "$mapping"
  "${k[@]}" port-forward "svc/$name" "$host_port:$service_port" > ".tools/forward-$name.log" 2>&1 &
  forwards+=("$!")
done
for url in http://127.0.0.1:8080/api/menu http://127.0.0.1:9090/-/ready \
  http://127.0.0.1:3000/api/health 'http://127.0.0.1:8082/health?readiness=true'; do
  curl --retry 20 --retry-connrefused --retry-delay 2 -fsS -o /dev/null "$url"
done

GRAFANA_PASSWORD=$("${k[@]}" get secret grafana-admin -o 'jsonpath={.data.password}' | base64 -d)
echo "::add-mask::$GRAFANA_PASSWORD"
export GRAFANA_PASSWORD

{
  echo "Verified $(date -u +%FT%TZ)"
  echo "Git revision $(git rev-parse HEAD)"
  kubectl --kubeconfig .tools/kubeconfig get nodes
  "${k[@]}" get pods,svc,pvc -o wide
  echo
  echo 'GET /api/menu through frontend'
  menu=$(curl -fsS http://127.0.0.1:8080/api/menu)
  jq -e 'length == 3' <<< "$menu" > /dev/null
  jq . <<< "$menu"
  printf '\nPOST /api/orders through frontend\n'
  order=$(jq -c '{items: [.[0]]}' <<< "$menu" | curl -fsS -H 'Content-Type: application/json' --data-binary @- http://127.0.0.1:8080/api/orders)
  jq . <<< "$order"
  order_id=$(jq -er '.orderId | select(test("^FOOD-[a-f0-9-]+$"))' <<< "$order")
  old_mysql=$("${k[@]}" get pod -l app=mysql -o 'jsonpath={.items[0].metadata.uid}')
  printf '\nReplace MySQL Pod and look up the same order in the PVC-backed database\n'
  "${k[@]}" rollout restart deployment/mysql
  "${k[@]}" rollout status deployment/mysql --timeout=180s
  new_pod=$("${k[@]}" get pods -l app=mysql -o json |
    jq -er '[.items[] | select(.metadata.deletionTimestamp == null and any(.status.conditions[]?; .type == "Ready" and .status == "True"))][0].metadata.name')
  new_mysql=$("${k[@]}" get pod "$new_pod" -o 'jsonpath={.metadata.uid}')
  [[ "$new_mysql" != "$old_mysql" ]]
  printf 'Old MySQL Pod UID %s\nNew MySQL Pod UID %s\n' "$old_mysql" "$new_mysql"
  persisted=$(printf "SELECT order_id FROM demo_orders WHERE order_id = '%s';\n" "$order_id" |
    "${k[@]}" exec -i "$new_pod" -- sh -ec 'MYSQL_PWD=$MYSQL_PASSWORD exec mysql -N -h127.0.0.1 -u$MYSQL_USER $MYSQL_DATABASE')
  [[ "$persisted" == "$order_id" ]]
  printf 'Persisted order ID %s\n' "$persisted"
  printf '\nBackend readiness after MySQL replacement\n'
  curl --retry 15 --retry-all-errors --retry-delay 2 -fsS 'http://127.0.0.1:8082/health?readiness=true'
  echo
} | tee evidence/q1-deployment.txt

node scripts/verify-browser.cjs q1

for attempt in {1..12}; do
  targets=$(curl -fsS http://127.0.0.1:9090/api/v1/targets |
    jq '[.data.activeTargets[] | {job: .labels.job, scrapeUrl, health, lastError}]')
  if jq -e 'length == 2 and all(.[]; .health == "up")' <<< "$targets" > /dev/null; then
    break
  fi
  sleep 5
done
jq -e 'length == 2 and all(.[]; .health == "up")' <<< "$targets" | grep -qx true
jq . <<< "$targets" > evidence/q2-prometheus-targets.json
curl -fsS http://127.0.0.1:8082/actuator/prometheus > .tools/backend-metrics.txt
awk '/^# (HELP|TYPE) http_server_requests_seconds/ || /^http_server_requests_seconds_(count|sum|bucket).*uri="\/api\/(menu|orders)"/' \
  .tools/backend-metrics.txt > evidence/q2-metrics.txt
grep -q '^http_server_requests_seconds_bucket' evidence/q2-metrics.txt
grep -q '^http_server_requests_seconds_count' evidence/q2-metrics.txt

rule_url=http://127.0.0.1:3000/api/prometheus/grafana/api/v1/rules
get_rule() {
  curl -fsS -u "admin:$GRAFANA_PASSWORD" "$rule_url" |
    jq -ce '.data.groups[].rules[] | select(.name == "Food Ordering API p95 latency above 1 second")'
}
get_rule | jq . > evidence/q2-alert-before.json

pwsh -File scripts/demo-alert.ps1 > evidence/q2-alert-drill.txt 2>&1 &
drill_pid=$!
fired=false
for attempt in {1..36}; do
  if ! kill -0 "$drill_pid" 2>/dev/null; then
    wait "$drill_pid"
    break
  fi
  state=$(get_rule)
  printf '%s %s\n' "$(date -u +%FT%TZ)" "$(jq -r '.state' <<< "$state")" | tee -a evidence/q2-alert-states.txt
  if jq -e '.state == "firing" and .health == "ok"' <<< "$state" > /dev/null; then
    jq . <<< "$state" > evidence/q2-alert-firing.json
    fired=true
    break
  fi
  sleep 8
done
if [[ "$fired" != true ]]; then
  cat evidence/q2-alert-drill.txt
  exit 1
fi

node scripts/verify-browser.cjs q2
wait "$drill_pid"
drill_pid=
cat evidence/q2-alert-drill.txt
printf 'SELECT COUNT(*) FROM information_schema.TRIGGERS WHERE TRIGGER_NAME = "ssed_latency_drill" AND TRIGGER_SCHEMA = DATABASE();\n' |
  "${k[@]}" exec -i deployment/mysql -- sh -ec 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql -N -uroot $MYSQL_DATABASE' | grep -qx '0'
echo 'Verified the temporary trigger was removed.' | tee -a evidence/q2-alert-drill.txt
