#!/usr/bin/env bash
# Deploy the Online Food Ordering application and monitoring stack.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# 1. Application (Namespace, ConfigMap, Secret, PVC, MySQL, backend, frontend, Ingress)
kubectl apply -f "${ROOT}/k8s/"

# 2. Optional ingress-nginx controller for kind (host ports 80/443 are mapped to the
#    control-plane node). The NodePort Service on :30080 works without this step.
#    Enable with: INSTALL_INGRESS=1 scripts/deploy.sh
if [[ "${INSTALL_INGRESS:-0}" == "1" ]]; then
  kubectl apply -f "${ROOT}/monitoring/ingress/ingress-nginx-kind.yaml"
  kubectl wait --namespace ingress-nginx \
    --for=condition=ready pod \
    --selector=app.kubernetes.io/component=controller \
    --timeout=300s
fi

# 3. Monitoring stack (Prometheus, Grafana, kube-state-metrics)
kubectl apply -f "${ROOT}/monitoring/namespace.yaml"
kubectl apply -f "${ROOT}/monitoring/prometheus-configmap.yaml"
kubectl apply -f "${ROOT}/monitoring/prometheus.yaml"
kubectl apply -f "${ROOT}/monitoring/kube-state-metrics.yaml"
kubectl apply -f "${ROOT}/monitoring/grafana.yaml"

# 4. Wait for rollout
kubectl rollout status deployment/mysql -n food-ordering --timeout=300s
kubectl rollout status deployment/backend -n food-ordering --timeout=300s
kubectl rollout status deployment/frontend -n food-ordering --timeout=180s
kubectl rollout status deployment/prometheus -n monitoring --timeout=180s
kubectl rollout status deployment/grafana -n monitoring --timeout=180s
kubectl rollout status deployment/kube-state-metrics -n monitoring --timeout=180s

echo "Application: http://localhost:30080 (NodePort)"
echo "Ingress:     http://food-ordering.local (only when INSTALL_INGRESS=1 and /etc/hosts is configured)"
echo "Prometheus:  http://localhost:30090"
echo "Grafana:     http://localhost:30300 (admin/admin)"
