# SSED (AI316B) End-Semester Examination — SET B Report

**Task:** Deployment and Monitoring of an Online Food Ordering System (`Campus Eats`)

| Particular | Details |
|---|---|
| **Student Name** | Akshat Gupta |
| **University Roll No.** | `202401100400023` |
| **Class** | AIML-A |
| **Forked GitHub Repository** | https://github.com/akshat-xcode/SSED-ESE-Set-B |
| **Pull Request URL** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/65 |
| **Backend Docker Image** | `akshat1818/food-backend:1.0.0` (https://hub.docker.com/r/akshat1818/food-backend) |
| **Frontend Docker Image** | `akshat1818/food-frontend:1.0.0` (https://hub.docker.com/r/akshat1818/food-frontend) |
| **Application URL** | `http://localhost:30080` |
| **Prometheus URL** | `http://localhost:30090` |
| **Grafana URL** | `http://localhost:30030` (`admin` / `admin`) |

---

## Q1. Containerization and Kubernetes Deployment of the Online Food Ordering System (50 Marks)

### Part A — Docker Containerization & Registry Push
1. **Backend (`backend/Dockerfile`):**
   - Multi-stage build: Stage 1 (`maven:3.9-eclipse-temurin-17`) compiles and packages the Spring Boot JAR (`mvn -B package -DskipTests`); Stage 2 (`eclipse-temurin:17-jre-alpine`) runs `/app/app.jar` on port `8080`.
   - MySQL connectivity is injected via environment variables `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` (`backend/src/main/resources/application.properties`).
   - Enabled Micrometer Prometheus histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) for P95 latency monitoring.
2. **Frontend (`frontend/Dockerfile` & `frontend/nginx.conf`):**
   - Multi-stage build: Stage 1 (`node:20-alpine`) builds the Angular 18 production bundle (`npm run build` -> `dist/food-ui/browser`); Stage 2 (`nginx:1.27-alpine`) serves static assets on port `80` and reverse-proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
3. **Build & Push Commands:**
   ```bash
   docker build -t akshat1818/food-backend:1.0.0 ./backend
   docker build -t akshat1818/food-frontend:1.0.0 ./frontend
   docker push akshat1818/food-backend:1.0.0
   docker push akshat1818/food-frontend:1.0.0
   ```

### Part B — Kubernetes Manifests (`food-ordering` Namespace)
- **`k8s/00-namespace.yaml`:** Creates Namespace `food-ordering`.
- **`k8s/01-configmap.yaml`:** ConfigMap `food-config` storing `MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, and `SPRING_DATASOURCE_URL`.
- **`k8s/02-secret.yaml`:** Secret `mysql-secret` storing `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.
- **`k8s/03-database-pvc.yaml`:** PersistentVolumeClaim `mysql-pvc` (`1Gi`, `ReadWriteOnce`, dynamically `Bound`).
- **`k8s/04-database.yaml`:** `mysql:8.0` Deployment mounting `mysql-pvc` at `/var/lib/mysql` + `ClusterIP` Service `mysql` on port `3306`.
- **`k8s/05-backend.yaml`:** `backend` Deployment (`2` replicas, CPU/memory requests & limits, `livenessProbe` and `readinessProbe` on `GET /health:8080`) + `ClusterIP` Service `backend` on port `8080`.
- **`k8s/06-frontend.yaml`:** `frontend` Deployment (`2` replicas, CPU/memory requests & limits, HTTP probes on `/`) + `NodePort` Service `frontend` (`80:30080`).
- **`k8s/07-ingress.yaml`:** Ingress `food-ingress` routing `/api`, `/actuator`, and `/`.

### Q1 Verification & Evidence

#### Screenshot 1 — Kubernetes Pods, Services, PVC & Ingress
- **Command to run:** `kubectl get pods,svc,pvc -n food-ordering`
- **Observed Status:** `backend` (`2/2 Running`), `frontend` (`2/2 Running`), `mysql` (`1/1 Running`), `mysql-pvc` (`Bound`, `1Gi`), `frontend` NodePort (`80:30080`).

![Screenshot 1: Kubernetes pods, services, PVC, and ingress in food-ordering namespace](./screenshots/01-k8s-status.png)

#### Screenshot 2 — Live Application UI & Demo Order Response
- **URL:** `http://localhost:30080/`
- **Action:** Click **"Place demo order"** so the order confirmation banner (`Demo order received — FOOD-...`) is visible.
- **API Verification:**
  - `GET http://localhost:30080/health` -> `{"status":"ok"}`
  - `GET http://localhost:30080/api/menu` -> Returns Margherita Pizza, Veg Burger, Pasta Alfredo
  - `POST http://localhost:30080/api/orders` -> `{"orderId":"FOOD-1797584750268","message":"Demo order received"}`

![Screenshot 2: Campus Eats Angular frontend showing menu items and live demo order confirmation](./screenshots/02-frontend-order.png)

---

## Q2. Performance Monitoring, Dashboarding and Alerting (50 Marks)

### Part A — Spring Boot Metrics & Prometheus Scrape
- Spring Boot Actuator + Micrometer Prometheus registry exposes `/actuator/prometheus` with `http_server_requests_seconds_bucket`, `http_server_requests_seconds_count`, `http_server_requests_seconds_sum`, and JVM/process metrics.
- Prometheus (`prometheus/prometheus.yml` and `k8s/08-monitoring.yaml`, `monitoring` namespace) scrapes:
  - `food-ordering-spring` (`backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) -> **UP**
  - `kube-state-metrics` (`kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`) -> **UP**
  - `prometheus` (`localhost:9090/metrics`) -> **UP**

#### Screenshot 3 — Backend `/actuator/prometheus` Endpoint
- **URL:** `http://localhost:30080/actuator/prometheus`

![Screenshot 3: Spring Boot Actuator Prometheus metrics endpoint (/actuator/prometheus)](./screenshots/03-actuator-prometheus.png)

#### Screenshot 4 — Prometheus Scrape Targets (`UP`)
- **URL:** `http://localhost:30090/targets`

![Screenshot 4: Prometheus /targets showing food-ordering-spring, kube-state-metrics, and prometheus UP](./screenshots/04-prometheus-targets.png)

#### PromQL Queries & Interpretation

1. **Query 1 — HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - *Explanation:* Calculates the total per-second HTTP request rate across all backend Pods, routes, and status codes over a 5-minute sliding window. Observed value: `0.1565 req/s`.

2. **Query 2 — 95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   - *Explanation:* Aggregates histogram bucket rates by bucket upper bound `le` across backend replicas and computes the 95th percentile response time in seconds (95% of requests finish faster than this value). Observed value: `0.661s` under mixed traffic (`> 1s` during controlled spike).

3. **Query 3 — HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - *Explanation:* Measures the rate of HTTP `5xx` server errors per second over 5 minutes (`0` during healthy operation).

#### Screenshot 5 — Three PromQL Queries Output
- **URL:** `http://localhost:30090/graph`

![Screenshot 5a: PromQL Query 1 — HTTP Request Rate](./screenshots/05a-promql-rate.png)

![Screenshot 5b: PromQL Query 2 — 95th Percentile HTTP Response Latency (Header)](./screenshots/05b-promql-p95-latency.png)

![Screenshot 5b2: PromQL Query 2 — 95th Percentile HTTP Response Latency (Graph)](./screenshots/05b2-promql-p95-graph.png)

![Screenshot 5c: PromQL Query 3 — HTTP 5xx Response Rate](./screenshots/05c-promql-5xx-rate.png)

---

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)
- Connected Grafana (`http://localhost:30030`) to Prometheus (`http://prometheus.monitoring.svc.cluster.local:9090`).
- Created & exported dashboard JSON: `grafana/food-ordering-dashboard.json` with 4 panels:
  1. **HTTP Request Rate Over Time** (`timeseries`): `sum(rate(http_server_requests_seconds_count[5m]))`
  2. **95th Percentile HTTP Response Latency** (`timeseries`): `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  3. **HTTP 5xx Response Rate** (`timeseries`): `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`
  4. **Backend Pod Availability / Readiness** (`stat`, via `kube-state-metrics`): `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` -> **`2` Ready Pods**

#### Screenshot 6 — Grafana 4-Panel Dashboard
- **URL:** `http://localhost:30030/` (`admin` / `admin` -> Dashboards -> `Food Ordering` -> **Food Ordering Application Performance**)

![Screenshot 6a: Grafana Dashboard Top Panels — HTTP Request Rate & P95 Response Latency](./screenshots/06a-grafana-dashboard-top.png)

![Screenshot 6b: Grafana Dashboard Bottom Panels — HTTP 5xx Error Rate & Ready Backend Pods](./screenshots/06b-grafana-dashboard-bottom.png)

---

### Part C — Grafana Alert Rule & Controlled Firing Demonstration
- **Rule Definition:** `grafana/alert-rule.yaml`
- **Rule Name:** `High API P95 Latency (>1s for 2m)` (`Folder: Food Ordering Alerts`)
- **Evaluation Interval & Pending Duration:** Evaluated every `10s`, fires after `for: 2m` (`120s`).
- **Alert Expression (with Minimum-Traffic Guard):**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri=~"/api/.*"}[2m]))) > 1)
  and
  (sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[2m])) > 0.05)
  ```
- **False-Alert Prevention:** When no API requests arrive, `rate(...[2m])` becomes `0` and `histogram_quantile` evaluates to `NaN`. Pairing the latency threshold with `sum(rate(...)) > 0.05` (minimum 3 API requests/min) and `noDataState: OK` guarantees alerts only trigger under active traffic.
- **Controlled Latency Test Evidence:** Generated delayed requests (`GET /api/menu?delayMs=1800`) and verified the rule state progression:
  ```text
  t=44s  | rule.state=inactive | alert.state=Normal (NoData)
  t=65s  | rule.state=pending  | alert.state=Pending
  t=160s | rule.state=pending  | alert.state=Pending
  t=170s | rule.state=firing   | alert.state=Alerting
  ```

#### Screenshot 7 — Grafana Alert Rule & Evaluation Status
- **URL:** `http://localhost:30030/alerting/list`

![Screenshot 7a: Grafana Alerting List — High API P95 Latency (>1s for 2m)](./screenshots/07a-grafana-alert-list.png)

![Screenshot 7b: Grafana Alert Rule Query and Conditions View](./screenshots/07b-grafana-alert-rule-query.png)
