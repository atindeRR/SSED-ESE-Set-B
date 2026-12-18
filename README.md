# Online Food Ordering System — Kubernetes Deployment & Monitoring (SET B / AI316B)

**Student Name:** Sudhanshu Singh  
**Roll Number:** 202401100400192  
**Section:** AIML-3C  
**Forked Repository:** https://github.com/Sudhanshu-Singh-K/-192_Sudhanshu_Singh_SSED_ESE_AIML_3C  
**Docker Hub Images:**
- Backend: `sudhanshu2428/food-ordering-backend:1.0` (https://hub.docker.com/r/sudhanshu2428/food-ordering-backend)
- Frontend: `sudhanshu2428/food-ordering-frontend:1.0` (https://hub.docker.com/r/sudhanshu2428/food-ordering-frontend)

---

## Architecture Overview

- **Frontend:** Angular 18 static bundle served by Nginx (`frontend/Dockerfile`, `frontend/nginx.conf`), proxying `/api/` and `/actuator/` to `http://backend:8080`.
- **Backend:** Java 17 Spring Boot 3.3.5 REST API (`backend/Dockerfile`) exposing `/api/menu`, `/api/orders`, `/health`, `/actuator/health`, and `/actuator/prometheus`.
- **Database:** MySQL 8.0 with PersistentVolumeClaim (`mysql-pvc` on `standard` StorageClass), connected via Kubernetes Service DNS (`mysql.food-ordering.svc.cluster.local:3306`).
- **Monitoring:** Prometheus (`prom/prometheus:v2.54.1`), `kube-state-metrics` (`v2.13.0`), and Grafana (`grafana/grafana:11.2.2`) deployed in the `monitoring` namespace.

---

## Q1 — Containerization & Kubernetes Deployment

### Part A: Multi-Stage Docker Builds & Registry Push

```bash
# Build backend (Maven 3.9 + Temurin 17 -> JRE 17 Alpine)
docker build -t sudhanshu2428/food-ordering-backend:1.0 ./backend

# Build frontend (Node 20 Alpine -> Nginx 1.27 Alpine)
docker build -t sudhanshu2428/food-ordering-frontend:1.0 ./frontend

# Push to Docker Hub
docker push sudhanshu2428/food-ordering-backend:1.0
docker push sudhanshu2428/food-ordering-frontend:1.0
```

### Part B: Apply Kubernetes Manifests

```bash
kubectl apply -f k8s/
```

Manifests in `k8s/`:
- `00-namespace.yaml` — `food-ordering` namespace
- `01-configmap.yaml` — `APP_PORT`, `DB_HOST` (`mysql.food-ordering.svc.cluster.local`), `DB_PORT`, `DB_NAME`
- `02-secret.yaml` — MySQL and Spring datasource credentials
- `03-database-pvc.yaml` — 1Gi `ReadWriteOnce` PVC (`mysql-pvc`)
- `04-database.yaml` — MySQL 8.0 Deployment + ClusterIP Service (`mysql:3306`)
- `05-backend.yaml` — Backend Deployment (CPU/memory requests & limits, `/health` liveness & readiness probes) + ClusterIP Service (`backend:8080`)
- `06-frontend.yaml` — Frontend Deployment (CPU/memory requests & limits) + NodePort Service (`frontend:80`, NodePort `30080`)
- `07-ingress.yaml` — Ingress manifest routing `/`, `/api`, and `/actuator`

### Q1 Verification Commands

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering

# Port-forward frontend on Docker Desktop Kubernetes
kubectl port-forward -n food-ordering svc/frontend 4200:80
```

**Application URL:** `http://localhost:4200` (or NodePort `:30080` where NodePort is directly routable)

Test API endpoints:
```bash
curl http://localhost:4200/api/menu
curl -X POST http://localhost:4200/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

---

## Q2 — Prometheus Monitoring, Grafana Dashboard & Alerting

### Part A: Deploy Monitoring Stack

```bash
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

Port-forward Prometheus & Grafana:
```bash
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

- **Prometheus URL:** `http://localhost:9090` (Targets: `http://localhost:9090/targets`)
- **Grafana URL:** `http://localhost:3000` (Credentials: `admin` / `admin`)

#### PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the aggregate per-second rate of HTTP requests handled by the Spring Boot backend across all endpoints and status codes over a 5-minute rolling window.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates Prometheus histogram buckets (`le`) over 5 minutes and interpolates the 95th percentile response time in seconds (`management.metrics.distribution.percentiles-histogram.http.server.requests=true` is enabled in `application.properties`).

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Computes the per-second rate of server error (`5xx`) responses over a 5-minute window to track backend failures.

4. **Backend Pod Availability / Readiness**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", condition="true", pod=~"backend-.*"})
   ```
   Reports the number of Ready backend pods in `food-ordering` using `kube-state-metrics`.

### Part B: Grafana Dashboard

- Dashboard Name: **Food Ordering Application Performance**
- JSON Export: `monitoring/grafana-dashboard.json`
- Panels:
  1. HTTP Request Rate Over Time
  2. 95th Percentile HTTP Response Latency (with 1s threshold line)
  3. HTTP 5xx Response Rate
  4. Backend Pod Availability / Readiness

### Part C: Latency Alert Rule

- Rule Export: `monitoring/grafana-alert-rule.json`
- Rule Name: **High 95th Percentile API Latency (>1s)**
- Evaluation Interval: `30s`, Pending Duration (`for`): `2m`
- Query with Minimum-Traffic Guard:
  ```promql
  histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
    and
  (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)
  ```
- False-Alert Prevention: When traffic is zero or `<= 0.05 req/s`, the `and` filter returns `NoData`, and `noDataState: OK` keeps the alert in `Normal` state instead of firing on empty buckets.
- Controlled Latency Test:
  ```bash
  # Trigger 1500ms backend responses to exceed the 1s p95 threshold for 2 minutes
  curl "http://localhost:4200/api/menu?delayMs=1500"
  ```

---

## Submission Checklist & Screenshots to Capture

Open these URLs in your browser to capture screenshots for Moodle / PR evidence:
1. **Frontend UI (Menu + Demo Order):** `http://localhost:4200`
2. **Backend Metrics Endpoint:** `http://localhost:4200/actuator/prometheus`
3. **Prometheus Targets (UP):** `http://localhost:9090/targets`
4. **Prometheus Graph (3 PromQL Queries):** `http://localhost:9090/graph`
5. **Grafana Dashboard (`Food Ordering Application Performance`):** `http://localhost:3000/d/food-ordering-perf`
6. **Grafana Alerting Rule (`High 95th Percentile API Latency (>1s)`):** `http://localhost:3000/alerting/list`
