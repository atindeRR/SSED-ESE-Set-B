#!/usr/bin/env bash
# Apply Prometheus + kube-state-metrics + Grafana (auto-provisioned dashboard/alert).
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MON_DIR="${1:-$REPO_ROOT/monitoring}"
MONITORING_NAMESPACE="monitoring"

if ! command -v kubectl >/dev/null 2>&1; then
  echo "ERROR: kubectl is not installed or not on PATH." >&2
  exit 1
fi

kubectl apply -f "$MON_DIR/00-namespace.yaml"
kubectl apply -f "$MON_DIR/"

kubectl rollout status deployment/prometheus -n "$MONITORING_NAMESPACE" --timeout=180s
kubectl rollout status deployment/kube-state-metrics -n "$MONITORING_NAMESPACE" --timeout=180s
kubectl rollout status deployment/grafana -n "$MONITORING_NAMESPACE" --timeout=180s

echo
kubectl get pods,svc -n "$MONITORING_NAMESPACE"
echo

NODE_IP=""
if command -v minikube >/dev/null 2>&1 && minikube status >/dev/null 2>&1; then
  NODE_IP="$(minikube ip 2>/dev/null || true)"
fi
if [[ -z "$NODE_IP" ]]; then
  NODE_IP="$(kubectl get nodes -o jsonpath='{.items[0].status.addresses[?(@.type=="InternalIP")].address}' 2>/dev/null | awk '{print $1}' || true)"
fi

if [[ -n "$NODE_IP" ]]; then
  echo "Prometheus : http://$NODE_IP:30090  (or: kubectl port-forward -n monitoring svc/prometheus 9090:9090)"
  echo "Grafana    : http://$NODE_IP:30030  (admin / admin; or port-forward svc/grafana 3000:3000)"
else
  echo "Prometheus : find a node IP with 'kubectl get nodes -o wide' and open port 30090"
  echo "Grafana    : port-forward with: kubectl port-forward -n monitoring svc/grafana 3000:3000 (admin / admin)"
fi
echo "Port-forward: kubectl port-forward -n monitoring svc/prometheus 9090:9090 & kubectl port-forward -n monitoring svc/grafana 3000:3000"
echo "Dashboard  : Food Ordering -> Food Ordering Application Performance"
echo "Next       : bash scripts/verify-monitoring.sh"
