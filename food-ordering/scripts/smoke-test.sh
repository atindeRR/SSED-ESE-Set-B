#!/usr/bin/env bash
# Verifies menu retrieval, demo order submission and metrics. Usage: BASE_URL=http://localhost:8080 ./scripts/smoke-test.sh
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080}"
echo "--- /health";               curl -s "$BASE_URL/health"; echo
echo "--- GET /api/menu (first 300 chars)"; curl -s "$BASE_URL/api/menu" | head -c 300; echo
echo "--- POST /api/orders"
curl -s -w "\nHTTP %{http_code}\n" -X POST "$BASE_URL/api/orders" -H 'Content-Type: application/json' \
  -d '{"customerName":"Demo User","phone":"9876543210","address":"KIET, Ghaziabad","items":[{"menuItemId":1,"quantity":2},{"menuItemId":12,"quantity":1}]}'
echo "--- GET /api/orders"; curl -s "$BASE_URL/api/orders" | head -c 300; echo
echo "--- /actuator/prometheus (http_server_requests lines)"
curl -s "$BASE_URL/actuator/prometheus" | grep -m5 '^http_server_requests_seconds' || echo "metrics not reachable via this URL (frontend nginx only proxies /api and /health; use the backend directly: kubectl port-forward -n food-ordering svc/backend 8081:8080)"
