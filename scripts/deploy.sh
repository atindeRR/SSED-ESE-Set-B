#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
k() { kubectl -n food-ordering "$@"; }
kubectl apply -f k8s/00-namespace.yaml
k apply -f k8s/01-configmap.yaml
if ! k get secret food-secret >/dev/null 2>&1; then
  sed -e "s/\${DB_PASSWORD}/$(openssl rand -hex 18)/" \
      -e "s/\${ROOT_PASSWORD}/$(openssl rand -hex 18)/" \
      -e "s/\${GRAFANA_PASSWORD}/$(openssl rand -hex 18)/" k8s/02-secret.yaml | k create -f -
fi
k apply -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
ready() { k rollout status deployment/"$1" --timeout=150s; }
ready mysql
for app in backend frontend; do
  sed "s|food-$app:v1|${IMAGE_PREFIX:-}food-$app:${TAG:-v1}|" k8s/0*-"$app".yaml | k apply -f -
  ready "$app"
done
config() { k create configmap "$@" --dry-run=client -o yaml | k apply -f -; }
config prometheus-config --from-file=prometheus/prometheus.yml
config grafana-config --from-file=grafana/alert.yaml --from-file=grafana/provider.yaml --from-file=grafana/datasource.yaml
config food-dashboard --from-file=grafana/food.json
k apply -f monitoring/services.yaml
for app in prometheus grafana; do
  k rollout restart deployment/"$app"
  ready "$app"
done
k get pods,svc,pvc
