#!/usr/bin/env bash
set -euo pipefail
k(){ kubectl -n food-ordering "$@"; }
kubectl apply -f k8s/00-namespace.yaml
k apply -f k8s/01-configmap.yaml
if ! k get secret mysql-auth >/dev/null 2>&1; then
  export MYSQL_PASSWORD="${MYSQL_PASSWORD:-$(openssl rand -hex 24)}"
  export MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-$(openssl rand -hex 24)}"
  python3 -c 'import os,sys; print(os.path.expandvars(sys.stdin.read()))' <k8s/02-secret.yaml | k create -f -
fi
if ! k get secret grafana-auth >/dev/null 2>&1; then
  k create secret generic grafana-auth --from-literal=password="$(openssl rand -hex 24)"
fi
k apply -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
config(){ k create configmap "$1" --from-file="$2" --dry-run=client -o yaml | k apply -f -; }
config prom-config prometheus/prometheus.yml
config grafana-source grafana/datasources.yaml
config grafana-provider grafana/provider.yaml
config grafana-dashboard grafana/dashboard.json
config grafana-alert grafana/alert.yaml
k rollout status deployment/mysql --timeout=240s
k apply -f k8s/05-backend.yaml -f k8s/06-frontend.yaml
if [[ "${DEMO:-false}" == true ]]; then k set env deployment/backend DEMO_ENABLED=true; fi
k apply -f k8s/08-monitoring.yaml
for app in mysql backend frontend prometheus grafana; do
  k rollout status deployment/"$app" --timeout=240s
done
k get pods,svc,pvc
