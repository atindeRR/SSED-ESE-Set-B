source lab/env.sh
k create configmap scrape --from-file=prometheus/prometheus.yml --dry-run=client -o yaml | k apply -f -
k create configmap charts --from-file=grafana/ --dry-run=client -o yaml | k apply -f -
if [ -z "$(k get secret grafana-admin --ignore-not-found -o name)" ]; then
  openssl rand -hex 24 | tr -d '\n' | k create secret generic grafana-admin --from-file=password=/dev/stdin
fi
k apply -f k8s/08-monitoring.yaml
for d in prometheus grafana; do k rollout status deploy/$d --timeout=240s; done
