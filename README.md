# Campus Eats | SSED ESE Set B

Campus Eats serves the Angular demo menu through Nginx and sends order requests to a Spring Boot API. Kubernetes runs the frontend, backend, and MySQL in the `food-ordering` namespace. Prometheus scrapes the Spring Boot Service and Grafana shows HTTP traffic, latency, errors, and backend Pod readiness. See the [Set B question paper](https://github.com/atindeRR/SSED-ESE-Set-B/blob/master/README.md).

## Q1. Build and deploy

The manifests reference these two Docker Hub repositories.

- [Angular frontend](https://hub.docker.com/r/abhaypratapsingh07/ssed-set-b-frontend/tags) — `docker.io/abhaypratapsingh07/ssed-set-b-frontend:1.0.0`
- [Spring Boot backend](https://hub.docker.com/r/abhaypratapsingh07/ssed-set-b-backend/tags) — `docker.io/abhaypratapsingh07/ssed-set-b-backend:1.0.0`

From PowerShell 7 at the repository root, rebuild and publish the images with Docker if needed. Replace the owner and update the two Deployment image references when publishing from another account.

```powershell
docker build -t abhaypratapsingh07/ssed-set-b-frontend:1.0.0 ./frontend
docker build -t abhaypratapsingh07/ssed-set-b-backend:1.0.0 ./backend
docker push abhaypratapsingh07/ssed-set-b-frontend:1.0.0
docker push abhaypratapsingh07/ssed-set-b-backend:1.0.0
```

Use an existing Kubernetes cluster with a default StorageClass or create a local [Kind cluster](https://kind.sigs.k8s.io/docs/user/quick-start/).

```powershell
kind create cluster --name ssed-food
kubectl config current-context
kubectl get storageclass
./scripts/deploy.ps1
kubectl -n food-ordering get pods,svc,pvc
```

The script saves generated MySQL credentials to the Git-ignored `k8s/mysql.env` and reuses them across deployments. Keep this file with the local database instance. The Secret feeds MySQL and Spring Boot, and the ConfigMap supplies the MySQL Service name, port, schema, and application port. The MySQL Deployment mounts the PVC with the cluster's default StorageClass. If the PVC stays Pending, check `kubectl -n food-ordering describe pvc mysql-data` and provision storage before proceeding. Spring Boot uses the in-cluster Service name `mysql` to reach the database. The starter's demo menu and order response are served by the API. The Actuator database health check verifies the MySQL connection independently.

The frontend Service is a NodePort. For a local Kind cluster, run this in a dedicated terminal and open [Campus Eats](http://127.0.0.1:8088/).

```powershell
kubectl -n food-ordering port-forward svc/frontend 8088:80
```

If the cluster has an Ingress controller, set `ingressClassName` in `k8s/07-ingress.yaml` to the class reported by `kubectl get ingressclass`, apply that file, and point `food-ordering.local` to the controller address. The NodePort and port-forward require no controller.

The page should show three menu items and an order confirmation when you select **Place demo order**. Verify the same round trip through the frontend Service with PowerShell.

```powershell
$menu = Invoke-RestMethod http://127.0.0.1:8088/api/menu
$menu | Format-Table
$body = @{items = @($menu[0])} | ConvertTo-Json -Depth 6
Invoke-RestMethod http://127.0.0.1:8088/api/orders -Method Post -ContentType application/json -Body $body
Invoke-RestMethod http://127.0.0.1:8088/actuator/health
```

## Q2. Monitor and test the alert

The deploy script also applies `prometheus/`. It provisions Prometheus, Grafana, the dashboard, the alert, and a namespace-scoped kube-state-metrics instance with permission to watch Pods. In separate terminals run these port-forwards.

```powershell
kubectl -n food-ordering port-forward svc/backend 8081:8080
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
```

- [Spring Boot metrics](http://127.0.0.1:8081/actuator/prometheus) exposes Micrometer counters and latency histogram buckets.
- [Prometheus targets](http://127.0.0.1:9090/targets) shows the Spring Boot and kube-state-metrics scrape jobs. Both should be UP.
- [Food Ordering Application Performance](http://127.0.0.1:3000/d/food-ordering-performance) is provisioned from [the dashboard JSON](prometheus/grafana/food-ordering-dashboard.json).
- [Grafana alert rules](http://127.0.0.1:3000/alerting/list) lists the provisioned latency rule. For administrator access, use the login `admin` and the password in the local `grafana-admin` Secret.

Run the following in the [Prometheus query UI](http://127.0.0.1:9090/query) after generating traffic and allowing at least two 15-second scrapes.

| Panel | PromQL | Interpretation |
| --- | --- | --- |
| HTTP request rate | `sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m]))` | Average HTTP requests per second across the previous five minutes. Includes health and monitoring calls. |
| p95 HTTP response latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m])))` | Estimated response time in seconds at or below which 95% of measured requests completed, pooled across histogram buckets. |
| HTTP 5xx response rate | `sum(rate(http_server_requests_seconds_count{job="food-ordering-spring",status=~"5.."}[5m])) or 0 * sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m]))` | Average 5xx responses per second. Uses zero when there is request traffic and no 5xx time series. |
| Ready backend pods | `sum(kube_pod_status_ready{job="kube-state-metrics",namespace="food-ordering",pod=~"backend-.*",condition="true"})` | Number of Ready backend Pods reported by kube-state-metrics. |

The [latency rule](prometheus/grafana/alerts.yaml) evaluates every 30 seconds and fires after the estimated application p95 stays above 1 second for 2 minutes. It counts only application and controlled-test endpoints and requires at least five requests in the five-minute window. Idle traffic yields zero for this rule. Check the scrape target for availability separately.

To demonstrate the rule, enable the local test endpoints and restart the backend port-forward after the deployment rolls out. The demo uses a deliberate 1.6-second response and a deliberate 503. Keep the traffic running while you capture the dashboard and alert.

```powershell
kubectl -n food-ordering set env deployment/backend FOOD_MONITORING_DEMO_ENABLED=true
kubectl -n food-ordering rollout status deployment/backend
# Restart the backend port-forward if its Pod changed, then run:
./scripts/demo-traffic.ps1
# After capturing the evidence:
kubectl -n food-ordering set env deployment/backend FOOD_MONITORING_DEMO_ENABLED-
kubectl -n food-ordering rollout status deployment/backend
```

## Verification evidence

The app and monitoring stack were deployed together on an isolated Kind cluster. The frontend returned the menu and accepted a demo order, Actuator reported UP, the MySQL PVC bound, and the backend and kube-state-metrics Prometheus targets were UP. The controlled workload drove p95 above one second and Grafana reported the rule as Firing. [Passing verification run](https://github.com/Abhay343372/SSED-ESE-Set-B/actions/runs/50265490578).

- [Container registry digests](evidence/registry.txt), [Kubernetes output](evidence/cluster.txt), [application screenshot](evidence/application.png), [menu response](evidence/menu.json), and [order response](evidence/order.json)
- [Micrometer histogram excerpt](evidence/micrometer.txt), [Prometheus targets](evidence/prometheus-targets.png), and [target API output](evidence/targets.json)
- [Request rate](evidence/request-rate.png), [p95 latency](evidence/p95-latency.png), and [5xx response rate](evidence/server-error-rate.png)
- [Grafana dashboard](evidence/grafana-dashboard.png), [alert rule screenshot](evidence/grafana-alert.png), and [firing state API output](evidence/alert-state.json)

## Submission

Use the [fork](https://github.com/Abhay343372/SSED-ESE-Set-B) and the pull request to the upstream `master` branch. The PR description includes the student name, university roll number, deployment details, application URL, and completed Q1 and Q2 work. The local application URL requires the port-forward above.
