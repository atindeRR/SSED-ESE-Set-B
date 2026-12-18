$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
Set-Location (Join-Path $PSScriptRoot '..')
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
kubectl rollout status deployment/mysql -n food-ordering --timeout=300s
kubectl apply -f k8s/05-backend.yaml -f k8s/06-frontend.yaml
kubectl -n food-ordering create configmap prometheus-config --from-file=prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-datasource --from-file=grafana/datasource.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-provider --from-file=grafana/dashboard-provider.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-dashboard --from-file=grafana/dashboard.json --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-alerts --from-file=grafana/alert-rule.json --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/08-monitoring.yaml
kubectl -n food-ordering get deployments

