# SSED (AI316B) Set B — Online Food Ordering System: Kubernetes Deployment & Monitoring

Complete implementation of **Q1 (Containerization & Kubernetes Deployment)** and **Q2 (Prometheus Metrics, Grafana Dashboarding & Latency Alerting)** for the **Campus Eats** Online Food Ordering System (`Angular 18` + `Spring Boot 3.3.5 / Java 17` + `MySQL 8.0`).

---

## Architecture & Repository Layout

```text
.
├── backend/
│   ├── Dockerfile                          # Multi-stage Maven (JDK 17) -> Eclipse Temurin JRE 17 Alpine build
│   ├── pom.xml                             # Spring Web, Actuator, Micrometer Prometheus, JDBC, MySQL driver
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java         # /api/menu, /api/orders (MySQL persisted), /api/health, /health
│       └── resources/
│           └── application.properties      # Actuator + Prometheus histograms + env-driven MySQL config
├── frontend/
│   ├── Dockerfile                          # Multi-stage Node 20 -> Nginx 1.27 Alpine (dist/food-ui/browser)
│   ├── angular.json                        # Angular 18 application builder (outputPath: dist/food-ui)
│   ├── nginx.conf                          # Serves SPA & proxies /api/, /health, /actuator/ to backend K8s DNS
│   └── package.json
├── k8s/
│   ├── 00-namespace.yaml                   # Namespace: food-ordering
│   ├── 01-configmap.yaml                   # ConfigMap: food-config (MySQL K8s DNS, DB name, port, JDBC URL)
│   ├── 02-secret.yaml                      # Secret: food-secret (demo MySQL user/password placeholders)
│   ├── 03-database-pvc.yaml                # PVC: mysql-pvc (1Gi RWO on standard StorageClass)
│   ├── 04-database.yaml                    # MySQL 8.0 Deployment + ClusterIP Service (mysql:3306)
│   ├── 05-backend.yaml                     # Spring Boot Deployment + wait-for-mysql init + probes + ClusterIP
│   ├── 06-frontend.yaml                    # Angular Nginx Deployment + NodePort Service (80:30080)
│   └── 07-ingress.yaml                     # Standard Ingress (food-ordering.local)
├── monitoring/
│   ├── 00-monitoring-namespace.yaml        # Namespace: monitoring
│   ├── 01-prometheus.yaml                  # Prometheus v2.55.1 RBAC, ConfigMap, Deployment, ClusterIP
│   ├── 02-kube-state-metrics.yaml          # kube-state-metrics v2.13.0 RBAC, Deployment, ClusterIP
│   ├── 03-grafana.yaml                     # Grafana 11.3.0 Deployment + Prometheus datasource provisioning
│   ├── grafana-dashboard.json              # Exported "Food Ordering Application Performance" dashboard
│   └── grafana-alert-rule.json             # Exported "Food Ordering High p95 HTTP Latency" alert rule
├── prometheus/
│   └── prometheus.yml                      # Scrape config targeting food-ordering backend & kube-state-metrics
└── docker-compose.yml                      # Local Compose definition using env defaults
```

---

## Q1: Containerization & Kubernetes Deployment

### 1. Container Images (Docker Hub)

Both images use multi-stage builds and were pushed to Docker Hub:

- **Backend (`aikrs0906/food-backend:1.0.0`)**:
  - Builder stage: `maven:3.9-eclipse-temurin-17-alpine` (`mvn -B clean package -DskipTests`)
  - Runtime stage: `eclipse-temurin:17-jre-alpine` running as non-root `appuser` on port `8080`
  - MySQL configuration injected via `SERVER_PORT`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`
  - Digest: `sha256:181731224ece09281ff790c9ca827d838d0707a1bd2bac55671f746dc95a4bc0`
  - Registry: https://hub.docker.com/r/aikrs0906/food-backend

- **Frontend (`aikrs0906/food-frontend:1.0.0`)**:
  - Builder stage: `node:20-alpine` (`npm run build -- --configuration production`, copying `/app/dist/food-ui/browser` matching `@angular-devkit/build-angular:application` in `frontend/angular.json`)
  - Runtime stage: `nginx:1.27-alpine` serving static assets and proxying `/api/`, `/health`, and `/actuator/` to `http://backend.food-ordering.svc.cluster.local:8080`
  - Digest: `sha256:a6dac8b3cbec30658940ee9384ca8efe87d4c669f12818daf5df5f3477208df1`
  - Registry: https://hub.docker.com/r/aikrs0906/food-frontend

#### Build & Push Commands

```bash
docker build -t aikrs0906/food-backend:1.0.0 ./backend
docker build -t aikrs0906/food-frontend:1.0.0 ./frontend
docker push aikrs0906/food-backend:1.0.0
docker push aikrs0906/food-frontend:1.0.0
```

### 2. Kubernetes Deployment (`food-ordering` Namespace)

> **Security Note:** `k8s/02-secret.yaml` contains non-sensitive demo placeholders matching `.env.example` so manifests remain reproducible without exposing real credentials. Override credentials out-of-band via `kubectl create secret` in production.

Apply manifests in order:

```bash
kubectl apply -f k8s/
kubectl get all,pvc,cm,secret,ingress -n food-ordering
```

Key Kubernetes specifications implemented:
- **Namespace:** `food-ordering`
- **ConfigMap (`food-config`):** `MYSQL_HOST=mysql.food-ordering.svc.cluster.local`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `APP_PORT=8080`, `SPRING_DATASOURCE_URL`
- **Secret (`food-secret`):** `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`
- **PVC (`mysql-pvc`):** `1Gi`, `ReadWriteOnce`, `storageClassName: standard` (`Bound`)
- **MySQL (`mysql` Deployment + `ClusterIP` Service):** mounts `mysql-pvc` at `/var/lib/mysql`, `Recreate` strategy, `mysqladmin ping` probes
- **Backend (`backend` Deployment + `ClusterIP` Service):** `wait-for-mysql` initContainer, CPU/memory requests (`200m`/`256Mi`) & limits (`500m`/`512Mi`), `livenessProbe` & `readinessProbe` on `GET /health` port `8080`, connects to MySQL via `mysql.food-ordering.svc.cluster.local:3306`
- **Frontend (`frontend` Deployment + `NodePort` Service):** CPU/memory requests (`100m`/`128Mi`) & limits (`250m`/`256Mi`), HTTP probes on `/`, exposed on NodePort `30080` (`Ingress` manifest also included in `k8s/07-ingress.yaml`)

### 3. Application URLs & Q1 Verification

- **Frontend URL:** `http://localhost:30080`
- **Health Endpoint (proxied):** `http://localhost:30080/health`
- **Menu Endpoint:** `http://localhost:30080/api/menu`
- **Orders Endpoint:** `http://localhost:30080/api/orders`

Verified cluster state (`food-ordering`):

```text
NAME                            READY   STATUS    RESTARTS   AGE
pod/backend-68d6488dbc-w8m5j    1/1     Running   0          20m
pod/frontend-75859b4c47-ftlzs   1/1     Running   0          20m
pod/mysql-568dcdcd99-vk9x5      1/1     Running   0          10m

NAME               TYPE        CLUSTER-IP     EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.21.166   <none>        8080/TCP       20m
service/frontend   NodePort    10.96.38.186   <none>        80:30080/TCP   34m
service/mysql      ClusterIP   10.96.32.176   <none>        3306/TCP       12m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
persistentvolumeclaim/mysql-pvc   Bound    pvc-a8f931c8-bdf1-4d6c-ac1f-7469c624965d   1Gi        RWO            standard
```

Verified API & MySQL PVC persistence (including deleting the `mysql` Pod and confirming the order remained stored):

- `GET http://localhost:30080/health` -> `{"status":"ok"}`
- `GET http://localhost:30080/api/menu` -> `[{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]`
- `POST http://localhost:30080/api/orders` -> `{"orderId":"FOOD-1797583928646","persisted":true,"message":"Demo order received","items":[{"price":249,"name":"Margherita Pizza","id":1}]}`
- `GET http://localhost:30080/api/orders` (after `kubectl delete pod -l app=mysql -n food-ordering` and Pod recreation) -> still returns `FOOD-1797583928646` from MySQL `orders` table.

---

## Q2: Performance Monitoring, Dashboarding & Alerting

### 1. Spring Boot Actuator & Prometheus Metrics

`backend/pom.xml` includes `spring-boot-starter-actuator` and `io.micrometer:micrometer-registry-prometheus`.
In `backend/src/main/resources/application.properties`:

```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.endpoint.health.probes.enabled=true
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
management.metrics.distribution.slo.http.server.requests=50ms,100ms,250ms,500ms,1s,2s,5s
```

Enabling `percentiles-histogram.http.server.requests=true` ensures `/actuator/prometheus` emits `http_server_requests_seconds_bucket` alongside `http_server_requests_seconds_count`.

### 2. Deploying Prometheus, `kube-state-metrics`, and Grafana

Deploy the monitoring stack into namespace `monitoring`:

```bash
kubectl apply -f monitoring/00-monitoring-namespace.yaml \
              -f monitoring/01-prometheus.yaml \
              -f monitoring/02-kube-state-metrics.yaml \
              -f monitoring/03-grafana.yaml

kubectl get all -n monitoring
```

Access UIs locally via port-forwarding:

```bash
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

- **Prometheus UI:** `http://localhost:9090`
- **Grafana UI:** `http://localhost:3000` (default credentials `admin` / `admin` on initial local setup; datasource `Prometheus` pre-provisioned to `http://prometheus.monitoring.svc.cluster.local:9090`)

Verified Prometheus scrape targets (`/api/v1/targets`):

- `food-ordering-spring` (`backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) -> **`up`**
- `kube-state-metrics` (`kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`) -> **`up`**
- `prometheus` (`localhost:9090/metrics`) -> **`up`**

### 3. PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the aggregate per-second rate of all HTTP requests handled by the Spring Boot backend over a 5-minute sliding window.
   - Observed baseline output: `0.23859649122807014` req/s (and `0.6736842105263157` req/s during latency load testing).

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates cumulative Micrometer histogram bucket rates across all routes/statuses by bucket upper bound `le`, then interpolates the 95th percentile latency in seconds (95% of requests complete faster than this value).
   - Observed normal output: `0.01107296092` s (~11.1 ms).
   - Observed controlled slow-test output: `1.7623000724` s (~1.76 s).

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Filters request counters for server error status codes (`500`–`599`) and computes the per-second 5xx error rate over 5 minutes.
   - Observed output after controlled HTTP 500 trigger: `0.003508771929824561` req/s (subsequently decaying to `0` once errors stopped).

4. **Backend Pod Readiness (`kube-state-metrics`)**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Counts ready `backend` Pods in the `food-ordering` namespace.
   - Observed output: `1`.

### 4. Grafana Dashboard Export

Created dashboard **`Food Ordering Application Performance`** (UID: `food-ordering-perf`) and exported its JSON to [`monitoring/grafana-dashboard.json`](monitoring/grafana-dashboard.json):

| Panel | Title | Visualization | Query |
|---:|---|---|---|
| 1 | HTTP Request Rate | Time series (`reqps`) | `sum(rate(http_server_requests_seconds_count[5m]))` |
| 2 | 95th Percentile HTTP Response Latency | Time series (`s`, 1s threshold line) | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` |
| 3 | HTTP 5xx Response Rate | Time series (`reqps`) | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` |
| 4 | Backend Pod Readiness | Stat with sparkline | `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` |

### 5. Latency Alert Rule & Controlled Firing Verification

Provisioned alert rule **`Food Ordering High p95 HTTP Latency`** (UID: `bg7mq60cmuygwf`, exported in [`monitoring/grafana-alert-rule.json`](monitoring/grafana-alert-rule.json)):

- **Condition (`C`):** `$A > 1 && $B > 0.05`
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[1m])))` (p95 latency > 1s)
  - `B`: `sum(rate(http_server_requests_seconds_count[1m]))` (minimum-traffic guard > 0.05 req/s)
- **Evaluation Interval / Pending Period:** Evaluated every `30s` in group `food-ordering-slo`, requiring `for: 2m` (2 consecutive minutes) before firing.
- **False-Alert Prevention on Zero Traffic:** When traffic is zero, `B <= 0.05` makes `$B > 0.05` false, and `noDataState: OK` ensures missing/NaN histogram quantiles during idle windows never trigger false positives.

**Controlled Test & Observed State Progression:**
1. Baseline traffic (`GET /api/menu`): `A ≈ 0.0118s`, `B ≈ 0.244 req/s`, `C = 0` -> rule state `inactive`, `health: "ok"`.
2. Sustained controlled latency (`GET http://localhost:30080/api/menu?delayMs=1600` continuously for ~3.5 minutes):
   - At `2026-12-18T08:59:00Z`: `A = 1.765s`, `B = 0.822 req/s`, `C = 1` -> rule transitioned to **`Pending`**.
   - At `2026-12-18T09:01:00Z` (after 2 consecutive minutes above 1s) and verified at `2026-12-18T09:02:00Z`: rule transitioned to **`firing`** (`Alerting`), with Alertmanager showing active alert `fingerprint: 7faa6166cb964391`, `status.state: "active"`, `A=1.7646s`, `B=0.8667 req/s`, `C=1`.
