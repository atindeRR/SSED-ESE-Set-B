# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED AI316B Set B)

Full-stack containerized **Online Food Ordering System** ("Campus Eats") deployed on **Minikube (Kubernetes)** and monitored with **Prometheus** and **Grafana**.

## Submission Links & Details

- **Student Name:** Deepak Kumar Varshney
- **University Roll Number:** `202501200400003`
- **Forked GitHub Repository:** https://github.com/deepak-varshney21/SSED-ESE-Set-B
- **Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/188
- **Upstream Instructor Repository:** https://github.com/atindeRR/SSED-ESE-Set-B
- **Docker Hub Images:**
  - Backend: [`deepak210410/food-backend:v1`](https://hub.docker.com/r/deepak210410/food-backend)
  - Frontend: [`deepak210410/food-frontend:v1`](https://hub.docker.com/r/deepak210410/food-frontend)
- **Kubernetes Namespace:** `food-ordering`
- **Frontend NodePort Service:** `http://<minikube-ip>:30080` (or via `minikube service frontend -n food-ordering` / `kubectl port-forward -n food-ordering svc/frontend 8080:80`)

---

## Repository Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── Dockerfile                          # Multi-stage Maven + Temurin 17 JRE build
│   ├── pom.xml                             # Spring Boot 3.3.5 + Actuator + Micrometer Prometheus + JDBC
│   └── src/main/resources/application.properties
├── frontend/
│   ├── Dockerfile                          # Multi-stage Node 20 Alpine + Nginx Alpine build
│   ├── nginx.conf                          # Serves Angular SPA and proxies /api/ & /actuator/ to backend:8080
│   └── src/
├── k8s/
│   ├── 00-namespace.yaml                   # Namespace: food-ordering
│   ├── 01-configmap.yaml                   # ConfigMap: food-config (DB_HOST, DB_NAME, APP_PORT)
│   ├── 02-secret.yaml                      # Secret: food-secret (MySQL credentials)
│   ├── 03-database-pvc.yaml                # PersistentVolumeClaim: mysql-pvc (1Gi RWO)
│   ├── 04-database.yaml                    # MySQL 8.4 Deployment + ClusterIP Service
│   ├── 05-backend.yaml                     # Backend Deployment (probes, limits, env vars) + ClusterIP Service
│   ├── 06-frontend.yaml                    # Frontend Deployment (limits) + NodePort Service (30080)
│   ├── 08-prometheus.yaml                  # Prometheus ConfigMap + Deployment + ClusterIP Service
│   └── 09-grafana.yaml                     # Grafana Deployment + ClusterIP Service
├── prometheus/
│   └── prometheus.yml                      # Standalone Prometheus scrape configuration
├── grafana/
│   ├── food-ordering-dashboard.json        # Exported Grafana dashboard JSON
│   └── alert-rules.json                    # Exported Grafana alert rule JSON
├── submission/
│   ├── Q1/                                 # Q1 deployment & testing screenshots
│   └── Q2/                                 # Q2 Prometheus, Grafana & Alerting screenshots
└── README.md
```

---

## Q1 — Containerization & Kubernetes Deployment

### Part A: Multi-Stage Docker Builds & Docker Hub Push

1. **Backend (`backend/Dockerfile`)**:
   - **Builder stage:** `maven:3.9-eclipse-temurin-17` downloads dependencies (`mvn dependency:go-offline`) and builds `food-api-1.0.0.jar`.
   - **Runtime stage:** `eclipse-temurin:17-jre` copies the JAR and exposes port `8080`.
2. **Frontend (`frontend/Dockerfile`)**:
   - **Builder stage:** `node:20-alpine` installs npm packages and builds Angular production assets (`npm run build`).
   - **Runtime stage:** `nginx:alpine` serves `/usr/share/nginx/html/` and proxies `/api/` and `/actuator/` to `http://backend:8080` via `nginx.conf`.

```powershell
# Build & tag images
docker build -t deepak210410/food-backend:v1 ./backend
docker build -t deepak210410/food-frontend:v1 ./frontend

# Push to Docker Hub
docker login
docker push deepak210410/food-backend:v1
docker push deepak210410/food-frontend:v1
```

### Part B: Kubernetes Deployment (Minikube)

```powershell
# Start Minikube
minikube start --cpus=4 --memory=6144

# Apply all manifests
kubectl apply -f k8s/

# Verify resources in food-ordering namespace
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

#### Key Kubernetes Design Highlights
- **Namespace:** `food-ordering` isolates all workloads.
- **Configuration & Secrets:** `food-config` ConfigMap supplies `DB_HOST=mysql`, `DB_NAME=food`, `APP_PORT=8080`; `food-secret` Secret supplies `MYSQL_ROOT_PASSWORD`, `MYSQL_USER`, and `MYSQL_PASSWORD`.
- **Storage Persistence:** `mysql-pvc` requests `1Gi` (`ReadWriteOnce`) using Minikube's default `standard` (`k8s.io/minikube-hostpath`) StorageClass and mounts at `/var/lib/mysql`.
- **Service DNS:** Backend connects to `jdbc:mysql://mysql:3306/food` (resolving `mysql.food-ordering.svc.cluster.local` via CoreDNS).
- **Probes & Resource Limits:** Backend configures `livenessProbe` and `readinessProbe` on `GET /health:8080`, CPU/memory requests & limits (`100m`/`256Mi` req, `500m`/`512Mi` limit on backend; `50m`/`64Mi` req, `200m`/`128Mi` limit on frontend).

#### Verification Commands

```powershell
# Access Frontend via Minikube service tunnel or port-forward
minikube service frontend -n food-ordering
# OR
kubectl port-forward -n food-ordering svc/frontend 8080:80

# Verify Backend API endpoints
kubectl port-forward -n food-ordering svc/backend 8081:8080
Invoke-RestMethod http://127.0.0.1:8081/health
Invoke-RestMethod http://127.0.0.1:8081/api/menu
$body = @{ items = @(@{ id = 1; name = "Margherita Pizza"; quantity = 2 }) } | ConvertTo-Json -Depth 5
Invoke-RestMethod -Uri "http://127.0.0.1:8081/api/orders" -Method POST -ContentType "application/json" -Body $body
```

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A: Spring Boot Actuator, Micrometer & Prometheus

- `spring-boot-starter-actuator` and `micrometer-registry-prometheus` are configured in `backend/pom.xml`.
- `application.properties` exposes `health,info,prometheus` and enables HTTP request latency histograms:
  ```properties
  management.endpoints.web.exposure.include=health,info,prometheus
  management.endpoint.health.probes.enabled=true
  management.prometheus.metrics.export.enabled=true
  management.metrics.distribution.percentiles-histogram.http.server.requests=true
  ```
- Prometheus (`k8s/08-prometheus.yaml`) scrapes `backend:8080` at `/actuator/prometheus` every `15s` inside the `food-ordering` namespace (`Status -> Target health` shows `UP`).

```powershell
# Access Prometheus UI
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
# Open http://localhost:9090/targets and http://localhost:9090/graph
```

#### PromQL Queries & Explanations

1. **HTTP Request Rate (requests/sec):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the per-second rate of incoming HTTP requests averaged over a 5-minute window and sums across all endpoints/statuses.

2. **95th Percentile HTTP Response Latency (seconds):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates per-bucket request rates by `le` (upper bound) over 5 minutes and estimates the latency below which 95% of requests complete.

3. **HTTP 5xx Response Rate (errors/sec):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of HTTP `5xx` server error responses over 5 minutes (returns empty/no series when 0 server errors have occurred).

### Part B: Grafana Dashboard

```powershell
# Access Grafana UI (admin / admin123)
kubectl port-forward -n food-ordering svc/grafana 3000:3000
# Open http://localhost:3000
```

- **Data Source:** Prometheus (`http://prometheus:9090`, set as default).
- **Dashboard Name:** **Food Ordering Application Performance** (exported at `grafana/food-ordering-dashboard.json`).
- **Panels Included:**
  1. **HTTP Request Rate Over Time** (`sum(rate(http_server_requests_seconds_count[5m]))`) — Time series (`req/s`).
  2. **95th Percentile HTTP Response Latency** (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`) — Time series (`s`), threshold line at `1s`.
  3. **HTTP 5xx Response Rate** (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`) — Time series (`req/s`).
  4. **Backend Pod / Target Availability** (`up{job="food-ordering-spring"}`) — Stat panel (`1 = UP / READY`, `0 = DOWN`). *Note: `kube-state-metrics` is not deployed in this Minikube cluster, so Prometheus target readiness `up{job="food-ordering-spring"}` is used as documented in Examiner Note 4.*

### Part C: Grafana Alerting Rule

- **Rule Name:** `High P95 HTTP Latency (>1s for 2m)` (exported at `grafana/alert-rules.json`)
- **Evaluation Interval:** `10s` | **Pending Period (`for`):** `2m`
- **Queries & Minimum-Traffic Condition:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - Reduce `C = last(A)` (drop NaN), `D = last(B)` (drop NaN)
  - Alert Condition `E`: `$C > 1 && $D > 0.01` with `NoDataState = OK`
- **Why Minimum-Traffic Guard Matters:** During idle periods with zero requests, `rate(...[5m])` is `0` and `histogram_quantile()` produces `NaN`. Requiring `$D > 0.01` (> 0.01 req/s) and `NoDataState = OK` prevents false alerts when there is no traffic.
- **Controlled Test Verification:** A temporary simulated Prometheus scrape target emitting >1s latency histogram buckets was scraped for >2 minutes, demonstrating the alert transitioning cleanly from `Normal` → `Pending` → `Firing`, after which the simulator was removed and normal monitoring restored.
