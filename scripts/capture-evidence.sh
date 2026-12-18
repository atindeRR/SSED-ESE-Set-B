#!/usr/bin/env bash
# Collects command output evidence for Q1/Q2 deliverables into docs/evidence/.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${ROOT}/docs/evidence"
mkdir -p "${OUT}"

PROM="${PROM_URL:-http://localhost:30090}"
GRAFANA="${GRAFANA_URL:-http://localhost:30300}"
APP="${APP_URL:-http://localhost:30080}"

echo "[1/7] Kubernetes application objects"
{
  echo '$ kubectl get namespaces'
  kubectl get namespaces
  echo
  echo '$ kubectl get pods,svc,deploy,pvc,ingress,cm,secret -n food-ordering -o wide'
  kubectl get pods,svc,deploy,pvc,ingress,cm,secret -n food-ordering -o wide
  echo
  echo '$ kubectl get pvc -n food-ordering'
  kubectl get pvc -n food-ordering
  echo
  echo '$ kubectl get endpoints -n food-ordering'
  kubectl get endpoints -n food-ordering
} > "${OUT}/kubectl-food-ordering.txt"

echo "[2/7] Kubernetes monitoring objects"
kubectl get pods,svc,deploy -n monitoring -o wide > "${OUT}/kubectl-monitoring.txt"
kubectl get pods -n ingress-nginx -o wide > "${OUT}/kubectl-ingress.txt"

echo "[3/7] Application smoke tests (menu, order, health, metrics)"
{
  echo "\$ curl -s ${APP}/api/menu"
  curl -fsS "${APP}/api/menu"; echo; echo
  echo "\$ curl -s -X POST ${APP}/api/orders -H 'Content-Type: application/json' -d '{\"items\":[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]}'"
  curl -fsS -X POST "${APP}/api/orders" -H 'Content-Type: application/json' \
    -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'; echo; echo
  echo "\$ curl -s ${APP}/actuator/health"
  curl -fsS "${APP}/actuator/health"; echo; echo
  echo "\$ curl -s ${APP}/actuator/prometheus | grep '^http_server_requests_seconds_' | head -10"
  curl -fsS "${APP}/actuator/prometheus" 2>/dev/null | grep '^http_server_requests_seconds_' | head -10 || true
} > "${OUT}/application-smoke-test.txt"

echo "[4/7] Ingress check (optional; requires ingress-nginx controller)"
{
  echo "\$ curl -s -H 'Host: food-ordering.local' http://localhost/api/menu"
  curl -fsS -H 'Host: food-ordering.local' http://localhost/api/menu || echo "Ingress not installed; use NodePort http://localhost:30080"
  echo
  echo "\$ curl -s -o /dev/null -w '%{http_code}' -H 'Host: food-ordering.local' http://localhost/"
  curl -fsS -o /dev/null -w '%{http_code}\n' -H 'Host: food-ordering.local' http://localhost/ || true
} > "${OUT}/ingress-check.txt"

echo "[5/7] Prometheus target status"
{
  echo "\$ curl -s ${PROM}/api/v1/targets"
  curl -fsS "${PROM}/api/v1/targets" | python3 -m json.tool
} > "${OUT}/prometheus-targets.json"

echo "[6/7] PromQL query results"
python3 - "$PROM" "$OUT/promql-results.txt" <<'PY'
import json, sys, urllib.parse, urllib.request
prom, out = sys.argv[1], sys.argv[2]
queries = {
    "Query 1 - HTTP request rate": 'sum(rate(http_server_requests_seconds_count[5m]))',
    "Query 2 - P95 HTTP response latency": 'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))',
    "Query 3 - HTTP 5xx response rate": 'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))',
    "Backend ready replicas": 'kube_deployment_status_replicas_ready{namespace="food-ordering",deployment="backend"}',
}
with open(out, "w") as f:
    for name, q in queries.items():
        url = prom + "/api/v1/query?" + urllib.parse.urlencode({"query": q})
        try:
            data = json.load(urllib.request.urlopen(url))
        except Exception as e:
            data = {"error": str(e)}
        f.write(f"## {name}\n{q}\n\n{json.dumps(data, indent=2)}\n\n")
        print(f"{name}: {json.dumps(data.get('data', {}).get('result', data))}")
PY

echo "[7/7] Grafana dashboards and alert rules"
curl -fsS -u admin:admin "${GRAFANA}/api/search?query=Food" | python3 -m json.tool > "${OUT}/grafana-dashboard-search.json" || true
curl -fsS -u admin:admin "${GRAFANA}/api/v1/provisioning/alert-rules" | python3 -m json.tool > "${OUT}/grafana-alert-rules.json" || true
curl -fsS -u admin:admin "${GRAFANA}/api/prometheus/grafana/api/v1/rules" | python3 -m json.tool > "${OUT}/grafana-alert-state.json" || true
curl -fsS -u admin:admin "${GRAFANA}/api/dashboards/uid/food-ordering-performance" | python3 -m json.tool > "${OUT}/grafana-dashboard-export.json" || true

echo "Evidence written to ${OUT}"
