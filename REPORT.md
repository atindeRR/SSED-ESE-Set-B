# SSED (AI316B) End-Semester Examination Report — Set B

| Field | Details |
|---|---|
| **Student Name** | SuJaL KuMaR |
| **University Roll No** | `202401100400193` |
| **Course / Paper** | SSED (AI316B) — Set B |
| **Task** | Deployment and Monitoring of an Online Food Ordering System |
| **Forked GitHub Repository** | https://github.com/SuJaLKuMaR-2511/SSED-ESE-Set-B (`master`) |
| **Pull Request URL** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/48 |
| **Docker Hub Backend Image** | `skumar0077/food-ordering-backend:1.0.0` (https://hub.docker.com/r/skumar0077/food-ordering-backend) |
| **Docker Hub Frontend Image** | `skumar0077/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/skumar0077/food-ordering-frontend) |

---

## Q1. Containerization and Kubernetes Deployment (50 Marks)

### Part A — Docker Containerization

1. **Backend (`backend/Dockerfile` & Spring Boot API):**
   - Built using a two-stage Dockerfile: `maven:3.9-eclipse-temurin-17` compiles and packages `food-api-1.0.0.jar`, and `eclipse-temurin:17-jre-alpine` runs the JAR as a non-root user (`appuser`).
   - Updated `backend/src/main/java/edu/lab/food/MenuController.java` to persist `menu_items` and `orders` in MySQL using `JdbcTemplate` and added controlled testing parameters (`?delayMs=` and `?simulateError=true`) for latency and 5xx monitoring verification.
   - Updated `backend/src/main/resources/application.properties` to read `APP_PORT`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` from environment variables, and enabled Micrometer HTTP histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).

2. **Frontend (`frontend/Dockerfile` & Nginx):**
   - Built using a two-stage Dockerfile: `node:20-alpine` runs `ng build --configuration production`, and `nginx:1.27-alpine` serves the compiled static bundle from `/usr/share/nginx/html`.
   - `frontend/nginx.conf` proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.

3. **Registry Push Verification:**
   - `skumar0077/food-ordering-backend:1.0.0` pushed (`digest: sha256:0969e3679441fad0739c62cfe3b17846e8fc732b1166bf2d086be0f2151dde87`)
   - `skumar0077/food-ordering-frontend:1.0.0` pushed (`digest: sha256:5d49ba0043d564101631267b9e1a9b8bbb51dab46dd92ecd9983eb27f7cf110f`)

![Docker Images and Registry Push](screenshots/01-docker-images-push.png)

### Part B — Kubernetes Deployment (`food-ordering` Namespace)

All manifests under `k8s/` were applied to the local Docker Desktop Kubernetes (`v1.36.1`) cluster:

- `k8s/00-namespace.yaml` — Namespace `food-ordering`
- `k8s/01-configmap.yaml` — Non-sensitive configuration (`MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `APP_PORT`, `SPRING_DATASOURCE_URL` pointing to `mysql.food-ordering.svc.cluster.local:3306/food`)
- `k8s/02-secret.yaml` — Sensitive MySQL credentials (`food-secret`)
- `k8s/03-database-pvc.yaml` — `1Gi` PVC (`mysql-pvc`), dynamically bound to the `standard` StorageClass
- `k8s/04-database.yaml` — `mysql:8.0` Deployment with `mysqladmin ping` probes, PVC mount (`subPath: mysql`), and `ClusterIP` Service (`mysql:3306`)
- `k8s/05-backend.yaml` — Backend Deployment with `wait-for-mysql` initContainer, CPU/memory requests & limits, `/health` liveness/readiness probes, and `ClusterIP` Service (`backend:8080`)
- `k8s/06-frontend.yaml` — Frontend Deployment with CPU/memory requests & limits and `NodePort` Service (`80:30080`)
- `k8s/07-ingress.yaml` — Standard Ingress manifest for `food-ordering.local`

![Kubernetes Deployment Verification](screenshots/02-k8s-pods-svc-pvc.png)

### Part C — Functional Verification (Menu & Demo Order)

Accessed the frontend via `kubectl port-forward -n food-ordering svc/frontend 8080:80` at `http://localhost:8080`:
- Menu items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`) loaded from MySQL via `/api/menu`.
- Placed demo orders via the UI and API (`FOOD-1797583259072`, `FOOD-1797583259089`, `FOOD-1797583694296`), verified persisted in MySQL via `GET /api/orders`.

![Frontend UI and Demo Order](screenshots/03-frontend-app-order.png)

---

## Q2. Performance Monitoring, Dashboarding and Alerting (50 Marks)

### Part A — Application Metrics & Prometheus

1. **Metrics Endpoint (`/actuator/prometheus`):** Verified that Spring Boot Actuator + Micrometer export `http_server_requests_seconds_bucket`, `_count`, `_sum`, `_max`, and JVM/process metrics.
2. **Scrape Configuration (`prometheus/prometheus.yml` & `monitoring/02-prometheus.yaml`):** Configured Prometheus to scrape `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080` every `15s`. Both targets show `UP`.

![Prometheus Targets](screenshots/04-prometheus-targets.png)

![Actuator Metrics and Orders Verification](screenshots/10-actuator-prometheus-metrics.png)

3. **PromQL Queries Executed & Explained:**

- **Query 1 — HTTP Request Rate:**
  ```promql
  sum(rate(http_server_requests_seconds_count[5m]))
  ```
  Calculates total HTTP requests per second across all routes and status codes over a 5-minute rate window (`0.464358 req/s` observed).

  ![PromQL Query 1](screenshots/05-promql-query1-rate.png)

- **Query 2 — 95th Percentile HTTP Response Latency:**
  ```promql
  histogram_quantile(
    0.95,
    sum by (le) (
      rate(http_server_requests_seconds_bucket[5m])
    )
  )
  ```
  Aggregates histogram buckets by upper bound `le` and estimates the 95th percentile latency (`1.73808 s` observed under controlled slow traffic).

  ![PromQL Query 2](screenshots/06-promql-query2-p95.png)

- **Query 3 — HTTP 5xx Response Rate:**
  ```promql
  sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
  ```
  Measures the rate of HTTP `5xx` server errors per second (`0.036291 req/s` observed during simulated 5xx error requests).

  ![PromQL Query 3](screenshots/07-promql-query3-5xx.png)

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)

Exported to `monitoring/grafana-dashboard.json`. Connected to Prometheus (`uid: prometheus`) with all four required panels:
1. **HTTP Request Rate Over Time** (`timeseries`)
2. **95th Percentile HTTP Response Latency** (`timeseries` with `1s` threshold line)
3. **HTTP 5xx Response Rate** (`timeseries`)
4. **Backend Pod Availability & Readiness** (`stat` using `kube-state-metrics`: `1` Ready pod)

![Grafana Dashboard](screenshots/08-grafana-dashboard.png)

### Part C — Alerting (`High p95 HTTP Response Latency`)

Exported to `monitoring/grafana-alert-rule.json`:
- **Rule Name:** `High p95 HTTP Response Latency` (Folder: `Food Ordering Alerts`, Group: `food-ordering-latency-alerts`, Interval: `10s`, Pending Period: `for 2m`)
- **Expression:**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))))
  and
  (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)
  ```
- **Threshold Condition:** `A > 1` (1 second) for 2 consecutive minutes.
- **Zero-Traffic Protection:** Combining the quantile query with `and (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)` ensures no alert evaluates when request volume is zero or negligible, and `noDataState: "OK"` prevents false positives during idle periods.
- **Controlled Test Verification:** Sending `/api/menu?delayMs=1500` requests pushed p95 latency above `1s` (`1.67s–1.74s`) for over 2 minutes, transitioning the rule from `Pending` to **`Firing`**.

![Grafana Alert Rule Firing](screenshots/09-grafana-alert-rule.png)
