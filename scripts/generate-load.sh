#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8088}"
REQUESTS="${REQUESTS:-300}"
for ((i=1; i<=REQUESTS; i++)); do curl -fsS -o /dev/null "$BASE_URL/api/menu"; done
echo "Generated ${REQUESTS} menu requests against ${BASE_URL}. This creates normal traffic; it does not inject latency."
