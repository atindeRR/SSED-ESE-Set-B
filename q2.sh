#!/bin/sh
set -eu
k() { docker exec -i setb-k3s kubectl -n food-ordering "$@"; }
docker cp grafana setb-k3s:/tmp/
docker cp prometheus setb-k3s:/tmp/
config() {
  name=$1; shift
  k create configmap "$name" "$@" --dry-run=client -o yaml | k apply -f -
}
config scrape-config --from-file=/tmp/prometheus/prometheus.yml
config provisioning --from-file=/tmp/grafana/source.yaml --from-file=/tmp/grafana/provider.yaml --from-file=/tmp/grafana/alert.yaml
config dashboard --from-file=/tmp/grafana/dashboard.json
if [ -z "$(k get secret grafana-auth --ignore-not-found -o name)" ]; then
  printf %s "$(cat /proc/sys/kernel/random/uuid)" | k create secret generic grafana-auth --from-file=password=/dev/stdin
fi
for service in prometheus grafana; do
  k apply -f - <monitoring/$service.yaml
done
for service in prometheus grafana; do
  k rollout status deploy/$service --timeout=300s
done
k get pods,svc
