#!/usr/bin/env bash
set -euo pipefail
NS="${NAMESPACE:-food-ordering}"
kubectl get pods,services,pvc -n "$NS"
kubectl rollout status deployment/mysql -n "$NS" --timeout=180s
kubectl rollout status deployment/backend -n "$NS" --timeout=180s
kubectl rollout status deployment/frontend -n "$NS" --timeout=180s
echo 'Frontend NodePort: http://127.0.0.1:30080 (use minikube service frontend -n food-ordering --url if needed)'
