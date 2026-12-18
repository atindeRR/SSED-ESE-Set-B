#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
N=food-ordering
: "${BACKEND_IMAGE:?Set BACKEND_IMAGE to the built/pushed image}"
: "${FRONTEND_IMAGE:?Set FRONTEND_IMAGE to the built/pushed image}"
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
if ! kubectl -n "$N" get secret food-db-secret >/dev/null 2>&1; then
  kubectl -n "$N" create secret generic food-db-secret --from-literal=MYSQL_USER=food --from-literal=MYSQL_PASSWORD="$(openssl rand -hex 20)" --from-literal=MYSQL_ROOT_PASSWORD="$(openssl rand -hex 20)"
fi
if ! kubectl -n "$N" get secret grafana-auth >/dev/null 2>&1; then
  kubectl -n "$N" create secret generic grafana-auth --from-literal=password="${GRAFANA_PASSWORD:-$(openssl rand -hex 20)}"
fi
kubectl apply -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
kubectl -n "$N" rollout status deployment/mysql --timeout=420s
sed "s|food-backend:local|$BACKEND_IMAGE|g" k8s/05-backend.yaml | kubectl apply -f -
kubectl -n "$N" rollout status deployment/backend --timeout=420s
sed "s|food-frontend:local|$FRONTEND_IMAGE|g" k8s/06-frontend.yaml | kubectl apply -f -
kubectl apply -f k8s/08-monitoring.yaml
for d in frontend prometheus grafana; do kubectl -n "$N" rollout status deployment/"$d" --timeout=300s; done
kubectl -n "$N" get pods,services,pvc
