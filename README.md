# Online Food Ordering System — Kubernetes Deployment & Monitoring (SET B — SSED AI316B)

**Student Name:** Ankit Kumar  
**University Roll Number:** 202401100400038  
**Forked Repository:** https://github.com/Ankitkumar2428/SSED-ESE-Set-B  
**Submission Branch:** `submission/202401100400038`  
**Upstream Repository:** https://github.com/atindeRR/SSED-ESE-Set-B  

---

## Container Images (Docker Hub)

| Component | Image Name & Tag | Docker Hub Link |
|---|---|---|
| Backend (Spring Boot 3.3.5, Java 17) | `ankit242847/food-ordering-backend:1.0.0` (`:latest`) | https://hub.docker.com/r/ankit242847/food-ordering-backend |
| Frontend (Angular 18 + Nginx 1.27) | `ankit242847/food-ordering-frontend:1.0.0` (`:latest`) | https://hub.docker.com/r/ankit242847/food-ordering-frontend |

---

## Application & Monitoring URLs

| Service | Port-Forward Command | URL | NodePort |
|---|---|---|---|
| **Frontend (Campus Eats UI)** | `kubectl port-forward -n food-ordering svc/frontend 8081:80` | `http://localhost:8081` | `30080` |
| **Ingress** | — | `http://food-ordering.local` *(manifest in `k8s/07-ingress.yaml`; not active on this cluster without an Ingress controller — empty `ADDRESS`; accessed via NodePort `30080` / `kubectl port-forward`)* | `80` |
| **Backend Health** | (proxied via Frontend) | `http://localhost:8081/health` | ClusterIP `:8080` |
| **Backend Metrics** | (proxied via Frontend) | `http://localhost:8081/actuator/prometheus` | ClusterIP `:8080` |
| **Prometheus** | `kubectl port-forward -n monitoring svc/prometheus 9090:9090` | `http://localhost:9090` | `30090` |
| **Grafana** | `kubectl port-forward -n monitoring svc/grafana 3001:3000` | `http://localhost:3001` (`admin` / `admin123`) | `30300` |

---

## Repository Structure

```text
.
├── backend/
│   ├── Dockerfile                          # Multi-stage Maven + Eclipse Temurin 17 JRE Alpine build
│   ├── pom.xml
│   └── src/main/...                        # Spring Boot REST API + JDBC MySQL + Actuator/Micrometer
├── frontend/
│   ├── Dockerfile                          # Multi-stage Node 20 Alpine + Nginx 1.27 Alpine build
│   ├── nginx.conf                          # Proxies /api/, /actuator/, /health -> http://backend:8080
│   └── src/...                             # Angular 18 standalone UI
├── k8s/
│   ├── 00-namespace.yaml                   # Namespace: food-ordering
│   ├── 01-configmap.yaml                   # ConfigMap: DB_HOST (Service DNS), DB_PORT, DB_NAME, SERVER_PORT
│   ├── 02-secret.yaml                      # Secret: MySQL user, password, root password
│   ├── 03-database-pvc.yaml                # PVC: mysql-pvc (1Gi, ReadWriteOnce, default StorageClass)
│   ├── 04-database.yaml                    # MySQL 8.0 Deployment + ClusterIP Service
│   ├── 05-backend.yaml                     # Backend Deployment (initContainer, probes, limits) + ClusterIP Service
│   ├── 06-frontend.yaml                    # Frontend Deployment (limits, probes) + NodePort Service (30080)
│   ├── 07-ingress.yaml                     # Ingress routing /api, /actuator, /
│   └── monitoring/
│       ├── 00-namespace.yaml               # Namespace: monitoring
│       ├── 01-prometheus.yaml              # Prometheus Deployment + ConfigMap + NodePort Service (30090)
│       ├── 02-kube-state-metrics.yaml      # kube-state-metrics Deployment + RBAC + ClusterIP Service
│       └── 03-grafana.yaml                 # Grafana Deployment + Prometheus Datasource Provisioning + NodePort (30300)
├── monitoring/
│   ├── README.md                           # Monitoring reproduction steps
│   └── grafana/
│       ├── food-ordering-performance.json  # Exported Grafana dashboard JSON
│       └── alert-rule.json                 # Exported Grafana high-latency alert rule JSON
├── prometheus/
│   └── prometheus.yml                      # Prometheus scrape configuration
├── screenshots/                            # Verification screenshots for Q1 and Q2
├── docker-compose.yml
└── README.md
```

---

## Q1 — Containerization & Kubernetes Deployment

### Part A: Build & Push Multi-Stage Docker Images

```bash
# Build backend and frontend multi-stage images
docker build -t ankit242847/food-ordering-backend:1.0.0 -t ankit242847/food-ordering-backend:latest ./backend
docker build -t ankit242847/food-ordering-frontend:1.0.0 -t ankit242847/food-ordering-frontend:latest ./frontend

# Push both images to Docker Hub
docker push ankit242847/food-ordering-backend:1.0.0
docker push ankit242847/food-ordering-backend:latest
docker push ankit242847/food-ordering-frontend:1.0.0
docker push ankit242847/food-ordering-frontend:latest
```

**Application & Configuration Highlights:**
- `backend/src/main/resources/application.properties` reads `SERVER_PORT`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` from environment variables.
- `backend/src/main/java/edu/lab/food/MenuController.java` initializes `menu_items` and `orders` tables in MySQL (`jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food`), seeds the menu, and persists submitted orders in MySQL.
- `backend/Dockerfile` compiles the JAR in `maven:3.9.9-eclipse-temurin-17-alpine` and runs as non-root `appuser` in `eclipse-temurin:17-jre-alpine`.
- `frontend/Dockerfile` builds the Angular production bundle (`dist/food-ui/browser`) in `node:20-alpine` and serves it with `nginx:1.27-alpine`.

### Part B: Deploy to Kubernetes (`food-ordering` Namespace)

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

### Q1 Verification Commands & Observed Output

```bash
kubectl get pods,svc,pvc,ingress -n food-ordering
```

Observed output on `desktop-control-plane` (`v1.36.1`):

```text
NAME                            READY   STATUS    RESTARTS   AGE
pod/backend-68f755ccdc-5wbqb    1/1     Running   0          43s
pod/frontend-5d6d6c8ffd-2kjqp   1/1     Running   0          12s
pod/mysql-97c9b78d4-txmw2       1/1     Running   0          5m47s

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.38.106    <none>        8080/TCP       43s
service/frontend   NodePort    10.96.52.33     <none>        80:30080/TCP   12s
service/mysql      ClusterIP   10.96.159.152   <none>        3306/TCP       5m47s

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-c3480a77-6415-4ea9-887d-e7576e8f1a17   1Gi        RWO            standard       5m47s

NAME                                              CLASS   HOSTS                 ADDRESS   PORTS   AGE
ingress.networking.k8s.io/food-ordering-ingress   nginx   food-ordering.local             80      43s
```

Endpoint & end-to-end persistence verification:

```bash
# Port-forward frontend to localhost:8081
kubectl port-forward -n food-ordering svc/frontend 8081:80

# Health check
curl http://localhost:8081/health
# -> {"status":"ok"}

# Retrieve menu (from MySQL)
curl http://localhost:8081/api/menu
# -> [{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]

# Submit demo order (persisted to MySQL)
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
# -> {"items":[{"id":1,"name":"Margherita Pizza","price":249}],"message":"Demo order received","orderId":"FOOD-1797582165301"}
```

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A: Spring Boot Metrics & Prometheus Scraping

1. `application.properties` enables Actuator `/health`, `/info`, `/prometheus`, and Micrometer HTTP histogram buckets:
   ```properties
   management.endpoints.web.exposure.include=health,info,prometheus
   management.endpoint.health.probes.enabled=true
   management.prometheus.metrics.export.enabled=true
   management.metrics.distribution.percentiles-histogram.http.server.requests=true
   ```
2. Deploy Prometheus, `kube-state-metrics`, and Grafana in the `monitoring` namespace:
   ```bash
   kubectl apply -f k8s/monitoring/
   kubectl get pods -n monitoring
   ```
3. Prometheus scrapes `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`food-ordering-spring`) and `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (`kube-state-metrics`) every `15s` — all targets verified **UP**.

#### PromQL Queries & Interpretation

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - **Observed Value:** `0.3374 req/s` (~`20.2 requests/minute`)
   - **Explanation & Interpretation:** Computes the total per-second rate of all HTTP requests handled by the Spring Boot backend across all routes and status codes over a 5-minute window. `0.3374 req/s` confirms sustained backend traffic during verification and ensures the minimum-traffic alert guard (`> 0.01 req/s`) is satisfied.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   - **Observed Value:** `1.7437 s` (during controlled latency test; `~0.4 s` baseline)
   - **Explanation & Interpretation:** Aggregates Micrometer HTTP duration histogram buckets (`le`) over 5 minutes and estimates the 95th percentile response duration. Baseline traffic held at `~0.4 s` (healthy, under the `1 s` SLO); under the `?delayMs=1500` test, `1.7437 s` means 95% of requests completed within `1.74 s` while the slowest 5% exceeded it, breaching the `1 s` alert threshold.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - **Observed Value:** `0.0228 req/s` (~`1.37 errors/minute` during simulated 500 error test; `0 req/s` during normal traffic)
   - **Explanation & Interpretation:** Measures server-side HTTP 5xx error responses per second over a 5-minute window. Normal menu and order traffic produced `0` errors (`0 req/s`), while the controlled `?fail=true` test produced a measurable `0.0228 req/s` error spike to verify error monitoring.

### Part B: Grafana Dashboard (`Food Ordering Application Performance`)

Note: `k8s/monitoring/03-grafana.yaml` auto-provisions the Prometheus datasource (`uid: prometheus-ds`), while Grafana and Prometheus use `emptyDir` storage. On a fresh cluster, import [`monitoring/grafana/food-ordering-performance.json`](monitoring/grafana/food-ordering-performance.json) via **Dashboards → New → Import** (and recreate the alert rule from [`monitoring/grafana/alert-rule.json`](monitoring/grafana/alert-rule.json) via **Alerting → Alert rules** or `/api/v1/provisioning/alert-rules`).

Dashboard JSON exported at [`monitoring/grafana/food-ordering-performance.json`](monitoring/grafana/food-ordering-performance.json) with 4 panels:
1. **HTTP Request Rate Over Time** (Time series, `req/s`)
2. **95th Percentile HTTP Response Latency** (Time series, `s`, threshold line at `1 s`)
3. **HTTP 5xx Response Rate** (Time series, `req/s`)
4. **Backend Pod Availability / Readiness** (Stat panel using `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` = `1`)

### Part C: Grafana Alert Rule (`High p95 HTTP Response Latency (>1s)`)

Alert rule JSON exported at [`monitoring/grafana/alert-rule.json`](monitoring/grafana/alert-rule.json):
- **Rule Name:** `High p95 HTTP Response Latency (>1s)`
- **Queries & Condition:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` (reduced to `A_val`)
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))` (reduced to `B_val`)
  - `C` (Math): `$A_val > 1 && $B_val > 0.01`
- **False-Alert Prevention (Minimum Traffic Guard):** Combining `$A_val > 1` with `$B_val > 0.01` ensures the alert only fires when active traffic exceeds `0.01 req/s`. When there is zero traffic, `histogram_quantile` evaluates to `NaN` and `noDataState: OK` plus the `$B_val > 0.01` guard prevents false alerts.
- **Evaluation Interval / Pending Period:** Evaluated every `30s`, `for: 2m`.
- **Controlled Demonstration:** Generated sustained slow requests via `/api/menu?delayMs=1500` (~82 requests over 165s). Observed the alert transition `Pending` (`2026-12-18T08:23:40Z`) → **`Firing` (`Alerting`)** at `2026-12-18T08:25:40Z`.

---

## Verification Screenshots

1. [`screenshots/01-frontend-demo-order.png`](screenshots/01-frontend-demo-order.png) — Angular frontend menu loaded & demo order confirmation (`Demo order received — FOOD-...`)
2. [`screenshots/02-prometheus-targets.png`](screenshots/02-prometheus-targets.png) — Prometheus targets (`food-ordering-spring`, `kube-state-metrics`, `prometheus` all `UP`)
3. [`screenshots/03-promql-queries.png`](screenshots/03-promql-queries.png) — PromQL Queries 1, 2, and 3 executed in Prometheus
4. [`screenshots/04-grafana-dashboard.png`](screenshots/04-grafana-dashboard.png) — Grafana **Food Ordering Application Performance** dashboard with all 4 panels populated
5. [`screenshots/05-grafana-alert-firing.png`](screenshots/05-grafana-alert-firing.png) — Grafana alert rule **High p95 HTTP Response Latency (>1s)** in `Firing` state
