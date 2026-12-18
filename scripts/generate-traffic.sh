#!/usr/bin/env bash
# Generate app traffic for Grafana dashboards and alert demos.
# Usage: bash scripts/generate-traffic.sh [normal|errors|slow] [APP_URL] [COUNT]
# Defaults: normal=60 loops, errors=20 requests, slow=150 slow requests (~4 min).
set -euo pipefail

MODE="${1:-normal}"
APP_URL="${2:-http://$(minikube ip):30080}"
COUNT="${3:-}"

case "$MODE" in
  normal)
    COUNT="${COUNT:-60}"
    echo "Sending $COUNT normal menu + order cycles to $APP_URL ..."
    for _ in $(seq 1 "$COUNT"); do
      curl -s "$APP_URL/api/menu" >/dev/null
      curl -s -X POST "$APP_URL/api/orders" \
        -H 'Content-Type: application/json' \
        -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' >/dev/null
    done
    ;;
  errors)
    COUNT="${COUNT:-20}"
    echo "Sending $COUNT controlled 500 responses to $APP_URL/api/error-test ..."
    for _ in $(seq 1 "$COUNT"); do
      curl -s -o /dev/null "$APP_URL/api/error-test"
      sleep 0.2
    done
    ;;
  slow)
    COUNT="${COUNT:-150}"
    echo "Sending $COUNT slow requests (~1.5s each) to $APP_URL/api/menu?delay=1500 ..."
    echo "Keep this running for at least 3 minutes so the p95 latency rule goes Pending -> Firing."
    for i in $(seq 1 "$COUNT"); do
      curl -s "$APP_URL/api/menu?delay=1500" >/dev/null
      if (( i % 10 == 0 )); then
        echo "  sent $i/$COUNT slow requests"
      fi
    done
    ;;
  *)
    echo "Usage: $0 [normal|errors|slow] [APP_URL] [COUNT]" >&2
    exit 1
    ;;
esac
