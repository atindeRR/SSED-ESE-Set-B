# SSED (AI316B) — End Semester Examination (SET B)
## Deployment and Monitoring of an Online Food Ordering System in Kubernetes

| Particular | Details |
|---|---|
| **Student Name** | Akeel Ahmad |
| **University Roll Number** | 202401100400020 |
| **Course / Subject** | SSED (AI316B) — SET B |
| **Forked GitHub Repository** | https://github.com/akeelsheikh/SSED-ESE-Set-B |
| **Upstream Instructor Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Docker Hub Profile** | https://hub.docker.com/u/akeelahmad8639 |
| **Frontend Container Image** | `akeelahmad8639/food-frontend:1.0.0` (`:latest`) |
| **Backend Container Image** | `akeelahmad8639/food-backend:1.0.1` (`:latest`) |
| **Kubernetes Cluster** | Docker Desktop Kubernetes (`v1.36.1`, StorageClass: `standard`) |

---

## Executive Summary

The supplied **Campus Eats** Online Food Ordering System (Angular 18 frontend, Java 17 Spring Boot 3.3.5 backend, and MySQL 8.0 database) was containerized using multi-stage Docker builds, pushed to Docker Hub (`akeelahmad8639`), and deployed to Kubernetes under the `food-ordering` Namespace with ConfigMap, Secret, PVC storage persistence, CPU/memory requests & limits, `/health` probes, ClusterIP Services, NodePort (`30080`), and Ingress (`food-ordering.local`).

For monitoring, Prometheus, `kube-state-metrics`, and Grafana were deployed in the `monitoring` Namespace. Spring Boot Micrometer histogram metrics (`/actuator/prometheus`) were scraped via Kubernetes Service DNS (`backend.food-ordering.svc.cluster.local:8080`), verified with PromQL queries, visualized in the **Food Ordering Application Performance** Grafana dashboard, and protected by a latency alert rule (**High P95 HTTP Response Latency**) verified to transition to `firing` under controlled load.

---

## Q1. Containerization and Kubernetes Deployment (50 Marks)

### Part A — Docker Containerization

1. **Backend (`backend/Dockerfile`)**
   - **Stage 1 (`maven:3.9.9-eclipse-temurin-17-alpine`)**: Resolves Maven dependencies (`mvn dependency:go-offline -B`) and builds `food-api-1.0.0.jar`.
   - **Stage 2 (`eclipse-temurin:17-jre-alpine`)**: Creates a non-root user (`appuser`), copies the compiled JAR, exposes port `8080`, and runs `java -jar /app/app.jar`.
   - **Source & Configuration Updates**:
     - `backend/src/main/resources/application.properties`: Configured MySQL via environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`), exposed `health,info,prometheus` actuator endpoints, and enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so Micrometer emits `http_server_requests_seconds_bucket`.
     - `backend/src/main/java/edu/lab/food/MenuController.java`: Serves `/api/menu`, `/api/orders` (persisted into MySQL `demo_orders` table via `JdbcTemplate`), `/api/health`, and `/health`.
2. **Frontend (`frontend/Dockerfile` & `frontend/nginx.conf`)**
   - **Stage 1 (`node:20-alpine`)**: Installs dependencies and runs `ng build --configuration production`.
   - **Stage 2 (`nginx:1.27-alpine`)**: Serves `/app/dist/food-ui/browser` and configures Nginx reverse proxy rules for `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
3. **Registry Push**:
   - `docker push akeelahmad8639/food-frontend:1.0.0` (`sha256:e4a17ed206436f546ef0409e3e9d53c65b6932dc99aab8a95ea0777cd821a399`)
   - `docker push akeelahmad8639/food-backend:1.0.1` (and `1.0.0` / `latest`)

### Part B — Kubernetes Deployment (`food-ordering` Namespace)

| Manifest | Resource(s) | Purpose |
|---|---|---|
| `k8s/00-namespace.yaml` | Namespace `food-ordering` | Isolates all application workloads |
| `k8s/01-configmap.yaml` | ConfigMap `food-config` | Non-sensitive DB host (`mysql.food-ordering.svc.cluster.local`), port (`3306`), DB name (`food`), `SERVER_PORT` (`8080`), and JDBC URL |
| `k8s/02-secret.yaml` | Secret `mysql-secret` | Stores `MYSQL_ROOT_PASSWORD`, `MYSQL_USER`, and `MYSQL_PASSWORD` |
| `k8s/03-database-pvc.yaml` | PVC `mysql-pvc` | `1Gi`, `ReadWriteOnce`, bound to `standard` StorageClass |
| `k8s/04-database.yaml` | Deployment + ClusterIP Service `mysql` | MySQL 8.0 with `Recreate` strategy, `/var/lib/mysql` PVC mount, `mysqladmin ping` probes |
| `k8s/05-backend.yaml` | Deployment + ClusterIP Service `backend` | `wait-for-mysql` initContainer, resource requests (`200m`/`256Mi`) & limits (`500m`/`512Mi`), `startupProbe`, `readinessProbe`, and `livenessProbe` on `/health:8080` |
| `k8s/06-frontend.yaml` | Deployment + NodePort Service `frontend` | Resource requests (`50m`/`64Mi`) & limits (`200m`/`128Mi`), HTTP probes on `/`, NodePort `30080` |
| `k8s/07-ingress.yaml` | Ingress `food-ordering-ingress` | Routes `food-ordering.local` `/` → `frontend:80` |

### Q1 Verification Evidence (Observed Live Output)

- **Pods, Services, and PVC (`kubectl get pods,svc,pvc -n food-ordering`)**:
  ```text
  NAME                            READY   STATUS    RESTARTS   AGE
  pod/backend-6767467545-qkrvn    1/1     Running   0          4m19s
  pod/frontend-778c8c4cdf-6jhbl   1/1     Running   0          68m
  pod/mysql-55f57c9dc4-wfwrs      1/1     Running   0          58m

  NAME               TYPE        CLUSTER-IP     EXTERNAL-IP   PORT(S)        AGE
  service/backend    ClusterIP   10.96.95.236   <none>        8080/TCP       68m
  service/frontend   NodePort    10.96.21.90    <none>        80:30080/TCP   68m
  service/mysql      ClusterIP   10.96.76.209   <none>        3306/TCP       68m

  NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
  persistentvolumeclaim/mysql-pvc   Bound    pvc-064cdf2e-dc39-4e2b-84d4-e91f60fca47f   1Gi        RWO            standard
  ```
- **Endpoint Connectivity (`http://127.0.0.1:8088`)**:
  - `GET /health` → `{"status":"ok"}`
  - `GET /api/menu` → returns Margherita Pizza (`₹249`), Veg Burger (`₹129`), Pasta Alfredo (`₹199`)
  - `POST /api/orders` → `{"orderId":"FOOD-1797588940735","persisted":true,"message":"Demo order received"}`
  - **Persistence Verification**: Restarted `deployment/mysql` (`kubectl rollout restart deployment/mysql -n food-ordering`) and verified previously submitted orders (`FOOD-1797585241962`, `FOOD-1797585123877`) remained intact in MySQL.

---

## Q2. Performance Monitoring, Dashboarding and Alerting (50 Marks)

### Part A — Application Metrics & Prometheus

- **Metrics Endpoint**: `GET /actuator/prometheus` returned `HTTP 200` exposing `http_server_requests_seconds_bucket`, `http_server_requests_seconds_count`, `http_server_requests_seconds_sum`, and `http_server_requests_seconds_max`.
- **Prometheus Scrape Configuration (`prometheus/prometheus.yml` & `k8s/08-monitoring.yaml`)**:
  - Scrapes `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` (`15s` interval) and `kube-state-metrics.monitoring.svc.cluster.local:8080` at `/metrics`.
  - Both targets verified **`up`** in Prometheus (`http://127.0.0.1:9090/targets`).

#### PromQL Queries & Observed Results

| # | Query | Recorded Live Result | Interpretation |
|---|---|---|---|
| 1 | `sum(rate(http_server_requests_seconds_count[5m]))` | `0.4474 req/s` (`0.4647 req/s` in earlier run) | Total HTTP request throughput per second across all routes over a 5-minute rate window |
| 2 | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `1.8954 s` (`1.7480 s` in earlier run) | 95th percentile HTTP response time across all requests, derived by aggregating histogram bucket rates across `le` |
| 3 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Empty vector (`0` errors/sec) | Rate of HTTP `5xx` server failures per second; empty when no `5xx` responses occurred (`or vector(0)` plots `0` in Grafana) |

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)

Provisioned via `grafana/food-ordering-dashboard.json` and `k8s/09-grafana-configmaps.yaml` (accessible at `http://127.0.0.1:3000/d/food-ordering-perf`, credentials `admin`/`admin`):

1. **HTTP Request Rate Over Time** (`timeseries`, `reqps`): `sum(rate(http_server_requests_seconds_count[5m]))`
2. **95th Percentile HTTP Response Latency** (`timeseries`, `s`, `1s` threshold line): `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
3. **HTTP 5xx Response Rate** (`timeseries`, `reqps`): `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`
4. **Backend Pod Readiness** (`stat`, `kube-state-metrics`): `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` → observed value **`1`**

### Part C — Grafana Alert Rule & Controlled Firing Demonstration

- **Rule Name**: `High P95 HTTP Response Latency` (`grafana/alert-rule.yaml`)
- **Evaluation Interval**: `30s` | **Pending (`for`) Duration**: `2m`
- **Alert Expression**:
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m]))) > 1)
  and
  (sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m])) > 0.05)
  ```
- **False-Alert Prevention**:
  - Requires minimum traffic (`> 0.05 req/s`, i.e., >3 requests/minute) via `and`.
  - Configured `noDataState: OK` so idle periods (`NaN` from `histogram_quantile` or empty vector) resolve cleanly as `Normal/OK`.
- **Verification**: Sent controlled slow requests (`/api/menu?delayMs=1600`) for >2 minutes; rule transitioned `inactive` → `pending` → **`firing`** (`health: ok`, `activeAt: 2026-12-18T10:05:40Z` in `evidence/live-verification.txt`).

---

## GitHub Pull Request & Moodle Submission Details

- **Forked Repository URL**: `https://github.com/akeelsheikh/SSED-ESE-Set-B`
- **Create PR URL**: `https://github.com/atindeRR/SSED-ESE-Set-B/compare/master...akeelsheikh:SSED-ESE-Set-B:master`
- **PR Description**:
  - **Name**: Akeel Ahmad
  - **University Roll Number**: 202401100400020
  - **Images**: `akeelahmad8639/food-frontend:1.0.0`, `akeelahmad8639/food-backend:1.0.1`
  - **Access URLs**: `http://127.0.0.1:8088` (NodePort `30080`), Prometheus `http://127.0.0.1:9090` (NodePort `30090`), Grafana `http://127.0.0.1:3000` (NodePort `30300`)
  - **Summary**: Completed Q1 Dockerization & Kubernetes deployment (`food-ordering` Namespace, ConfigMap, Secret, PVC, MySQL/Backend/Frontend Deployments & Services, resource limits, `/health` probes, Ingress) and Q2 Prometheus scraping, PromQL verification, Grafana dashboard export, and latency alert firing demonstration.
