#!/bin/sh
set -eu
ip=$(docker inspect -f '{{.NetworkSettings.IPAddress}}' setb-k3s)
for pair in 18081:30080 19090:30090 13000:30300; do
  port=${pair%:*}
  if ! netstat -lnt | grep -q "127.0.0.1:$port "; then
    nohup setsid socat TCP4-LISTEN:$port,bind=127.0.0.1,reuseaddr,fork TCP4:$ip:${pair#*:} </dev/null >/var/log/setb-$port.log 2>&1 &
  fi
done
sleep 2
