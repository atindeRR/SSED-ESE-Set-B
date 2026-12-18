#!/usr/bin/env bash
# Usage: DOCKERHUB_USER=yourname ./scripts/deploy.sh [tag]
# Deploys the app (namespace food-ordering) and monitoring stack (namespace monitoring).
set -euo pipefail
: "${DOCKERHUB_USER:?Set DOCKERHUB_USER to your Docker Hub username}"
TAG="${1:-v1}"
cd "$(dirname "$0")/.."

echo "==> Deploying application"
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-mysql.yaml
for f in k8s/04-backend.yaml k8s/05-frontend.yaml; do
  sed -e "s#DOCKERHUB_USER/food-backend:v1#$DOCKERHUB_USER/food-backend:$TAG#" \
      -e "s#DOCKERHUB_USER/food-frontend:v1#$DOCKERHUB_USER/food-frontend:$TAG#" "$f" | kubectl apply -f -
done
kubectl apply -f k8s/06-ingress.yaml || echo "(ingress skipped - no ingress controller; use the NodePort)"

echo "==> Deploying monitoring"
kubectl apply -f monitoring/00-namespace.yaml
kubectl -n monitoring create configmap grafana-datasource         --from-file=datasource.yaml=monitoring/grafana/datasource.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n monitoring create configmap grafana-dashboard-provider --from-file=dashboards.yaml=monitoring/grafana/dashboards.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n monitoring create configmap grafana-dashboards         --from-file=food-ordering-dashboard.json=monitoring/grafana/food-ordering-dashboard.json --dry-run=client -o yaml | kubectl apply -f -
kubectl -n monitoring create configmap grafana-alerting           --from-file=alert-rules.yaml=monitoring/grafana/alert-rules.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f monitoring/kube-state-metrics.yaml -f monitoring/prometheus.yaml -f monitoring/grafana.yaml

echo "==> Waiting for rollouts"
kubectl -n food-ordering rollout status deploy/mysql --timeout=240s
kubectl -n food-ordering rollout status deploy/backend --timeout=300s
kubectl -n food-ordering rollout status deploy/frontend --timeout=120s
kubectl -n monitoring rollout status deploy/prometheus --timeout=120s
kubectl -n monitoring rollout status deploy/grafana --timeout=120s
kubectl get pods,svc,pvc -n food-ordering
echo
echo "Open the app:        kubectl port-forward -n food-ordering svc/frontend 8080:80   -> http://localhost:8080"
echo "Open Prometheus:     kubectl port-forward -n monitoring svc/prometheus 9090:9090  -> http://localhost:9090"
echo "Open Grafana:        kubectl port-forward -n monitoring svc/grafana 3000:3000     -> http://localhost:3000 (admin/admin)"
echo "(Minikube: 'minikube service frontend -n food-ordering --url' also works)"
