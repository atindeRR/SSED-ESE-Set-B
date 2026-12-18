#!/usr/bin/env bash
# Generate demo traffic so PromQL queries and dashboard panels have data.
# Usage:
#   scripts/traffic.sh normal [seconds]   # menu + orders, ~4 req/s
#   scripts/traffic.sh slow   [seconds]   # alert demo: p95 > 1s via /api/slow?ms=1500 (~3 req/s, all slow)
#   scripts/traffic.sh errors [count]     # real 5xx: /api/db-check returns 503 while MySQL is scaled to 0
set -uo pipefail
APP=${APP:-http://localhost:30080}
mode=${1:-normal}; dur=${2:-300}; end=$(( $(date +%s) + dur ))
case $mode in
  normal)
    while [ "$(date +%s)" -lt "$end" ]; do
      curl -s -o /dev/null "$APP/api/menu" &
      curl -s -o /dev/null -X POST "$APP/api/orders" -H 'content-type: application/json' -d '{"items":[{"id":2}]}' &
      sleep 0.5
    done; wait ;;
  slow)
    while [ "$(date +%s)" -lt "$end" ]; do
      for i in 1 2 3; do curl -s -o /dev/null "$APP/api/slow?ms=1500" & done
      sleep 1
    done; wait ;;
  errors)
    echo "Scale MySQL to 0 first: kubectl -n food-ordering scale deploy/mysql --replicas=0"
    for i in $(seq "${2:-60}"); do curl -s -o /dev/null -w '%{http_code} ' "$APP/api/db-check"; sleep 1; done; echo ;;
  *) echo "unknown mode $mode"; exit 2 ;;
esac
