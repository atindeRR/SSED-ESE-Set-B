#!/usr/bin/env bash
set -euo pipefail
mkdir -p evidence
pids=()
cleanup() {
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
}
trap cleanup EXIT
for pair in frontend:8081:80 backend:8080:8080 prometheus:9090:9090 grafana:3000:3000; do
  kubectl -n food-ordering port-forward "svc/${pair%%:*}" "${pair#*:}" >/dev/null &
  pids+=("$!")
done
get() { curl -fsS --retry 10 --retry-connrefused --retry-delay 2 "$@"; }
ui=http://127.0.0.1:8081
prom=http://127.0.0.1:9090/api/v1
get "$ui/" > evidence/home.html
get "$ui/api/menu" > evidence/menu.json
jq -e 'length > 0 and .[0].name != null' evidence/menu.json
jq '{items:[.[0]]}' evidence/menu.json | get -H 'Content-Type: application/json' -d @- "$ui/api/orders" > evidence/order.json
jq -e '.orderId | startswith("FOOD-")' evidence/order.json
for i in {1..50}; do get "$ui/api/menu" >/dev/null; sleep 1; done
get http://127.0.0.1:8080/actuator/prometheus > evidence/metrics.txt
grep -q http_server_requests_seconds_bucket evidence/metrics.txt
get "$prom/targets" > evidence/targets.json
jq -e '.data.activeTargets[] | select(.labels.job=="food-ordering-spring" and .health=="up")' evidence/targets.json
for i in 0 1 2 3; do
  query=$(jq -r ".panels[$i].targets[0].expr" grafana/dashboard.json)
  get -G --data-urlencode "query=$query" "$prom/query" > "evidence/query$i.json"
  jq -e '.data.result[0].value[1] | tonumber | select(. >= 0)' "evidence/query$i.json"
done
password=$(kubectl -n food-ordering get secret credentials -o jsonpath='{.data.GF_SECURITY_ADMIN_PASSWORD}' | base64 -d)
for route in dashboards/uid/campus v1/provisioning/alert-rules/campus-latency; do
  get -u "admin:$password" "http://127.0.0.1:3000/api/$route" > "evidence/${route##*/}.json"
done
if [[ "${CAPTURE:-}" == 1 ]]; then GRAFANA_PASS="$password" python3 capture.py; fi
