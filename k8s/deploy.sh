#!/usr/bin/env bash
set -euo pipefail
command -v kubectl >/dev/null || { echo 'kubectl is required' >&2; exit 1; }
kubectl apply -f "$(dirname "$0")/00-namespace.yaml"
kubectl apply -f "$(dirname "$0")/01-configmap.yaml" -f "$(dirname "$0")/02-secret.yaml"
kubectl apply -f "$(dirname "$0")/03-database-pvc.yaml"
kubectl apply -f "$(dirname "$0")/04-database.yaml"
kubectl rollout status deployment/mysql -n food-ordering --timeout=180s
kubectl apply -f "$(dirname "$0")/05-backend.yaml"
kubectl rollout status deployment/backend -n food-ordering --timeout=240s
kubectl apply -f "$(dirname "$0")/06-frontend.yaml"
kubectl rollout status deployment/frontend -n food-ordering --timeout=180s
kubectl apply -f "$(dirname "$0")/08-prometheus.yaml"
kubectl rollout status deployment/prometheus -n food-ordering --timeout=180s
kubectl get pods,svc,pvc -n food-ordering
