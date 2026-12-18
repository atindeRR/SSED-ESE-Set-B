# Online Food Ordering System — Kubernetes Deployment & Monitoring (SET B — SSED AI316B)

## Student & Submission Details

| Field | Details |
|---|---|
| **Name** | Akeel Ahmad |
| **University Roll No** | 202401100400020 |
| **Forked Repository** | https://github.com/akeelsheikh/SSED-ESE-Set-B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Docker Hub Profile** | https://hub.docker.com/u/akeelahmad8639 |
| **Frontend Image** | `akeelahmad8639/food-frontend:1.0.0` ([Docker Hub](https://hub.docker.com/r/akeelahmad8639/food-frontend)) |
| **Backend Image** | `akeelahmad8639/food-backend:1.0.1` ([Docker Hub](https://hub.docker.com/r/akeelahmad8639/food-backend)) |

---

## Repository Structure

```text
.
├── backend/
│   ├── Dockerfile                          # Multi-stage Maven -> JRE 17 Alpine build
│   ├── .dockerignore
│   ├── pom.xml                             # Spring Boot 3.3.5 + Actuator + Micrometer Prometheus + JDBC/MySQL
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java         # /api/menu, /api/orders (MySQL persisted), /api/health, /health
│       └── resources/application.properties # Env-configured MySQL & Prometheus histogram buckets enabled
├── frontend/
│   ├── Dockerfile                          # Multi-stage Node 20 -> Nginx 1.27 Alpine build
│   ├── .dockerignore
│   ├── nginx.conf                          # Proxies /api/, /actuator/, /health -> http://backend:8080
│   └── src/
├── k8s/
│   ├── 00-namespace.yaml                   # Namespace: food-ordering
│   ├── 01-configmap.yaml                   # ConfigMap: DB DNS host, port, DB name, Spring datasource URL
│   ├── 02-secret.yaml                      # Secret: MySQL root/user credentials
│   ├── 03-database-pvc.yaml                # PVC: mysql-pvc (1Gi, ReadWriteOnce)
│   ├── 04-database.yaml                    # MySQL 8.0 Deployment (PVC-backed) + ClusterIP Service
│   ├── 05-backend.yaml                     # Backend Deployment (initContainer, limits, /health probes) + ClusterIP Service
│   ├── 06-frontend.yaml                    # Frontend Deployment (limits, probes) + NodePort Service (30080)
│   ├── 07-ingress.yaml                     # Ingress (food-ordering.local -> frontend:80)
│   └── 08-monitoring.yaml                  # Namespace monitoring: Prometheus, kube-state-metrics, Grafana
├── prometheus/
│   └── prometheus.yml                      # Scrape config for backend.food-ordering.svc.cluster.local:8080
├── grafana/
│   ├── food-ordering-dashboard.json        # Exported "Food Ordering Application Performance" dashboard
│   └── alert-rule.yaml                     # Alert rule: High P95 HTTP Response Latency (>1s for 2m, min traffic guard)
├── evidence/
│   └── verification-output.txt             # Captured kubectl, API, PromQL, and Grafana alert outputs
└── docker-compose.yml                      # Local Compose definition
```

---

## Q1. Containerization & Kubernetes Deployment

### Part A — Multi-stage Docker Builds & Registry Push

1. **Backend (`backend/Dockerfile`)**:
   - Stage 1 (`maven:3.9.9-eclipse-temurin-17-alpine`) downloads dependencies and builds `food-api-1.0.0.jar`.
   - Stage 2 (`eclipse-temurin:17-jre-alpine`) runs as non-root `appuser` and exposes port `8080`.
   - Enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` in `backend/src/main/resources/application.properties` so Micrometer publishes `http_server_requests_seconds_bucket`.
   - Configured MySQL datasource via environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
2. **Frontend (`frontend/Dockerfile`)**:
   - Stage 1 (`node:20-alpine`) runs `npm install` and `ng build --configuration production`.
   - Stage 2 (`nginx:1.27-alpine`) copies `/app/dist/food-ui/browser` and `nginx.conf` (which proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`).

Build and push commands:
```bash
docker build -t akeelahmad8639/food-backend:1.0.1 -t akeelahmad8639/food-backend:latest ./backend
docker build -t akeelahmad8639/food-frontend:1.0.0 -t akeelahmad8639/food-frontend:latest ./frontend

docker push akeelahmad8639/food-backend:1.0.1
docker push akeelahmad8639/food-backend:latest
docker push akeelahmad8639/food-frontend:1.0.0
docker push akeelahmad8639/food-frontend:latest
```

### Part B — Kubernetes Deployment (`food-ordering` Namespace)

Apply the manifests in order:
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

Key implementation details:
- **Kubernetes Service DNS**: `backend` connects to `jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` via `ConfigMap` (`food-config`).
- **Credentials**: Stored in `Secret` (`mysql-secret`).
- **Persistence**: `mysql-pvc` (`1Gi`, `ReadWriteOnce`, StorageClass `standard`) mounted at `/var/lib/mysql` (verified across `kubectl rollout restart deployment/mysql -n food-ordering` with zero order data loss).
- **Resource Requests/Limits & Probes**: Configured on `mysql`, `backend` (`200m`/`256Mi` req, `500m`/`512Mi` limit), and `frontend` (`50m`/`64Mi` req, `200m`/`128Mi` limit). `backend` uses HTTP `livenessProbe` and `readinessProbe` on `/health` (`port: 8080`).

### Verification Commands & Access URLs

```bash
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl port-forward -n food-ordering svc/frontend 8088:80
```

- **Application Frontend URL**: `http://127.0.0.1:8088` (or NodePort `30080` / Ingress host `food-ordering.local`)
- **Health Check**: `http://127.0.0.1:8088/health` → `{"status":"ok"}`
- **Menu API**: `http://127.0.0.1:8088/api/menu` → returns Margherita Pizza, Veg Burger, Pasta Alfredo
- **Demo Order API**: `POST http://127.0.0.1:8088/api/orders` → returns `{"message":"Demo order received","orderId":"FOOD-...","persisted":true}` and persists to MySQL `demo_orders` table.
- **Prometheus Metrics Endpoint**: `http://127.0.0.1:8088/actuator/prometheus`

---

## Q2. Performance Monitoring, Dashboarding & Alerting

See the [Question 2 verification report](evidence/question-2-report.md) for recorded query results, dashboard panels and alert evaluation.

### Part A — Prometheus Setup & PromQL Queries

Deploy the monitoring stack (`monitoring` namespace: Prometheus, `kube-state-metrics`, and pre-provisioned Grafana):
```bash
kubectl create namespace monitoring --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboard-json -n monitoring \
  --from-file=food-ordering-dashboard.json=./grafana/food-ordering-dashboard.json \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alert-rules -n monitoring \
  --from-file=alert-rules.yaml=./grafana/alert-rule.yaml \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/08-monitoring.yaml
```

Port-forward Prometheus and Grafana:
```bash
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

- **Prometheus UI**: `http://127.0.0.1:9090` (`http://127.0.0.1:9090/targets` shows both `food-ordering-spring` at `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics` as **`UP`**).

#### PromQL Queries & Explanations

1. **Query 1 — HTTP Request Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second HTTP request rate across all endpoints and status codes over a 5-minute sliding window. Observed live value: **`0.465 req/s`**.

2. **Query 2 — 95th Percentile HTTP Response Latency**:
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates cumulative Micrometer histogram bucket rates by `le` across all request labels and computes the 95th percentile latency in seconds. Observed during controlled latency load test: **`1.748 s`**.

3. **Query 3 — HTTP 5xx Response Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures server error (`5xx`) requests per second over 5 minutes. Observed value during healthy operation: **empty vector / `0` errors/sec** (rendered with `or vector(0)` in Grafana).

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)

- **Grafana UI**: `http://127.0.0.1:3000` (default credentials: `admin` / `admin`)
- **Dashboard JSON Export**: [`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json)
- **Panels**:
  1. **HTTP Request Rate Over Time** (`timeseries`, `reqps`)
  2. **95th Percentile HTTP Response Latency** (`timeseries`, `s`, with `1s` threshold indicator)
  3. **HTTP 5xx Response Rate** (`timeseries`, `reqps`)
  4. **Backend Pod Readiness** (`stat`, `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` via `kube-state-metrics`, live value = `1`)

### Part C — Grafana Alert Rule

- **Provisioned Rule File**: [`grafana/alert-rule.yaml`](grafana/alert-rule.yaml)
- **Rule Name**: `High P95 HTTP Response Latency`
- **Evaluation Interval**: `30s` | **For Duration**: `2m` (2 consecutive minutes)
- **Condition with Minimum-Traffic Guard**:
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m]))) > 1)
  and
  (sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m])) > 0.05)
  ```
- **False-Alert Prevention**:
  1. `sum(rate(http_server_requests_seconds_count{...}[5m])) > 0.05` requires active traffic (> 3 requests/min) before the alert can trigger.
  2. `noDataState: OK` ensures zero-traffic `NaN` results from `histogram_quantile` resolve as `OK`/`Normal` instead of firing false alerts.
- **Controlled Firing Demonstration**:
  Sent controlled delayed requests (`GET /api/menu?delayMs=1600`) for >2 minutes. The rule transitioned `inactive` → `pending` → **`firing`** (`activeAt: 2026-12-18T09:16:40Z`, `health: ok`), recorded in [`evidence/verification-output.txt`](evidence/verification-output.txt).

---

## Pull Request Description Template

```markdown
**Name:** Akeel Ahmad
**University Roll Number:** 202401100400020
**Set:** SET B — Online Food Ordering System (SSED AI316B)

### Docker Images & Deployment Details
- **Frontend Image:** `akeelahmad8639/food-frontend:1.0.0`
- **Backend Image:** `akeelahmad8639/food-backend:1.0.1`
- **Kubernetes Cluster:** Docker Desktop Kubernetes (`v1.36.1`)
- **Application URL (port-forward / NodePort):** `http://127.0.0.1:8088` (NodePort `30080`, Ingress host `food-ordering.local`)
- **Prometheus URL:** `http://127.0.0.1:9090` (NodePort `30090`)
- **Grafana URL:** `http://127.0.0.1:3000` (NodePort `30300`)

### Summary of Completed Tasks
- **Q1 (Containerization & Kubernetes):** Created multi-stage Dockerfiles for Angular and Spring Boot, enabled Prometheus histogram buckets and env-based MySQL configuration, pushed images to Docker Hub (`akeelahmad8639`), and deployed Namespace `food-ordering`, ConfigMap, Secret, MySQL PVC (`Bound`), MySQL/Backend/Frontend Deployments & Services, resource limits, `/health` probes, and Ingress. Verified menu load, MySQL order persistence across pod restarts, and `/actuator/prometheus`.
- **Q2 (Monitoring, Dashboarding & Alerting):** Deployed Prometheus, `kube-state-metrics`, and Grafana in `monitoring` namespace. Verified `food-ordering-spring` target `UP`, executed all 3 PromQL queries, exported the `Food Ordering Application Performance` dashboard JSON, and configured & demonstrated the `High P95 HTTP Response Latency` alert rule (`>1s` for `2m` with minimum-traffic guard) firing under controlled latency load.
```

## Live verification evidence

See [live verification output](evidence/live-verification.txt) for the recorded deployment and monitoring checks.
