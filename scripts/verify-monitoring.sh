#!/usr/bin/env bash
# Verify Q2 monitoring: Prometheus target, PromQL queries, Grafana dashboard + alert provisioning.
# Starts temporary kubectl port-forwards and cleans them up on exit.
set -euo pipefail

PROM_PORT="${PROM_PORT:-19090}"
GRAFANA_PORT="${GRAFANA_PORT:-13000}"
GRAFANA_USER="${GRAFANA_USER:-admin}"
GRAFANA_PASSWORD="${GRAFANA_PASSWORD:-admin}"
PF_PIDS=()

cleanup() {
  for pid in "${PF_PIDS[@]:-}"; do
    kill "$pid" 2>/dev/null || true
  done
}
trap cleanup EXIT

if ! command -v kubectl >/dev/null 2>&1; then
  echo "ERROR: kubectl is not installed or not on PATH." >&2
  exit 1
fi
if ! command -v jq >/dev/null 2>&1; then
  echo "ERROR: jq is required for this script." >&2
  exit 1
fi

kubectl port-forward -n monitoring svc/prometheus "$PROM_PORT:9090" >/tmp/food-ordering-prometheus-port-forward.log 2>&1 &
PF_PIDS+=("$!")
kubectl port-forward -n monitoring svc/grafana "$GRAFANA_PORT:3000" >/tmp/food-ordering-grafana-port-forward.log 2>&1 &
PF_PIDS+=("$!")

for _ in $(seq 1 30); do
  if curl -fsS "http://127.0.0.1:$PROM_PORT/-/ready" >/dev/null 2>&1; then break; fi
  sleep 1
done
for _ in $(seq 1 30); do
  if curl -fsS "http://127.0.0.1:$GRAFANA_PORT/api/health" >/dev/null 2>&1; then break; fi
  sleep 1
done

echo "=== Prometheus scrape target ==="
TARGETS="$(curl -fsS "http://127.0.0.1:$PROM_PORT/api/v1/targets")"
printf '%s' "$TARGETS" | jq -r '
  .data.activeTargets[]
  | select(.labels.job == "food-ordering-spring")
  | "job=\(.labels.job) instance=\(.labels.instance) health=\(.health) lastError=\(.lastError // "")"'
if ! printf '%s' "$TARGETS" | jq -e '.data.activeTargets[] | select(.labels.job == "food-ordering-spring" and .health == "up")' >/dev/null; then
  echo "ERROR: food-ordering-spring target is missing or not UP." >&2
  exit 1
fi

run_query() {
  local label="$1" expr="$2" response
  echo
  echo "=== $label ==="
  echo "PromQL: $expr"
  response="$(curl -fsS --get --data-urlencode "query=$expr" "http://127.0.0.1:$PROM_PORT/api/v1/query")"
  printf '%s' "$response" | jq -r '
    if (.data.result | length) == 0
    then "(no series in window - expected for 5xx when no server errors occurred)"
    else .data.result[] | "\(.metric | tojson) => \(.value[1])"
    end'
}

run_query "Query 1: HTTP request rate" 'sum(rate(http_server_requests_seconds_count[5m]))'
run_query "Query 2: p95 HTTP response latency (seconds)" 'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))'
run_query "Query 3: HTTP 5xx response rate" 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'

echo
echo "=== Grafana dashboards ==="
curl -fsS -u "$GRAFANA_USER:$GRAFANA_PASSWORD" \
  "http://127.0.0.1:$GRAFANA_PORT/api/search?query=Food%20Ordering" \
  | jq -r '.[] | "\(.type)\t\(.folderTitle // "")\t\(.title)"'

echo
echo "=== Grafana provisioned alert rule ==="
curl -fsS -u "$GRAFANA_USER:$GRAFANA_PASSWORD" \
  "http://127.0.0.1:$GRAFANA_PORT/api/v1/provisioning/alert-rules" \
  | jq -r '.[] | "\(.title) | for=\(.for) | condition=\(.condition) | uid=\(.uid)"'

echo
echo "=== Grafana alert evaluation state ==="
curl -fsS -u "$GRAFANA_USER:$GRAFANA_PASSWORD" \
  "http://127.0.0.1:$GRAFANA_PORT/api/prometheus/grafana/api/v1/rules" \
  | jq -r '.data.groups[].rules[] | select(.name | test("p95")) | "\(.name) | state=\(.state) | health=\(.health)"'
