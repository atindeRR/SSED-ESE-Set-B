#!/usr/bin/env bash
# Traffic generator for the dashboard + alert demo. Usage: scripts/load-test.sh [base-url]
# Phase 1 (3 min): normal menu/order traffic + a few 500s  -> request rate, 5xx panel
# Phase 2 (5 min): ~1.5s slow API calls                      -> p95 > 1s, alert Pending -> Firing
URL=${1:-http://localhost}
end=$((SECONDS + 180))
while [ $SECONDS -lt $end ]; do
  curl -s -o /dev/null "$URL/api/menu"
  curl -s -o /dev/null -X POST -H 'Content-Type: application/json' -d '{"items":[{"id":2,"name":"Veg Burger","price":129}]}' "$URL/api/orders"
  [ $((RANDOM % 5)) -eq 0 ] && curl -s -o /dev/null "$URL/api/simulate?status=500"
  sleep 0.3
done
end=$((SECONDS + 300))
while [ $SECONDS -lt $end ]; do
  for i in 1 2 3; do curl -s -o /dev/null "$URL/api/simulate?delayMs=1500" & done
  curl -s -o /dev/null "$URL/api/menu"
  wait
done
