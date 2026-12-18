#!/usr/bin/env bash
# Quick end-to-end smoke test through a temporary frontend port-forward.
set -euo pipefail

NAMESPACE="food-ordering"
LOCAL_PORT="${LOCAL_PORT:-18080}"
PF_LOG="/tmp/food-ordering-port-forward.log"

kubectl port-forward -n "$NAMESPACE" svc/frontend "$LOCAL_PORT:80" >"$PF_LOG" 2>&1 &
PF_PID=$!
trap 'kill "$PF_PID" 2>/dev/null || true' EXIT

for _ in $(seq 1 20); do
  if curl -fsS "http://127.0.0.1:$LOCAL_PORT/" >/dev/null 2>&1; then break; fi
  sleep 1
done

echo "--- GET /api/menu via nginx ---"
curl -fsS "http://127.0.0.1:$LOCAL_PORT/api/menu" | head -c 600; echo
echo "--- POST /api/orders via nginx ---"
curl -fsS -X POST "http://127.0.0.1:$LOCAL_PORT/api/orders" \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'; echo
echo "--- GET /health via nginx ---"
curl -fsS "http://127.0.0.1:$LOCAL_PORT/health"; echo
echo "--- GET /actuator/prometheus (http_server_requests sample) ---"
curl -fsS "http://127.0.0.1:$LOCAL_PORT/actuator/prometheus" \
  | grep -E '^http_server_requests_seconds_(count|sum)' | head -n 6 || true
echo "Smoke test passed."
