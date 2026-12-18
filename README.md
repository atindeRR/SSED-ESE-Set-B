# Campus Eats — SSED ESE Set B

**Shaurya Rastogi | 202401100400172**

The Angular demo frontend runs behind Nginx and forwards relative API requests to the Spring Boot service. MySQL stores submitted orders using JDBC and a persistent volume. Prometheus scrapes Spring Boot in-cluster and Grafana provisions the dashboard and alert.

## Q1 — Build and deploy

Run from the repository root with Docker and kubectl configured. For a new local cluster install Kind and run:

~~~powershell
kind create cluster --name food-ordering
docker build -t shaurya0987/food-ordering-frontend:v1 frontend
docker build -t shaurya0987/food-ordering-backend:v1 backend
docker push shaurya0987/food-ordering-frontend:v1
docker push shaurya0987/food-ordering-backend:v1
~~~

The intended image tags are listed above. Both images were successfully pushed to Docker Hub after retrying the first TLS timeout. Public registry pages are [frontend](https://hub.docker.com/r/ronak0987/food-ordering-frontend) and [backend](https://hub.docker.com/r/ronak0987/food-ordering-backend). The lab also uses a local OCI registry at http://localhost:5001.

~~~powershell
docker run -d --name food-ordering-registry -p 127.0.0.1:5001:5000 registry:2
docker tag shaurya0987/food-ordering-frontend:v1 localhost:5001/food-ordering-frontend:v1
docker tag shaurya0987/food-ordering-backend:v1 localhost:5001/food-ordering-backend:v1
docker push localhost:5001/food-ordering-frontend:v1
docker push localhost:5001/food-ordering-backend:v1
Invoke-RestMethod http://localhost:5001/v2/_catalog
./scripts/local-registry.ps1
~~~

Registry tag endpoints: [frontend](http://localhost:5001/v2/food-ordering-frontend/tags/list), [backend](http://localhost:5001/v2/food-ordering-backend/tags/list). The local registry script connects the registry to the Kind network and imports the pushed images under their deployment tags. For a remote cluster, use an accessible registry and change the image names in the manifests.

~~~powershell
./scripts/deploy.ps1
kubectl -n food-ordering rollout status deployment/backend --timeout=300s
kubectl -n food-ordering rollout status deployment/frontend --timeout=300s
kubectl get pods,svc,pvc -n food-ordering
kubectl get configmaps,secrets -n food-ordering
kubectl describe deployment backend -n food-ordering
~~~

The database uses the default StorageClass and a 1 GiB PVC. Backend configuration uses MySQL Service DNS and a Secret. The supplied credentials are dedicated local lab examples; replace them for a shared environment. Spring Boot liveness and readiness use /health and a startup probe permits cold starts. Frontend is exposed by NodePort 30080. For Windows Kind, run these port-forwards in separate terminals:

~~~powershell
kubectl -n food-ordering port-forward svc/frontend 8088:80
kubectl -n food-ordering port-forward svc/backend 8081:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
~~~

- Application: http://localhost:8088
- Menu: http://localhost:8088/api/menu
- Backend health: http://localhost:8081/health
- Metrics: http://localhost:8081/actuator/prometheus
- Prometheus: http://localhost:9090/targets
- Grafana: http://localhost:3000 (local admin / food-lab-admin)

~~~powershell
Invoke-RestMethod http://localhost:8088/api/menu
Invoke-RestMethod http://localhost:8088/api/orders -Method Post -ContentType application/json -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
kubectl -n food-ordering exec deploy/mysql -- sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE" -e "SELECT id,items FROM orders;"'
~~~

Optional Ingress: after installing an Nginx ingress controller, apply k8s/07-ingress.yaml and map food.local to the ingress endpoint. Docker Compose can also run the application after copying .env.example to .env.

## Q2 — Monitoring

Prometheus targets backend.food-ordering.svc.cluster.local:8080 at /actuator/prometheus every 15 seconds. Grafana connects via the Prometheus service and provisions grafana/dashboard.json, grafana/datasource.yaml and grafana/alert-rule.json.

| Metric | PromQL | Interpretation |
| --- | --- | --- |
| Request rate | `sum(rate(http_server_requests_seconds_count[5m]))` | Average requests per second over the last five minutes. |
| p95 latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | Estimated time in seconds within which 95% of requests complete. |
| HTTP 5xx rate | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Server errors per second. An empty response means there is no matching series. The dashboard adds `or vector(0)` to plot zero in that case. |
| Availability | `up{job="food-ordering-spring"}` | 1 means the backend service was successfully scraped. This installation does not include kube-state-metrics. |

The dashboard is named **Food Ordering Application Performance**. The alert uses the p95 of /api/menu and /api/orders, evaluates every 30 seconds, requires p95 > 1 second for two minutes, and gates on > 0.1 requests per second. Idle data is treated as OK. The controlled local test enables delayMs via the lab ConfigMap and caps it at 3 seconds.

~~~powershell
$until = (Get-Date).AddMinutes(4)
while ((Get-Date) -lt $until) {
    Invoke-RestMethod 'http://localhost:8088/api/menu?delayMs=1800' | Out-Null
}
~~~

Open Grafana Alerting > Alert rules to inspect Pending and Firing states. Stop traffic after the test. The five-minute observation window naturally expires. For a normal deployment set FOOD_DEMO_DELAY_ENABLED to false and restart backend.

## Files

- backend/Dockerfile and frontend/Dockerfile — multi-stage builds
- k8s/00 through 08 — namespace, config, credentials, PVC, workloads, services, optional ingress, monitoring
- prometheus/prometheus.yml — scrape configuration
- grafana/dashboard.json — dashboard export
- grafana/alert-rule.json — alert export
- scripts/deploy.ps1 — reproducible application and monitoring deployment

Original task paper: [Set B](https://github.com/atindeRR/SSED-ESE-Set-B).


## Verified deployment evidence

- Kubernetes context: kind-food-ordering (v1.32.2).
- All five pods reported Running and Ready in food-ordering; mysql-data was Bound (1 Gi, standard StorageClass).
- Both application images were built and pushed to Docker Hub and local registry localhost:5001.
- The application returned the three menu items and persisted demo order FOOD-1608e277-45c0-4e68-8c1c-1ad95e8867c8 in MySQL.
- Prometheus reported the backend target UP and all three HTTP queries returned data using the documented zero fallback for 5xx.
- Grafana displayed all four panels. The controlled 1800 ms request load produced p95 latency near 2 seconds and the Grafana rule transitioned from Pending to Firing after the configured two-minute period.
- Screenshots and captured command outputs are available in evidence/. The live Grafana dashboard export is grafana/dashboard-export.json.

