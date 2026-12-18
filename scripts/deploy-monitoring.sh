#!/usr/bin/env bash
set -euo pipefail

NAMESPACE="food-ordering"

kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/monitoring/01-prometheus.yaml

kubectl create configmap grafana-datasources \
  --from-file=grafana/provisioning/datasources/prometheus.yaml \
  -n "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-dashboards-provider \
  --from-file=grafana/provisioning/dashboards/dashboards.yaml \
  -n "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-dashboards-json \
  --from-file=grafana/dashboards/food-ordering-performance.json \
  -n "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-alerting \
  --from-file=grafana/alerts/high-latency-alert.yaml \
  -n "$NAMESPACE" --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f k8s/monitoring/02-grafana.yaml

echo "Monitoring stack deployed to namespace '$NAMESPACE'."
