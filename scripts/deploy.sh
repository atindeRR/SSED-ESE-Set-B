#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export TAG="${TAG:?Supply the image tag}" DEMO_PROBES="${DEMO_PROBES:-false}"
k(){ kubectl -n food-ordering "$@"; }
render(){
  python3 -c 'import os,sys,string; print(string.Template(open(sys.argv[1]).read()).safe_substitute(os.environ))' "$1"
}
kubectl apply -f k8s/00-namespace.yaml
k apply -f k8s/01-configmap.yaml
if ! k get secret food-credentials >/dev/null 2>&1; then
  DB_PASSWORD=$(openssl rand -hex 20)
  DB_ROOT_PASSWORD=$(openssl rand -hex 24)
  GRAFANA_PASSWORD=$(openssl rand -hex 20)
  export DB_PASSWORD DB_ROOT_PASSWORD GRAFANA_PASSWORD
  render k8s/02-secret.yaml | k create -f -
  unset DB_PASSWORD DB_ROOT_PASSWORD GRAFANA_PASSWORD
fi
k apply -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
config(){
  k create configmap "$1" --from-file="$2" --dry-run=client -o yaml | k apply -f -
}
config prometheus-config prometheus/prometheus.yml
config grafana-ds grafana/datasource.yaml
config grafana-provider grafana/provider.yaml
config grafana-alert grafana/alert.yaml
config grafana-panels grafana/dashboard.json
k apply -f k8s/07-monitoring.yaml
k rollout status deploy/mysql --timeout=300s
render k8s/05-backend.yaml | k apply -f -
render k8s/06-frontend.yaml | k apply -f -
for service in backend frontend prometheus grafana kube-state-metrics; do
  k rollout status "deployment/$service" --timeout=240s
done
k get pods,svc,pvc
