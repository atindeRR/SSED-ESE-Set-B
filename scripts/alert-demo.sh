#!/usr/bin/env bash
# Demonstrates the p95 latency alert: adds slow requests (1.5s each) on top of normal traffic,
# then stops them, logging Grafana's alert state and the p95/traffic values every 15s.
# Needs: Grafana on localhost:3000, Prometheus on localhost:9091, app on localhost:30080.
set -uo pipefail
cd "$(dirname "$0")/.."
G=${G:-http://admin:admin@localhost:3000}; P=${P:-http://localhost:9091}
SLOW_SECONDS=${SLOW_SECONDS:-360}; OBSERVE_SECONDS=${OBSERVE_SECONDS:-1080}
val() { curl -s "$P/api/v1/query" --data-urlencode "query=$1" | python3 -c 'import json,sys;r=json.load(sys.stdin)["data"]["result"];print(round(float(r[0]["value"][1]),3) if r else "none")'; }
state() { curl -s "$G/api/prometheus/grafana/api/v1/rules" | python3 -c '
import json,sys
for g in json.load(sys.stdin)["data"]["groups"]:
  for r in g["rules"]:
    if r["name"].startswith("Food Ordering"):
      a=r.get("alerts") or []
      print(r["state"]+("/"+a[0]["state"] if a else ""))'; }
./scripts/traffic.sh normal "$OBSERVE_SECONDS" & normal=$!
( sleep 30; echo "$(date +%T) >>> starting slow traffic (/api/slow?ms=1500) for ${SLOW_SECONDS}s"; ./scripts/traffic.sh slow "$SLOW_SECONDS"; echo "$(date +%T) >>> slow traffic stopped" ) & slow=$!
trap 'kill $normal $slow 2>/dev/null' EXIT
end=$(( $(date +%s) + OBSERVE_SECONDS ))
printf '%-8s %-22s %-10s %s\n' time alert_state p95_s req_per_s
while [ "$(date +%s)" -lt "$end" ]; do
  printf '%-8s %-22s %-10s %s\n' "$(date +%T)" "$(state)" \
    "$(val 'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))')" \
    "$(val 'sum(rate(http_server_requests_seconds_count[5m]))')"
  sleep 15
done
