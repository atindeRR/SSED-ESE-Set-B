# Online Food Ordering System — Kubernetes Deployment & Monitoring (Set B)

- **Student Name:** Aditya Tyagi
- **University Roll No:** 202401100400018
- **Branch / Section:** CSEAIML A
- **Forked Repository:** https://github.com/KatMalware/SSED-ESE-Set-B
- **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/122

End-to-end containerization, Kubernetes deployment, and Prometheus/Grafana observability for the **Online Food Ordering System** (Angular 18 + Java 17 Spring Boot 3.3.5 + MySQL 8.0).

---

## 1. Docker Images (Multi-Stage Builds)

Both images were built with multi-stage Dockerfiles and pushed to Docker Hub:

- **Backend**: `adityatyagi29/food-ordering-backend:1.0.0` (`backend/Dockerfile`)
  - Stage 1: `maven:3.9-eclipse-temurin-17-alpine` builds the Spring Boot fat JAR.
  - Stage 2: `eclipse-temurin:17-jre-alpine` runs as non-root `appuser` on port `8080`.
- **Frontend**: `adityatyagi29/food-ordering-frontend:1.0.0` (`frontend/Dockerfile`)
  - Stage 1: `node:20-alpine` compiles the Angular 18 production bundle.
  - Stage 2: `nginx:1.27-alpine` serves static assets and proxies `/api/` and `/actuator/` to `http://backend:8080`.

```bash
docker build -t adityatyagi29/food-ordering-backend:1.0.0 ./backend
docker build -t adityatyagi29/food-ordering-frontend:1.0.0 ./frontend
docker push adityatyagi29/food-ordering-backend:1.0.0
docker push adityatyagi29/food-ordering-frontend:1.0.0
```

---

## 2. Q1 — Kubernetes Deployment (`k8s/`)

### Manifests
- `k8s/00-namespace.yaml` — `food-ordering` Namespace
- `k8s/01-configmap.yaml` — Non-sensitive config (`DB_HOST`, `DB_PORT`, `MYSQL_DATABASE`, `SERVER_PORT`, `SPRING_DATASOURCE_URL` using Kubernetes Service DNS `mysql.food-ordering.svc.cluster.local`)
- `k8s/02-secret.yaml` — MySQL credentials (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`)
- `k8s/03-database-pvc.yaml` — `1Gi` `ReadWriteOnce` PVC (`mysql-pvc`)
- `k8s/04-database.yaml` — MySQL 8.0 Deployment + ClusterIP Service (`mysql:3306`)
- `k8s/05-backend.yaml` — Spring Boot Deployment (CPU/memory requests & limits, `/health` liveness & readiness probes) + ClusterIP Service (`backend:8080`)
- `k8s/06-frontend.yaml` — Angular/Nginx Deployment (CPU/memory requests & limits) + NodePort Service (`frontend:80`, `nodePort: 30080`)
- `k8s/07-ingress.yaml` — Ingress (`food-ordering.local` -> `frontend:80`)

### Deploy & Verify

```bash
# Create Kind cluster (or use Minikube) and load/pull images
kind create cluster --name food-ordering
kind load docker-image adityatyagi29/food-ordering-backend:1.0.0 adityatyagi29/food-ordering-frontend:1.0.0 --name food-ordering

# Apply manifests
kubectl apply -f ./k8s/

# Verify Pods, Services, PVC, and Ingress
kubectl get pods,svc,pvc,ingress -n food-ordering
```

Access the application via `kubectl port-forward`:
```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
```
- **Application URL**: `http://127.0.0.1:8081/`
- **Menu API**: `curl http://127.0.0.1:8081/api/menu`
- **Order API**: `curl -X POST http://127.0.0.1:8081/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'`
- **Health**: `curl http://127.0.0.1:8081/actuator/health`

---

## 3. Q2 — Prometheus & Grafana Monitoring (`k8s/monitoring/`, `prometheus/`, `grafana/`)

### Deploy Monitoring Stack

```bash
kubectl apply -f ./k8s/monitoring/00-monitoring-namespace.yaml
kubectl create configmap grafana-dashboards -n monitoring \
  --from-file=./grafana/food-ordering-dashboard.json --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f ./k8s/monitoring/
```

Access UIs via `kubectl port-forward`:
```bash
# Prometheus UI
kubectl port-forward -n monitoring svc/prometheus 9090:9090   # http://127.0.0.1:9090

# Grafana UI (admin / admin)
kubectl port-forward -n monitoring svc/grafana 3000:3000      # http://127.0.0.1:3000
```

### PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second rate of HTTP requests handled by the Spring Boot backend over a 5-minute sliding window.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) across all endpoints and estimates the 95th percentile response time in seconds.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side `5xx` errors over a 5-minute window (returns empty / `0` when no `5xx` responses occur).

### Grafana Dashboard & Alert Rule

- **Dashboard**: `Food Ordering Application Performance` (exported at `grafana/food-ordering-dashboard.json`)
  - Panel 1: *HTTP Request Rate Over Time*
  - Panel 2: *95th Percentile HTTP Response Latency* (with 1s red threshold)
  - Panel 3: *HTTP 5xx Response Rate*
  - Panel 4: *Backend Pod Availability (Scrape Target UP)* (`up{job="food-ordering-spring"}`; note: `kube-state-metrics` is not installed in the base Kind cluster, so target `up` is used for backend availability).
- **Alert Rule**: `High 95th Percentile HTTP Latency (>1s for 2m)` (`k8s/monitoring/03-grafana-provisioning.yaml`)
  - Condition: `$A > 1 && $B > 0.01` (`p95 > 1s` AND `request_rate > 0.01 req/s`) for `2m`, evaluated every `30s`, with `noDataState: OK` to prevent false alerts during zero-traffic periods.
  - Controlled latency test:
    ```bash
    for i in $(seq 1 5); do curl -s "http://127.0.0.1:8081/api/menu?delayMs=1500" >/dev/null; done
    ```
