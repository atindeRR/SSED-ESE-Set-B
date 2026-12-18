# SET B — SSED ESE (AI316B): Online Food Ordering System

**Task:** Deployment and Monitoring of an Online Food Ordering System (Kubernetes)  
**Stack:** Angular frontend + Spring Boot backend + MySQL + Prometheus + Grafana

> Fill in before submission:
> - **Name:** Nikhil Singh
> - **University Roll No:** 202401100400128
> - **GitHub (fork):** https://github.com/Nikhilsingh7130/SSED-ESE-Set-B
> - **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/142
> - **Docker Hub:** nikhil7130

---

## Repository Structure

```text
.
+-- backend/                         # Spring Boot API (Dockerfile + source)
+-- frontend/                        # Angular UI (Dockerfile + nginx.conf + source)
+-- k8s/                             # Kubernetes manifests (app + monitoring)
+-- prometheus/prometheus.yml        # Prometheus scrape config
+-- grafana-dashboard.json           # Grafana dashboard export (Q2)
+-- prometheus/grafana-alert-rule.yaml # Grafana alert rule (Q2)
+-- docker-compose.yml               # Local smoke test
+-- README.md
```

## Application Endpoints

- Frontend: `/`
- Backend menu: `/api/menu`
- Backend order: `POST /api/orders`
- Health: `/health`
- Prometheus metrics: `/actuator/prometheus`

---

## Q1 — Containerization & Kubernetes Deployment

### Prerequisites

- Docker Desktop / Docker Engine
- `kubectl`
- Minikube or Kind (or any Kubernetes cluster)
- Docker Hub account (or any accessible registry)

### 1) Build & push images

```bash
# Login
docker login

# Backend
docker build -t nikhil7130/food-backend:1.0 ./backend
docker push nikhil7130/food-backend:1.0

# Frontend
docker build -t nikhil7130/food-frontend:1.0 ./frontend
docker push nikhil7130/food-frontend:1.0
```

Update the image names in:
- `k8s/05-backend.yaml`  (`image: nikhil7130/food-backend:1.0`)
- `k8s/06-frontend.yaml` (`image: nikhil7130/food-frontend:1.0`)

### 2) Start cluster (Minikube example)

```bash
minikube start
minikube addons enable ingress   # optional, for Ingress
```

For Kind, load images or use a public registry (pushed images recommended).

### 3) Deploy to Kubernetes

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

Or apply all at once:

```bash
kubectl apply -f k8s/
```

### 4) Verify deployment

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
kubectl describe pod -n food-ordering -l app=backend
```

Expected:
- `mysql`, `backend`, `frontend` pods are `Running` and `READY 1/1`
- `mysql-pvc` is `Bound` (when dynamic provisioning is available)
- `backend` and `mysql` services are `ClusterIP`; `frontend` is `NodePort`

### 5) Access the application

**Option A — NodePort (works everywhere):**
```bash
minikube service frontend -n food-ordering --url
# or
kubectl port-forward svc/frontend -n food-ordering 8081:80
# open http://localhost:8081
```

**Option B — Ingress (when ingress controller is enabled):**
```bash
# get minikube IP and map host
minikube ip
# add to hosts file: <MINIKUBE_IP> food-ordering.local
# open http://food-ordering.local
```

**Option C — direct port-forward to backend (for API testing):**
```bash
kubectl port-forward svc/backend -n food-ordering 8080:8080
curl http://localhost:8080/health
curl http://localhost:8080/api/menu
curl -X POST http://localhost:8080/api/orders -H "Content-Type: application/json" -d "{\"items\":[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]}"
curl http://localhost:8080/actuator/prometheus | head
```

### 6) Q1 verification checklist (evidence to capture)

- `kubectl get pods -n food-ordering` (all Running/Ready)
- `kubectl get svc -n food-ordering`
- `kubectl get pvc -n food-ordering` (Bound)
- Browser screenshot of Campus Eats menu loaded
- Order placement screenshot / curl response showing `Demo order received` + `orderId`
- Docker Hub image pages/tags

---

## Q2 — Monitoring, Dashboarding & Alerting

### 1) Confirm metrics endpoint

The Spring Boot backend already includes:
- `spring-boot-starter-actuator`
- `micrometer-registry-prometheus`
- `management.endpoints.web.exposure.include=health,info,prometheus`

Verify:
```bash
kubectl port-forward svc/backend -n food-ordering 8080:8080
curl http://localhost:8080/actuator/prometheus
```

### 2) Deploy Prometheus & Grafana (manual, in-cluster)

```bash
kubectl apply -f k8s/08-monitoring-prometheus.yaml
kubectl apply -f k8s/09-monitoring-grafana.yaml
kubectl get pods -n monitoring
```

Access:
```bash
# Prometheus
kubectl port-forward svc/prometheus -n monitoring 9090:9090
# open http://localhost:9090

# Grafana (admin / admin)
kubectl port-forward svc/grafana -n monitoring 3000:3000
# open http://localhost:3000
```

> Alternative (accepted): install `kube-prometheus-stack` via Helm and apply the same scrape config / ServiceMonitor concept. Document the approach used.

### 3) Prometheus scrape config

See `prometheus/prometheus.yml`. Key points:
- Job: `food-ordering-backend`
- Target: `backend.food-ordering.svc.cluster.local:8080` (Kubernetes Service DNS, in `food-ordering` namespace)
- Metrics path: `/actuator/prometheus`

Verify target is UP:
- Prometheus UI ? **Status > Targets** ? `food-ordering-backend` should be `UP`.

### 4) PromQL queries (run in Prometheus UI)

**Query 1 — HTTP request rate (requests/sec over last 5m):**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
*Explanation:* `http_server_requests_seconds_count` is Micrometer's counter of HTTP requests. `rate(...[5m])` gives per-second increase over a 5-minute window; `sum(...)` aggregates across instances/endpoints.

**Query 2 — 95th percentile HTTP response latency:**
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```
*Explanation:* Micrometer exposes latency buckets (`_bucket`) with `le` labels. We take per-second bucket rates, sum by `le`, then compute the 0.95 quantile (p95) in seconds.

**Query 3 — HTTP 5xx response rate:**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
*Explanation:* Filters request counter samples to HTTP 5xx status codes and computes the per-second error rate. A value near 0 means no server errors.

> If your Micrometer version exposes different metric names, use the equivalent metrics shown in `/actuator/prometheus` and document the change.

### 5) Grafana dashboard

1. Open Grafana ? Connections/Data sources ? confirm Prometheus (`http://prometheus.monitoring.svc.cluster.local:9090`).
2. Dashboards ? Import ? upload `grafana-dashboard.json`.
3. Select the Prometheus datasource when prompted.

Dashboard: **Food Ordering Application Performance**  
Panels:
- **HTTP Request Rate Over Time** — `sum(rate(http_server_requests_seconds_count[5m]))` (Time series)
- **95th Percentile HTTP Response Latency** — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` (Time series, unit: seconds)
- **HTTP 5xx Response Rate** — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` (Time series)
- **Backend Pod Availability / Readiness** — `kube_pod_container_status_ready{namespace="food-ordering", pod=~"backend.*", condition="true"}` (Stat)

> Note: Panel 4 requires `kube-state-metrics`. If not installed, keep the panel and document the missing exporter (per examiner notes) or replace with `up{job="food-ordering-backend"}`.

### 6) Alert rule (Grafana)

Create an alert rule in Grafana (Alerting ? Alert rules ? New alert rule):

- **Name:** `Food Ordering High P95 Latency`
- **Query (A):**
  ```promql
  histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) and sum(rate(http_server_requests_seconds_count[5m])) > 0
  ```
- **Condition:** IS ABOVE `1` (1 second)
- **Evaluation interval:** `1m` (or 30s)
- **For / Pending period:** `2m` (fire only after 2 consecutive minutes)
- **No data state:** `OK` (prevents false alerts when there is no traffic)
- **Error state:** `OK` (optional, avoids noise during scrape gaps)

**Minimum-traffic / no-false-alert note:** the query includes `and sum(rate(http_server_requests_seconds_count[5m])) > 0`, so it returns no data when there are no requests. Combined with `noDataState: OK`, the alert does not fire on idle periods.

A provisioning reference is provided in `prometheus/grafana-alert-rule.yaml`.

**Demonstration tip (controlled test):** generate load and/or add a temporary slow endpoint, then watch the alert go Pending ? Firing:
```bash
# generate traffic
for i in {1..200}; do curl -s http://localhost:8080/api/menu > /dev/null; done
```

### 7) Q2 verification checklist (evidence to capture)

- Screenshot of `/actuator/prometheus` output
- Prometheus **Targets** page showing `food-ordering-backend` = UP
- Screenshots of the 3 PromQL queries executed with output/graphs
- Grafana dashboard screenshot showing all 4 panels with data
- Alert rule configuration screenshot (name, condition, for=2m, evaluation interval)
- Alert evaluation status screenshot (Normal/Pending/Firing as demonstrated)

---

## Local Docker Compose (optional smoke test)

```bash
cp .env.example .env
docker compose up --build
# Frontend: http://localhost:8081
# Backend:  http://localhost:8080/api/menu
# Metrics:  http://localhost:8080/actuator/prometheus
```

---

## Notes / Design Decisions

- Backend MySQL connection is configured via environment variables (`SPRING_DATASOURCE_URL/USERNAME/PASSWORD`) sourced from Kubernetes ConfigMap/Secret.
- Backend uses Kubernetes Service DNS (`mysql.food-ordering.svc.cluster.local`) to reach MySQL.
- Liveness/readiness probes use `GET /health` on the backend (as required).
- Frontend is exposed via NodePort (`30080`) and Ingress (`food-ordering.local`).
- MySQL data is persisted via PVC `mysql-pvc` (default StorageClass).
- Prometheus scrapes the backend service inside the `food-ordering` namespace.
- Grafana dashboard and alert rule are exported/provided as files for reproducibility.
