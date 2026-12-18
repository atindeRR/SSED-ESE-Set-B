#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
k=(kubectl -n food-ordering)
kubectl apply -f k8s/00-namespace.yaml
if ! "${k[@]}" get secret ssed-ese-sneha-secret >/dev/null; then
  export DB_PASSWORD=$(openssl rand -hex 24)
  export ROOT_PASSWORD=$(openssl rand -hex 24)
  export ADMIN_PASSWORD=$(openssl rand -hex 24)
  envsubst < k8s/02-secret.yaml | "${k[@]}" create -f -
fi
for file in k8s/0[13456]-*.yaml; do
  kubectl apply -f "$file"
  if [[ $file == *04-database* ]]; then
    "${k[@]}" rollout status deploy/ssed-ese-sneha-mysql --timeout=5m
  fi
done
kubectl apply -k monitoring
"${k[@]}" wait --for=condition=Available deployment --all --timeout=6m
