#!/usr/bin/env bash
# Generates traffic so the dashboard and alert have data.
# Usage: BASE_URL=http://localhost:8080 ./scripts/load-test.sh [normal|slow|error] [seconds]
#   normal : menu reads + demo orders
#   slow   : hits /api/slow?ms=1500 from 5 parallel workers -> pushes p95 latency above 1s (fires the alert)
#   error  : hits /api/error -> produces HTTP 500 responses (5xx panel)
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080}"
MODE="${1:-normal}"
DURATION="${2:-300}"
END=$((SECONDS + DURATION))
worker() {
  while [ $SECONDS -lt $END ]; do
    case "$MODE" in
      normal)
        curl -s -o /dev/null "$BASE_URL/api/menu"
        curl -s -o /dev/null -X POST "$BASE_URL/api/orders" -H 'Content-Type: application/json' \
          -d '{"customerName":"Load Tester","phone":"9999999999","address":"Test Street","items":[{"menuItemId":1,"quantity":2},{"menuItemId":3,"quantity":1}]}'
        sleep 0.3 ;;
      slow)  curl -s -o /dev/null "$BASE_URL/api/slow?ms=1500" ;;
      error) curl -s -o /dev/null "$BASE_URL/api/error"; sleep 0.2 ;;
      *) echo "unknown mode"; exit 1 ;;
    esac
  done
}
echo "Running '$MODE' traffic against $BASE_URL for ${DURATION}s ..."
for _ in 1 2 3 4 5; do worker & done
wait
echo "Done."
