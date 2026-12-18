#!/usr/bin/env bash
# Controlled latency test used to trigger the Grafana P95 latency alert rule.
# Sends slow requests (X-Delay-Ms: 1500) through the frontend proxy for DURATION seconds.
# Usage: DURATION=210 scripts/load-test.sh
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:30080}"
DELAY_MS="${DELAY_MS:-1500}"
DURATION="${DURATION:-210}"
END=$(( $(date +%s) + DURATION ))
sent=0

echo "Sending requests with X-Delay-Ms:${DELAY_MS} to ${BASE_URL}/api/menu for ${DURATION}s ..."
until [ "$(date +%s)" -ge "$END" ]; do
  if curl -fsS -H "X-Delay-Ms: ${DELAY_MS}" "${BASE_URL}/api/menu" >/dev/null; then
    sent=$((sent + 1))
  fi
done
echo "Done. Slow requests sent: ${sent}"
