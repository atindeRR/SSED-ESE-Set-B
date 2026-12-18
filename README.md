# Online Food Ordering System — SSED ESE Set B (AI316B)

Deployment and Monitoring of the Online Food Ordering System (Angular + Spring Boot + MySQL) on Kubernetes with Prometheus & Grafana.

## Student Details
- **Name:** Amit Kumar
- **Roll Number:** `202401100400030`
- **Forked Repository:** https://github.com/itsamitashu/SSED-ESE-Set-B
- **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/43

## Deployment & Registry Details
- **Kubernetes Cluster:** Kind (`ssed`, Kubernetes `v1.37.0`)
- **Backend Image:** `itsamitashu/food-backend:1.0` (https://hub.docker.com/r/itsamitashu/food-backend)
- **Frontend Image:** `itsamitashu/food-frontend:1.0` (https://hub.docker.com/r/itsamitashu/food-frontend)
- **Application Access URL:** `http://127.0.0.1:4200` (via `kubectl port-forward -n food-ordering svc/frontend 4200:80`) / NodePort `30180`
- **Prometheus Access URL:** `http://127.0.0.1:9090` (via `kubectl port-forward -n food-ordering svc/prometheus 9090:9090`) / NodePort `30900`
- **Grafana Access URL:** `http://127.0.0.1:3000` (via `kubectl port-forward -n food-ordering svc/grafana 3000:3000`) / NodePort `30300`

---

## Architecture & Images
- **Frontend:** Angular 18 served via Nginx (`itsamitashu/food-frontend:1.0`, multi-stage build)
- **Backend:** Java 17 Spring Boot 3.3.5 + Actuator + Micrometer Prometheus (`itsamitashu/food-backend:1.0`, multi-stage build)
- **Database:** MySQL 8.0 (`mysql:8.0`) with PersistentVolumeClaim (`mysql-pvc`, `1Gi`)
- **Monitoring:** Prometheus (`prom/prometheus:v2.55.1`) & Grafana (`grafana/grafana:11.3.0`)

---

## 1. Docker Build & Tag Commands
```bash
# Build images
docker build -t itsamitashu/food-backend:1.0 ./backend
docker build -t itsamitashu/food-frontend:1.0 ./frontend

# Push to Docker Hub (when authenticated)
docker push itsamitashu/food-backend:1.0
docker push itsamitashu/food-frontend:1.0

# Load into Kind cluster (if using local Kind)
kind load docker-image itsamitashu/food-backend:1.0 itsamitashu/food-frontend:1.0 --name ssed
```

---

## 2. Kubernetes Deployment Commands
All manifests are in `k8s/` and deployed to namespace `food-ordering`:
```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
kubectl apply -f k8s/08-prometheus.yaml
kubectl apply -f k8s/09-grafana.yaml
```

---

## 3. Application & Monitoring URLs
When using `kubectl port-forward`:
```bash
kubectl port-forward -n food-ordering svc/frontend 4200:80
kubectl port-forward -n food-ordering svc/backend 8080:8080
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```
- **Application (Frontend) URL:** `http://localhost:4200` (or NodePort `30180`)
- **Backend API URL:** `http://localhost:8080`
- **Prometheus URL:** `http://localhost:9090` (or NodePort `30900`)
- **Grafana URL:** `http://localhost:3000` (or NodePort `30300`, login: `admin` / `admin`)

---

## 4. API Endpoints
- `GET /api/menu` — Returns list of demo menu items (Margherita Pizza, Veg Burger, Pasta Alfredo)
- `POST /api/orders` — Places a demo order and returns order confirmation ID (`FOOD-...`)
- `GET /health` — Spring Boot liveness & readiness health check (`{"status":"ok"}`)
- `GET /actuator/prometheus` — Micrometer Prometheus metrics endpoint (including `http_server_requests_seconds_bucket`)

---

## 5. PromQL Queries
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total HTTP requests per second across all endpoints over a 5-minute rate window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Computes the 95th percentile response time in seconds across all backend HTTP requests.

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side 5xx error requests per second over a 5-minute window.

4. **Backend Pod Availability:**
   ```promql
   up{job="food-ordering-spring"}
   ```
   Indicates whether Prometheus is successfully scraping the backend service (`1` = UP, `0` = DOWN). *(Note: `kube-state-metrics` is not installed in the base cluster, so `up{job="food-ordering-spring"}` provides verified backend availability; `kube_pod_status_ready` can be used if `kube-state-metrics` is deployed.)*

---

## 6. Grafana Dashboard & Alerting
- **Dashboard Title:** `Food Ordering Application Performance` (exported at `monitoring/grafana-dashboard.json`)
- **Alert Rule:** `High HTTP Response Latency` (exported at `monitoring/grafana-alert-rule.json`)
  - **Condition:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) > 1` AND minimum traffic `sum(rate(http_server_requests_seconds_count[5m])) > 0.01`
  - **Pending Period (`for`):** `2m`
  - **False-Alert Prevention:** Minimum-traffic guard (`> 0.01 req/s`) prevents firing when there is no traffic or stale histogram buckets.

---

## 7. Verification Commands
```bash
kubectl get all -n food-ordering
kubectl get pvc -n food-ordering
curl http://localhost:4200/api/menu
curl -X POST http://localhost:4200/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://localhost:8080/health
curl http://localhost:8080/actuator/prometheus | head -n 30
```
