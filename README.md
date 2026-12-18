# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED ESE Set B)

- **Student Name:** Aditi Narang
- **University Roll No:** 202401100400012
- **Forked Repository:** https://github.com/AditiiNarang/SSED-ESE-Set-B

---

## Q1. Containerization & Kubernetes Deployment

### 1. Multi-Stage Dockerfiles & Registry Images

- **Backend (`backend/Dockerfile`):** Multi-stage build using `maven:3.9-eclipse-temurin-17` to compile the Spring Boot JAR and `eclipse-temurin:17-jre-alpine` as a non-root (`appuser`) runtime.
- **Frontend (`frontend/Dockerfile`):** Multi-stage build using `node:20-alpine` to build the Angular 18 production bundle and `nginx:1.27-alpine` with `frontend/nginx.conf` proxying `/api/` and `/actuator/` to `http://backend:8080`.
- **Docker Hub Images:**
  - Backend: `aditinarangdocker/food-ordering-backend:1.0.0` (https://hub.docker.com/r/aditinarangdocker/food-ordering-backend)
  - Frontend: `aditinarangdocker/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/aditinarangdocker/food-ordering-frontend)

```bash
docker build -t aditinarangdocker/food-ordering-backend:1.0.0 ./backend
docker build -t aditinarangdocker/food-ordering-frontend:1.0.0 ./frontend
docker push aditinarangdocker/food-ordering-backend:1.0.0
docker push aditinarangdocker/food-ordering-frontend:1.0.0
```

### 2. Kubernetes Manifests (`k8s/`)

| File | Resource(s) | Purpose |
|---|---|---|
| `k8s/00-namespace.yaml` | Namespace `food-ordering` | Isolates application resources |
| `k8s/01-configmap.yaml` | ConfigMap `food-ordering-config` | Non-sensitive DB host (`mysql.food-ordering.svc.cluster.local`), port, DB name, `SERVER_PORT`, and `SPRING_DATASOURCE_URL` |
| `k8s/02-secret.yaml` | Secret `mysql-secret` | MySQL credentials (`MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`) |
| `k8s/03-database-pvc.yaml` | PVC `mysql-pvc` | 1Gi `ReadWriteOnce` persistent storage (`standard` StorageClass) |
| `k8s/04-database.yaml` | Deployment & ClusterIP Service `mysql` | MySQL 8.0 with PVC mount and health probes |
| `k8s/05-backend.yaml` | Deployment & ClusterIP Service `backend` | Spring Boot API with CPU/memory requests & limits, `/health` liveness/readiness probes, and Prometheus annotations |
| `k8s/06-frontend.yaml` | Deployment & NodePort Service `frontend` | Angular/Nginx UI exposed on NodePort `30080` |
| `k8s/07-ingress.yaml` | Ingress `food-ordering-ingress` | Standard Ingress rule for `food-ordering.local` |

### 3. Deployment & Verification

```bash
kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

- **Application URL:** `http://localhost:8081` (via `kubectl port-forward`) or NodePort `30080`
- **Verified API Responses:**
  - `GET /api/menu` returns Margherita Pizza (₹249), Veg Burger (₹129), Pasta Alfredo (₹199).
  - `POST /api/orders` returns `Demo order received — FOOD-<timestamp>`.

![Frontend Demo Order](screenshots/01-frontend-demo-order.png)

---

## Q2. Monitoring, Dashboarding & Alerting

### 1. Prometheus & Grafana Setup

Deployed `kube-prometheus-stack` (Prometheus, Grafana, and `kube-state-metrics`) in the `monitoring` namespace via Helm, and added `prometheus/servicemonitor.yaml` to scrape `backend` in `food-ordering` at `/actuator/prometheus` every `15s`.

```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo update
helm upgrade --install monitoring prometheus-community/kube-prometheus-stack \
  --namespace monitoring --create-namespace \
  --set prometheus.prometheusSpec.podMonitorSelectorNilUsesHelmValues=false \
  --set prometheus.prometheusSpec.serviceMonitorSelectorNilUsesHelmValues=false

kubectl apply -f prometheus/servicemonitor.yaml
kubectl port-forward -n monitoring svc/monitoring-kube-prometheus-prometheus 9090:9090
kubectl port-forward -n monitoring svc/monitoring-grafana 3000:80
```

- **Prometheus UI:** `http://localhost:9090` (`serviceMonitor/monitoring/food-ordering-backend/0` is `UP`)
- **Grafana UI:** `http://localhost:3000`

![Prometheus Target UP](screenshots/02-prometheus-target-up.png)

### 2. PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second rate of HTTP requests across all endpoints and status codes over a 5-minute window.

   ![PromQL Request Rate](screenshots/03-promql-request-rate.png)

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) and calculates the 95th percentile response time in seconds.

   ![PromQL P95 Latency](screenshots/04-promql-p95-latency.png)

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of server-side `5xx` errors per second over a 5-minute window (returns empty / `0` when no 5xx errors occur).

   ![PromQL 5xx Rate](screenshots/05-promql-5xx-rate.png)

### 3. Grafana Dashboard (`grafana/food-ordering-dashboard.json`)

Created and exported the **Food Ordering Application Performance** dashboard with 4 panels:
1. **HTTP Request Rate Over Time** (`reqps`)
2. **95th Percentile HTTP Response Latency** (`s`)
3. **HTTP 5xx Response Rate** (`reqps`)
4. **Backend Pod Availability (kube-state-metrics)** (`kube_deployment_status_replicas_available{namespace="food-ordering", deployment="backend"}`)

![Grafana Dashboard](screenshots/06-grafana-dashboard.png)

### 4. Grafana Alert Rule (`grafana/alert-rule.json`)

- **Rule Name:** `High P95 HTTP Response Latency (> 1s for 2m)`
- **Evaluation Interval:** `30s` | **Pending Period (`for`):** `2m`
- **Condition with Minimum-Traffic Guard:**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) > 1)
  and
  (sum(rate(http_server_requests_seconds_count[5m])) > 0.01)
  ```
  Combining the p95 latency threshold (`> 1s`) with `sum(rate(http_server_requests_seconds_count[5m])) > 0.01` ensures the alert only fires when there is active traffic, preventing `NaN` or false alerts during idle periods.
- **Verification:** Triggered controlled latency requests (`/api/menu?delayMs=1500`) for >2 minutes and verified the rule transitioned to **Firing**.

![Grafana Alert Firing](screenshots/07-grafana-alert-firing.png)
