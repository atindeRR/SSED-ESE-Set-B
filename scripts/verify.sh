#!/usr/bin/env bash
set -euo pipefail
mkdir -p evidence
k(){ kubectl -n food-ordering "$@"; }
k get pods,svc,pvc -o wide | tee evidence/cluster.txt
test "$(k get pvc mysql-data -o jsonpath='{.status.phase}')" = Bound
pids=()
trap 'kill "${pids[@]}" 2>/dev/null || true' EXIT
for pair in frontend:80 backend:8080 prometheus:9090 grafana:3000; do
  svc=${pair%:*}
  logfile=$(mktemp)
  k port-forward --address 127.0.0.1 "svc/$svc" ":${pair#*:}" >"$logfile" 2>&1 &
  pids+=($!)
  for i in {1..50}; do grep -q Forwarding "$logfile" && break; sleep .2; done
  port=$(sed -n 's/Forwarding from 127.0.0.1:\([0-9]*\).*/\1/p' "$logfile" | head -1)
  test -n "$port" || { cat "$logfile"; exit 1; }
  export "${svc}=http://127.0.0.1:$port"
done
GRAFANA_PASSWORD=$(k get secret grafana-auth -o jsonpath='{.data.password}' | base64 -d)
export GRAFANA_PASSWORD
curl -fsS "$frontend/health" | tee evidence/health.json
curl -fsS "$frontend/api/menu" | tee evidence/menu.json
curl -fsS -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}' "$frontend/api/orders" | tee evidence/order.json
id=$(jq -er '.orderId' evidence/order.json)
[[ "$id" =~ ^FOOD-[a-f0-9-]+$ ]]
k exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h 127.0.0.1 -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT order_id,created_at FROM demo_orders ORDER BY created_at DESC LIMIT 5"' | tee evidence/mysql.txt
grep -F "$id" evidence/mysql.txt
python3 -u scripts/verify.py
