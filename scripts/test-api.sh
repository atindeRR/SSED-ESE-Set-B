#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8088}"
echo 'Menu:'
curl --fail --silent --show-error "$BASE_URL/api/menu"
printf '\nDemo order:\n'
curl --fail --silent --show-error -X POST "$BASE_URL/api/orders" -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
printf '\nHealth:\n'
curl --fail --silent --show-error "$BASE_URL/health"
printf '\nPrometheus metric sample:\n'
curl --fail --silent --show-error "$BASE_URL/actuator/prometheus" | grep -m 1 '^http_server_requests_seconds_count'
