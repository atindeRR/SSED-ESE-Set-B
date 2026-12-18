#!/usr/bin/env bash
# Apply Set B application manifests and wait for all workloads.
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
K8S_DIR="${1:-$REPO_ROOT/k8s}"
NAMESPACE="food-ordering"

if ! command -v kubectl >/dev/null 2>&1; then
  echo "ERROR: kubectl is not installed or not on PATH." >&2
  exit 1
fi

kubectl apply -f "$K8S_DIR/00-namespace.yaml"
kubectl apply -f "$K8S_DIR/"

kubectl rollout status deployment/mysql -n "$NAMESPACE" --timeout=240s
kubectl rollout status deployment/backend -n "$NAMESPACE" --timeout=240s
kubectl rollout status deployment/frontend -n "$NAMESPACE" --timeout=180s

echo
kubectl get pods -n "$NAMESPACE" -o wide
kubectl get svc,pvc,ingress -n "$NAMESPACE"
echo

NODE_IP=""
if command -v minikube >/dev/null 2>&1 && minikube status >/dev/null 2>&1; then
  NODE_IP="$(minikube ip 2>/dev/null || true)"
fi
if [[ -z "$NODE_IP" ]]; then
  NODE_IP="$(kubectl get nodes -o jsonpath='{.items[0].status.addresses[?(@.type=="InternalIP")].address}' 2>/dev/null | awk '{print $1}' || true)"
fi

if [[ -n "$NODE_IP" ]]; then
  echo "NodePort URL : http://$NODE_IP:30080  (or: minikube service frontend -n $NAMESPACE --url)"
  echo "Ingress host : http://food-ordering.local  (add '$NODE_IP food-ordering.local' to /etc/hosts)"
else
  echo "NodePort URL : find a node IP with 'kubectl get nodes -o wide' and open port 30080"
  echo "Ingress host : http://food-ordering.local  (map it to your node IP in /etc/hosts)"
fi
echo "Port-forward : kubectl port-forward -n $NAMESPACE svc/frontend 8080:80"
