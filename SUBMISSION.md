# SSED (AI316B) ESE Set B — Submission Document

## Student & Repository Details

| Field | Details |
|---|---|
| **Student Name** | Akshit Jawla |
| **University Roll Number** | `202401100400026` |
| **Course / Paper** | SSED (AI316B) — Set B |
| **Application** | Online Food Ordering System (Angular 18 + Spring Boot 3.3.5 + MySQL 8.0) |
| **Forked GitHub Repository** | https://github.com/Akshit0219/SSED-ESE-Set-B |
| **Original Instructor Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Pull Request URL** | `<PASTE_YOUR_GITHUB_PR_URL_HERE>` |

---

## Q1 — Containerization & Kubernetes Deployment (50 Marks)

### Part A — Docker Containerization & Registry Push

Both application tiers were containerized using multi-stage builds to separate build-time dependencies from minimal runtime images:

- **Backend ([`backend/Dockerfile`](backend/Dockerfile)):**
  - Build stage: `maven:3.9.9-eclipse-temurin-17-alpine` compiles and packages the Spring Boot executable JAR.
  - Runtime stage: `eclipse-temurin:17-jre-alpine` runs `app.jar` under a non-root user (`appuser`).
  - Image: **`vermithor1/food-backend:1.0.0`** (`sha256:249eb8e70d5c6286a3124836f8df7c7a331d8c2092829b0e8c562d276ba0a01b`)
  - Registry Link: https://hub.docker.com/r/vermithor1/food-backend
- **Frontend ([`frontend/Dockerfile`](frontend/Dockerfile)):**
  - Build stage: `node:20-alpine` builds the production Angular 18 bundle (`dist/food-ui/browser`).
  - Runtime stage: `nginx:1.27-alpine` serves the static SPA and proxies `/api/` and `/actuator/` to `http://backend:8080`.
  - Image: **`vermithor1/food-frontend:1.0.0`** (`sha256:8c348f3243b5eb974b5da7b55cdfee8ad85d687a263128bf559493b584e0a650`)
  - Registry Link: https://hub.docker.com/r/vermithor1/food-frontend
- **Environment-Driven MySQL Configuration ([`backend/src/main/resources/application.properties`](backend/src/main/resources/application.properties)):**
  - Configured `SERVER_PORT`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` via environment variables.

### Part B — Kubernetes Manifests (`food-ordering` Namespace)

| Manifest | Resource(s) | Purpose |
|---|---|---|
| [`k8s/00-namespace.yaml`](k8s/00-namespace.yaml) | `Namespace/food-ordering` | Isolates all Online Food Ordering resources |
| [`k8s/01-configmap.yaml`](k8s/01-configmap.yaml) | `ConfigMap/food-config` | Non-sensitive DB host (`mysql.food-ordering.svc.cluster.local`), port (`3306`), DB name (`food`), and `SERVER_PORT` (`8080`) |
| [`k8s/02-secret.yaml`](k8s/02-secret.yaml) | `Secret/mysql-secret` | MySQL database credentials (`MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`) |
| [`k8s/03-database-pvc.yaml`](k8s/03-database-pvc.yaml) | `PersistentVolumeClaim/mysql-pvc` | `1Gi` `ReadWriteOnce` persistent storage for MySQL |
| [`k8s/04-database.yaml`](k8s/04-database.yaml) | `Deployment/mysql`, `Service/mysql` | MySQL 8.0 deployment (`Recreate` strategy, PVC mount `/var/lib/mysql`) + `ClusterIP` Service (`3306`) |
| [`k8s/05-backend.yaml`](k8s/05-backend.yaml) | `Deployment/backend`, `Service/backend` | Spring Boot deployment (CPU/memory requests & limits, `/health` liveness & readiness probes) + `ClusterIP` Service (`8080`) |
| [`k8s/06-frontend.yaml`](k8s/06-frontend.yaml) | `Deployment/frontend`, `Service/frontend` | Angular/Nginx deployment (CPU/memory requests & limits) + `NodePort` Service (`80:30080`) |
| [`k8s/07-ingress.yaml`](k8s/07-ingress.yaml) | `Ingress/food-ingress` | Standard Ingress rule routing `food.local/` to `frontend:80` |

### Q1 Verification Output

- **Cluster Node (`kubectl get nodes`):** `desktop-control-plane   Ready   control-plane   v1.37.0-rc.1`
- **Pods (`kubectl get pods -n food-ordering`):**
  ```text
  NAME                        READY   STATUS    RESTARTS   AGE
  backend-cf4bdbd5c-tdmhs     1/1     Running   0          5m47s
  frontend-65d6f7d58c-wp9fq   1/1     Running   0          5m47s
  mysql-6bfb6c97b-4gnq6       1/1     Running   0          11m
  ```
- **Services (`kubectl get svc -n food-ordering`):**
  ```text
  NAME       TYPE        CLUSTER-IP     EXTERNAL-IP   PORT(S)        AGE
  backend    ClusterIP   10.96.92.20    <none>        8080/TCP       5m47s
  frontend   NodePort    10.96.133.68   <none>        80:30080/TCP   11m
  mysql      ClusterIP   10.96.98.165   <none>        3306/TCP       11m
  ```
- **PVC (`kubectl get pvc -n food-ordering`):**
  ```text
  NAME        STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
  mysql-pvc   Bound    pvc-1377c55a-18a9-4e0a-921b-3f8441879806   1Gi        RWO            standard
  ```
- **Application URL & Functional Tests (`kubectl port-forward -n food-ordering svc/frontend 8085:80`):**
  - **Frontend URL:** `http://127.0.0.1:8085/` (HTTP `200`)
  - **Menu Retrieval (`GET /api/menu`):**
    ```json
    [{"name":"Margherita Pizza","id":1,"price":249},{"name":"Veg Burger","id":2,"price":129},{"name":"Pasta Alfredo","id":3,"price":199}]
    ```
  - **Demo Order Submission (`POST /api/orders`):**
    ```json
    {"message":"Demo order received","items":[{"id":1,"name":"Margherita Pizza","price":249}],"orderId":"FOOD-1797585287268"}
    ```
  - **Database Connectivity (`GET /actuator/health`):** `"status":"UP"` with `"db":{"status":"UP","details":{"database":"MySQL","validationQuery":"isValid()"}}`.

---

## Q2 — Performance Monitoring, Dashboarding & Alerting (50 Marks)

### Part A — Spring Boot Metrics & Prometheus

- **Spring Boot Actuator & Micrometer:** Enabled `/actuator/prometheus` and HTTP request histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) in [`application.properties`](backend/src/main/resources/application.properties).
- **Monitoring Stack (`monitoring` Namespace):**
  - [`k8s/monitoring/00-namespace.yaml`](k8s/monitoring/00-namespace.yaml): `Namespace/monitoring`
  - [`k8s/monitoring/01-prometheus.yaml`](k8s/monitoring/01-prometheus.yaml): Prometheus `v2.54.1` scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`15s` interval) + `NodePort` `30090`
  - [`k8s/monitoring/02-grafana.yaml`](k8s/monitoring/02-grafana.yaml): Grafana `11.2.2` with provisioned Prometheus datasource (`prometheus-ds`) + `NodePort` `30300`
  - [`k8s/monitoring/03-kube-state-metrics.yaml`](k8s/monitoring/03-kube-state-metrics.yaml): `kube-state-metrics` `v2.13.0` for Kubernetes Pod readiness metrics
- **Prometheus Scrape Targets (`http://127.0.0.1:9095/targets`):**
  - `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) — **`UP`**
  - `kube-state-metrics` (`http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`) — **`UP`**
  - `prometheus` (`http://localhost:9090/metrics`) — **`UP`**

#### PromQL Queries & Explanations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - *Observed value:* `0.2877` req/s
   - *Explanation:* Sums the per-second rate of all HTTP requests across endpoints and status codes over a 5-minute window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   - *Observed value:* `0.00942` s (~`9.4 ms`) under normal traffic
   - *Explanation:* Aggregates Micrometer latency histogram buckets across all series by `le` and estimates the 95th percentile response duration in seconds.

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - *Observed value:* `[]` (`0` server errors)
   - *Explanation:* Filters HTTP request counters for `5xx` status codes to detect server-side failures.

### Part B — Grafana Dashboard

- **Dashboard Title:** **Food Ordering Application Performance**
- **Exported JSON:** [`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json)
- **URL:** `http://127.0.0.1:3005/d/food-ordering-perf/food-ordering-application-performance` (`admin` / `admin`)
- **Panels:**
  1. *HTTP Request Rate Over Time* (`timeseries`, `reqps`)
  2. *95th Percentile HTTP Response Latency* (`timeseries`, `s`, threshold line at `1s`)
  3. *HTTP 5xx Response Rate* (`timeseries`, `reqps`, `... or vector(0)`)
  4. *Backend Pod Readiness & Scrape Availability* (`stat`, `kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}` + `up{job="food-ordering-spring"}`)

### Part C — Latency Alert Rule & Controlled Test

- **Rule Name:** `High P95 HTTP Response Latency`
- **Exported JSON:** [`grafana/latency-alert-rule.json`](grafana/latency-alert-rule.json)
- **Evaluation Interval / Pending Period:** Evaluates every `30s`, fires after `for: 2m` consecutive breaches.
- **Query with Minimum-Traffic Guard:**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))))
  and
  (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)
  ```
  Pairing the latency quantile with `sum(rate(http_server_requests_seconds_count[5m])) > 0.05` and `noDataState: OK` ensures zero/idle traffic does not emit `NaN` or false-positive alerts.
- **Controlled Latency Demonstration:**
  Using `GET /api/menu?delayMs=1500` in [`MenuController.java`](backend/src/main/java/edu/lab/food/MenuController.java) generated sustained >1s latency and triggered the alert state transition:
  ```text
  [14s]  req/s=0.2386 p95=0.0162s alertState=inactive
  [28s]  req/s=0.2711 p95=1.6548s alertState=pending
  ...
  [153s] req/s=0.5638 p95=1.7589s alertState=firing
  ```

---

## Screenshots Checklist (Attach for Moodle Submission)

1. `kubectl get pods,svc,pvc -n food-ordering` and `kubectl get pods,svc -n monitoring` terminal output
2. Angular **Campus Eats** frontend (`http://127.0.0.1:8085/`) showing menu loaded and demo order confirmation
3. Spring Boot `/actuator/prometheus` endpoint output (`http://127.0.0.1:8085/actuator/prometheus`)
4. Prometheus **Targets** page (`http://127.0.0.1:9095/targets`) showing `food-ordering-spring` `UP`
5. Prometheus **Graph** outputs for all three PromQL queries (`http://127.0.0.1:9095/graph`)
6. Grafana **Food Ordering Application Performance** dashboard (`http://127.0.0.1:3005/d/food-ordering-perf/food-ordering-application-performance`)
7. Grafana **High P95 HTTP Response Latency** alert rule configuration & evaluation state (`http://127.0.0.1:3005/alerting/list`)
