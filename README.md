# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED ESE Set B)

- **Student Name:** Akshit Jawla
- **University Roll Number:** 202401100400026
- **Forked Repository:** https://github.com/Akshit0219/SSED-ESE-Set-B

Containerized deployment and observability setup for the Online Food Ordering System (**Angular 18** frontend, **Java 17 / Spring Boot 3.3.5** backend, and **MySQL 8.0** database) on Kubernetes, monitored with **Prometheus**, **kube-state-metrics**, and **Grafana**.

---

## Repository Structure

```text
├── backend/
│   ├── Dockerfile                              # Multi-stage Maven + Temurin 17 JRE build
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java             # /api/menu (supports optional ?delayMs=), /api/orders, /health
│       └── resources/application.properties    # Env-var DB config, Actuator probes, Prometheus histogram buckets
├── frontend/
│   ├── Dockerfile                              # Multi-stage Node 20 + Nginx 1.27 build
│   ├── .dockerignore
│   ├── nginx.conf                              # Serves Angular SPA and proxies /api/ and /actuator/ to backend:8080
│   └── src/
├── k8s/
│   ├── 00-namespace.yaml                       # Namespace: food-ordering
│   ├── 01-configmap.yaml                       # Non-sensitive config (DB_HOST, DB_PORT, DB_NAME, SERVER_PORT, SPRING_DATASOURCE_URL)
│   ├── 02-secret.yaml                          # MySQL credentials Secret (mysql-secret)
│   ├── 03-database-pvc.yaml                    # PersistentVolumeClaim (mysql-pvc, 1Gi RWO)
│   ├── 04-database.yaml                        # MySQL 8.0 Deployment (Recreate) + ClusterIP Service (mysql:3306)
│   ├── 05-backend.yaml                         # Backend Deployment (/health probes, resource limits) + ClusterIP Service (backend:8080)
│   ├── 06-frontend.yaml                        # Frontend Deployment (resource limits) + NodePort Service (frontend:80 -> 30080)
│   ├── 07-ingress.yaml                         # Ingress (food.local -> frontend:80)
│   └── monitoring/
│       ├── 00-namespace.yaml                   # Namespace: monitoring
│       ├── 01-prometheus.yaml                  # Prometheus v2.54.1 Deployment + NodePort Service (30090)
│       ├── 02-grafana.yaml                     # Grafana 11.2.2 Deployment + Provisioned Prometheus Datasource + NodePort Service (30300)
│       └── 03-kube-state-metrics.yaml          # kube-state-metrics v2.13.0 + RBAC
├── prometheus/
│   └── prometheus.yml                          # Scrape config for backend.food-ordering.svc.cluster.local:8080
├── grafana/
│   ├── food-ordering-dashboard.json            # Exported "Food Ordering Application Performance" dashboard
│   └── latency-alert-rule.json                 # "High P95 HTTP Response Latency" Grafana alert rule
└── docker-compose.yml                          # Local multi-container Docker Compose setup
```

---

## Container Images (Docker Hub)

- **Backend:** [`vermithor1/food-backend:1.0.0`](https://hub.docker.com/r/vermithor1/food-backend)
- **Frontend:** [`vermithor1/food-frontend:1.0.0`](https://hub.docker.com/r/vermithor1/food-frontend)

### Build & Push Commands (Q1 Part A)

```bash
# Build multi-stage images
docker build -t vermithor1/food-backend:1.0.0 ./backend
docker build -t vermithor1/food-frontend:1.0.0 ./frontend

# Push to Docker Hub
docker push vermithor1/food-backend:1.0.0
docker push vermithor1/food-frontend:1.0.0
```

---

## Q1 — Kubernetes Deployment Setup & Verification

### 1. Deploy Application Manifests

Apply the manifests in order (ensuring `backend` Service is created for Nginx upstream resolution):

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

### 2. Verify Pods, Services, and PVC

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

Expected output:
- `backend`, `frontend`, and `mysql` Pods are `1/1 Running`.
- `backend` (`ClusterIP`, `8080/TCP`), `mysql` (`ClusterIP`, `3306/TCP`), and `frontend` (`NodePort`, `80:30080/TCP`) Services exist.
- `mysql-pvc` is `Bound` (`1Gi`, `RWO`).

### 3. Access the Application & Verify Endpoints

Using `kubectl port-forward` (recommended on Docker Desktop Kind clusters where NodePorts are inside the node network):

```bash
kubectl port-forward -n food-ordering svc/frontend 8085:80
```

- **Frontend UI URL:** `http://127.0.0.1:8085/` (or `http://food.local` when using Ingress)
- **Menu Retrieval:**
  ```bash
  curl http://127.0.0.1:8085/api/menu
  ```
- **Demo Order Submission:**
  ```bash
  curl -X POST http://127.0.0.1:8085/api/orders \
    -H "Content-Type: application/json" \
    -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
  ```
- **Backend Health & MySQL Connectivity:**
  ```bash
  curl http://127.0.0.1:8085/actuator/health
  ```
- **Prometheus Metrics Endpoint:**
  ```bash
  curl http://127.0.0.1:8085/actuator/prometheus
  ```

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### 1. Deploy Monitoring Stack

```bash
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

### 2. Access Prometheus & Grafana

Run in separate terminals:

```bash
# Prometheus UI -> http://127.0.0.1:9095
kubectl port-forward -n monitoring svc/prometheus 9095:9090

# Grafana UI -> http://127.0.0.1:3005 (login: admin / admin)
kubectl port-forward -n monitoring svc/grafana 3005:3000
```

Verify in Prometheus (`Status -> Targets`) that `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) and `kube-state-metrics` are `UP`.

### 3. PromQL Queries

1. **HTTP request rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second HTTP request rate across all endpoints and status codes over a 5-minute sliding window.

2. **95th percentile HTTP response latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates histogram buckets exported by Micrometer (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) and estimates the 95th percentile response time in seconds.

3. **HTTP 5xx response rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks the per-second rate of server-side `5xx` error responses over 5 minutes.

4. **Backend Pod readiness (via `kube-state-metrics`):**
   ```promql
   kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}
   ```

### 4. Import Grafana Dashboard & Create Alert Rule

Import [grafana/food-ordering-dashboard.json](grafana/food-ordering-dashboard.json) (dashboard title: **Food Ordering Application Performance**) and [grafana/latency-alert-rule.json](grafana/latency-alert-rule.json) via the Grafana UI or HTTP API:

```powershell
$pair = "admin:admin"
$b64 = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($pair))
$hdr = @{ Authorization = "Basic $b64"; "Content-Type" = "application/json" }

# Import dashboard
$dash = Get-Content -Raw grafana/food-ordering-dashboard.json
Invoke-RestMethod -Method POST -Headers $hdr -Body "{`"dashboard`": $dash, `"overwrite`": true}" http://127.0.0.1:3005/api/dashboards/db

# Create folder and alert rule
Invoke-RestMethod -Method POST -Headers $hdr -Body '{"uid":"food-ordering-alerts","title":"Food Ordering"}' http://127.0.0.1:3005/api/folders
$rule = Get-Content -Raw grafana/latency-alert-rule.json
Invoke-RestMethod -Method POST -Headers $hdr -Body $rule http://127.0.0.1:3005/api/v1/provisioning/alert-rules
```

### 5. Alert Rule Design & Controlled Verification

- **Rule Name:** `High P95 HTTP Response Latency`
- **Evaluation Interval / Pending Window:** Evaluates every `30s` (or `1m` default), fires after `for: 2m` consecutive breaches.
- **Query with Minimum-Traffic Guard:**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))))
  and
  (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)
  ```
  Pairing the p95 quantile with `sum(rate(http_server_requests_seconds_count[5m])) > 0.05` and `noDataState: OK` prevents false alerts or `NaN` noise when request traffic is zero or negligible.
- **Controlled Latency Demonstration:**
  `MenuController` supports an optional `delayMs` query parameter (`GET /api/menu?delayMs=1500`). Sending sustained slow requests (`delayMs=1500`) pushes p95 latency above `1s` (`~1.75s`) at `> 0.05 req/s`, transitioning the Grafana alert rule from `Normal` -> `Pending` -> `Firing` after 2 consecutive minutes.
