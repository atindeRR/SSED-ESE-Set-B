# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED ESE Set B)

- **Name:** Prakhar Rai
- **University Roll Number:** 202401100400137
- **Fork Repository:** https://github.com/Prakharrai100/SSED-ESE-Set-B
- **Docker Hub Images:**
  - Backend: `prakharrai100/food-backend:1.0.0` (and `:latest`)
  - Frontend: `prakharrai100/food-frontend:1.0.0` (and `:latest`)

---

## Q1 — Containerization & Kubernetes Deployment

### Part A: Docker Containerization
Multi-stage Dockerfiles are provided for both services:
- [backend/Dockerfile](backend/Dockerfile): Builds the Spring Boot JAR with `maven:3.9.9-eclipse-temurin-17-alpine` and runs it on `eclipse-temurin:17-jre-alpine`.
- [frontend/Dockerfile](frontend/Dockerfile): Builds the Angular 18 production bundle with `node:22-alpine` and serves it via `nginx:alpine` with `/api/` and `/actuator/` proxied to `backend:8080`.

```powershell
docker build -t prakharrai100/food-backend:1.0.0 -t prakharrai100/food-backend:latest ./backend
docker build -t prakharrai100/food-frontend:1.0.0 -t prakharrai100/food-frontend:latest ./frontend
docker push prakharrai100/food-backend:1.0.0
docker push prakharrai100/food-frontend:1.0.0
```

### Part B: Kubernetes Manifests (`k8s/`)
- `k8s/00-namespace.yaml`: Namespace `food-ordering`
- `k8s/01-configmap.yaml`: ConfigMap `food-config` (`DB_HOST`, `DB_PORT`, `DB_NAME`, `APP_PORT`, `SPRING_DATASOURCE_URL`)
- `k8s/02-secret.yaml`: Secret `mysql-secret` (MySQL credentials)
- `k8s/03-database-pvc.yaml`: PVC `mysql-pvc` (`1Gi`, `ReadWriteOnce`, bound to `hostpath`)
- `k8s/04-database.yaml`: MySQL 8.0 Deployment + ClusterIP Service `mysql:3306`
- `k8s/05-backend.yaml`: Spring Boot Deployment (requests/limits, `/health` liveness & readiness probes, Prometheus histogram buckets enabled) + ClusterIP Service `backend:8080`
- `k8s/06-frontend.yaml`: Angular/Nginx Deployment (requests/limits) + NodePort Service `frontend` (`80:30080`)
- `k8s/07-ingress.yaml`: Ingress `food-ingress` routing `/` -> `frontend:80` and `/api` -> `backend:8080`

Deploy everything:
```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

### Application URLs & Verification
- **Frontend UI:** http://localhost:30080
- **Menu API:** `GET http://localhost:30080/api/menu`
- **Order API:** `POST http://localhost:30080/api/orders`
- **Health Endpoint:** `GET http://localhost:30080/health` (in-cluster: `http://backend.food-ordering.svc.cluster.local:8080/health`)
- **Prometheus Metrics:** `GET http://localhost:30080/actuator/prometheus`

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### Deploy Prometheus & Grafana
```powershell
kubectl create configmap grafana-dashboard-json -n food-ordering --from-file=food-ordering.json=prometheus/grafana-dashboard.json --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/08-monitoring.yaml
```
- **Prometheus UI:** http://localhost:30090 (Target `food-ordering-spring` scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` -> `UP`)
- **Grafana UI:** http://localhost:30300 (Credentials: `admin` / `admin`)

### PromQL Queries
1. **HTTP Request Rate (req/s):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total incoming HTTP requests per second across all endpoints over a 5-minute window.
2. **95th Percentile HTTP Response Latency (seconds):**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Computes the 95th percentile response time from Micrometer's `http_server_requests_seconds_bucket` histogram.
3. **HTTP 5xx Response Rate (errors/s):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side 5xx error requests per second.

### Grafana Dashboard & Alert Rule
- **Dashboard:** `Food Ordering Application Performance` ([prometheus/grafana-dashboard.json](prometheus/grafana-dashboard.json)), provisioned automatically with panels for HTTP request rate, p95 latency, 5xx rate, and backend availability (`up{job="food-ordering-spring"}`; `kube-state-metrics` is not installed in the Docker Desktop cluster, so target availability is used as the readiness indicator).
- **Alert Rule:** `High 95th Percentile HTTP Latency (>1s for 2m)`
  - Evaluates every `30s` with `for: 2m`.
  - Condition: `$A > 1 && $B > 0.01`, where `$A` is p95 latency and `$B` is `sum(rate(http_server_requests_seconds_count[5m]))` (minimum-traffic guard so `NaN`/zero-traffic periods do not trigger false alerts).
  - Controlled latency test: `http://localhost:30080/api/menu?delay=1200` simulates >1s backend latency.
