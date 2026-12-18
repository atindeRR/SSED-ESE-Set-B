# Deployment and Monitoring of an Online Food Ordering System

**Examination:** SSED (AI316B) End Semester Examination — Set B  
**Student Name:** Abik Thakur  
**Registration Number:** 202401100400010  
**University Roll Number:** 2400291530010  
**Forked Repository:** https://github.com/abikthakur/SSED-ESE-Set-B  
**Instructor Repository:** https://github.com/atindeRR/SSED-ESE-Set-B  
**Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/140

---

## 1. Project Overview & Objectives

This project containerizes, deploys, and monitors the supplied **Online Food Ordering System** (**Campus Eats**) on Kubernetes (Minikube) using Docker, Spring Boot Actuator, Micrometer, Prometheus, `kube-state-metrics`, and Grafana.

### Objectives
1. **Q1 — Containerization & Kubernetes Deployment (50 Marks):**
   - Build optimized multi-stage Docker images for the Angular 18 frontend and Spring Boot 3.3.5 backend and push them to Docker Hub.
   - Deploy the fullstack stack (Frontend, Backend, MySQL 8.0) on Minikube in the `food-ordering` Namespace with ConfigMap, Secret, PersistentVolumeClaim, ClusterIP/NodePort Services, CPU/memory requests & limits, and `/health` probes.
   - Verify end-to-end UI, `/api/menu`, `/api/orders`, `/health`, and MySQL connectivity.
2. **Q2 — Performance Monitoring, Dashboarding & Alerting (50 Marks):**
   - Expose Micrometer Prometheus metrics and HTTP request duration histograms at `/actuator/prometheus`.
   - Deploy Prometheus and `kube-state-metrics` in `food-ordering-monitoring` to scrape the backend Service and Kubernetes Pod readiness.
   - Execute and interpret PromQL queries for HTTP request rate, P95 latency, and HTTP 5xx error rate.
   - Provision the **Food Ordering Application Performance** Grafana dashboard and the **Food Ordering High API Latency** alert rule (`P95 > 1s` for `2m` with minimum-traffic guard), and demonstrate alert evaluation.

---

## 2. System Architecture

```text
+-----------------------------------------------------------------------------+
|                           Minikube Kubernetes Cluster                       |
|                                                                             |
|  Namespace: food-ordering                                                   |
|  +---------------------------+        +----------------------------------+  |
|  | Frontend Pod (Nginx 1.27) | /api/* | Backend Pod (Spring Boot 3.3.5)  |  |
|  | Angular 18 Production UI  |------->| :8080  /api/menu, /api/orders,   |  |
|  | Service: NodePort :30180  |        |        /health, /actuator/prom   |  |
|  +---------------------------+        +----------------+-----------------+  |
|               ^                                        | JDBC (:3306)       |
|               |                                        v                    |
|     Browser / Port-Forward                  +---------------------+         |
|     http://localhost:8081                   | MySQL 8.0 Pod       |         |
|                                             | Service: ClusterIP  |         |
|                                             | PVC: mysql-pvc 1Gi  |         |
|                                             +---------------------+         |
|                                                                             |
|  Namespace: food-ordering-monitoring                                        |
|  +-----------------------------+      +----------------------------------+  |
|  | Prometheus (:9090)          |<-----| Grafana (:3000)                  |  |
|  | Scrapes:                    |      | Dashboard: Food Ordering App     |  |
|  | - backend.food-ordering:8080|      |   Performance (4 panels)         |  |
|  | - kube-state-metrics:8080   |      | Alert: Food Ordering High API    |  |
|  +-----------------------------+      |   Latency (P95 > 1s for 2m)      |  |
|                                       +----------------------------------+  |
+-----------------------------------------------------------------------------+
```

### Technology Stack
| Layer | Technology |
|---|---|
| Frontend | Angular 18.2 (`food-ui`), Nginx 1.27-alpine reverse proxy |
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring JDBC, Spring Boot Actuator, Micrometer Prometheus |
| Database | MySQL 8.0 with Kubernetes PersistentVolumeClaim (`1Gi`) |
| Containerization | Docker Desktop 29.8.1 (multi-stage builds), Docker Hub (`abik123`) |
| Orchestration | Kubernetes v1.37.0 on Minikube v1.39.0 (Docker driver) |
| Monitoring | Prometheus v2.54.1, `kube-state-metrics` v2.13.0, Grafana v11.2.2 |

---

## 3. Prerequisites & Repository Setup

- Git, Docker Desktop, `kubectl`, Minikube, Java 17 / Maven (optional for local builds), Node.js 22 (optional for local builds).

```powershell
git clone https://github.com/abikthakur/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
git remote add upstream https://github.com/atindeRR/SSED-ESE-Set-B.git
git remote -v
```

---

## 4. Q1 Part A — Docker Containerization & Push

### Dockerfiles
- **Frontend ([frontend/Dockerfile](frontend/Dockerfile)):** Multi-stage build using `node:22-alpine` (`npm ci` + `npm run build`) -> `nginx:1.27-alpine` serving `/usr/share/nginx/html` with [frontend/nginx.conf](frontend/nginx.conf) reverse-proxying `/api/`, `/health`, and `/actuator/` to `http://backend:8080`.
- **Backend ([backend/Dockerfile](backend/Dockerfile)):** Multi-stage build using `maven:3.9.9-eclipse-temurin-17-alpine` (`mvn -B clean package -DskipTests`) -> `eclipse-temurin:17-jre-alpine` running as non-root `appuser` on port `8080`.

### Build & Push Commands
```powershell
docker build -t abik123/food-ordering-frontend:v1 ./frontend
docker build -t abik123/food-ordering-backend:v1 ./backend

docker push abik123/food-ordering-frontend:v1
docker push abik123/food-ordering-backend:v1
```

### Published Docker Hub Images
- **Frontend Image:** `abik123/food-ordering-frontend:v1` — https://hub.docker.com/r/abik123/food-ordering-frontend
- **Backend Image:** `abik123/food-ordering-backend:v1` — https://hub.docker.com/r/abik123/food-ordering-backend
- **Docker Hub Profile:** https://hub.docker.com/u/abik123

---

## 5. Q1 Part B — Kubernetes Deployment (Minikube)

### Minikube Setup
```powershell
minikube start --driver=docker
kubectl config current-context
```

### Manifests (`k8s/`)
| File | Resource | Purpose |
|---|---|---|
| [k8s/00-namespace.yaml](k8s/00-namespace.yaml) | Namespace | Creates `food-ordering` namespace |
| [k8s/01-configmap.yaml](k8s/01-configmap.yaml) | ConfigMap | Non-sensitive config (`DB_HOST=mysql`, `DB_PORT=3306`, `DB_NAME=food`, `SERVER_PORT=8080`, `MYSQL_DATABASE=food`) |
| [k8s/02-secret.example.yaml](k8s/02-secret.example.yaml) | Secret (template) | Template for `mysql-credentials` (actual credentials are never committed) |
| [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) | PersistentVolumeClaim | Requests `1Gi` RWO storage (`mysql-pvc`) using Minikube `standard` StorageClass |
| [k8s/04-database.yaml](k8s/04-database.yaml) | Deployment & ClusterIP Service | MySQL 8.0 mounted at `/var/lib/mysql`, internal-only ClusterIP on `3306` |
| [k8s/05-backend.yaml](k8s/05-backend.yaml) | Deployment & ClusterIP Service | Spring Boot backend (`200m`/`256Mi` req, `500m`/`512Mi` limit), `/health` startup/readiness/liveness probes, ClusterIP `:8080` |
| [k8s/06-frontend.yaml](k8s/06-frontend.yaml) | Deployment & NodePort Service | Angular/Nginx frontend (`50m`/`64Mi` req, `200m`/`192Mi` limit), NodePort `30180` |
| [k8s/07-ingress.yaml](k8s/07-ingress.yaml) | Ingress | Standard Ingress resource routing `/` to `frontend:80` |

### Deploy Commands
```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml

kubectl create secret generic mysql-credentials -n food-ordering `
  --from-literal=MYSQL_USER=food `
  --from-literal=MYSQL_PASSWORD=<your-password> `
  --from-literal=MYSQL_ROOT_PASSWORD=<your-root-password>

kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

### Design Highlights
- **ConfigMap & Secret:** Non-sensitive host/port/database settings live in `food-ordering-config`; database credentials live in `mysql-credentials` and are excluded from Git.
- **MySQL Persistence:** `mysql-pvc` binds dynamically to Minikube's `standard` StorageClass (`1Gi`, `ReadWriteOnce`) and mounts at `/var/lib/mysql`.
- **Service Connectivity:** Backend connects to `mysql:3306` via Kubernetes DNS (`mysql.food-ordering.svc.cluster.local`); MySQL is ClusterIP-only (not exposed publicly). Frontend Nginx proxies `/api/`, `/health`, and `/actuator/` to `backend:8080`, so the browser never resolves internal cluster DNS.
- **Health Probes & Resources:** Backend configures `startupProbe` (up to 120s), `readinessProbe`, and `livenessProbe` on `GET /health` port `8080`, plus realistic CPU/memory requests and limits.

---

## 6. Application URLs & Verification

> **Local-only Access Note:** Because Minikube runs with the Docker driver on Windows, services are accessed locally via `kubectl port-forward` (or `minikube service frontend -n food-ordering --url`).

### Port-Forward Commands
```powershell
# Frontend & proxied Backend API
kubectl port-forward -n food-ordering svc/frontend 8081:80

# Prometheus UI
kubectl port-forward -n food-ordering-monitoring svc/prometheus 9090:9090

# Grafana UI (admin / admin)
kubectl port-forward -n food-ordering-monitoring svc/grafana 3000:3000
```

| Service | Local URL | NodePort (Cluster) |
|---|---|---|
| Online Food Ordering Frontend | http://localhost:8081 | `30180` |
| Backend Health Endpoint | http://localhost:8081/health | ClusterIP `:8080` |
| Backend Menu API | http://localhost:8081/api/menu | ClusterIP `:8080` |
| Backend Orders API | http://localhost:8081/api/orders | ClusterIP `:8080` |
| Backend Prometheus Metrics | http://localhost:8081/actuator/prometheus | ClusterIP `:8080` |
| Prometheus UI | http://localhost:9090 | `30190` |
| Grafana UI | http://localhost:3000 | `30130` |

### Endpoint Verification
```powershell
Invoke-RestMethod http://localhost:8081/health
Invoke-RestMethod http://localhost:8081/api/menu
Invoke-RestMethod http://localhost:8081/api/orders -Method Post -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

---

## 7. Q2 Part A — Spring Boot Metrics & Prometheus

- `backend/pom.xml` includes `spring-boot-starter-actuator` and `micrometer-registry-prometheus`.
- `backend/src/main/resources/application.properties` exposes `health,info,prometheus` and enables `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.

### Deploy Prometheus & `kube-state-metrics`
```powershell
kubectl apply -f monitoring/prometheus-config.yaml
kubectl apply -f monitoring/kube-state-metrics.yaml
kubectl apply -f monitoring/prometheus-deployment.yaml
kubectl apply -f monitoring/prometheus-service.yaml
```

Prometheus scrapes:
- `food-ordering-backend`: `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (10s interval)
- `kube-state-metrics`: `http://kube-state-metrics.food-ordering-monitoring.svc.cluster.local:8080/metrics` (15s interval)

### Mandatory PromQL Queries (see [monitoring/promql-queries.md](monitoring/promql-queries.md))

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total HTTP requests per second across all endpoints over a 5-minute window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Estimates the response duration (in seconds) within which 95% of HTTP requests complete.

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures server error responses (`5xx`) per second. When no `5xx` responses have occurred since startup, Micrometer does not emit a `status="5.."` series, so Prometheus returns an empty query result.

---

## 8. Q2 Part B — Grafana Dashboard

### Deploy Grafana
```powershell
kubectl apply -f monitoring/grafana-datasource.yaml
kubectl create configmap grafana-dashboard-json -n food-ordering-monitoring `
  --from-file=food-ordering-performance.json=monitoring/grafana-dashboard.json `
  --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f monitoring/grafana-alert.yaml
kubectl apply -f monitoring/grafana-deployment.yaml
kubectl apply -f monitoring/grafana-service.yaml
```

### Dashboard: `Food Ordering Application Performance` ([monitoring/grafana-dashboard.json](monitoring/grafana-dashboard.json))
1. **HTTP Request Rate** (Time series, unit: `req/s`) — `sum(rate(http_server_requests_seconds_count[5m]))`
2. **95th Percentile HTTP Response Latency** (Time series, unit: `s`, threshold line at `1s`) — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
3. **HTTP 5xx Response Rate** (Time series, unit: `Errors/s`) — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or (up{job="food-ordering-backend"} * 0)` (falls back to `0` only when the backend scrape target is `up`)
4. **Backend Pod Readiness** (Time series, unit: `short`) — `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`

---

## 9. Q2 Part C — Grafana Alerting

### Alert Rule: `Food Ordering High API Latency` ([monitoring/grafana-alert.yaml](monitoring/grafana-alert.yaml))
- **Query A (P95 Latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
- **Query B (Request Rate):** `sum(rate(http_server_requests_seconds_count[5m]))`
- **Condition C (Math):** `$A > 1 && $B > 0.05`
  - **Minimum-traffic guard (`$B > 0.05`):** Requires at least `0.05 req/s` (3 requests/minute) so sparse or idle traffic does not cause false-positive latency alerts.
- **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Evaluation Interval:** `30s`
- **No Data / Error Handling:** `noDataState: OK`, `execErrState: Error`

### Alert Demonstration
To demonstrate the alert lifecycle without altering production application behavior, a temporary **Simulation Test** rule (`Food Ordering High API Latency (Simulation Test - Threshold 0.005s)`) was evaluated against live traffic (`P95 ~0.009s > 0.005s`, `rate ~0.38 req/s > 0.05 req/s`), genuinely transitioning to `Pending` in Grafana Alerting (captured in `evidence/35-grafana-alert-demonstration.png`), and then removed so only the required `Food Ordering High API Latency` (`> 1s` for `2m`) rule remains.

---

## 10. Troubleshooting Commands

```powershell
kubectl get pods -n food-ordering -o wide
kubectl get pods -n food-ordering-monitoring -o wide
kubectl logs deployment/backend -n food-ordering --tail=50
kubectl describe pod -l app=backend -n food-ordering
kubectl get pvc -n food-ordering
kubectl get events -n food-ordering --sort-by=.lastTimestamp
```

---

## 11. Known Limitations

1. **Cluster-Local URLs:** On Windows with Minikube Docker driver, NodePort and Ingress endpoints require `kubectl port-forward` (or `minikube tunnel`) to reach from the host browser.
2. **Existing Cluster Namespaces:** NodePort `30180` (frontend), `30190` (Prometheus), and `30130` (Grafana) and namespace `food-ordering-monitoring` were chosen to avoid conflicts with pre-existing `bookstore` and `monitoring` namespaces on the host Minikube cluster.
3. **Starter App Persistence:** The supplied `MenuController` serves an in-memory menu list and generates demo order IDs; MySQL is provisioned, bound with `mysql-pvc`, and connected via Spring JDBC configuration (`MYSQL_DATABASE=food`).

---

## 12. Verification Checklist & Evidence (`evidence/`)

- [x] `01-environment-verification.png` — CLI & environment versions
- [x] `02-frontend-dockerfile.png` & `03-frontend-docker-build.png` — Angular multi-stage Dockerfile & build
- [x] `04-backend-dockerfile.png` & `05-backend-docker-build.png` — Spring Boot multi-stage Dockerfile & build
- [x] `06-docker-images.png`, `07-docker-hub-push.png`, `08-docker-hub-repositories.png` — Docker images & Docker Hub push
- [x] `09-kubernetes-nodes.png` through `15-mysql-pvc-bound.png` — Minikube nodes, namespace, pods, deployments, services, ConfigMap/Secret, bound PVC
- [x] `16-backend-health.png` through `22-actuator-prometheus.png` — Frontend UI, menu, demo orders, `/health`, `/api/menu`, `/actuator/prometheus`
- [x] `23-prometheus-target-up.png` through `26-promql-server-errors.png` — Prometheus targets UP & all 3 PromQL queries
- [x] `27-grafana-data-source.png` through `35-grafana-alert-demonstration.png` — Grafana datasource, 4-panel dashboard, alert rule config, evaluation & simulation demonstration
- [x] `36-github-repository.png` through `39-github-pr-description.png` — Forked repository, commit history, and Pull Request #140 (`https://github.com/atindeRR/SSED-ESE-Set-B/pull/140`)
