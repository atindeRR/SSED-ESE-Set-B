# Campus Eats | SSED AI316B · Set B

Campus Eats runs Angular behind Nginx, a Spring Boot API and MySQL in the Kubernetes namespace `food-ordering`. Prometheus collects HTTP metrics and Grafana displays the results. The demo API returns an order ID without writing orders to MySQL.

## Q1 · Build and deploy

The Windows test used Docker Desktop with Kind, Kubernetes v1.36.1 and the default `standard` StorageClass. Run PowerShell from the folder containing `kustomization.yaml`.

| Docker Hub | Image used by Kubernetes | Build time |
| --- | --- | --- |
| [Backend](https://hub.docker.com/r/gauridhingra/food-backend/tags) | `gauridhingra/food-backend:1.0` | 58.6 s |
| [Frontend](https://hub.docker.com/r/gauridhingra/food-frontend/tags) | `gauridhingra/food-frontend:1.0` | 37.2 s |

The manifests already reference the published images. To reproduce the builds and publish with registry write access, run the following commands. For another account, change the namespace in the commands and both application Deployments.

```powershell
docker login
docker build -t gauridhingra/food-backend:1.0 ./backend
docker build -t gauridhingra/food-frontend:1.0 ./frontend
docker images
docker push gauridhingra/food-backend:1.0
docker push gauridhingra/food-frontend:1.0
```

Confirm the context is `docker-desktop` before applying. The Secret contains disposable lab credentials. For a fresh installation replace both sample passwords locally before MySQL initializes its volume. Keep actual credentials out of version control. Changing a Secret alone will not reset passwords on an existing volume.

```powershell
kubectl config current-context
kubectl get nodes
kubectl get storageclass
kubectl apply -k .
kubectl -n food-ordering rollout status deployment --timeout=5m
kubectl -n food-ordering get pods,svc,pvc,ingress
```

The deployment created 17 resources. All five Pods reached 1/1 Ready with zero restarts. All five Services were ClusterIP. The 2 GiB ReadWriteOnce claim `mysql-data` was Bound. The nginx Ingress for `food.test` had no address, so testing used port forwarding. Start each command in a separate terminal and leave it running.

```powershell
kubectl -n food-ordering port-forward svc/frontend 4200:80
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
```

Open [Campus Eats](http://localhost:4200), check the three items and click **Place demo order**. The observed order ID was `FOOD-1797585127467`. Nginx forwards API requests to `backend:8080`. The database host is the Service name `mysql`. The backend uses /health for probes. [Actuator health](http://localhost:4200/actuator/health) reported UP and the metrics showed HikariCP connection activity.

```powershell
Invoke-RestMethod http://localhost:4200/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:4200/api/orders -ContentType 'application/json' -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod http://localhost:4200/actuator/health
```

[Q1 evidence](evidence/Q1/) includes the recorded deployment results. The [local order screenshot](evidence/Q1/local-order.png) is from an earlier Docker test.

## Q2 · Verify performance and alerting

[Prometheus configuration](prometheus/prometheus.yml) scrapes `http://backend:8080/actuator/prometheus` every 15 seconds. [Targets](http://localhost:9090/targets) showed `food-ordering-spring` 1/1 UP. Inspect [metrics](http://localhost:4200/actuator/prometheus) and generate menu traffic in PowerShell.

```powershell
1..120 | ForEach-Object {
    Invoke-RestMethod http://localhost:4200/api/menu | Out-Null
    Start-Sleep -Seconds 1
}
```

Run each expression in [Prometheus](http://localhost:9090/graph) over 15 minutes. Each point uses a rolling five-minute window.

| PromQL | Interpretation and observed result |
| --- | --- |
| `sum(rate(http_server_requests_seconds_count[5m]))` | Mean HTTP requests per second across all routes, including probes. The dashboard rose from about 0.36 to 0.78 req/s. |
| `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | Aggregate bucket rates by upper bound and estimate the 95th percentile in seconds. The latest dashboard value was around 8 ms. |
| `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Server errors per second. No matching series appeared in the selected interval. Appending `or vector(0)` displayed a fallback zero. |

Kustomize provisions the [datasource](grafana/datasources/prometheus.yaml), [dashboard JSON](grafana/dashboard.json) and [alert rule](grafana/alerting/latency.yaml). Open [Food Ordering Application Performance](http://localhost:3000/d/food-app/food-ordering-application-performance) and change the initial admin/admin login. The fourth panel uses `up{job="food-ordering-spring"}`. It stayed at 1, indicating successful scrapes. Individual Pod readiness was checked with kubectl because kube-state-metrics was unavailable.

### Latency alert

[Food API p95 above one second](http://localhost:3000/alerting/grafana/food-p95/view) evaluates every 30 seconds. It filters to /api/* and requires at least 10 estimated requests during the preceding minute. The threshold must stay above 1 second for 2 minutes. The live rule was Normal. When traffic is insufficient the expression returns zero.

A separate controlled test supplied 10 simulated requests per second to /api/test in the 1–2 second histogram bucket. The estimated p95 was 1.95 seconds. Grafana transitioned from [Pending](evidence/Q2/local-test/alert-pending.png) to [Firing](evidence/Q2/local-test/alert-firing.png). To test just the threshold and timer in an isolated deployment, temporarily set query A to `vector(1.95)`, reapply with `kubectl apply -k .`, wait for rollout and the two-minute duration, then restore the original rule and reapply.

[Q2 evidence](evidence/Q2/) records the Kubernetes observations. [Separate local test screenshots](evidence/Q2/local-test/) include a controlled 500 response from an invalid demo request. This explains the different error graph in that test.

## Screenshot index

### Q1 · Windows screenshots

- [Backend build](evidence/Q1/01-backend-build.png)
- [Frontend build](evidence/Q1/02-frontend-build.png)
- [Docker images](evidence/Q1/03-docker-images.png)
- [Docker Hub push](evidence/Q1/04-docker-hub-push.png)
- [Docker Hub backend tag](evidence/Q1/13-docker-hub-backend.png)
- [Docker Hub frontend tag](evidence/Q1/14-docker-hub-frontend.png)
- [Docker Desktop local images](evidence/Q1/15-docker-desktop.png)
- [Local image IDs and Docker Hub manifest details](evidence/Q1/deployment.txt)
- [Deployment image references](evidence/Q1/05-deployment-image-references.png)
- [Cluster and storage](evidence/Q1/06-cluster-and-storage.png)
- [Kubernetes apply](evidence/Q1/07-kubernetes-apply.png)
- [Ready pods services PVC and Ingress](evidence/Q1/08-ready-pods-services-pvc-and-ingress.png)
- [Menu](evidence/Q1/09-menu.png)
- [Demo order](evidence/Q1/10-demo-order.png)
- [Actuator health](evidence/Q1/11-actuator-health.png)
- [Menu API](evidence/Q1/12-menu-api.png)

### Q2 · Windows screenshots

- [Prometheus target](evidence/Q2/01-prometheus-target.png)
- [p95 latency](evidence/Q2/02-p95-latency.png)
- [5xx original query](evidence/Q2/03-5xx-original-query.png)
- [Grafana dashboard](evidence/Q2/04-grafana-dashboard.png)
- [Alert state Normal](evidence/Q2/05-alert-state-normal.png)
- [Initial evidence folder listing](evidence/Q2/06-initial-evidence-folder-listing.png)

The Windows dashboard shows request rate and the 5xx fallback. The original 5xx query returned an empty series. The following individual query captures and metrics come from the separate local Docker test.

- [Actuator Prometheus endpoint](evidence/Q2/local-test/actuator.png)
- [Request rate](evidence/Q2/local-test/query-1.png)
- [p95 latency](evidence/Q2/local-test/query-2.png)
- [5xx rate with controlled test traffic](evidence/Q2/local-test/query-3.png)
- [Scrape target](evidence/Q2/local-test/targets.png)
- [Dashboard](evidence/Q2/local-test/dashboard.png)

### Source code and configuration

These images show the source files in this package with syntax highlighting.

| File | Screenshot |
| --- | --- |
| [frontend/src/main.ts](frontend/src/main.ts) | [View code](evidence/code/01-main.png) |
| [backend/src/main/java/edu/lab/food/MenuController.java](backend/src/main/java/edu/lab/food/MenuController.java) | [View code](evidence/code/02-MenuController.png) |
| [backend/Dockerfile](backend/Dockerfile) | [View code](evidence/code/03-Dockerfile.png) |
| [frontend/Dockerfile](frontend/Dockerfile) | [View code](evidence/code/04-Dockerfile.png) |
| [k8s/05-backend.yaml](k8s/05-backend.yaml) | [View code](evidence/code/05-05-backend.png) |
| [k8s/06-frontend.yaml](k8s/06-frontend.yaml) | [View code](evidence/code/06-06-frontend.png) |
| [k8s/04-database.yaml](k8s/04-database.yaml) | [View code](evidence/code/07-04-database.png) |
| [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) | [View code](evidence/code/08-03-database-pvc.png) |
| [prometheus/prometheus.yml](prometheus/prometheus.yml) | [View code](evidence/code/09-prometheus.png) |
| [grafana/alerting/latency.yaml](grafana/alerting/latency.yaml) | [View code](evidence/code/10-latency.png) |
