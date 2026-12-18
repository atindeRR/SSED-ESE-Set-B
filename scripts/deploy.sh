#!/usr/bin/env bash
set -euo pipefail

REGISTRY="${REGISTRY:-localhost:5000}"
TAG="${TAG:-1.0.0}"

if ! docker ps --format '{{.Names}}' | grep -qx 'local-registry'; then
  docker run -d -p 5000:5000 --restart unless-stopped --name local-registry registry:2
fi

echo "[1/4] Building and pushing images (${REGISTRY}/food-backend:${TAG}, ${REGISTRY}/food-frontend:${TAG})..."
docker build -t "${REGISTRY}/food-backend:${TAG}" ./backend
docker build -t "${REGISTRY}/food-frontend:${TAG}" ./frontend
docker push "${REGISTRY}/food-backend:${TAG}"
docker push "${REGISTRY}/food-frontend:${TAG}"

echo "[2/4] Applying core Kubernetes manifests in namespace food-ordering..."
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml

echo "[3/4] Creating monitoring ConfigMaps and deploying Prometheus, kube-state-metrics, and Grafana..."
kubectl create configmap prometheus-config -n food-ordering \
  --from-file=prometheus.yml=prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-datasources -n food-ordering \
  --from-file=prometheus.yml=monitoring/grafana/provisioning/datasources/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards-prov -n food-ordering \
  --from-file=dashboards.yml=monitoring/grafana/provisioning/dashboards/dashboards.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alerting -n food-ordering \
  --from-file=latency-alert.yml=monitoring/grafana/provisioning/alerting/latency-alert.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards -n food-ordering \
  --from-file=food-ordering-performance.json=monitoring/grafana/dashboards/food-ordering-performance.json --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f k8s/08-monitoring.yaml

echo "[4/4] Waiting for rollouts..."
kubectl rollout status deployment/mysql -n food-ordering --timeout=180s
kubectl rollout status deployment/backend -n food-ordering --timeout=180s
kubectl rollout status deployment/frontend -n food-ordering --timeout=120s
kubectl rollout status deployment/prometheus -n food-ordering --timeout=120s
kubectl rollout status deployment/grafana -n food-ordering --timeout=120s
kubectl get pods,svc,pvc -n food-ordering
