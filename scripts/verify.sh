#!/usr/bin/env bash
set -euo pipefail
kubectl get namespaces
kubectl -n food-ordering get pods,deployments,svc,pvc,configmap,secret,ingress
url=http://127.0.0.1:18081
curl -fsS "$url/health" | jq -e '.status=="ok"'
menu=$(curl -fsS "$url/api/menu" | jq -e 'select(length>0)')
echo "$menu"
curl -fsS "$url/api/orders" -H 'Content-Type: application/json' -d "$(jq '{items:[.[0]]}' <<< "$menu")" | jq -e 'select(.orderId)'
curl -fsS http://127.0.0.1:9090/api/v1/targets | jq -e '.data.activeTargets[] | select(.health=="up")'
