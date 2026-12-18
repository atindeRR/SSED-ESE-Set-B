# Kubernetes deployment

The manifests target the existing Minikube profile `ssed4` and the `standard` StorageClass. They keep application resources in the `food-ordering` namespace. The profile has no Ingress controller enabled, so the frontend uses NodePort 30081; a `kubectl port-forward` command is also provided below.

## Prepare the database Secret

The tracked `02-secret.yaml` is a template and contains no live credentials. Copy `.env.example` to the repository root as `.env`, set unique local values for `MYSQL_PASSWORD` and `MYSQL_ROOT_PASSWORD`, then generate the ignored manifest:

```powershell
Copy-Item .env.example .env
# Edit .env locally, then:
.\k8s\prepare-secret.ps1
```

The generated `02-secret.local.yaml` is Git-ignored. Do not commit it.

## Apply in dependency order

Run from the repository root:

```powershell
kubectl apply -f k8s/00-namespace.yaml
.\k8s\prepare-registry-secret.ps1
kubectl apply -f k8s/01-configmap.yaml
.\k8s\prepare-secret.ps1
kubectl apply -f k8s/02-secret.local.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl wait --for=jsonpath='{.status.phase}'=Bound pvc/mysql-data-retry -n food-ordering --timeout=180s
kubectl rollout status deployment/mysql -n food-ordering --timeout=240s
kubectl apply -f k8s/05-backend.yaml
kubectl rollout status deployment/backend -n food-ordering --timeout=240s
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
kubectl rollout status deployment/frontend -n food-ordering --timeout=180s
```

## Access and verification

The frontend Service is a NodePort at 30081. On Minikube with the Docker driver, use the Minikube service tunnel URL:

```powershell
minikube service frontend -n food-ordering -p ssed4 --url
```

Or use a local port-forward (leave this command running in its terminal) and open `http://localhost:8081`:

```powershell
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

API checks through that URL:

```powershell
Invoke-RestMethod http://localhost:8081/api/menu
Invoke-RestMethod -Uri http://localhost:8081/api/orders -Method Post -ContentType 'application/json' -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod http://localhost:8081/actuator/health
```

Inspect resources and PVC status with:

```powershell
kubectl get pods,services,pvc -n food-ordering
kubectl get events -n food-ordering --sort-by=.lastTimestamp
```

## Prometheus and Grafana

The Prometheus config scrapes the backend Service every 15 seconds. The Grafana dashboard JSON is exported at `grafana/food-ordering-dashboard.json`; provisioning configures the Prometheus data source and a p95 latency alert (2 minute pending period, no-data treated as OK, and the query requires traffic).

```powershell
kubectl apply -f k8s/08-prometheus.yaml
kubectl rollout status deployment/prometheus -n food-ordering --timeout=240s
$dashboard = kubectl create configmap grafana-dashboard -n food-ordering --from-file=food-ordering-dashboard.json=grafana/food-ordering-dashboard.json --dry-run=client -o yaml
$dashboard | kubectl apply -f -
kubectl apply -f k8s/09-grafana.yaml
kubectl rollout status deployment/grafana -n food-ordering --timeout=240s
```

In separate terminals, forward ports 9090 and 3000:

```powershell
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```

Prometheus is at `http://localhost:9090`; Grafana is at `http://localhost:3000` and permits anonymous read-only dashboard viewing for this local lab. The existing cluster has no kube-state-metrics exporter, so the dashboard contains the three required application panels and omits the optional Pod readiness panel.

PromQL queries:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
Total HTTP requests per second over the last five minutes.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```
95th percentile HTTP latency in seconds; backend histogram buckets are enabled in Spring Boot.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
HTTP 5xx responses per second over the last five minutes.
