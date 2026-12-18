# Online Food Ordering System — Kubernetes Deployment & Observability (Set B)

**Student Name:** Saurabh Mahanty  
**University Roll Number:** `202401100400169`  
**Forked Repository:** https://github.com/saurabh-1494/SSED-ESE-Set-B  
**Upstream Repository:** https://github.com/atindeRR/SSED-ESE-Set-B  
**Docker Hub Images:**
- Backend: `docker.io/saurabh1494/food-ordering-backend:1.0.0` (`:latest`) — https://hub.docker.com/r/saurabh1494/food-ordering-backend
- Frontend: `docker.io/saurabh1494/food-ordering-frontend:1.0.0` (`:latest`) — https://hub.docker.com/r/saurabh1494/food-ordering-frontend

---

## Architecture & Repository Structure

| Path | Purpose |
|---|---|
| `backend/` | Spring Boot 3.3.5 REST API (`/api/menu`, `/api/orders`, `/health`, `/actuator/prometheus`), MySQL JDBC persistence, Micrometer Prometheus histograms, multi-stage `Dockerfile` |
| `frontend/` | Angular 18 standalone UI (`Campus Eats`), Nginx reverse-proxy (`nginx.conf`), multi-stage `Dockerfile` |
| `k8s/` | Standard Kubernetes manifests for namespace `food-ordering` (`00-namespace.yaml` – `07-ingress.yaml`) + `kind-cluster.yaml` |
| `monitoring/` | Kubernetes manifests for namespace `monitoring`: `kube-state-metrics`, Prometheus, and Grafana |
| `prometheus/` | `prometheus.yml` scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics` |
| `grafana/` | Live-exported dashboard JSON (`dashboard-food-ordering.json`) and alert rule JSON (`alert-rule-p95-latency.json`) |
| `screenshots/` | Live verification screenshots of the Angular app, Prometheus targets, PromQL queries, Grafana dashboard, and Firing alert rule |
| `docker-compose.yml` | Local multi-container compose setup for quick testing |

---

## Service URLs (Local `kind` Cluster)

| Component | Access Type | URL |
|---|---|---|
| Angular Frontend (Campus Eats) | NodePort `30080` | `http://localhost:30080` |
| Backend Health Endpoint | Proxied via Frontend | `http://localhost:30080/health` |
| Backend Menu API | Proxied via Frontend | `http://localhost:30080/api/menu` |
| Backend Orders API | Proxied via Frontend | `http://localhost:30080/api/orders` |
| Spring Actuator Prometheus | Proxied via Frontend | `http://localhost:30080/actuator/prometheus` |
| Prometheus UI | NodePort `30090` | `http://localhost:30090` |
| Grafana UI (`admin` / `admin123`) | NodePort `30300` | `http://localhost:30300` |

> **Ingress Note:** `k8s/07-ingress.yaml` defines `food-ordering.local` routing `/api` and `/actuator` to `backend:8080` and `/` to `frontend:80`. In the local `kind` environment without an Ingress controller installed, traffic is exposed directly via NodePort `30080` (mapped to `localhost:30080` in `k8s/kind-cluster.yaml`).

---

## Q1: Containerization & Kubernetes Deployment

### 1. Multi-Stage Docker Builds & Registry Push

- **Backend (`backend/Dockerfile`)**: Stage 1 (`maven:3.9.9-eclipse-temurin-17`) resolves dependencies and packages the Spring Boot fat JAR; Stage 2 (`eclipse-temurin:17-jre-alpine`) runs as non-root user `appuser`.
- **Frontend (`frontend/Dockerfile`)**: Stage 1 (`node:20-alpine`) runs `npm install` and `npm run build`; Stage 2 (`nginx:1.27-alpine`) serves `dist/food-ui/browser` and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
- **MySQL Environment Configuration**: `backend/src/main/resources/application.properties` reads `SERVER_PORT`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.

```powershell
# Build & tag images
docker build -t saurabh1494/food-ordering-backend:1.0.0 -t saurabh1494/food-ordering-backend:latest ./backend
docker build -t saurabh1494/food-ordering-frontend:1.0.0 -t saurabh1494/food-ordering-frontend:latest ./frontend

# Push to Docker Hub
docker push saurabh1494/food-ordering-backend:1.0.0
docker push saurabh1494/food-ordering-backend:latest
docker push saurabh1494/food-ordering-frontend:1.0.0
docker push saurabh1494/food-ordering-frontend:latest
```

### 2. Kubernetes Cluster & Manifest Deployment

```powershell
# Create kind cluster with NodePort mappings (30080, 30090, 30300)
kind create cluster --config k8s/kind-cluster.yaml

# Load local images into kind (optional when pulling from Docker Hub)
kind load docker-image saurabh1494/food-ordering-backend:1.0.0 --name food-ordering-cluster
kind load docker-image saurabh1494/food-ordering-frontend:1.0.0 --name food-ordering-cluster

# Apply application manifests in namespace food-ordering
kubectl apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml -f k8s/02-secret.yaml `
  -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml -f k8s/05-backend.yaml `
  -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml
```

Key manifest highlights:
- **Namespace:** `food-ordering` (`k8s/00-namespace.yaml`)
- **ConfigMap (`food-config`):** Uses Kubernetes Service DNS `DB_HOST: mysql.food-ordering.svc.cluster.local`, `DB_PORT: 3306`, `DB_NAME: food`, `SERVER_PORT: 8080`, `SPRING_DATASOURCE_URL`.
- **Secret (`food-secret`):** Stores MySQL and Spring datasource credentials.
- **Persistence (`mysql-pvc`):** `1Gi` `ReadWriteOnce` PVC bound to `standard` StorageClass, mounted into `mysql` at `/var/lib/mysql` (`subPath: mysql`).
- **Probes & Resources:** `backend` configures `readinessProbe` and `livenessProbe` on `GET /health:8080` plus CPU/memory requests (`250m`/`256Mi`) and limits (`500m`/`512Mi`); `frontend` configures requests (`100m`/`128Mi`) and limits (`250m`/`256Mi`).

### 3. Q1 Verification Evidence

```text
NAME                            READY   STATUS    RESTARTS   AGE
pod/backend-64bf75679b-jzp5w    1/1     Running   0          14m
pod/frontend-6844f48954-nwncd   1/1     Running   0          14m
pod/mysql-8f9949854-f47pq       1/1     Running   0          15m

NAME               TYPE        CLUSTER-IP     EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.26.52    <none>        8080/TCP       14m
service/frontend   NodePort    10.96.66.231   <none>        80:30080/TCP   15m
service/mysql      ClusterIP   10.96.77.62    <none>        3306/TCP       15m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-17f9f65a-6ef5-42dc-b9c7-99cf416b7039   1Gi        RWO            standard       15m
```

- **Health check (`GET http://localhost:30080/health`):** `{"status":"ok","database":"up"}`
- **Actuator health (`GET http://localhost:30080/actuator/health`):** `{"status":"UP","components":{"db":{"status":"UP","details":{"database":"MySQL","validationQuery":"isValid()"}}...}}`
- **Menu retrieval (`GET http://localhost:30080/api/menu`):** Returned `Margherita Pizza` (`₹249`), `Veg Burger` (`₹129`), `Pasta Alfredo` (`₹199`) seeded in MySQL.
- **Demo order submission (`POST http://localhost:30080/api/orders`):**
  `{"message":"Demo order received","items":[{"price":249,"name":"Margherita Pizza","id":1}],"orderId":"FOOD-1797584038976"}` (verified persisted via `GET /api/orders`).

![Angular Frontend Application](screenshots/01-frontend-app.png)

---

## Q2: Performance Monitoring, Dashboarding & Alerting

### 1. Spring Boot Metrics & Prometheus Deployment

`backend/src/main/resources/application.properties` enables Actuator (`health,info,prometheus`), Prometheus export, and Micrometer HTTP histogram buckets:
```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
management.metrics.distribution.slo.http.server.requests=50ms,100ms,250ms,500ms,1s,2s,5s
```

Deploy Prometheus, Grafana, and `kube-state-metrics` in the `monitoring` namespace:
```powershell
kubectl apply -f monitoring/
```

Prometheus scrapes:
- `food-ordering-spring` -> `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (**UP**)
- `kube-state-metrics` -> `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (**UP**)
- `prometheus` -> `http://localhost:9090/metrics` (**UP**)

![Prometheus Targets UP](screenshots/02-prometheus-targets.png)

### 2. Required PromQL Queries & Observed Results

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - **Observed Output:** `0.375` req/s (`0.3751568013949091`)
   - **Explanation:** Computes the per-second rate of all HTTP requests handled by the Spring Boot backend over a 5-minute sliding window, summed across all endpoints, methods, and status codes.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   - **Observed Output:** `1.962` seconds (`1.9622500106999972`) during controlled latency test
   - **Explanation:** Aggregates per-bucket request rates across all URIs by the histogram upper-bound label `le`, then interpolates the 95th percentile response duration in seconds.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - **Observed Output:** `0.0104` req/s (`0.010423698929510686`) after controlled `/api/simulate/error` requests
   - **Explanation:** Filters `http_server_requests_seconds_count` to server error status codes (`5xx`) and calculates the error request rate per second over the last 5 minutes.

4. **Backend Pod Readiness (`kube-state-metrics`)**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   - **Observed Output:** `1`

![PromQL Queries Output](screenshots/03-promql-queries.png)

### 3. Grafana Dashboard (`Food Ordering Application Performance`)

- **Datasource:** Provisioned Prometheus datasource pointing to `http://prometheus.monitoring.svc.cluster.local:9090` (`monitoring/03-grafana.yaml`).
- **Dashboard Export:** [`grafana/dashboard-food-ordering.json`](grafana/dashboard-food-ordering.json)
- **Panels Included:**
  1. **HTTP Request Rate Over Time** (Time series, `reqps`)
  2. **95th Percentile HTTP Response Latency** (Time series, `s`, threshold line at `1s`)
  3. **HTTP 5xx Response Rate** (Time series, `reqps`)
  4. **Backend Pod Readiness** (Stat panel from `kube-state-metrics`)

![Grafana Dashboard](screenshots/04-grafana-dashboard.png)

### 4. Grafana Alert Rule & Controlled Test Verification

- **Rule Name:** `High p95 HTTP Response Latency` (Folder: `Food Ordering Alerts`, Group: `food-ordering-latency`)
- **Rule Export:** [`grafana/alert-rule-p95-latency.json`](grafana/alert-rule-p95-latency.json)
- **Evaluation Interval:** `30s` | **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Condition & False-Alert Prevention:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` (reduced via Last, `replaceNN` -> `0`)
  - Query `B` (minimum-traffic guard): `sum(rate(http_server_requests_seconds_count[5m]))` (reduced via Last, `replaceNN` -> `0`)
  - Expression `C`: `$R1 > 1 && $R2 > 0.01` with `noDataState: OK`
  - **Why this avoids false alerts:** When there is no traffic, `histogram_quantile` returns `NaN` or reflects sparse stale samples. Requiring active traffic (`$R2 > 0.01` req/s) and setting `noDataState: OK` guarantees the alert only fires under genuine traffic with sustained latency `> 1s` for 2 consecutive minutes.
- **Controlled Demonstration:** Repeatedly calling `GET http://localhost:30080/api/simulate/slow?delayMs=1800` raised p95 latency to `~1.96s`, moving the rule from `inactive` -> `pending` (`activeAt: 2026-12-18T08:51:30Z`) -> **`firing`** (`2026-12-18T08:53:30Z`).

![Grafana Firing Alert Rule](screenshots/05-grafana-alert-rule.png)
