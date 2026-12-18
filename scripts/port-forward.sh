#!/usr/bin/env bash
# Opens local access to the app and monitoring UIs (Ctrl+C to stop):
#   Frontend   http://localhost:8081
#   Prometheus http://localhost:9091
#   Grafana    http://localhost:3031   (admin / admin123, anonymous view enabled)
kubectl port-forward -n food-ordering   svc/frontend   8081:80   &
kubectl port-forward -n food-monitoring svc/prometheus 9091:9090 &
kubectl port-forward -n food-monitoring svc/grafana    3031:3000 &
trap 'kill $(jobs -p)' INT TERM
wait
