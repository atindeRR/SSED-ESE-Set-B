#!/usr/bin/env bash
set -euo pipefail

ns=food-ordering
app=http://127.0.0.1:8088
backend=http://127.0.0.1:8081
prom=http://127.0.0.1:9090
grafana=http://127.0.0.1:3000
mkdir -p evidence

kubectl -n "$ns" set env deployment/backend FOOD_MONITORING_DEMO_ENABLED=true
kubectl -n "$ns" rollout status deployment/backend --timeout=3m
kubectl -n "$ns" port-forward svc/frontend 8088:80 > /tmp/ssed-frontend.log 2>&1 &
frontend_pid=$!
kubectl -n "$ns" port-forward svc/backend 8081:8080 > /tmp/ssed-backend.log 2>&1 &
backend_pid=$!
kubectl -n "$ns" port-forward svc/prometheus 9090:9090 > /tmp/ssed-prometheus.log 2>&1 &
prometheus_pid=$!
kubectl -n "$ns" port-forward svc/grafana 3000:3000 > /tmp/ssed-grafana.log 2>&1 &
grafana_pid=$!

cleanup() {
    kill "$frontend_pid" "$backend_pid" "$prometheus_pid" "$grafana_pid" 2>/dev/null || true
    kubectl -n "$ns" set env deployment/backend FOOD_MONITORING_DEMO_ENABLED- >/dev/null || true
}
trap cleanup EXIT

wait_url() {
    for attempt in {1..30}; do
        if curl -fsS "$1" -o /dev/null; then return 0; fi
        sleep 2
    done
    echo "Timed out waiting for $1" >&2
    return 1
}
wait_url "$app/api/menu"
wait_url "$backend/actuator/health"
wait_url "$prom/-/ready"
wait_url "$grafana/api/health"

{
    date -u '+Verification started at %Y-%m-%d %H:%M:%S UTC'
    kubectl config current-context
    kubectl -n "$ns" get pods,svc,pvc
} | tee evidence/cluster.txt

curl -fsS "$app/api/menu" | jq -e 'select(length >= 3)' | tee evidence/menu.json
jq -c '{items: [.[0]]}' evidence/menu.json |
    curl -fsS -H 'Content-Type: application/json' --data-binary @- "$app/api/orders" |
    jq -e 'select(.orderId | startswith("FOOD-"))' | tee evidence/order.json
curl -fsS "$backend/actuator/health" | jq -e 'select(.status == "UP")' | tee evidence/actuator-health.json

for attempt in {1..100}; do
    curl -fsS "$backend/demo/slow" >/dev/null
    status=$(curl -sS -o /dev/null -w '%{http_code}' "$backend/demo/error")
    [[ "$status" == 503 ]]
done &
traffic_pid=$!

for attempt in {1..30}; do
    curl -fsS "$prom/api/v1/targets" |
        jq '[.data.activeTargets[] | {scrapePool, scrapeUrl, health, lastError}]' > evidence/targets.json
    if jq -e 'length == 2 and all(.[]; .health == "up")' evidence/targets.json >/dev/null; then break; fi
    sleep 3
done
jq -e 'length == 2 and all(.[]; .health == "up")' evidence/targets.json

for attempt in {1..30}; do
    curl -fsS "$backend/actuator/prometheus" |
        awk '/^http_server_requests_seconds_(count|bucket).*uri="\/demo\/slow"/ {print}' > evidence/micrometer.txt
    if [[ -s evidence/micrometer.txt ]]; then break; fi
    sleep 3
done
test -s evidence/micrometer.txt

dashboard=prometheus/grafana/food-ordering-dashboard.json
names=(request-rate p95-latency server-error-rate backend-readiness)
queries=()
for i in "${!names[@]}"; do
    queries+=("$(jq -r ".panels[$i].targets[0].expr" "$dashboard")")
done

alert_api="$grafana/api/prometheus/grafana/api/v1/rules"
grafana_password=$(kubectl -n "$ns" get secret grafana-admin -o jsonpath='{.data.password}' | base64 -d)
for attempt in {1..55}; do
    curl -fsS --user "admin:$grafana_password" "$alert_api" |
        jq '[.data.groups[].rules[] | select(.name == "Food Ordering p95 HTTP latency above 1 second")]' > evidence/alert-state.json
    if jq -e 'any(.[]; .state == "firing")' evidence/alert-state.json >/dev/null; then break; fi
    sleep 5
done
jq -e 'any(.[]; .state == "firing")' evidence/alert-state.json >/dev/null
date -u '+Firing observed at %Y-%m-%d %H:%M:%S UTC' | tee -a evidence/cluster.txt

for i in "${!names[@]}"; do
    curl -fsSG "$prom/api/v1/query" --data-urlencode "query=${queries[$i]}" |
        jq -e 'select(.status == "success" and (.data.result | length > 0))' |
        tee "evidence/${names[$i]}.json"
done
jq -e '(.data.result[0].value[1] | tonumber) > 1' evidence/p95-latency.json >/dev/null
jq -e '(.data.result[0].value[1] | tonumber) > 0' evidence/server-error-rate.json >/dev/null
jq -e '(.data.result[0].value[1] | tonumber) == 1' evidence/backend-readiness.json >/dev/null

CHROME_PATH=$(command -v google-chrome || command -v chromium) \
    GRAFANA_TEST_PASSWORD="$grafana_password" node scripts/capture-evidence.cjs
wait "$traffic_pid"
