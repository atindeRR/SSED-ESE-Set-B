# Online Food Ordering System — Kubernetes Deployment & Observability (SSED ESE Set B / AI310B)

> **Submission Details**
> - **Name:** Prateek (`prateek139004`)
> - **University Roll Number:** `202401100400144`
> - **Docker Hub Images:** `prateek139004/food-backend:1.0.0`, `prateek139004/food-frontend:1.0.0`
> - **Forked Repository URL:** `https://github.com/prateek13904-spec/SSED-ESE-Set-B`

---

## Repository Structure

```text
SSED-ESE-Set-B/
├── backend/                  # Spring Boot 3.3.5 REST API (Actuator + Micrometer + JDBC/MySQL)
│   ├── Dockerfile            # Multi-stage build (maven:3.9-eclipse-temurin-17 -> eclipse-temurin:17-jre-alpine)
│   └── src/main/...
├── frontend/                 # Angular 18 SPA served via Nginx reverse proxy
│   ├── Dockerfile            # Multi-stage build (node:20-alpine -> nginx:alpine)
│   └── nginx.conf            # Proxies /api/, /actuator/, /health -> http://backend:8080
├── k8s/                      # Q1 Kubernetes manifests (food-ordering namespace)
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── monitoring/               # Q2 Kubernetes monitoring stack (monitoring namespace)
│   ├── 00-namespace.yaml
│   ├── 01-kube-state-metrics.yaml
│   ├── 02-prometheus.yaml
│   └── 03-grafana.yaml
├── prometheus/
│   ├── prometheus.yml        # Kubernetes scrape config (backend + kube-state-metrics)
│   └── prometheus-compose.yml
├── grafana/
│   ├── food-ordering-dashboard.json  # Exported "Food Ordering Application Performance" dashboard
│   └── latency-alert-rule.yaml       # Exported Grafana latency alert rule
├── screenshots/              # Verified evidence screenshots (Q1 & Q2)
└── docker-compose.yml        # Local Docker Compose stack
```

---

## Q1. Containerization & Kubernetes Deployment

### Part A — Multi-Stage Docker Builds & Registry Push

1. **Backend (`backend/Dockerfile`)**:
   - Stage 1 (`maven:3.9-eclipse-temurin-17`) downloads Maven dependencies and builds `/app/target/food-api-1.0.0.jar`.
   - Stage 2 (`eclipse-temurin:17-jre-alpine`) runs the JAR as a non-root user (`appuser`) on port `8080`.
   - MySQL connection is configured via environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
2. **Frontend (`frontend/Dockerfile`)**:
   - Stage 1 (`node:20-alpine`) builds the Angular 18 production bundle (`/app/dist/food-ui/browser`).
   - Stage 2 (`nginx:alpine`) serves the static bundle and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.

```bash
# Build & tag images
docker build -t prateek139004/food-backend:1.0.0 ./backend
docker build -t prateek139004/food-frontend:1.0.0 ./frontend

# Push images to Docker Hub (requires `docker login`)
docker push prateek139004/food-backend:1.0.0
docker push prateek139004/food-frontend:1.0.0
```

### Part B — Kubernetes Deployment (`food-ordering` Namespace)

```bash
kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
```

**Implemented Resources:**
- **Namespace:** `food-ordering` (`k8s/00-namespace.yaml`)
- **ConfigMap (`food-config`):** `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL` (`k8s/01-configmap.yaml`)
- **Secret (`food-secret`):** `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (`k8s/02-secret.yaml`)
- **Persistence (`mysql-pvc`):** `1Gi` `ReadWriteOnce` PVC using cluster default `standard` StorageClass (`k8s/03-database-pvc.yaml`)
- **MySQL (`mysql`):** Deployment (`mysql:8.0`) + ClusterIP Service on port `3306` (`k8s/04-database.yaml`)
- **Backend (`backend`):** Deployment + ClusterIP Service on port `8080`, resource requests/limits (`200m/256Mi` -> `1000m/768Mi`), readiness & liveness probes on `/health` (`k8s/05-backend.yaml`)
- **Frontend (`frontend`):** Deployment + NodePort Service (`80:30080`), resource requests/limits (`100m/128Mi` -> `250m/256Mi`) (`k8s/06-frontend.yaml`)
- **Ingress (`food-ingress`):** NGINX Ingress routing `/` to `frontend:80` (`k8s/07-ingress.yaml`)

**Verified Cluster Output:**
```text
NAME                          READY   STATUS    RESTARTS   AGE
pod/backend-9b67dfbdd-wtwd7   1/1     Running   0          9m45s
pod/frontend-99f46898-bqrgg   1/1     Running   0          32m
pod/mysql-56f45cd4c5-b5rqf    1/1     Running   0          10m

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.108.157   <none>        8080/TCP       32m
service/frontend   NodePort    10.96.216.214   <none>        80:30080/TCP   32m
service/mysql      ClusterIP   10.96.110.171   <none>        3306/TCP       32m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-de4cdc4d-4758-481e-8adc-8c3ae887a509   1Gi        RWO            standard       10m
```

### Verification & API Evidence

Expose the services locally via `kubectl port-forward`:
```bash
kubectl port-forward -n food-ordering svc/frontend 18080:80
```
- **Frontend URL:** `http://127.0.0.1:18080/`
- **Menu Retrieval (`GET /api/menu`):**
  ```json
  [{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]
  ```
- **Order Submission (`POST /api/orders`):**
  ```json
  {"message":"Demo order received","orderId":"FOOD-1797586936144","items":[{"id":1,"name":"Margherita Pizza","price":249}]}
  ```
- **MySQL Persistence Check (`GET /api/orders`):**
  ```json
  [{"order_id":"FOOD-1797586936144","items_summary":"[{id=1, name=Margherita Pizza, price=249}]","created_at":"2026-12-18T09:42:16.000+00:00"}]
  ```
- **Health Endpoints (`GET /health`, `GET /actuator/health`):** `{"status":"ok"}` and `{"status":"UP","groups":["liveness","readiness"]}`

![Campus Eats Frontend and Demo Order](screenshots/01-frontend-demo-order.png)

---

## Q2. Performance Monitoring, Dashboarding & Alerting

### Part A — Spring Boot Metrics & Prometheus

- `backend/pom.xml` includes `spring-boot-starter-actuator` and `micrometer-registry-prometheus`.
- `backend/src/main/resources/application.properties` exposes `health,info,prometheus` and enables `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so `http_server_requests_seconds_bucket` is emitted for percentile queries.
- Deploy the monitoring stack (`kube-state-metrics`, `prometheus`, `grafana`) into the `monitoring` namespace:
  ```bash
  kubectl apply -f monitoring/
  kubectl get pods,svc -n monitoring
  ```
- Prometheus (`monitoring/02-prometheus.yaml` & `prometheus/prometheus.yml`) scrapes:
  - `food-ordering-spring`: `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`
  - `kube-state-metrics`: `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`

Port-forward Prometheus and Grafana:
```bash
kubectl port-forward -n monitoring svc/prometheus 19090:9090
kubectl port-forward -n monitoring svc/grafana 13000:3000
```
- **Prometheus URL:** `http://127.0.0.1:19090/`
- **Grafana URL:** `http://127.0.0.1:13000/` (`admin` / `admin`)

![Prometheus Scrape Targets UP](screenshots/02-prometheus-targets.png)

#### PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second HTTP request rate across all endpoints and status codes over a 5-minute rolling window (observed baseline: `0.225 req/s`).
   ![PromQL Request Rate](screenshots/04-promql-request-rate.png)

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates histogram buckets across all HTTP requests and estimates the 95th percentile latency in seconds (observed baseline: `0.152s`; under controlled load: `1.740s`).
   ![PromQL p95 Latency](screenshots/03-promql-p95-latency.png)

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of HTTP `5xx` server errors per second over the last 5 minutes (observed `0 req/s` during normal traffic, rising during `/api/simulate-error` verification).
   ![PromQL 5xx Rate](screenshots/05-promql-5xx-rate.png)

---

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)

Provisioned automatically via `monitoring/03-grafana.yaml` and exported in `grafana/food-ordering-dashboard.json` with four panels:
1. **HTTP Request Rate Over Time** (`sum(rate(http_server_requests_seconds_count[5m]))`) — Time series (`req/s`).
2. **95th Percentile HTTP Response Latency** (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`) — Time series (`s`) with red threshold line at `1s`.
3. **HTTP 5xx Response Rate** (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`) — Time series (`req/s`).
4. **Backend Pod Readiness (kube-state-metrics)** (`sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`) — Stat panel showing `1` Ready pod.

![Grafana Dashboard](screenshots/06-grafana-dashboard.png)

---

### Part C — Grafana Latency Alerting Rule

Exported in `grafana/latency-alert-rule.yaml` and provisioned in `monitoring/03-grafana.yaml`:
- **Rule Name:** `High Backend p95 Latency (> 1s for 2m)`
- **Evaluation Group / Interval:** `food-ordering-alerts` every `30s`
- **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Condition & False-Alert Prevention:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B` (minimum-traffic guard): `sum(rate(http_server_requests_seconds_count[5m]))`
  - Math expression `E`: `$C > 1 && $D > 0.01`, with `noDataState: OK` and `execErrState: OK`. Requiring active traffic (`> 0.01 req/s`) prevents false alerts or `NaN` noise when no requests are arriving.

**Controlled Alert Demonstration:**
Sent requests to `/api/menu?delayMs=1500` for ~165 seconds, raising p95 latency to `1.74s` (> `1s`). After the `2m` evaluation window, Grafana transitioned the rule from `Normal` to `Firing`.

![Grafana Alert Rule Firing](screenshots/07-grafana-alert-firing.png)
