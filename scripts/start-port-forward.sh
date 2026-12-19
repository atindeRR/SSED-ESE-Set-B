#!/usr/bin/env bash
source "$(dirname "$0")/common.sh"
local_cluster
healthy(){
 [[ -s reports/ports ]] || return 1
 source reports/ports
 for svc in frontend backend prometheus grafana; do
  read -r pid saved <"reports/$svc.pid" || return 1
  [[ $svc == "$saved" && -r /proc/$pid/cmdline ]] || return 1
  tr '\0' ' ' <"/proc/$pid/cmdline" | grep -Fq "kubectl --context food-setb -n food-ordering port-forward svc/$svc " || return 1
 done
 curl -fsS --max-time 4 "$frontend/api/menu" >/dev/null &&
 curl -fsS --max-time 4 "$backend/health" >/dev/null &&
 curl -fsS --max-time 4 "$prometheus/-/ready" >/dev/null &&
 curl -fsS --max-time 4 "$grafana/api/health" >/dev/null
}
if healthy; then cat reports/ports; exit 0; fi
scripts/stop-port-forward.sh
: >reports/ports
win=$(powershell.exe -NoProfile -Command 'Get-NetTCPConnection -State Listen|select -Expand LocalPort'|tr -d '\r')
for spec in frontend:8088:80 backend:8089:8080 prometheus:9090:9090 grafana:3002:3000; do
 IFS=: read -r svc port target <<<"$spec"
 while grep -qx "$port" <<<"$win" || ss -Hltn "sport = :$port"|grep -q .; do port=$((port+10)); done
 nohup kubectl --context food-setb -n food-ordering port-forward svc/"$svc" "$port:$target" </dev/null >reports/"$svc".log 2>&1 &
 pid=$!
 echo "$pid $svc" >reports/"$svc".pid
 echo "$svc=http://127.0.0.1:$port"|tee -a reports/ports
 sleep 1
 kill -0 "$pid"
done
