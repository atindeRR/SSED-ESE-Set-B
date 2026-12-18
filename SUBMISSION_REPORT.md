# SSED (AI316B) End-Semester Examination — Set B Submission Report

- **Name:** Akshat Gupta
- **University Roll No.:** `202401100400023`
- **Class:** AIML-A
- **Forked GitHub Repository:** https://github.com/akshat-xcode/SSED-ESE-Set-B
- **Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/65
- **Docker Hub Registry:**
  - `akshat1818/food-backend:1.0.0` (https://hub.docker.com/r/akshat1818/food-backend)
  - `akshat1818/food-frontend:1.0.0` (https://hub.docker.com/r/akshat1818/food-frontend)

---

## Q1. Containerization and Kubernetes Deployment of the Online Food Ordering System (50 Marks)

### Part A — Docker Containerization
1. **Backend Multi-Stage Image ([backend/Dockerfile](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/backend/Dockerfile)):**
   - Builder stage uses `maven:3.9-eclipse-temurin-17` to resolve dependencies (`mvn -B dependency:go-offline`) and package the Spring Boot executable JAR (`mvn -B package -DskipTests`).
   - Runtime stage uses `eclipse-temurin:17-jre-alpine`, exposing port `8080`.
   - MySQL connectivity is injected via `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.
   - Enabled Micrometer Prometheus histogram buckets in [application.properties](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/backend/src/main/resources/application.properties):
     `management.metrics.distribution.percentiles-histogram.http.server.requests=true`
2. **Frontend Multi-Stage Image ([frontend/Dockerfile](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/frontend/Dockerfile)):**
   - Builder stage uses `node:20-alpine` to run `npm install` and `npm run build` (Angular 18 application builder outputs to `dist/food-ui/browser`).
   - Runtime stage uses `nginx:1.27-alpine`, copying [frontend/nginx.conf](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/frontend/nginx.conf) to proxy `/api/`, `/actuator/`, and `/health` to `http://backend:8080` with standard client forwarding headers.
3. **Registry Push:**
   - `akshat1818/food-backend:1.0.0` pushed to Docker Hub (`sha256:e6c7da684eec52163126bdb5540b509e447b7d37d9d9304291e1eb12725ea270`).
   - `akshat1818/food-frontend:1.0.0` pushed to Docker Hub (`sha256:f5d04c42cee0b35522a4cb4b9e25dcf8c40b91da0171a3e35b75e4039e9997de`).

### Part B — Kubernetes Deployment (`food-ordering` Namespace)
- [k8s/00-namespace.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/00-namespace.yaml): Creates `food-ordering` namespace.
- [k8s/01-configmap.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/01-configmap.yaml): Non-sensitive config (`MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/food?...`).
- [k8s/02-secret.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/02-secret.yaml): Sensitive MySQL credentials (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
- [k8s/03-database-pvc.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/03-database-pvc.yaml): `1Gi` `ReadWriteOnce` PVC (`mysql-pvc`), dynamically `Bound` via `standard` StorageClass (`pvc-8752b3c0-5983-4a26-af27-2f299545e82d`).
- [k8s/04-database.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/04-database.yaml): `mysql:8.0` Deployment mounting `mysql-pvc` at `/var/lib/mysql` + `ClusterIP` Service `mysql:3306`.
- [k8s/05-backend.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/05-backend.yaml): `backend` Deployment (`2` replicas, CPU/memory requests & limits, `livenessProbe` & `readinessProbe` on `GET /health:8080`) + `ClusterIP` Service `backend:8080`.
- [k8s/06-frontend.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/06-frontend.yaml): `frontend` Deployment (`2` replicas, CPU/memory requests & limits, probes on `/`) + `NodePort` Service `frontend` (`80:30080`).
- [k8s/07-ingress.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/07-ingress.yaml): Ingress `food-ingress` routing `/api`, `/actuator`, and `/`.

### Q1 Observed Verification Output
```text
NAME                        READY   STATUS    RESTARTS   AGE
backend-6bc999d87-9jfw9     1/1     Running   1          2m48s
backend-6bc999d87-xw4ps     1/1     Running   0          4m13s
frontend-768bd57757-244np   1/1     Running   1          44m
frontend-768bd57757-x7qdp   1/1     Running   1          44m
mysql-64dbc7bc7-65kj9       1/1     Running   3          61m

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.92.3      <none>        8080/TCP       30m
service/frontend   NodePort    10.96.229.115   <none>        80:30080/TCP   30m
service/mysql      ClusterIP   10.96.95.98     <none>        3306/TCP       48m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
persistentvolumeclaim/mysql-pvc   Bound    pvc-8752b3c0-5983-4a26-af27-2f299545e82d   1Gi        RWO            standard
```
- `GET http://localhost:30080/health`: `{"status":"ok"}`
- `GET http://localhost:30080/api/menu`: `[{"price":249,"name":"Margherita Pizza","id":1},{"price":129,"name":"Veg Burger","id":2},{"price":199,"name":"Pasta Alfredo","id":3}]`
- `POST http://localhost:30080/api/orders`: `{"orderId":"FOOD-1797584750268","message":"Demo order received","items":[{"id":1,"name":"Margherita Pizza","price":249}]}`

---

## Q2. Performance Monitoring, Dashboarding and Alerting (50 Marks)

### Part A — Metrics & Prometheus Scrape
- Verified `/actuator/prometheus` exposes `http_server_requests_seconds_bucket`, `http_server_requests_seconds_count`, `http_server_requests_seconds_sum`, and JVM/process metrics.
- Configured Prometheus ([prometheus/prometheus.yml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/prometheus/prometheus.yml) and [k8s/08-monitoring.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/k8s/08-monitoring.yaml)) to scrape:
  - `food-ordering-spring`: `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` -> **UP**
  - `kube-state-metrics`: `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` -> **UP**
  - `prometheus`: `localhost:9090/metrics` -> **UP**

#### PromQL Queries & Observed Results
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - *Interpretation:* Computes total HTTP requests per second aggregated across all backend Pods, methods, routes, and status codes over a 5-minute rate window. Observed live value: `0.1565 req/s` (baseline).
2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   - *Interpretation:* Sums per-bucket rates across all backend instances grouped by bucket boundary `le` and interpolates the 95th percentile latency in seconds (95% of requests completed faster than this value). Observed live value: `0.661s` during mixed traffic and `> 1.0s` during the controlled latency simulation.
3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - *Interpretation:* Tracks per-second rate of server-side HTTP 5xx errors; `or vector(0)` prevents blank graphs when zero 5xx responses have occurred. Observed live value: `0`.

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)
Exported JSON: [grafana/food-ordering-dashboard.json](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/grafana/food-ordering-dashboard.json)
1. **HTTP Request Rate Over Time** (`timeseries`): `sum(rate(http_server_requests_seconds_count[5m]))` and per-route `sum by (uri, method) (rate(http_server_requests_seconds_count{uri=~"/api/.*"}[5m]))`.
2. **95th Percentile HTTP Response Latency** (`timeseries`): `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` and `/api/*`-scoped P95.
3. **HTTP 5xx Response Rate** (`timeseries`): `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`.
4. **Backend Pod Availability / Readiness** (`stat`, via `kube-state-metrics`): `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` -> Observed live value: **`2`**.

### Part C — Grafana Alert Rule & Controlled Firing Demonstration
Provisioned rule definition: [grafana/alert-rule.yaml](file:///c:/Users/aksha/OneDrive/Desktop/Docker/SSED-ESE-Set-B/grafana/alert-rule.yaml)
- **Rule Name:** `High API P95 Latency (>1s for 2m)`
- **Folder:** `Food Ordering Alerts`
- **Evaluation Interval / Pending Period:** Evaluated every `10s`, `for: 2m` (`120s`).
- **PromQL Condition with Minimum-Traffic Guard:**
  ```promql
  (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri=~"/api/.*"}[2m]))) > 1)
  and
  (sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[2m])) > 0.05)
  ```
- **False-Alert Prevention:**
  - When no `/api/*` requests arrive, `rate(...[2m])` is `0`, which causes `histogram_quantile(...)` to return `NaN` (empty). Combining the threshold with `sum(rate(...)) > 0.05` (minimum 3 API requests/min) AND setting `noDataState: OK` ensures idle periods or single stray cold-start requests never trigger false alerts.
- **Controlled Latency Test Evidence:**
  Sent controlled delayed requests (`GET /api/menu?delayMs=1800`) and observed the exact Grafana Unified Alerting state progression:
  ```text
  t=44s  | rule.state=inactive | alert.state=Normal (NoData)
  t=54s  | rule.state=pending  | alert.state=Normal (NoData)
  t=65s  | rule.state=pending  | alert.state=Pending
  ...
  t=160s | rule.state=pending  | alert.state=Pending
  t=170s | rule.state=firing   | alert.state=Alerting
  ```

---

## Moodle Screenshot Checklist (Live URLs)
1. **Frontend UI (Menu + Demo Order banner):** `http://localhost:30080/`
2. **Prometheus Targets (`UP`):** `http://localhost:30090/targets`
3. **Prometheus PromQL Graph/Table (Queries 1–3):** `http://localhost:30090/graph`
4. **Grafana Dashboard (`Food Ordering Application Performance`):** `http://localhost:30030/` (`admin` / `admin`)
5. **Grafana Alert Rule (`Alerting` / `Normal`):** `http://localhost:30030/alerting/list`

---

## Viva Quick Reference (Q&A)
1. **Why use multi-stage Docker builds?** Build tools (`maven`, JDK, `node`/Angular CLI) remain in the builder stage only, reducing final image size and attack surface (`eclipse-temurin:17-jre-alpine`, `nginx:1.27-alpine`).
2. **Difference between `ConfigMap` and `Secret`?** `ConfigMap` stores non-sensitive configuration (`MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `SERVER_PORT`), whereas `Secret` stores sensitive credentials (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`).
3. **Difference between `livenessProbe` and `readinessProbe`?** `readinessProbe` checks whether a Pod is ready to receive Service traffic; `livenessProbe` restarts the container if the application becomes unresponsive on `/health`.
4. **Why use `ClusterIP` vs `NodePort`?** `ClusterIP` restricts `mysql` and `backend` to internal cluster communication, while `NodePort` (`30080`) exposes `frontend` externally on `http://localhost:30080`.
5. **How are false alerts avoided during zero traffic?** The Grafana alert combines `histogram_quantile(...) > 1` with a minimum-traffic condition (`sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[2m])) > 0.05`) and `noDataState: OK`, preventing `NaN` histogram values or stray requests from firing alerts.
