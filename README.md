# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED ESE Set B)

**Student:** Anjali Gurjar  
**Roll Number:** 202401100400036  
**Course:** SSED (AI316B) — End Semester Examination (Set B)  
**Docker Hub Images:**
- Frontend: `anjaligurjar/food-ordering-frontend:latest` ([Docker Hub](https://hub.docker.com/r/anjaligurjar/food-ordering-frontend))
- Backend: `anjaligurjar/food-ordering-backend:latest` ([Docker Hub](https://hub.docker.com/r/anjaligurjar/food-ordering-backend))

---

## 1. Project Overview

This project containerizes, deploys, monitors, and alerts on a three-tier **Online Food Ordering System ("Campus Eats")** using Docker, Kubernetes (Minikube), Prometheus, and Grafana:

- **Q1 (Containerization & Kubernetes Deployment):** Multi-stage Docker builds for Angular 18 + Nginx and Java 17 Spring Boot, pushed to Docker Hub and deployed in the `food-ordering` Kubernetes namespace with ConfigMaps, Secrets, PersistentVolumeClaim-backed MySQL storage, initContainer database readiness gating, resource requests/limits, liveness/readiness probes, NodePort, and Ingress.
- **Q2 (Performance Monitoring, Dashboarding & Alerting):** Spring Boot Actuator + Micrometer Prometheus histogram metrics (`/actuator/prometheus`), cross-namespace Prometheus scraping of `backend.food-ordering.svc.cluster.local:8080`, `kube-state-metrics` Pod readiness telemetry, a 4-panel Grafana dashboard (**Food Ordering Application Performance**), and a latency alert rule (**High HTTP Response Latency**) verified under controlled latency traffic.

---

## 2. Architecture

See the full diagram document at [`docs/architecture/architecture.md`](docs/architecture/architecture.md).

### Application Request Flow (`food-ordering` Namespace)

```text
Angular Frontend
       |
       v
Nginx Container (Service: frontend, NodePort 30088 / Ingress :80)
       |  (/api/* -> http://backend:8080/api/*)
       v
Backend Spring Boot Service (Service: backend, ClusterIP :8080)
       |  (Service DNS: mysql:3306, Credentials via Secret & ConfigMap)
       v
MySQL Database (Service: mysql, ClusterIP :3306)
       |
       v
Persistent Volume (PVC: mysql-pvc, 1Gi ReadWriteOnce)
```

### Monitoring & Alerting Flow (`monitoring` Namespace)

```text
Spring Boot Actuator (/actuator/prometheus) + kube-state-metrics (:8080/metrics)
       |
       v  (15s scrape interval across Kubernetes DNS)
Prometheus (Namespace: monitoring, Service: prometheus, NodePort 30090)
       |
       v  (PromQL Datasource)
Grafana (Namespace: monitoring, Service: grafana, NodePort 30300)
       |
       v
Dashboard ("Food Ordering Application Performance") & Alerting ("High HTTP Response Latency")
```

---

## 3. Technologies Used

| Layer | Technology |
|---|---|
| **Frontend** | Angular 18 (`@angular-devkit/build-angular:application`), Nginx 1.27 Alpine |
| **Backend** | Java 17, Spring Boot 3.3.5, Spring Web, Spring JDBC, Spring Boot Actuator |
| **Database** | MySQL 8.0 (`mysql:8.0`) with Kubernetes PVC persistence |
| **Containerization** | Docker (Multi-stage Dockerfiles), Docker Compose |
| **Orchestration** | Kubernetes (`v1.34.1` client / Minikube `v1.39.0`) |
| **Metrics & Monitoring** | Micrometer Prometheus Registry, Prometheus `v2.54.1`, `kube-state-metrics v2.13.0` |
| **Visualization & Alerting** | Grafana `v11.2.2` (Unified Alerting) |

---

## 4. Prerequisites

- Docker Desktop / Docker Engine (`>= 24.x`) and Docker Compose v2
- `kubectl` CLI and a local Kubernetes cluster (Minikube or Kind) with a default `StorageClass`
- Docker Hub account (`docker login`) for pushing/pulling registry images

---

## 5. Repository Structure

```text
SSED-ESE-Set-B/
├── .env.example
├── docker-compose.yml
├── README.md
├── backend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java
│       └── resources/
│           └── application.properties
├── frontend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── angular.json
│   ├── package.json
│   └── src/
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   ├── 07-ingress.yaml
│   └── monitoring/
│       ├── 00-monitoring-namespace.yaml
│       ├── 01-kube-state-metrics.yaml
│       ├── 02-prometheus.yaml
│       └── 03-grafana.yaml
├── prometheus/
│   ├── prometheus.yml
│   ├── grafana-dashboard.json
│   └── grafana-alert-rule.json
└── docs/
    ├── architecture/
    │   └── architecture.md
    └── screenshots/
        ├── cli-verification-outputs.md
        ├── 06-frontend-menu.png
        ├── 08-frontend-order-success.png
        ├── 11-prometheus-targets.png
        ├── 12a-promql-request-rate.png
        ├── 12b-promql-p95-latency.png
        ├── 12c-promql-5xx-rate.png
        ├── 13-grafana-datasource.png
        ├── 14-grafana-dashboard.png
        ├── 15-grafana-alert-rule.png
        └── 16-grafana-alert-status.png
```

---

## 6. Docker Build Commands

Both Dockerfiles use optimized multi-stage builds (Maven + JDK 17 -> Eclipse Temurin JRE 17 Alpine for backend; Node 20 Alpine -> Nginx 1.27 Alpine for frontend).

```bash
# Build Backend Image
docker build -t anjaligurjar/food-ordering-backend:latest ./backend

# Build Frontend Image
docker build -t anjaligurjar/food-ordering-frontend:latest ./frontend

# Verify Built Images
docker images anjaligurjar/food-ordering-*
```

---

## 7. Docker Hub Push Commands

```bash
docker login
docker push anjaligurjar/food-ordering-backend:latest
docker push anjaligurjar/food-ordering-frontend:latest
```

---

## 8. Kubernetes Deployment Commands

### Deploy Application (`food-ordering` Namespace)

```bash
kubectl apply -f k8s/
```

### Deploy Monitoring Stack (`monitoring` Namespace)

```bash
kubectl apply -f k8s/monitoring/
```

### Run Locally with Docker Compose (Alternative)

```bash
cp .env.example .env
docker compose up -d --build
# Frontend: http://localhost:8081
# Backend:  http://localhost:8082/health
```

---

## 9. Kubernetes Verification Commands

```bash
kubectl get namespaces
kubectl get pods -n food-ordering
kubectl get deployments -n food-ordering
kubectl get services -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
kubectl get pods,svc -n monitoring
```

### Verify MySQL Data Persistence Across Pod Restart

```bash
kubectl delete pod -l app=mysql -n food-ordering
kubectl rollout status deployment/mysql -n food-ordering
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -pchange-me -e "SELECT id, order_id, items_json, created_at FROM food.food_orders;"
```

---

## 10. Application Access URLs

In Minikube (with Docker driver on Windows), access NodePorts via `minikube service` or `kubectl port-forward`:

| Service | Namespace | NodePort | Port-Forward Command | Access URL |
|---|---|---|---|---|
| **Frontend (Angular + Nginx)** | `food-ordering` | `30088` | `kubectl port-forward -n food-ordering svc/frontend 4200:80` | `http://localhost:4200` (or `http://<minikube-ip>:30088`) |
| **Backend (Spring Boot API)** | `food-ordering` | ClusterIP (`8080`) | `kubectl port-forward -n food-ordering svc/backend 18080:8080` | `http://localhost:18080/health` |
| **Prometheus UI** | `monitoring` | `30090` | `kubectl port-forward -n monitoring svc/prometheus 19090:9090` | `http://localhost:19090` (or `http://<minikube-ip>:30090`) |
| **Grafana UI** (`admin`/`admin`) | `monitoring` | `30300` | `kubectl port-forward -n monitoring svc/grafana 13000:3000` | `http://localhost:13000` (or `http://<minikube-ip>:30300`) |

---

## 11. API Endpoints

| Method & Path | Description | Example Response |
|---|---|---|
| `GET /api/menu` | Retrieve demo food menu (supports optional `?delayMs=` for controlled latency testing) | `[{"id":1,"name":"Margherita Pizza","price":249},...]` |
| `POST /api/orders` | Submit a demo order and persist it to `food.food_orders` in MySQL | `{"message":"Demo order received","orderId":"FOOD-...","items":[...]}` |
| `GET /api/orders` | List persisted orders from MySQL | `[{"id":1,"order_id":"FOOD-...","items_json":"..."}]` |
| `GET /health` | Liveness & readiness probe endpoint verifying MySQL (`SELECT 1`) connectivity | `{"status":"ok","database":"up"}` |
| `GET /actuator/prometheus` | Micrometer Prometheus scrape endpoint with HTTP request histograms | `# HELP http_server_requests_seconds ...` |

---

## 12. Prometheus Setup

- `backend/pom.xml` includes `spring-boot-starter-actuator` and `micrometer-registry-prometheus`.
- `backend/src/main/resources/application.properties` enables `/actuator/prometheus` and HTTP request histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true` with SLOs `50ms,100ms,250ms,500ms,1s,2s,5s`).
- `prometheus/prometheus.yml` and `k8s/monitoring/02-prometheus.yaml` configure Prometheus to scrape:
  - `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job="food-ordering-spring"`)
  - `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (`job="kube-state-metrics"`)

---

## 13. PromQL Queries with Explanations

### Query 1 — HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

- **Explanation:** Computes the per-second rate of increase of `http_server_requests_seconds_count` over a 5-minute sliding window for every endpoint/status label set and sums them to give the total incoming HTTP request rate (`req/s`) handled by the Spring Boot backend.

### Query 2 — 95th Percentile HTTP Response Latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

- **Explanation:** Calculates the per-second rate across all Micrometer histogram cumulative buckets over 5 minutes, aggregates them by bucket upper bound (`le`), and estimates the 95th percentile (`0.95`) response duration in seconds—meaning 95% of requests completed faster than this value.

### Query 3 — HTTP 5xx Response Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

- **Explanation:** Filters HTTP request counters to server error status codes matching regex `5..` (500–599) and computes the total 5xx error rate (`errors/s`) over 5 minutes. On Grafana Panel 3, `or vector(0)` is appended so zero-error periods plot cleanly at `0 req/s` instead of blank data.

---

## 14. Grafana Dashboard Configuration

- **Datasource:** Prometheus (`uid: prometheus-ds`, URL `http://prometheus.monitoring.svc.cluster.local:9090`), automatically provisioned via ConfigMap `grafana-datasources`.
- **Dashboard Name:** `Food Ordering Application Performance` (exported to [`prometheus/grafana-dashboard.json`](prometheus/grafana-dashboard.json)).
- **Panels:**
  1. **HTTP Request Rate Over Time** (`timeseries`, unit `reqps`) — Total request rate + per-API route breakdown.
  2. **95th Percentile HTTP Response Latency** (`timeseries`, unit `s`, red threshold at `1s`) — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`.
  3. **HTTP 5xx Response Rate** (`timeseries`, unit `reqps`) — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`.
  4. **Backend Pod Availability / Readiness** (`stat`, `READY`/`NOT READY` mapping) — `kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}` from `kube-state-metrics`.

---

## 15. Grafana Alert Configuration

- **Rule Name:** `High HTTP Response Latency` (exported to [`prometheus/grafana-alert-rule.json`](prometheus/grafana-alert-rule.json))
- **Evaluation Interval:** Every `30s`
- **Pending Period (`for`):** `2m` (triggers only when condition persists for 2 consecutive minutes)
- **Queries & Condition:**
  - **Query A (P95 Latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - **Query B (Traffic Rate):** `sum(rate(http_server_requests_seconds_count[2m]))`
  - **Expression C (Math):** `$A > 1 && $B > 0.25`
- **False-Alert Prevention:** Query `B` enforces a minimum traffic floor (`> 0.25 req/s`) and `noDataState: OK` ensures idle periods with zero requests never trigger false alerts.
- **Controlled Latency Demonstration:** Sending 196 requests to `/api/menu?delayMs=1500` over ~3.5 minutes pushed P95 latency to `~1.76s` at `~0.65 req/s`, transitioning the alert from `Normal` -> `Pending` (`08:46:10Z`) -> `Firing` (`08:48:10Z`).

---

## 16. Troubleshooting

- **Backend waiting in `Init:0/1`:** The `wait-for-mysql` initContainer waits until `mysql:3306` accepts TCP connections. Check `kubectl logs -n food-ordering deploy/mysql` if MySQL fails readiness.
- **MySQL 8 `Public Key Retrieval is not allowed`:** Ensure `SPRING_DATASOURCE_URL` in `k8s/01-configmap.yaml` retains `allowPublicKeyRetrieval=true&useSSL=false`.
- **Histogram query returns empty:** Verify `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is enabled in `backend/src/main/resources/application.properties`.
- **NodePort already allocated:** If `30088` conflicts with an existing service on your cluster, adjust `nodePort` in `k8s/06-frontend.yaml`.

---

## 17. Screenshots, Evidence & Verification Checklist

Full CLI outputs are recorded in [`docs/screenshots/cli-verification-outputs.md`](docs/screenshots/cli-verification-outputs.md).

| Evidence | File |
|---|---|
| Angular Frontend Menu | [06-frontend-menu.png](docs/screenshots/06-frontend-menu.png) |
| Demo Order Confirmation | [08-frontend-order-success.png](docs/screenshots/08-frontend-order-success.png) |
| Prometheus Targets (`UP`) | [11-prometheus-targets.png](docs/screenshots/11-prometheus-targets.png) |
| PromQL Query 1 (Request Rate) | [12a-promql-request-rate.png](docs/screenshots/12a-promql-request-rate.png) |
| PromQL Query 2 (P95 Latency) | [12b-promql-p95-latency.png](docs/screenshots/12b-promql-p95-latency.png) |
| PromQL Query 3 (5xx Rate) | [12c-promql-5xx-rate.png](docs/screenshots/12c-promql-5xx-rate.png) |
| Grafana Prometheus Datasource | [13-grafana-datasource.png](docs/screenshots/13-grafana-datasource.png) |
| Grafana Dashboard (4 Panels) | [14-grafana-dashboard.png](docs/screenshots/14-grafana-dashboard.png) |
| Grafana Alert Rule Details | [15-grafana-alert-rule.png](docs/screenshots/15-grafana-alert-rule.png) |
| Grafana Alert Status (`Firing`) | [16-grafana-alert-status.png](docs/screenshots/16-grafana-alert-status.png) |

### Requirements Verification Checklist

| Requirement | Implementation File(s) | Verification Command | Status |
|---|---|---|---|
| Multi-stage Frontend & Backend Dockerfiles | `frontend/Dockerfile`, `backend/Dockerfile` | `docker build` & `docker images` | Verified |
| Images pushed to Docker Hub | `anjaligurjar/food-ordering-{frontend,backend}:latest` | `docker push` & `docker manifest inspect` | Verified |
| `food-ordering` Namespace & Deployments | `k8s/00-namespace.yaml`, `k8s/04..06-*.yaml` | `kubectl get pods,deployments -n food-ordering` | Verified |
| ClusterIP Services, NodePort & Ingress | `k8s/04..07-*.yaml` | `kubectl get svc,ingress -n food-ordering` | Verified |
| ConfigMap, Secret & Bound MySQL PVC | `k8s/01..03-*.yaml` | `kubectl get cm,secret,pvc -n food-ordering` | Verified |
| Probes, Limits & DB Readiness Gating | `k8s/05-backend.yaml`, `MenuController.java` | `curl /health` & `kubectl describe deploy/backend` | Verified |
| App E2E & MySQL Persistence Across Restart | `MenuController.java`, `nginx.conf` | `POST /api/orders`, `kubectl delete pod -l app=mysql`, `SELECT` | Verified |
| Actuator `/actuator/prometheus` & Histograms | `backend/pom.xml`, `application.properties` | `curl /actuator/prometheus` | Verified |
| Prometheus Scraping & 3 PromQL Queries | `prometheus/prometheus.yml`, `k8s/monitoring/02-prometheus.yaml` | Prometheus `/targets` & `/api/v1/query` | Verified |
| Grafana Datasource & 4-Panel Dashboard | `k8s/monitoring/03-grafana.yaml`, `prometheus/grafana-dashboard.json` | Imported dashboard & panel screenshots | Verified |
| Grafana Latency Alert Rule (`P95 > 1s` for `2m`) | `prometheus/grafana-alert-rule.json` | Controlled 1500ms traffic -> `Firing` | Verified |
| Local Docker Compose Stack | `docker-compose.yml`, `.env.example` | `docker compose up -d` & API checks | Verified |
