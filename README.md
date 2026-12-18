# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED AI316B Set B)

Complete implementation of **Q1 (Containerization & Kubernetes Deployment)** and **Q2 (Performance Monitoring, Dashboarding & Alerting)** for the **Campus Eats** Online Food Ordering System.

---

## Repository & Registry Links

- **Forked GitHub Repository:** https://github.com/anuragprjapati09/SSED-ESE-Set-B181226
- **Upstream Repository:** https://github.com/atindeRR/SSED-ESE-Set-B
- **Backend Docker Image:** `anurag25200400/food-ordering-backend:1.0.0` (https://hub.docker.com/r/anurag25200400/food-ordering-backend)
- **Frontend Docker Image:** `anurag25200400/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/anurag25200400/food-ordering-frontend)

---

## Application & Monitoring URLs (Local Kind / NodePort)

| Service | Access URL | Kubernetes Service |
|---|---|---|
| Angular Frontend (Campus Eats) | `http://localhost:30080` | `frontend.food-ordering.svc.cluster.local:80` (NodePort `30080`) |
| Spring Boot Backend API | `http://localhost:30080/api/menu` (via Nginx proxy) | `backend.food-ordering.svc.cluster.local:8080` (ClusterIP) |
| Spring Boot Health Probe | `http://localhost:30080/actuator/health` or `/health` | `backend.food-ordering.svc.cluster.local:8080/health` |
| Prometheus Metrics Endpoint | `http://localhost:30080/actuator/prometheus` | `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` |
| Prometheus UI | `http://localhost:30090` | `prometheus.monitoring.svc.cluster.local:9090` (NodePort `30090`) |
| Grafana UI (`admin` / `admin`) | `http://localhost:30300` | `grafana.monitoring.svc.cluster.local:3000` (NodePort `30300`) |

---

## Q1: Docker Containerization & Kubernetes Deployment

### 1. Multi-Stage Dockerfiles

- **Backend ([`backend/Dockerfile`](backend/Dockerfile))**:
  - Build stage: `maven:3.9.9-eclipse-temurin-17-alpine` compiles and packages `food-api-1.0.0.jar`.
  - Runtime stage: `eclipse-temurin:17-jre-alpine` running as non-root `appuser` on port `8080`.
  - Database configuration uses environment variables (`SERVER_PORT`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
- **Frontend ([`frontend/Dockerfile`](frontend/Dockerfile))**:
  - Build stage: `node:20-alpine` runs `npm install` and `npm run build -- --configuration production`.
  - Runtime stage: `nginx:1.27-alpine` serving `/app/dist/food-ui/browser` and proxying `/api/` and `/actuator/` to `http://backend:8080`.

```bash
# Build & tag
docker build -t anurag25200400/food-ordering-backend:1.0.0 -t anurag25200400/food-ordering-backend:latest ./backend
docker build -t anurag25200400/food-ordering-frontend:1.0.0 -t anurag25200400/food-ordering-frontend:latest ./frontend

# Push to Docker Hub
docker push anurag25200400/food-ordering-backend:1.0.0
docker push anurag25200400/food-ordering-backend:latest
docker push anurag25200400/food-ordering-frontend:1.0.0
docker push anurag25200400/food-ordering-frontend:latest
```

### 2. Kubernetes Manifests (`k8s/`)

| Manifest | Resource(s) | Purpose |
|---|---|---|
| [`k8s/00-namespace.yaml`](k8s/00-namespace.yaml) | Namespace `food-ordering` | Isolates application workloads |
| [`k8s/01-configmap.yaml`](k8s/01-configmap.yaml) | ConfigMap `food-config` | `DB_HOST` (`mysql.food-ordering.svc.cluster.local`), `DB_PORT`, `DB_NAME`, `SERVER_PORT`, `SPRING_DATASOURCE_URL` |
| [`k8s/02-secret.yaml`](k8s/02-secret.yaml) | Secret `food-secrets` | `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` |
| [`k8s/03-database-pvc.yaml`](k8s/03-database-pvc.yaml) | PersistentVolumeClaim `mysql-pvc` | `1Gi` `ReadWriteOnce` storage for MySQL |
| [`k8s/04-database.yaml`](k8s/04-database.yaml) | Deployment & ClusterIP Service `mysql` | MySQL 8.0 with PVC mount & `mysqladmin ping` probes |
| [`k8s/05-backend.yaml`](k8s/05-backend.yaml) | Deployment & ClusterIP Service `backend` | Spring Boot API with resource limits, `/health` liveness & readiness probes |
| [`k8s/06-frontend.yaml`](k8s/06-frontend.yaml) | Deployment & NodePort Service `frontend` | Angular + Nginx exposed on NodePort `30080` with resource limits |
| [`k8s/07-ingress.yaml`](k8s/07-ingress.yaml) | Ingress `food-ordering-ingress` | Standard `networking.k8s.io/v1` Ingress for `food-ordering.local` |

### 3. Deploy & Verify Q1

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml

kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering

# Test menu retrieval & demo order submission
curl http://localhost:30080/api/menu
curl -X POST http://localhost:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

---

## Q2: Performance Monitoring, Dashboarding & Alerting

### 1. Monitoring Stack Manifests

- [`k8s/08-monitoring-namespace.yaml`](k8s/08-monitoring-namespace.yaml): Namespace `monitoring`.
- [`k8s/09-prometheus.yaml`](k8s/09-prometheus.yaml) & [`prometheus/prometheus.yml`](prometheus/prometheus.yml): Scrapes `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080`.
- [`k8s/10-kube-state-metrics.yaml`](k8s/10-kube-state-metrics.yaml): Exposes Pod readiness (`kube_pod_status_ready`) for the backend Deployment.
- [`k8s/11-grafana-configs.yaml`](k8s/11-grafana-configs.yaml) & [`k8s/11-grafana.yaml`](k8s/11-grafana.yaml): Provisions Prometheus datasource, **Food Ordering Application Performance** dashboard ([`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json)), and Grafana alert rule ([`grafana/alert-rules.yaml`](grafana/alert-rules.yaml)).

```bash
kubectl apply -f k8s/08-monitoring-namespace.yaml
kubectl apply -f k8s/09-prometheus.yaml
kubectl apply -f k8s/10-kube-state-metrics.yaml
kubectl apply -f k8s/11-grafana-configs.yaml
kubectl apply -f k8s/11-grafana.yaml
```

### 2. Spring Boot Actuator & Histogram Configuration

`backend/src/main/resources/application.properties` exposes `health,info,prometheus` and enables HTTP server request histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) so `http_server_requests_seconds_bucket` is exported at `/actuator/prometheus`.

### 3. PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second rate of HTTP requests handled by the Spring Boot backend across all endpoints and status codes averaged over a 5-minute window.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates the per-bucket request rates across all endpoints by `le` (upper bound) and estimates the 95th percentile response time in seconds — 95% of requests complete faster than this value.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Calculates the per-second rate of server-side HTTP 5xx errors over 5 minutes to track backend failures.

### 4. Grafana Dashboard & Alert Rule

- **Dashboard:** `Food Ordering Application Performance` ([`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json)) with 4 panels:
  1. **HTTP Request Rate Over Time** (Time series)
  2. **95th Percentile HTTP Response Latency** (Time series, 1s threshold line)
  3. **HTTP 5xx Response Rate** (Time series)
  4. **Backend Pod Availability / Readiness** (Stat panel using `kube_pod_status_ready`)
- **Alert Rule:** `High Backend P95 Latency (>1s)` ([`grafana/alert-rules.yaml`](grafana/alert-rules.yaml))
  - Evaluation interval: `30s`, Pending period (`for`): `2m`.
  - Condition (`$A > 1 && $B > 0.05` with `noDataState: OK`): Fires only when P95 latency exceeds `1s` for 2 consecutive minutes **and** request rate exceeds `0.05 req/s`, preventing false alerts when there is no traffic (`NaN` / NoData).
  - Controlled latency test: Sending periodic requests to `/api/menu?delayMs=1500` elevates real Spring Boot P95 latency above `1s`, transitioning the alert from `Normal` -> `Pending` -> `Firing`.

---

## Verification Screenshots

### 1. Kubernetes Pods, Services, PVC & Docker Images
![Kubernetes Deployment](screenshots/01-k8s-deployment.png)

### 2. Angular Frontend & Demo Order Submission
![Frontend Demo Order](screenshots/02-frontend-order.png)

### 3. Prometheus Scrape Targets (`UP`)
![Prometheus Targets](screenshots/03-prometheus-targets.png)

### 4. PromQL Queries Output
![PromQL Queries](screenshots/04-promql-queries.png)

### 5. Grafana Dashboard (`Food Ordering Application Performance`)
![Grafana Dashboard](screenshots/05-grafana-dashboard.png)

### 6. Grafana Latency Alert Rule (`Firing`)
![Grafana Alert](screenshots/06-grafana-alert.png)
