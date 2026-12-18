# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED ESE Set B)

**Student Name:** Aryan Bhardwaj  
**University Roll Number:** 202401100400053  
**Course / Section:** CSE AIML 3rd Year — Section A  
**Subject:** SSED (AI316B) — End Semester Examination (Set B)

---

## 1. Repository & Image Links

- **Forked Repository:** https://github.com/aryanb342-jpg/SSED-ESE-Set-B
- **Backend Docker Image:** `aryanbhardwaj06/food-ordering-backend:1.0.0` ([Docker Hub](https://hub.docker.com/r/aryanbhardwaj06/food-ordering-backend))
- **Frontend Docker Image:** `aryanbhardwaj06/food-ordering-frontend:1.0.0` ([Docker Hub](https://hub.docker.com/r/aryanbhardwaj06/food-ordering-frontend))

---

## 2. Q1 — Containerization & Kubernetes Deployment

### Part A — Multi-Stage Dockerfiles
- **`backend/Dockerfile`**: Stage 1 (`maven:3.9.9-eclipse-temurin-17`) compiles and packages the Spring Boot JAR; Stage 2 (`eclipse-temurin:17-jre-alpine`) runs the JAR as a non-root user (`appuser`) on port `8080`.
- **`frontend/Dockerfile`**: Stage 1 (`node:20-alpine`) runs `npm install` and `ng build --configuration=production`; Stage 2 (`nginx:1.27-alpine`) serves the compiled Angular bundle and proxies `/api/` and `/actuator/` to `http://backend:8080`.

Build & Push commands:
```bash
docker build -t aryanbhardwaj06/food-ordering-backend:1.0.0 -t aryanbhardwaj06/food-ordering-backend:latest ./backend
docker build -t aryanbhardwaj06/food-ordering-frontend:1.0.0 -t aryanbhardwaj06/food-ordering-frontend:latest ./frontend

docker push aryanbhardwaj06/food-ordering-backend:1.0.0
docker push aryanbhardwaj06/food-ordering-frontend:1.0.0
```

### Part B — Kubernetes Manifests (`k8s/`)
| File | Resource | Purpose |
|---|---|---|
| `k8s/00-namespace.yaml` | Namespace `food-ordering` | Isolates all application workloads |
| `k8s/01-configmap.yaml` | ConfigMap `food-config` | Non-sensitive DB host (`mysql.food-ordering.svc.cluster.local`), port (`8080`), DB name (`food`), JDBC URL |
| `k8s/02-secret.yaml` | Secret `mysql-secret` | Sensitive MySQL root and application credentials |
| `k8s/03-database-pvc.yaml` | PVC `mysql-pvc` | `1Gi` `ReadWriteOnce` persistent volume using default `standard` StorageClass |
| `k8s/04-database.yaml` | Deployment & ClusterIP Service `mysql` | MySQL 8.0 database with persistent volume mount and `mysqladmin ping` probes |
| `k8s/05-backend.yaml` | Deployment & ClusterIP Service `backend` | Spring Boot API with resource requests/limits, `/health` liveness & readiness probes, Prometheus annotations |
| `k8s/06-frontend.yaml` | Deployment & NodePort Service `frontend` | Angular + Nginx UI exposed on NodePort `30081` |
| `k8s/07-ingress.yaml` | Ingress `food-ordering-ingress` | Standard Ingress routing `/` -> `frontend:80` and `/api` -> `backend:8080` |

Deploy & Verify:
```bash
kubectl apply -f k8s/
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

### Application URLs & API Verification
- **Frontend UI:** `http://localhost:8081` (via `kubectl port-forward -n food-ordering svc/frontend 8081:80`) or NodePort `30081`
- **Menu Retrieval:** `curl http://localhost:8081/api/menu`
- **Demo Order Submission:**
  ```bash
  curl -X POST http://localhost:8081/api/orders \
    -H "Content-Type: application/json" \
    -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
  ```

---

## 3. Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A — Application Metrics & Prometheus
Spring Boot Actuator and Micrometer Prometheus registry are enabled in `backend/pom.xml` and `backend/src/main/resources/application.properties` (including `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so `_bucket` histograms are exported at `/actuator/prometheus`).

Deploy Monitoring Stack (`monitoring/`):
```bash
kubectl apply -f monitoring/00-kube-state-metrics.yaml
kubectl apply -f monitoring/01-prometheus.yaml
kubectl apply -f monitoring/02-grafana.yaml
```
- **Prometheus UI:** `http://localhost:9091` (`kubectl port-forward -n monitoring svc/prometheus 9091:9090`)
- **Scrape Config:** `prometheus/prometheus.yml` scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job_name: food-ordering-spring`) and `kube-state-metrics.monitoring.svc.cluster.local:8080`.

#### PromQL Queries & Interpretations
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total incoming HTTP requests per second across all endpoints over a 5-minute sliding window.
2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Calculates the 95th percentile response time in seconds across all HTTP requests, ensuring tail latency stays below the 1s SLA.
3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side 5xx error rate per second to detect backend failures immediately.

### Part B — Grafana Dashboard (`monitoring/food-ordering-dashboard.json`)
- **Grafana UI:** `http://localhost:3001` (`kubectl port-forward -n monitoring svc/grafana 3001:3000`, credentials: `admin` / `admin`)
- **Dashboard Name:** `Food Ordering Application Performance`
- **Panels:**
  1. *HTTP Request Rate Over Time* (Time series, `reqps`)
  2. *95th Percentile HTTP Response Latency* (Time series, `s`, threshold at `1s`)
  3. *HTTP 5xx Response Rate* (Time series, `reqps`)
  4. *Backend Pod Availability / Readiness* (`kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}`)

### Part C — Grafana Alert Rule (`monitoring/grafana-alert-rule.json`)
- **Rule Name:** `High HTTP p95 Latency (> 1s for 2m)`
- **Evaluation Interval:** `30s` | **Pending Period (`for`):** `2m`
- **Condition:** `$A > 1 && $B > 0.01`, where:
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))` (minimum-traffic guard of `> 0.01 req/s` to avoid false/NaN alerts when there is no traffic)
- **Controlled Test:** Triggered by sending requests with `?delayMs=1500` to `/api/menu` for >2 minutes, transitioning the alert state from `Normal` -> `Pending` -> `Firing`.
