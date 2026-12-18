#!/usr/bin/env bash
set -euo pipefail
mkdir -p evidence
k() { kubectl -n food-ordering "$@"; }
pids=()
cleanup() {
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
  k set env deployment/backend SPRING_PROFILES_ACTIVE-
  k rollout status deployment/backend --timeout=180s
}
trap cleanup EXIT
k set env deployment/backend SPRING_PROFILES_ACTIVE=latency-test
k rollout status deployment/backend --timeout=180s
for pair in frontend:8081:80 backend:8080:8080 prometheus:9090:9090 grafana:3000:3000; do
  k port-forward "svc/${pair%%:*}" "${pair#*:}" >/dev/null &
  pids+=($!)
done
export GF_PASS=$(k get secret food-secret -o jsonpath='{.data.GRAFANA_PASSWORD}' | base64 -d)
sleep 5
python scripts/check.py
k exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h127.0.0.1 -ufood food -e "SELECT id,created_at FROM demo_orders ORDER BY created_at DESC LIMIT 5"' | tee evidence/orders.txt
grep -F "$(cat evidence/order-id.txt)" evidence/orders.txt
