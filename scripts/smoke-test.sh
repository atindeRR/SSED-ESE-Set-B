#!/usr/bin/env bash
# End-to-end smoke test through the public frontend (NodePort 30080).
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:30080}"

echo "== GET ${BASE_URL}/api/menu =="
curl -fsS "${BASE_URL}/api/menu"; echo
echo "== POST ${BASE_URL}/api/orders =="
curl -fsS -X POST "${BASE_URL}/api/orders" \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'; echo
echo "== GET ${BASE_URL}/actuator/health =="
curl -fsS "${BASE_URL}/actuator/health"; echo
echo "== GET ${BASE_URL}/actuator/prometheus (sample metrics) =="
curl -fsS "${BASE_URL}/actuator/prometheus" | grep -E '^(http_server_requests_seconds_(count|bucket)|jvm_memory_used_bytes)' | head -5
