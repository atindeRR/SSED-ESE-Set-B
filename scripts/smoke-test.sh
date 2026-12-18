#!/usr/bin/env bash
set -euo pipefail

# End-to-end smoke test for the Campus Eats Online Food Ordering deployment.
# Works with kubectl port-forward, NodePort, Ingress, or Docker Compose.
# Usage:
#   BASE_URL=http://localhost:8081 PROMETHEUS_URL=http://localhost:9090 ./scripts/smoke-test.sh

BASE_URL="${BASE_URL:-http://localhost:8081}"
PROMETHEUS_URL="${PROMETHEUS_URL:-http://localhost:9090}"
HOST_HEADER="${HOST_HEADER:-}"

CURL_OPTS=(-fsS --max-time 10)
if [[ -n "${HOST_HEADER}" ]]; then
  CURL_OPTS+=(-H "Host: ${HOST_HEADER}")
fi

echo "Running smoke test against BASE_URL=${BASE_URL}"

echo "1. Checking frontend root (${BASE_URL}/)..."
FRONTEND_HTML="$(curl "${CURL_OPTS[@]}" "${BASE_URL}/")"
if ! grep -qi "Campus Eats" <<<"${FRONTEND_HTML}"; then
  echo "ERROR: Frontend response did not contain 'Campus Eats'" >&2
  exit 1
fi
echo "   OK: Frontend reachable"

echo "2. Checking /health..."
HEALTH_RESP="$(curl "${CURL_OPTS[@]}" "${BASE_URL}/health")"
if ! grep -q '"status"[[:space:]]*:[[:space:]]*"ok"' <<<"${HEALTH_RESP}"; then
  echo "ERROR: Unexpected /health response: ${HEALTH_RESP}" >&2
  exit 1
fi
echo "   OK: ${HEALTH_RESP}"

echo "3. Checking /api/menu..."
MENU_RESP="$(curl "${CURL_OPTS[@]}" "${BASE_URL}/api/menu")"
if ! grep -q "Margherita Pizza" <<<"${MENU_RESP}"; then
  echo "ERROR: /api/menu did not return expected menu items: ${MENU_RESP}" >&2
  exit 1
fi
echo "   OK: ${MENU_RESP}"

echo "4. Submitting demo order to /api/orders..."
ORDER_RESP="$(curl "${CURL_OPTS[@]}" -X POST "${BASE_URL}/api/orders" \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249,"quantity":1}]}')"
if ! grep -q '"orderId"[[:space:]]*:[[:space:]]*"FOOD-' <<<"${ORDER_RESP}"; then
  echo "ERROR: /api/orders response missing orderId: ${ORDER_RESP}" >&2
  exit 1
fi
echo "   OK: ${ORDER_RESP}"

echo "5. Checking /actuator/prometheus metrics..."
METRICS_RESP="$(curl "${CURL_OPTS[@]}" "${BASE_URL}/actuator/prometheus")"
if ! grep -q "http_server_requests_seconds_count" <<<"${METRICS_RESP}"; then
  echo "ERROR: Missing http_server_requests_seconds_count in /actuator/prometheus" >&2
  exit 1
fi
if ! grep -q "http_server_requests_seconds_bucket" <<<"${METRICS_RESP}"; then
  echo "ERROR: Missing http_server_requests_seconds_bucket in /actuator/prometheus" >&2
  exit 1
fi
echo "   OK: HTTP request count and histogram bucket metrics exposed"

echo "6. Checking Prometheus queries (${PROMETHEUS_URL})..."
if curl -fsS --max-time 5 "${PROMETHEUS_URL}/-/ready" >/dev/null 2>&1; then
  UP_QUERY="$(curl -fsS --get "${PROMETHEUS_URL}/api/v1/query" --data-urlencode 'query=up{job="food-ordering-backend"}')"
  echo "   up{job=\"food-ordering-backend\"} -> ${UP_QUERY}"

  RATE_QUERY="$(curl -fsS --get "${PROMETHEUS_URL}/api/v1/query" --data-urlencode 'query=sum(rate(http_server_requests_seconds_count{job="food-ordering-backend"}[5m]))')"
  echo "   request rate -> ${RATE_QUERY}"

  P95_QUERY="$(curl -fsS --get "${PROMETHEUS_URL}/api/v1/query" --data-urlencode 'query=histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-backend"}[5m])))')"
  echo "   p95 latency  -> ${P95_QUERY}"
else
  echo "   SKIPPED: Prometheus not reachable at ${PROMETHEUS_URL}"
fi

echo ""
echo "All smoke test checks completed."
