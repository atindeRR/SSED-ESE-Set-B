#!/usr/bin/env bash
set -euo pipefail

cleanup() {
  for pid in "${PF_PIDS[@]:-}"; do
    kill "$pid" 2>/dev/null || true
  done
}
trap cleanup EXIT

PF_PIDS=()
kubectl port-forward -n food-ordering svc/frontend 4200:80 >/tmp/pf-frontend.log 2>&1 &
PF_PIDS+=($!)
kubectl port-forward -n food-ordering svc/backend 8080:8080 >/tmp/pf-backend.log 2>&1 &
PF_PIDS+=($!)
kubectl port-forward -n monitoring svc/prometheus 9090:9090 >/tmp/pf-prom.log 2>&1 &
PF_PIDS+=($!)
kubectl port-forward -n monitoring svc/grafana 3000:3000 >/tmp/pf-grafana.log 2>&1 &
PF_PIDS+=($!)

sleep 4

echo "=== 1. Frontend & API Connectivity ==="
curl -fsS -o /dev/null -w "GET / -> HTTP %{http_code}\n" http://127.0.0.1:4200/
echo "GET /api/menu -> $(curl -fsS http://127.0.0.1:4200/api/menu)"
echo "POST /api/orders -> $(curl -fsS -X POST http://127.0.0.1:4200/api/orders -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}')"

echo "=== 2. Backend Health & Prometheus Metrics ==="
echo "GET /health -> $(curl -fsS http://127.0.0.1:8080/health)"
echo "GET /actuator/health -> $(curl -fsS http://127.0.0.1:8080/actuator/health)"
echo "Sample /actuator/prometheus buckets:"
curl -fsS http://127.0.0.1:8080/actuator/prometheus | python3 -c "import sys; lines=[l for l in sys.stdin if 'http_server_requests_seconds_bucket' in l]; print(''.join(lines[:3]), end='')"

echo "=== 3. Generating Traffic & Waiting for Prometheus Scrape (20s) ==="
for i in $(seq 1 15); do
  curl -fsS -o /dev/null http://127.0.0.1:4200/api/menu
  curl -fsS -o /dev/null -X POST http://127.0.0.1:4200/api/orders -H 'Content-Type: application/json' -d '{"items":[{"id":2,"name":"Veg Burger","price":129}]}'
done
sleep 20

echo "=== 4. Prometheus Scrape Targets ==="
curl -fsS http://127.0.0.1:9090/api/v1/targets | python3 -c "
import json, sys
data = json.load(sys.stdin)['data']['activeTargets']
for t in data:
    print(f\"{t['labels'].get('job')} | {t['scrapeUrl']} | health={t['health']}\")
"

echo "=== 5. PromQL Queries ==="
python3 - <<'PY'
import json, urllib.parse, urllib.request

queries = {
    "Query 1 (Request Rate)": 'sum(rate(http_server_requests_seconds_count[5m]))',
    "Query 2 (P95 Latency s)": 'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))',
    "Query 3 (5xx Rate)": 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)',
    "Panel 4 (Ready Backend Pods)": 'sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})',
}
for name, q in queries.items():
    url = 'http://127.0.0.1:9090/api/v1/query?query=' + urllib.parse.quote(q)
    with urllib.request.urlopen(url) as r:
        res = json.load(r)
    print(name, "->", res['data']['result'])
PY

echo "=== 6. Grafana Datasource, Dashboard & Alert Rule ==="
curl -fsS -u admin:admin http://127.0.0.1:3000/api/datasources | python3 -c "import json,sys; print('Datasources:', [(d['name'], d['type'], d['url']) for d in json.load(sys.stdin)])"
curl -fsS -u admin:admin 'http://127.0.0.1:3000/api/search?query=Food' | python3 -c "import json,sys; print('Dashboards:', [(d['title'], d['uid']) for d in json.load(sys.stdin)])"
curl -fsS -u admin:admin http://127.0.0.1:3000/api/v1/provisioning/alert-rules | python3 -c "import json,sys; print('Alert Rules:', [(r['title'], r['for'], r['uid']) for r in json.load(sys.stdin)])"
curl -fsS -u admin:admin http://127.0.0.1:3000/api/prometheus/grafana/api/v1/rules | python3 -c "
import json, sys
groups = json.load(sys.stdin)['data']['groups']
for g in groups:
    for r in g['rules']:
        print('Rule State:', r['name'], '| state=', r['state'], '| health=', r['health'])
"
