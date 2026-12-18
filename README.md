# Online Food Ordering System — Kubernetes Deployment & Monitoring (SET B — SSED AI316B)

- **Student Name:** SuJaL KuMaR
- **University Roll No:** `202401100400193`
- **Forked Repository:** https://github.com/SuJaLKuMaR-2511/SSED-ESE-Set-B (`master`)
- **Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/48
- **Docker Hub Registry:**
  - Backend: https://hub.docker.com/r/skumar0077/food-ordering-backend (`skumar0077/food-ordering-backend:1.0.0`, `:latest`)
  - Frontend: https://hub.docker.com/r/skumar0077/food-ordering-frontend (`skumar0077/food-ordering-frontend:1.0.0`, `:latest`)

---

## Architecture & Project Structure

- `backend/` — Java 17 / Spring Boot `3.3.5` REST API (`/api/menu`, `/api/orders`, `/health`, `/actuator/prometheus`), multi-stage `Dockerfile`, MySQL persistence via `JdbcTemplate`, and Micrometer Prometheus histogram buckets enabled (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).
- `frontend/` — Angular 18 UI served by Nginx (`nginx.conf` proxies `/api/`, `/actuator/`, and `/health` to `backend:8080`), multi-stage `Dockerfile` (`node:20-alpine` -> `nginx:1.27-alpine`).
- `k8s/` — Kubernetes manifests for the `food-ordering` Namespace:
  - `00-namespace.yaml` (`food-ordering`)
  - `01-configmap.yaml` (`food-config`: Service DNS `mysql.food-ordering.svc.cluster.local`, DB port/name, `APP_PORT`)
  - `02-secret.yaml` (`food-secret`: MySQL credentials)
  - `03-database-pvc.yaml` (`mysql-pvc`: `1Gi`, `ReadWriteOnce`, default `standard` StorageClass)
  - `04-database.yaml` (`mysql:8.0` Deployment + ClusterIP Service)
  - `05-backend.yaml` (Backend Deployment with `wait-for-mysql` initContainer, resource requests/limits, `/health` liveness & readiness probes + ClusterIP Service)
  - `06-frontend.yaml` (Frontend Deployment with resource requests/limits + `NodePort` Service on `30080`)
  - `07-ingress.yaml` (Standard NGINX Ingress manifest for `food-ordering.local`)
- `prometheus/prometheus.yml` — Prometheus scrape config targeting `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080`.
- `monitoring/` — Kubernetes manifests and exports for the `monitoring` Namespace:
  - `00-namespace.yaml`, `01-kube-state-metrics.yaml`, `02-prometheus.yaml`, `03-grafana.yaml`
  - `grafana-dashboard.json` (**Food Ordering Application Performance**)
  - `grafana-alert-rule.json` (**High p95 HTTP Response Latency**)
- `screenshots/` — Verification screenshots for Q1 and Q2.
- `REPORT.md` — Consolidated Moodle submission report with embedded evidence.

---

## Application & Monitoring URLs

When running on Docker Desktop Kubernetes (without an external Ingress controller):

| Service | Kubernetes Service / NodePort | Port-Forward Command | Local URL |
|---|---|---|---|
| **Frontend (Campus Eats UI)** | `frontend` (`NodePort 30080`) | `kubectl port-forward -n food-ordering svc/frontend 8080:80` | http://localhost:8080 |
| **Backend API / Metrics** | `backend` (`ClusterIP 8080`) | Proxied via Frontend (`/api/*`, `/health`, `/actuator/prometheus`) | http://localhost:8080/actuator/prometheus |
| **Prometheus** | `prometheus` (`NodePort 30090`) | `kubectl port-forward -n monitoring svc/prometheus 9090:9090` | http://localhost:9090 |
| **Grafana** | `grafana` (`NodePort 30300`) | `kubectl port-forward -n monitoring svc/grafana 3000:3000` | http://localhost:3000 (`admin` / `admin123`) |

> **Ingress Note:** `k8s/07-ingress.yaml` defines `food-ordering.local` (`ingressClassName: nginx`). Since Docker Desktop Kubernetes had no Ingress controller installed, the application is exposed via `NodePort` (`30080`) and `kubectl port-forward`.

---

## Q1 — Build, Push & Kubernetes Deployment Steps

### 1. Build and Push Multi-Stage Docker Images

```powershell
docker build -t skumar0077/food-ordering-backend:1.0.0 -t skumar0077/food-ordering-backend:latest ./backend
docker build -t skumar0077/food-ordering-frontend:1.0.0 -t skumar0077/food-ordering-frontend:latest ./frontend

docker push skumar0077/food-ordering-backend:1.0.0
docker push skumar0077/food-ordering-backend:latest
docker push skumar0077/food-ordering-frontend:1.0.0
docker push skumar0077/food-ordering-frontend:latest
```

### 2. Deploy to Kubernetes (`food-ordering` Namespace)

```powershell
kubectl apply -f k8s/
kubectl get pods,svc,pvc -n food-ordering
```

### 3. Verify Application & Persistence

```powershell
kubectl port-forward -n food-ordering svc/frontend 8080:80
curl.exe -s http://localhost:8080/health
curl.exe -s http://localhost:8080/api/menu
curl.exe -s http://localhost:8080/api/orders
```

---

## Q2 — Reproducing the Monitoring, Dashboard & Alerting Setup

### 1. Deploy Prometheus, `kube-state-metrics`, and Grafana (`monitoring` Namespace)

```powershell
kubectl apply -f monitoring/00-namespace.yaml -f monitoring/01-kube-state-metrics.yaml -f monitoring/02-prometheus.yaml -f monitoring/03-grafana.yaml
kubectl get pods,svc -n monitoring
```

### 2. Port-Forward Monitoring UIs

```powershell
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

### 3. PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the aggregate per-second rate of all HTTP requests handled by the Spring Boot backend across all endpoints and status codes over a 5-minute sliding window. Observed value during verification: `0.464358 req/s`.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates the Micrometer histogram bucket counters across all request labels by upper bound `le`, computes per-bucket rates over 5 minutes, and estimates the 95th percentile response time in seconds. Observed value during slow-traffic test: `1.73808 s`.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Filters `http_server_requests_seconds_count` to server error statuses (`500`–`599`) and computes the per-second error rate. Observed value during simulated 5xx test: `0.036291 req/s`.

### 4. Grafana Dashboard (`Food Ordering Application Performance`)

Import `monitoring/grafana-dashboard.json` in Grafana (`http://localhost:3000`, pre-provisioned Prometheus datasource UID `prometheus`). The dashboard contains:
1. **HTTP Request Rate Over Time** (`timeseries`)
2. **95th Percentile HTTP Response Latency** (`timeseries`, threshold line at `1s`)
3. **HTTP 5xx Response Rate** (`timeseries`)
4. **Backend Pod Availability & Readiness** (`stat`, querying `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend.*", condition="true"})`)

### 5. Alert Rule (`High p95 HTTP Response Latency`)

Defined in `monitoring/grafana-alert-rule.json`:
- **Condition:**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))))
  and
  (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)
  ```
  Threshold: **`> 1`** (1 second) for **`2m`** (`2 consecutive minutes`), evaluated every `10s`.
- **Avoiding False Alerts on Zero Traffic:** Combining the quantile expression with `and (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)` suppresses evaluation unless traffic exceeds `0.05 req/s`, and `noDataState: "OK"` ensures idle periods remain `Normal`.
- **Controlled Latency Test:** Sending requests to `/api/menu?delayMs=1500` raised p95 latency to `~1.73s` and transitioned the alert rule from `Pending` to **`Firing`** after 2 minutes.

---

## Verification Evidence

| Deliverable | Screenshot |
|---|---|
| Docker build & Docker Hub push | [01-docker-images-push.png](screenshots/01-docker-images-push.png) |
| Kubernetes Pods, Services, PVC | [02-k8s-pods-svc-pvc.png](screenshots/02-k8s-pods-svc-pvc.png) |
| Frontend UI & demo order | [03-frontend-app-order.png](screenshots/03-frontend-app-order.png) |
| Prometheus Targets (`UP`) | [04-prometheus-targets.png](screenshots/04-prometheus-targets.png) |
| PromQL Query 1 (Request Rate) | [05-promql-query1-rate.png](screenshots/05-promql-query1-rate.png) |
| PromQL Query 2 (p95 Latency) | [06-promql-query2-p95.png](screenshots/06-promql-query2-p95.png) |
| PromQL Query 3 (5xx Rate) | [07-promql-query3-5xx.png](screenshots/07-promql-query3-5xx.png) |
| Grafana Dashboard | [08-grafana-dashboard.png](screenshots/08-grafana-dashboard.png) |
| Grafana Alert Rule (`Firing`) | [09-grafana-alert-rule.png](screenshots/09-grafana-alert-rule.png) |
| `/actuator/prometheus` & Orders | [10-actuator-prometheus-metrics.png](screenshots/10-actuator-prometheus-metrics.png) |
