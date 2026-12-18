# Online Food Ordering System — Kubernetes Deployment & Monitoring (SET B — SSED AI316B)

## Student & Submission Details

| Field | Details |
|---|---|
| **Student Name** | Abhilash Raj |
| **University Roll Number** | `202401100400007` |
| **Forked GitHub Repository** | https://github.com/Abhilash38r/SSED-ESE-Set-B |
| **Upstream Instructor Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Docker Hub Backend Image** | [`abhilash2801/food-ordering-backend:1.0.0`](https://hub.docker.com/r/abhilash2801/food-ordering-backend) |
| **Docker Hub Frontend Image** | [`abhilash2801/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/abhilash2801/food-ordering-frontend) |
| **Kubernetes Cluster** | Kind (`food-cluster`, Kubernetes `v1.31.2`) with NGINX Ingress Controller |

---

## Application & Monitoring URLs

| Component | Access URL | Notes |
|---|---|---|
| **Frontend (NodePort)** | http://localhost:30080 | Accessible directly via NodePort `30080` |
| **Frontend (Ingress)** | http://food-ordering.local (or `curl -H "Host: food-ordering.local" http://localhost`) | NGINX Ingress in `food-ordering` namespace |
| **Backend Health** | http://localhost:30080/health | Proxied via Nginx to `backend:8080/health` |
| **Backend Menu API** | http://localhost:30080/api/menu | Queries MySQL `menu_items` table |
| **Backend Orders API** | http://localhost:30080/api/orders | Persists & lists orders in MySQL `orders` table |
| **Spring Actuator Metrics** | http://localhost:30080/actuator/prometheus | Exposes Micrometer & JVM Prometheus metrics |
| **Prometheus UI** | http://localhost:30090 | NodePort `30090` (`monitoring` namespace) |
| **Grafana UI** | http://localhost:30300 | NodePort `30300` (credentials: `admin` / `admin`) |

---

## Repository Structure

```text
├── backend/
│   ├── Dockerfile                  # Multi-stage Maven (builder) -> Temurin 17 JRE (runtime)
│   ├── .dockerignore
│   ├── pom.xml                     # Spring Boot 3.3.5 + Web + Actuator + Micrometer Prometheus + JDBC/MySQL
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java # /api/menu, /api/orders (MySQL), /health, controlled test params
│       └── resources/application.properties
├── frontend/
│   ├── Dockerfile                  # Multi-stage Node 20 (ng build) -> Nginx 1.27 Alpine (runtime)
│   ├── .dockerignore
│   ├── nginx.conf                  # Serves Angular SPA and proxies /api/, /actuator/, /health -> backend:8080
│   └── src/                        # Angular 18 standalone UI ("Campus Eats")
├── k8s/
│   ├── kind-config.yaml            # Kind cluster config with host ports 80, 443, 30080, 30090, 30300
│   ├── 00-namespace.yaml           # Namespace: food-ordering
│   ├── 01-configmap.yaml           # Non-sensitive DB host/port/name & server port
│   ├── 02-secret.yaml              # MySQL credentials Secret
│   ├── 03-database-pvc.yaml        # 1Gi ReadWriteOnce PVC for MySQL persistence
│   ├── 04-database.yaml            # MySQL 8.0 Deployment + ClusterIP Service (mysql:3306)
│   ├── 05-backend.yaml             # Spring Boot Deployment + ClusterIP Service (backend:8080) + probes/limits
│   ├── 06-frontend.yaml            # Angular/Nginx Deployment + NodePort Service (30080) + limits
│   └── 07-ingress.yaml             # NGINX Ingress for food-ordering.local
├── prometheus/
│   └── prometheus.yml              # Scrape config targeting backend.food-ordering.svc.cluster.local:8080
├── monitoring/
│   ├── 00-monitoring-namespace.yaml
│   ├── 01-kube-state-metrics.yaml  # Exposes kube_pod_status_ready for Pod Readiness panel
│   ├── 02-prometheus.yaml          # Prometheus Deployment + ConfigMap + NodePort (30090)
│   ├── 03-grafana-provisioning.yaml
│   └── 04-grafana.yaml             # Grafana Deployment + NodePort (30300)
├── grafana/
│   ├── food-ordering-dashboard.json # Exported "Food Ordering Application Performance" dashboard
│   └── alert-rule.yaml             # Provisioned alert rule: P95 latency > 1s for 2m with traffic guard
├── evidence/
│   ├── cli-verification.txt        # Full kubectl, API, MySQL, PromQL, and Grafana alert outputs
│   ├── 01-frontend-demo-order.png
│   ├── 02-prometheus-targets.png
│   ├── 03-promql-request-rate.png
│   ├── 04-promql-p95-latency.png
│   ├── 05-promql-5xx-rate.png
│   ├── 06-grafana-dashboard.png
│   └── 07-grafana-alert-firing.png
└── docker-compose.yml
```

---

## Q1 — Containerization & Kubernetes Deployment

### Part A: Multi-Stage Docker Builds & Registry Push

1. **Backend (`backend/Dockerfile`)**:
   - **Builder stage**: `maven:3.9.9-eclipse-temurin-17-alpine` resolves dependencies (`mvn dependency:go-offline`) and builds the executable Spring Boot JAR (`mvn clean package -DskipTests`).
   - **Runtime stage**: `eclipse-temurin:17-jre-alpine` copies only `/app/app.jar` and runs as non-root `appuser`.
   - **Environment-based MySQL configuration** in `backend/src/main/resources/application.properties`:
     `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (populated from Kubernetes `ConfigMap` and `Secret` using Kubernetes Service DNS `mysql.food-ordering.svc.cluster.local`).

2. **Frontend (`frontend/Dockerfile`)**:
   - **Builder stage**: `node:20-alpine` installs npm packages and builds the production Angular bundle (`npm run build -- --configuration production`).
   - **Runtime stage**: `nginx:1.27-alpine` serves the compiled static bundle and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.

3. **Build, Tag, and Push**:
   ```bash
   docker build -t abhilash2801/food-ordering-backend:1.0.0 ./backend
   docker build -t abhilash2801/food-ordering-frontend:1.0.0 ./frontend

   docker login -u abhilash2801
   docker push abhilash2801/food-ordering-backend:1.0.0
   docker push abhilash2801/food-ordering-frontend:1.0.0
   ```

### Part B: Kubernetes Deployment (`food-ordering` Namespace)

1. **Create Kind Cluster & Install NGINX Ingress Controller**:
   ```bash
   kind create cluster --name food-cluster --config k8s/kind-config.yaml
   kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/main/deploy/static/provider/kind/deploy.yaml
   kubectl wait --namespace ingress-nginx --for=condition=ready pod --selector=app.kubernetes.io/component=controller --timeout=120s
   ```
   *(If using local images in Kind before/without pulling from Docker Hub:)*
   ```bash
   kind load docker-image abhilash2801/food-ordering-backend:1.0.0 --name food-cluster
   kind load docker-image abhilash2801/food-ordering-frontend:1.0.0 --name food-cluster
   ```

2. **Apply Q1 Manifests**:
   ```bash
   kubectl apply -f k8s/00-namespace.yaml \
                 -f k8s/01-configmap.yaml \
                 -f k8s/02-secret.yaml \
                 -f k8s/03-database-pvc.yaml \
                 -f k8s/04-database.yaml \
                 -f k8s/05-backend.yaml \
                 -f k8s/06-frontend.yaml \
                 -f k8s/07-ingress.yaml
   ```

3. **Key Configurations Implemented**:
   - **Namespace**: `food-ordering` (`k8s/00-namespace.yaml`)
   - **ConfigMap & Secret**: `food-ordering-config` (`DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `DB_NAME=food`, `SERVER_PORT=8080`) and `mysql-secret` (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
   - **MySQL Persistence**: `mysql-pvc` (`1Gi`, `ReadWriteOnce`, dynamically provisioned on Kind `standard` StorageClass and mounted at `/var/lib/mysql`).
   - **Services**: `mysql` (`ClusterIP:3306`), `backend` (`ClusterIP:8080`), `frontend` (`NodePort:80->30080`), plus `food-ordering-ingress` (`host: food-ordering.local`).
   - **Resource Requests/Limits & Probes**: Configured on `frontend`, `backend`, and `mysql`; backend uses HTTP `GET /health` for both `readinessProbe` and `livenessProbe`.

### Q1 Verification Commands & Observed Output

```bash
kubectl get pods,svc,pvc,ingress -n food-ordering
```

- All 3 pods (`backend`, `frontend`, `mysql`) are `1/1 Running` (`0` restarts).
- `mysql-pvc` is `Bound` (`1Gi`, `RWO`, `standard`).
- Menu retrieval & order submission verified via both `http://localhost:30080` and `http://food-ordering.local` (`Host` header), with orders persisted in MySQL `orders` table (full logs in [evidence/cli-verification.txt](evidence/cli-verification.txt)):

```bash
curl -s http://localhost:30080/health
# {"status":"ok"}

curl -s http://localhost:30080/api/menu
# [{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]

curl -s -X POST http://localhost:30080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
# {"totalAmount":249,"orderId":"FOOD-1797586160464","items":[...],"message":"Demo order received"}
```

![Frontend Demo Order](evidence/01-frontend-demo-order.png)

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A: Spring Boot Metrics, Prometheus Setup & Target Verification

1. **Application Instrumentation**:
   - `spring-boot-starter-actuator` and `micrometer-registry-prometheus` are enabled in `backend/pom.xml`.
   - `application.properties` exposes `health,info,prometheus` and enables histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) so `http_server_requests_seconds_bucket` supports accurate `histogram_quantile` calculation.

2. **Deploy Monitoring Stack (`monitoring` Namespace)**:
   ```bash
   kubectl apply -f monitoring/00-monitoring-namespace.yaml \
                 -f monitoring/01-kube-state-metrics.yaml \
                 -f monitoring/02-prometheus.yaml \
                 -f monitoring/03-grafana-provisioning.yaml

   kubectl create configmap grafana-dashboard-food-ordering \
     --from-file=food-ordering-dashboard.json=grafana/food-ordering-dashboard.json \
     -n monitoring --dry-run=client -o yaml | kubectl apply -f -

   kubectl create configmap grafana-alerting-rules \
     --from-file=alert-rule.yaml=grafana/alert-rule.yaml \
     -n monitoring --dry-run=client -o yaml | kubectl apply -f -

   kubectl apply -f monitoring/04-grafana.yaml
   ```

3. **Prometheus Scrape Configuration (`prometheus/prometheus.yml`)**:
   Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every `15s` under job `food-ordering-spring`, and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` for Pod readiness. Both targets report **`UP`**:

   ![Prometheus Targets](evidence/02-prometheus-targets.png)

### PromQL Queries & Interpretation

1. **Query 1 — HTTP Request Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - **Interpretation**: Calculates the total per-second rate of incoming HTTP requests across all endpoints and status codes averaged over a 5-minute sliding window. Observed value during traffic testing: **`1.0877 req/s`** (peaking around `~1.22 req/s`).
   - ![PromQL Query 1](evidence/03-promql-request-rate.png)

2. **Query 2 — 95th Percentile HTTP Response Latency**:
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   - **Interpretation**: Aggregates Prometheus histogram bucket rates across all labels except `le` (upper bucket bound) and computes the 95th percentile (`0.95`) response time in seconds—meaning 95% of requests completed faster than this value. Observed value during simulated slow traffic (`delayMs=1600`): **`1.7657 s`** (dropping to `1.4719 s` as traffic cooled).
   - ![PromQL Query 2](evidence/04-promql-p95-latency.png)

3. **Query 3 — HTTP 5xx Response Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - **Interpretation**: Filters `http_server_requests_seconds_count` for server error status codes (`500`–`599`) and computes errors per second over `[5m]`. Observed value after sending simulated `500` responses via `/api/menu?fail=true`: **`0.0421 req/s`**.
   - ![PromQL Query 3](evidence/05-promql-5xx-rate.png)

---

### Part B: Grafana Dashboard (`Food Ordering Application Performance`)

Exported JSON: [`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json)

| Panel | Visualization | Query |
|---|---|---|
| **HTTP Request Rate Over Time** | Time series (`req/s`) | `sum(rate(http_server_requests_seconds_count[5m]))` |
| **95th Percentile HTTP Response Latency** | Time series (`s`, threshold line at `1s`) | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` |
| **HTTP 5xx Response Rate** | Time series (`req/s`, `noValue: 0`) | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` |
| **Backend Pod Readiness (kube-state-metrics)** | Stat panel | `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` |

![Grafana Dashboard](evidence/06-grafana-dashboard.png)

---

### Part C: Grafana Alert Rule & Controlled Demonstration

Provisioned rule: [`grafana/alert-rule.yaml`](grafana/alert-rule.yaml)

- **Rule Name**: `High Backend P95 Latency (> 1s for 2m)`
- **Folder / Group**: `Food Ordering Alerts` / `FoodOrderingAlerts`
- **Evaluation Interval**: `30s` | **Pending Period (`for`)**: `2m`
- **Queries & Condition (`C`)**:
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - `C`: `($A > 1) && ($B > 0.05)`
- **Avoiding False Alerts When There Is No Traffic**:
  - Expression `B` enforces a **minimum-traffic guard** (`$B > 0.05` req/s) so the alert only fires when meaningful traffic is present.
  - `noDataState: OK` and `execErrState: OK` ensure empty histogram windows (`NaN` when zero requests arrive) do not trigger false alerts.
- **Controlled Demonstration**:
  - Sent concurrent requests to `http://localhost:30080/api/menu?delayMs=1600` for >2.5 minutes (`p95 ≈ 1.76 s`, `rate ≈ 1.13 req/s`).
  - The alert transitioned from `Normal` -> `Pending` -> **`Firing`** (`1 firing`, health `ok`).

![Grafana Alert Firing](evidence/07-grafana-alert-firing.png)
