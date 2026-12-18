#!/usr/bin/env bash
# Generates API traffic against the backend so the dashboard and alert have data.
#   ./scripts/generate-traffic.sh normal 300   -> 5 min of normal traffic (menu + orders)
#   ./scripts/generate-traffic.sh slow   360   -> 6 min of slow requests (1.5s) to trigger the p95 > 1s alert
#   ./scripts/generate-traffic.sh errors 120   -> 2 min of HTTP 500 responses for the 5xx panel
# BASE_URL defaults to the frontend port-forward (kubectl port-forward -n food-ordering svc/frontend 8081:80)
MODE=${1:-normal}; DURATION=${2:-300}; BASE_URL=${BASE_URL:-http://localhost:8081}
END=$(( $(date +%s) + DURATION ))
echo "mode=$MODE duration=${DURATION}s target=$BASE_URL"
while [ "$(date +%s)" -lt "$END" ]; do
  case "$MODE" in
    normal)
      curl -s -o /dev/null "$BASE_URL/api/menu"
      curl -s -o /dev/null -X POST -H 'Content-Type: application/json' \
        -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' "$BASE_URL/api/orders"
      sleep 1 ;;
    slow)
      # 3 parallel slow calls per loop, about 2 req/s, each taking 1.5s
      for i in 1 2 3; do curl -s -o /dev/null "$BASE_URL/api/test/slow?ms=1500" & done; wait ;;
    errors)
      curl -s -o /dev/null "$BASE_URL/api/test/error"
      curl -s -o /dev/null "$BASE_URL/api/menu"
      sleep 1 ;;
    *) echo "unknown mode $MODE"; exit 1 ;;
  esac
done
echo done
