#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
source reports/ports
for ((i=0;i<${1:-40};i++)); do
 curl -fsS --max-time 4 "$frontend/api/menu" >/dev/null
 sleep 1
done
