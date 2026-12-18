#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
mkdir -p evidence
N=food-ordering
kubectl -n "$N" get pods,svc,pvc -o wide | tee evidence/kubernetes.txt
test "$(kubectl -n "$N" get pvc mysql-data -o jsonpath='{.status.phase}')" = Bound
pids=()
cleanup(){ for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done; if [[ "${DEMO_ALERT:-0}" == 1 ]]; then kubectl -n "$N" set env deployment/backend LAB_LOAD_TEST_ENABLED=false >/dev/null 2>&1 || true; fi; }
trap cleanup EXIT
for entry in frontend:8088:80 backend:8080:8080 prometheus:9090:9090 grafana:3000:3000; do
  IFS=: read -r svc local remote <<< "$entry"
  kubectl -n "$N" port-forward "svc/$svc" "$local:$remote" > "/tmp/food-$svc-pf.log" 2>&1 &
  pids+=("$!")
done
for url in http://127.0.0.1:8088/api/menu http://127.0.0.1:8080/health http://127.0.0.1:9090/-/ready http://127.0.0.1:3000/api/health; do
  for i in {1..60}; do if curl -fsS "$url" > /dev/null; then break; fi; sleep 2; done
  curl -fsS "$url" >/dev/null
done
curl -fsS http://127.0.0.1:8088/api/menu | tee evidence/menu.json
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://127.0.0.1:8088/api/orders | tee evidence/order.json
id=$(python3 -c 'import json;print(json.load(open("evidence/order.json"))["orderId"])')
curl -fsS "http://127.0.0.1:8088/api/orders/$id" | tee evidence/persisted-order.json
curl -fsS http://127.0.0.1:8080/health > evidence/health.json
for i in {1..30}; do curl -fsS http://127.0.0.1:8088/api/menu >/dev/null; sleep 1; done
curl -fsS http://127.0.0.1:8080/actuator/prometheus > evidence/metrics.txt
grep -q '^http_server_requests_seconds_bucket' evidence/metrics.txt
curl -fsS http://127.0.0.1:9090/api/v1/targets > evidence/targets.json
python3 -c 'import json; t=json.load(open("evidence/targets.json"))["data"]["activeTargets"]; assert any(x["labels"]["job"]=="food-ordering-spring" and x["health"]=="up" for x in t), t'
i=0
while IFS= read -r q; do
  i=$((i+1))
  curl -fsS -G --data-urlencode "query=$q" http://127.0.0.1:9090/api/v1/query > "evidence/promql-$i.json"
done < prometheus/queries.promql
python3 -c 'import json; assert json.load(open("evidence/promql-1.json"))["data"]["result"]; assert json.load(open("evidence/promql-2.json"))["data"]["result"]'
password="$(kubectl -n "$N" get secret grafana-auth -o jsonpath='{.data.password}' | base64 -d)"
curl -fsS -u "admin:$password" http://127.0.0.1:3000/api/dashboards/uid/food-performance > evidence/dashboard-live.json
curl -fsS -u "admin:$password" http://127.0.0.1:3000/api/v1/provisioning/alert-rules/food-p95-latency > evidence/alert-rule-live.json
if [[ "${DEMO_ALERT:-0}" == 1 ]]; then
  kubectl -n "$N" set env deployment/backend LAB_LOAD_TEST_ENABLED=true
  kubectl -n "$N" rollout status deployment/backend --timeout=300s
  # Port forward to frontend is stable through backend replacement.
  for i in {1..10}; do
    (while true; do curl -fsS --max-time 6 'http://127.0.0.1:8088/api/menu?delayMs=1800' >/dev/null || true; done) &
    pids+=("$!")
  done
  sleep 210
  curl -fsS -u "admin:$password" http://127.0.0.1:3000/api/prometheus/grafana/api/v1/rules > evidence/alert-evaluation.json
  # Make real screenshots before disabling test mode.
fi
if command -v node >/dev/null && [[ -d node_modules/playwright ]]; then
  GRAFANA_PASSWORD="$password" node scripts/screenshots.cjs
fi
if [[ "${DEMO_ALERT:-0}" == 1 ]]; then
  kubectl -n "$N" set env deployment/backend LAB_LOAD_TEST_ENABLED=false
  kubectl -n "$N" rollout status deployment/backend --timeout=300s
fi
