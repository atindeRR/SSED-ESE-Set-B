# Online Food Ordering System — Kubernetes Deployment & Monitoring Documentation

## 1. Architecture Overview

The application is a 3-tier Online Food Ordering System deployed in the `food-ordering` Kubernetes namespace:

- **Frontend (`frontend`)**: Angular 18 SPA served by Nginx (`80`), proxying `/api/*` and `/actuator/*` to `http://backend:8080`.
- **Backend (`backend`)**: Java 17 Spring Boot 3.3.5 REST API (`8080`) exposing `/api/menu`, `/api/orders`, `/health`, and `/actuator/prometheus`.
- **Database (`mysql`)**: MySQL 8.0 (`3306`) backed by a `PersistentVolumeClaim` (`mysql-pvc`, `1Gi`).
- **Monitoring (`prometheus` & `grafana`)**: Prometheus scrapes `/actuator/prometheus` on `backend.food-ordering.svc.cluster.local:8080` every 15s, and Grafana visualizes metrics and evaluates the p95 latency alert rule.

---

## 2. Q1 — Containerization & Kubernetes Deployment

### Part A: Build & Push Docker Images

```bash
# Login to Docker Hub
docker login

# Build & tag images (multi-stage builds)
docker build -t maksud02/food-backend:1.0.0 ./backend
docker build -t maksud02/food-frontend:1.0.0 ./frontend

# Push images to Docker Hub
docker push maksud02/food-backend:1.0.0
docker push maksud02/food-frontend:1.0.0
```

> **Note:** Both [k8s/05-backend.yaml](k8s/05-backend.yaml) and [k8s/06-frontend.yaml](k8s/06-frontend.yaml) are configured to use `maksud02/food-backend:1.0.0` and `maksud02/food-frontend:1.0.0`.

*(Optional)* Test locally with Docker Compose:
```bash
docker compose up --build -d
# Access http://localhost
```

### Part B: Deploy to Kubernetes (Minikube)

```bash
# Start Minikube and enable Ingress addon
minikube start
minikube addons enable ingress

# Apply Q1 manifests in order
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

### Verification Commands & Expected Output

```bash
# Check Pods
kubectl get pods -n food-ordering

# Check Services
kubectl get svc -n food-ordering

# Check PVC
kubectl get pvc -n food-ordering

# Check Ingress
kubectl get ingress -n food-ordering
```

#### Access URLs

- **Frontend (NodePort via Minikube):** `minikube service frontend -n food-ordering --url` (or `http://<minikube-ip>:30080`)
- **Frontend (Port-forward):** `kubectl port-forward svc/frontend -n food-ordering 8081:80` → `http://localhost:8081`
- **Frontend (Ingress):** Add `<minikube-ip> food-ordering.local` to `/etc/hosts` (or `C:\Windows\System32\drivers\etc\hosts`) → `http://food-ordering.local`

#### Test API Endpoints

```bash
# Port-forward backend or test through frontend proxy
kubectl port-forward svc/backend -n food-ordering 8080:8080

# Health check
curl http://localhost:8080/health

# Retrieve menu
curl http://localhost:8080/api/menu

# Submit demo order
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

---

## 3. Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A: Deploy Prometheus & Grafana

```bash
kubectl apply -f k8s/monitoring/01-prometheus.yaml
kubectl apply -f k8s/monitoring/02-grafana.yaml
```

#### Access Monitoring UIs

- **Prometheus:** `minikube service prometheus -n food-ordering --url` (NodePort `30090`, or `kubectl port-forward svc/prometheus -n food-ordering 9090:9090`)
- **Grafana:** `minikube service grafana -n food-ordering --url` (NodePort `30300`, or `kubectl port-forward svc/grafana -n food-ordering 3000:3000`)
  - Default credentials: `admin` / `admin`

### Verification & Evidence (Q2)

1. **Prometheus Target Status:** Open Prometheus (`http://localhost:9090`) → **Status → Targets** and verify `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) is **UP**.
   - `[INSERT SCREENSHOT 8: Prometheus UI (Status -> Targets) Showing food-ordering-spring Target as UP]`

2. **PromQL Queries & Interpretation:**
   - **Query 1 — HTTP Request Rate:**
     ```promql
     sum(rate(http_server_requests_seconds_count[5m]))
     ```
     Calculates the total per-second rate of HTTP requests across all endpoints and status codes averaged over a 5-minute rolling window.
     - `[INSERT SCREENSHOT 9: Prometheus Graph/Table Output for Query 1 (HTTP Request Rate)]`
   - **Query 2 — 95th Percentile HTTP Response Latency:**
     ```promql
     histogram_quantile(
       0.95,
       sum by (le) (
         rate(http_server_requests_seconds_bucket[5m])
       )
     )
     ```
     Aggregates histogram buckets (`le`) over 5 minutes and computes the 95th percentile response time in seconds (95% of requests complete faster than this value).
     - `[INSERT SCREENSHOT 10: Prometheus Graph/Table Output for Query 2 (p95 Latency)]`
   - **Query 3 — HTTP 5xx Response Rate:**
     ```promql
     sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
     ```
     Filters for server-side error responses (`500–599`) using `status=~"5.."` and calculates their per-second rate over the last 5 minutes.
     - `[INSERT SCREENSHOT 11: Prometheus Graph/Table Output for Query 3 (HTTP 5xx Rate)]`

### Part B: Grafana Data Source & Dashboard

1. **Prometheus Data Source:**
   - Open Grafana (`http://localhost:3000`, login `admin` / `admin`) → **Connections → Data Sources → Prometheus**.
   - Verify the pre-provisioned URL (`http://prometheus.food-ordering.svc.cluster.local:9090`) and click **Save & Test**.
   - `[INSERT SCREENSHOT 12: Grafana Prometheus Data Source Configuration and Successful Test]`

2. **Dashboard — Food Ordering Application Performance:**
   - Go to **Dashboards → Import** and upload [grafana/food-ordering-dashboard.json](grafana/food-ordering-dashboard.json).
   - Panels included:
     - **HTTP Request Rate Over Time** (`sum(rate(http_server_requests_seconds_count[5m]))`, unit: `req/s`)
     - **95th Percentile HTTP Response Latency** (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`, unit: `s`, threshold at `1s`)
     - **HTTP 5xx Response Rate** (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`, unit: `req/s`)
     - **Backend Pod Availability / Scrape Readiness** (`up{job="food-ordering-spring"}`; if `kube-state-metrics` is installed, `kube_pod_status_ready{namespace="food-ordering", pod=~"backend.*", condition="true"}` can also be used)
   - `[INSERT SCREENSHOT 13: Full Grafana Dashboard "Food Ordering Application Performance" Showing All Panels with Live Data]`

### Part C: Alerting Rule

Defined in [grafana/latency-alert-rule.yaml](grafana/latency-alert-rule.yaml):

- **Rule Name:** `High 95th Percentile HTTP Latency (>1s for 2m)`
- **Folder / Group:** `Food Ordering` / `food-ordering-alerts`
- **Evaluation Interval & Pending Period:** Evaluated every `30s`, fires after `2m` (`for: 2m`).
- **Multi-Query Condition & Minimum-Traffic Guard:**
  - **Query A (p95 Latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - **Query B (Traffic Guard):** `sum(rate(http_server_requests_seconds_count[5m]))`
  - **Expression C:** `$A > 1 && $B > 0.01`
  - Requiring `$B > 0.01` (at least ~3 requests in 5 minutes) and setting `noDataState: OK` prevents false alerts or `NaN` evaluations when traffic is idle.

#### Controlled Alert Demonstration
1. Generate steady traffic against `/api/menu` so Query B (`> 0.01 req/s`) is satisfied.
2. Temporarily lower the latency threshold in Grafana Alerting (e.g. `$A > 0.001 && $B > 0.01`) so condition C evaluates to `true`.
3. Observe the alert state transition from `Normal` → `Pending` (for `2m`) → `Firing`.
   - `[INSERT SCREENSHOT 14: Grafana Alert Rule Configuration and Alert State Transition (Normal -> Pending -> Firing)]`

---

## 4. Submission Checklist (GitHub PR & Moodle)

- [ ] Fork `https://github.com/iRahmanG/SSED-ESE-Set-B.git` to your GitHub account.
- [ ] Build and push `maksud02/food-backend:1.0.0` and `maksud02/food-frontend:1.0.0` to Docker Hub.
- [ ] Deploy to Minikube/Kubernetes and capture screenshots of:
  - `kubectl get pods,svc,pvc,ingress -n food-ordering`
  - Angular UI loading menu and placing a demo order
  - `/actuator/prometheus` endpoint output
  - Prometheus **Targets** page (`UP`) and 3 PromQL query results
  - Grafana **Food Ordering Application Performance** dashboard with data
  - Grafana **Alert Rule** configuration & evaluation status
- [ ] Commit and push all files to your fork, then open a Pull Request using [PR_DESCRIPTION.md](PR_DESCRIPTION.md).
