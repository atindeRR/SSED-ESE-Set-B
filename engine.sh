#!/bin/sh
set -eu
if ! docker info >/dev/null 2>&1; then
  nohup dockerd --bip=172.26.0.1/24 >/var/log/setb-engine.log 2>&1 </dev/null &
  for i in $(seq 1 25); do docker info >/dev/null 2>&1 && break; sleep 1; done
  docker info >/dev/null
fi
if docker inspect setb-k3s >/dev/null 2>&1; then
  docker start setb-k3s
else
  docker run -d --name setb-k3s --privileged -p 127.0.0.1:16443:6443 -p 127.0.0.1:18081:30080 -p 127.0.0.1:19090:30090 -p 127.0.0.1:13000:30300 rancher/k3s:v1.32.5-k3s1 server --disable=traefik,servicelb,metrics-server --write-kubeconfig-mode=600
fi
