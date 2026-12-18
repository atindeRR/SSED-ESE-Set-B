# Online Food Ordering System — Kubernetes Deployment & Monitoring (SET B — SSED AI316B)

- **Student Name:** Aman Yadav
- **University Roll No.:** `202401100400028`
- **GitHub Fork:** `https://github.com/ay10101/SSED-ESE-Set-B`
- **Upstream Repository:** `https://github.com/atindeRR/SSED-ESE-Set-B`
- **Docker Hub Registry (`amanrishi1616`):**
  - Backend: `amanrishi1616/food-ordering-backend:1.0.0` (`https://hub.docker.com/r/amanrishi1616/food-ordering-backend`)
  - Frontend: `amanrishi1616/food-ordering-frontend:1.0.0` (`https://hub.docker.com/r/amanrishi1616/food-ordering-frontend`)

---

## Application & Monitoring Architecture

- **Frontend (`frontend/`):** Angular 18 standalone UI (`Campus Eats`) built with multi-stage Node 22 + Nginx 1.27 Alpine container. Nginx serves static files on port `80` and proxies `/api/`, `/actuator/`, and `/health` to the in-cluster `backend:8080` Service.
- **Backend (`backend/`):** Spring Boot 3.3.5 (Java 17) REST API exposing `/api/menu`, `/api/orders` (`GET`/`POST` backed by MySQL `orders` table), `/api/simulate-error`, `/health`, `/api/health`, and `/actuator/prometheus` (with Micrometer Prometheus histogram buckets enabled for `http.server.requests`).
- **Database (`k8s/04-database.yaml`):** MySQL 8.0 Deployment backed by a `2Gi` PersistentVolumeClaim (`mysql-pvc` using `local-path` StorageClass) and exposed via ClusterIP Service `mysql` (`mysql.food-ordering.svc.cluster.local:3306`).
- **Monitoring (`k8s/monitoring/`):** Prometheus (`v2.55.1`), Grafana (`11.3.1`), and `kube-state-metrics` (`v2.13.0`) deployed in the `monitoring` Namespace.

---

## Access URLs (Local Kubernetes Cluster — Colima k3s)

| Component | Access Method | URL | Notes |
|---|---|---|---|
| Food Ordering Frontend (Campus Eats) | NodePort (`30080`) | `http://localhost:30080` | Also works via `kubectl port-forward -n food-ordering svc/frontend 8081:80` |
| Backend Health Endpoint | Proxied via Frontend | `http://localhost:30080/health` | Direct ClusterIP: `http://backend.food-ordering.svc.cluster.local:8080/health` |
| Spring Boot Prometheus Metrics | Proxied via Frontend | `http://localhost:30080/actuator/prometheus` | Scraped by Prometheus at `backend.food-ordering.svc.cluster.local:8080` |
| Prometheus UI | NodePort (`30090`) | `http://localhost:30090` | Targets at `http://localhost:30090/targets` |
| Grafana UI | NodePort (`30300`) | `http://localhost:30300` | Login: `admin` / `admin`; Dashboard: **Food Ordering Application Performance** |

---

## Q1 — Containerization & Kubernetes Deployment

### 1. Multi-Stage Dockerfiles & Registry Push

- **Backend (`backend/Dockerfile`):** Uses `maven:3.9-eclipse-temurin-17` to build `food-api-1.0.0.jar` and copies the packaged JAR into `eclipse-temurin:17-jre` running as non-root user `appuser`.
- **Frontend (`frontend/Dockerfile`):** Uses `node:22-alpine` to compile the Angular production bundle (`dist/food-ui/browser`) and copies static assets into `nginx:1.27-alpine` with `frontend/nginx.conf`.

```bash
# Build & tag images
docker build -t amanrishi1616/food-ordering-backend:1.0.0 -t amanrishi1616/food-ordering-backend:latest ./backend
docker build -t amanrishi1616/food-ordering-frontend:1.0.0 -t amanrishi1616/food-ordering-frontend:latest ./frontend

# Push to Docker Hub
docker push amanrishi1616/food-ordering-backend:1.0.0
docker push amanrishi1616/food-ordering-backend:latest
docker push amanrishi1616/food-ordering-frontend:1.0.0
docker push amanrishi1616/food-ordering-frontend:latest
```

### 2. Kubernetes Manifests (`k8s/`)

| File | Resource(s) | Key Configuration |
|---|---|---|
| `k8s/00-namespace.yaml` | `Namespace` | `food-ordering` |
| `k8s/01-configmap.yaml` | `ConfigMap` | `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `DB_NAME=food`, `SERVER_PORT=8080` |
| `k8s/02-secret.yaml` | `Secret` | `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` |
| `k8s/03-database-pvc.yaml` | `PersistentVolumeClaim` | `mysql-pvc` (`2Gi`, `ReadWriteOnce`, default StorageClass `local-path`) |
| `k8s/04-database.yaml` | `Deployment` + `Service` | MySQL 8.0 with PVC mount `/var/lib/mysql`, probes via `mysqladmin ping`, ClusterIP `mysql:3306` |
| `k8s/05-backend.yaml` | `Deployment` + `Service` | `amanrishi1616/food-ordering-backend:1.0.0`, `initContainer` waiting for MySQL DNS, ConfigMap + Secret env vars, CPU/mem requests & limits (`250m/256Mi` – `500m/512Mi`), `/health` liveness & readiness probes, ClusterIP `backend:8080` |
| `k8s/06-frontend.yaml` | `Deployment` + `Service` | `amanrishi1616/food-ordering-frontend:1.0.0`, CPU/mem requests & limits (`100m/128Mi` – `250m/256Mi`), NodePort `30080` |
| `k8s/07-ingress.yaml` | `Ingress` | Routes `/` to `frontend:80` and `/api` to `backend:8080` |

Apply the application stack:

```bash
kubectl apply -f k8s/
```

### 3. Q1 Verification Steps

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering

# Verify health, menu retrieval, demo order creation, and MySQL persistence
curl -s http://localhost:30080/health
curl -s http://localhost:30080/api/menu
curl -s -X POST http://localhost:30080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl -s http://localhost:30080/api/orders

# Verify MySQL PVC persistence across Pod deletion
kubectl delete pod -l app=mysql -n food-ordering
kubectl wait --for=condition=Ready pod -l app=mysql -n food-ordering --timeout=120s
curl -s http://localhost:30080/api/orders
```

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### 1. Deploy Monitoring Stack

```bash
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

- `prometheus/prometheus.yml` (also mounted via `ConfigMap/prometheus-config` in `k8s/monitoring/02-prometheus.yaml`) scrapes:
  - `food-ordering-spring` at `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`
  - `kube-state-metrics` at `kube-state-metrics.monitoring.svc.cluster.local:8080`
- Backend `application.properties` enables `management.endpoints.web.exposure.include=health,info,prometheus` and `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so `http_server_requests_seconds_bucket` is emitted for histogram quantile queries.

### 2. PromQL Queries & Explanations

1. **HTTP Request Rate (`req/s`)**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second rate of HTTP requests handled by the Spring Boot backend across all endpoints and status codes averaged over a 5-minute sliding window. Observed value during testing: `0.684 req/s`.

2. **95th Percentile HTTP Response Latency (`seconds`)**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates request duration histogram buckets (`le`) over 5 minutes and computes the 95th percentile response time (95% of requests complete faster than this threshold). Observed value during controlled latency test: `1.403 s`.

3. **HTTP 5xx Response Rate (`req/s`)**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side HTTP 5xx errors (`status` matching `500`–`599`) over a 5-minute window. Observed value after error simulation (`/api/simulate-error`): `0.036 req/s`.

4. **Backend Pod Readiness (`kube-state-metrics`)**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Reports the number of backend Pods in the `food-ordering` Namespace currently passing readiness probes (`1`).

### 3. Grafana Dashboard & Alert Rule

- **Dashboard JSON:** [`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json) (**Food Ordering Application Performance**, auto-provisioned into Grafana).
  - Panel 1: *HTTP Request Rate Over Time* (Time series)
  - Panel 2: *95th Percentile HTTP Response Latency* (Time series with `1s` red threshold line)
  - Panel 3: *HTTP 5xx Response Rate* (Time series)
  - Panel 4: *Backend Pod Readiness* (Stat panel backed by `kube-state-metrics`)
- **Alert Rule:** [`grafana/alert-rules.yaml`](grafana/alert-rules.yaml) (**High p95 HTTP Response Latency (> 1s)**)
  - **Evaluation Interval:** `30s` | **Pending Period (`for`):** `2m` (2 consecutive minutes)
  - **Query A (p95 latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - **Query B (minimum traffic):** `sum(rate(http_server_requests_seconds_count[2m]))`
  - **Condition C:** `$A > 1 && $B > 0.05`
  - **Avoiding False Alerts on Zero Traffic:** Requiring `$B > 0.05` ensures the alert only triggers when meaningful traffic is present, and `noDataState: OK` prevents `NaN` results from `histogram_quantile` during idle periods from raising false alarms.
  - **Controlled Test:** Sending requests to `/api/menu?delayMs=1400` for >2 minutes caused p95 latency to reach `1.40s` and transitioned the Grafana alert rule to `Alerting`.

---

## Verification Evidence & Screenshots

Full CLI outputs and test results from the live cluster are recorded in [`docs/verification-evidence.md`](docs/verification-evidence.md).

- **Frontend UI & Demo Order:** [`screenshots/01-frontend-ui.png`](screenshots/01-frontend-ui.png)
- **Prometheus Targets (`UP`):** [`screenshots/02-prometheus-targets.png`](screenshots/02-prometheus-targets.png)
- **PromQL Query 1 (Request Rate):** [`screenshots/03-promql-query1-rate.png`](screenshots/03-promql-query1-rate.png)
- **PromQL Query 2 (p95 Latency):** [`screenshots/04-promql-query2-p95.png`](screenshots/04-promql-query2-p95.png)
- **PromQL Query 3 (HTTP 5xx Rate):** [`screenshots/05-promql-query3-5xx.png`](screenshots/05-promql-query3-5xx.png)
- **Grafana Alert Rule:** [`screenshots/06-grafana-alert-rule.jpg`](screenshots/06-grafana-alert-rule.jpg)
- **Grafana Dashboards:** [`screenshots/07-grafana-dashboards.png`](screenshots/07-grafana-dashboards.png)

