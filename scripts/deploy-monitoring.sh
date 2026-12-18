#!/usr/bin/env bash
# Installs kube-prometheus-stack and wires it to the food-ordering backend. Re-runnable.
set -euo pipefail
cd "$(dirname "$0")/.."
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts >/dev/null 2>&1 || true
helm repo update prometheus-community >/dev/null
helm upgrade --install monitoring prometheus-community/kube-prometheus-stack \
  -n monitoring --create-namespace -f monitoring/kube-prometheus-stack-values.yaml --wait --timeout 15m
kubectl apply -f monitoring/servicemonitor-backend.yaml
# Dashboard + alert rule as labelled ConfigMaps, picked up by the Grafana sidecars
kubectl -n monitoring create configmap food-ordering-dashboard \
  --from-file=food-ordering-dashboard.json=grafana/food-ordering-dashboard.json --dry-run=client -o yaml \
  | kubectl label --local -f - grafana_dashboard=1 -o yaml | kubectl apply -f -
kubectl -n monitoring create configmap food-ordering-alert-rule \
  --from-file=food-ordering-alert-rule.yaml=grafana/alert-rule.yaml --dry-run=client -o yaml \
  | kubectl label --local -f - grafana_alert=1 -o yaml | kubectl apply -f -
echo "Grafana:    http://localhost:3000  (kubectl -n monitoring port-forward svc/monitoring-grafana 3000:80; admin/admin)"
echo "Prometheus: http://localhost:9090  (kubectl -n monitoring port-forward svc/monitoring-kube-prometheus-prometheus 9090:9090)"
