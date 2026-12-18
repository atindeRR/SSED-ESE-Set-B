# SSED ESE Set B — Deployment & Monitoring Submission Guide

- **Student Name:** Krrish Kumar
- **University Roll Number:** 202401100400111
- **Branch / Section:** CSE-AIML - Section B
- **Forked Repository:** https://github.com/k-double-r/SSED-ESE-Set-B.git
- **Upstream Repository:** https://github.com/atindeRR/SSED-ESE-Set-B
- **Docker Hub Images:**
  - Backend: `krrishkumar01/food-backend:1.0.0` (and `:latest`) — https://hub.docker.com/r/krrishkumar01/food-backend
  - Frontend: `krrishkumar01/food-frontend:1.0.0` (and `:latest`) — https://hub.docker.com/r/krrishkumar01/food-frontend

---

## 1. Repository Structure

```text
├── backend/
│   ├── Dockerfile                              # Multi-stage Maven -> Temurin 17 JRE Alpine build
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/MenuController.java
│       └── resources/application.properties    # Env-var DB config & Micrometer histogram buckets
├── frontend/
│   ├── Dockerfile                              # Multi-stage Node 20 Alpine -> Nginx 1.27 Alpine build
│   ├── .dockerignore
│   └── nginx.conf                              # Proxies /api/ and /actuator/ to backend:8080
├── k8s/
│   ├── 00-namespace.yaml                       # Namespace: food-ordering
│   ├── 01-configmap.yaml                       # DB_HOST, DB_PORT, DB_NAME, SERVER_PORT, MYSQL_DATABASE
│   ├── 02-secret.yaml                          # MySQL & Spring datasource credentials
│   ├── 03-database-pvc.yaml                    # 1Gi RWO PersistentVolumeClaim (mysql-pvc)
│   ├── 04-database.yaml                        # MySQL 8.0 Deployment + ClusterIP Service (mysql:3306)
│   ├── 05-backend.yaml                         # Spring Boot Deployment (probes, limits) + ClusterIP (8080)
│   ├── 06-frontend.yaml                        # Angular/Nginx Deployment (limits) + NodePort (30080)
│   ├── 07-ingress.yaml                         # Ingress for food-ordering.local -> frontend:80
│   ├── 08-prometheus.yaml                      # Prometheus + kube-state-metrics + RBAC
│   └── 09-grafana.yaml                         # Grafana + provisioned datasource, dashboard & alert rule
├── monitoring/
│   ├── grafana-dashboard.json                  # Exported "Food Ordering Application Performance" dashboard
│   └── grafana-alert-rule.yaml                 # Provisioned "High P95 HTTP Latency (> 1s for 2m)" rule
├── prometheus/
│   ├── prometheus.yml                          # Docker Compose scrape config
│   └── prometheus-k8s.yml                      # Kubernetes in-cluster scrape config
├── screenshots/                                # Verification screenshots
├── docker-compose.yml                          # Local multi-container verification stack
└── README.md
```

---

## 2. Q1 — Build, Push, and Kubernetes Deployment

### Build & Push Images
```bash
docker build -t divyansh127/food-backend:1.0.0 -t divyansh127/food-backend:latest ./backend
docker build -t divyansh127/food-frontend:1.0.0 -t divyansh127/food-frontend:latest ./frontend
docker push divyansh127/food-backend:1.0.0
docker push divyansh127/food-backend:latest
docker push divyansh127/food-frontend:1.0.0
docker push divyansh127/food-frontend:latest
```

### Deploy to Kubernetes (`food-ordering` Namespace)
```bash
kubectl apply -f k8s/
kubectl rollout status deployment -n food-ordering --timeout=240s
kubectl get pods,svc,pvc,ingress -n food-ordering
```

### Access URLs (`kubectl port-forward` or NodePort)
```bash
kubectl port-forward -n food-ordering svc/frontend 8085:80
kubectl port-forward -n food-ordering svc/backend 8080:8080
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```

| Service | Port-Forward URL | NodePort | Credentials / Notes |
|---|---|---|---|
| Angular Frontend | http://localhost:8085 | `30080` | Campus Eats UI (`Ingress` host: `food-ordering.local`) |
| Spring Boot Backend | http://localhost:8080 | ClusterIP | `/health`, `/api/menu`, `/api/orders`, `/actuator/prometheus` |
| Prometheus | http://localhost:9090 | `30090` | Targets: `food-ordering-spring`, `kube-state-metrics` |
| Grafana | http://localhost:3000 | `30300` | Admin login: `admin` / `admin` (Viewer enabled) |

### Verification Results (Observed)
- **Pods:** `mysql`, `backend`, `frontend`, `prometheus`, `kube-state-metrics`, and `grafana` all `1/1 Running`.
- **PVC:** `mysql-pvc` `Bound` (`1Gi`, `RWO`, `standard`).
- **Health Endpoint (`GET /health`):** `{"status":"ok","database":"up"}`.
- **Menu & Demo Order (`GET /api/menu`, `POST /api/orders`):** Retrieved 3 seeded items from MySQL (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`) and persisted order `FOOD-1797584124085`.
- **PVC Persistence Check:** Deleted the `mysql` Pod (`kubectl delete pod -l app=mysql -n food-ordering`), waited for recreation, and confirmed `GET /api/orders` still returned `FOOD-1797584124085`.

![Frontend Menu](screenshots/01-frontend-menu.png)

---

## 3. Q2 — Prometheus, PromQL, Grafana Dashboard & Alerting

### Part A — Metrics & PromQL Queries
`management.metrics.distribution.percentiles-histogram.http.server.requests=true` is enabled in `backend/src/main/resources/application.properties` so `/actuator/prometheus` emits `http_server_requests_seconds_bucket` histograms.

Prometheus scrapes `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job="food-ordering-spring"`, state `UP`) and `http://kube-state-metrics.food-ordering.svc.cluster.local:8080/metrics` (`UP`).

![Prometheus Targets](screenshots/02-prometheus-targets.png)

1. **Query 1 — HTTP request rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - *Observed value:* `0.475 req/s` during active traffic.
   - *Interpretation:* Measures total requests per second across all HTTP endpoints and status codes averaged over the last 5 minutes.

2. **Query 2 — 95th percentile HTTP response latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   - *Observed value:* `0.0116s` (~11.6 ms) under normal traffic; `1.754s` during the controlled `?delayMs=1500` latency test.
   - *Interpretation:* Estimates the 95th percentile latency across all backend requests by aggregating per-bucket rates over `le` boundaries.

3. **Query 3 — HTTP 5xx response rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - *Observed value:* Empty when healthy (`0` server errors); `0` after transient reconnect window settles.
   - *Interpretation:* Tracks the per-second rate of server-side `5xx` responses to detect application or database failures.

4. **Panel 4 — Backend Pod availability / readiness (`kube-state-metrics`):**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   - *Observed value:* `1`.

![PromQL Queries](screenshots/03-promql-queries.png)
![PromQL 5xx Query](screenshots/03b-promql-5xx.png)

### Part B — Grafana Dashboard (`Food Ordering Application Performance`)
Provisioned via `k8s/09-grafana.yaml` and exported in [monitoring/grafana-dashboard.json](monitoring/grafana-dashboard.json) with all four required panels.

![Grafana Dashboard](screenshots/04-grafana-dashboard.png)

### Part C — Grafana Latency Alert Rule
- **Rule Name:** `High P95 HTTP Latency (> 1s for 2m)` (provisioned in [monitoring/grafana-alert-rule.yaml](monitoring/grafana-alert-rule.yaml))
- **Evaluation Interval / Pending Period:** Evaluated every `30s`, fires after `for: 2m`.
- **Alert Condition:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - Query `B`: `sum(rate(http_server_requests_seconds_count[2m]))`
  - Math Expression `C`: `($A > 1) && ($B > 0.05)`
- **Avoiding False Alerts on Idle Traffic:** Expression `B` enforces a minimum traffic threshold (`> 0.05 req/s`, i.e., at least ~6 requests in 2 minutes), and `noDataState: OK` / `execErrState: OK` ensures that when no requests arrive (`histogram_quantile` returns `NaN` or empty), the alert evaluates to `Normal` instead of firing falsely.
- **Controlled Firing Demonstration:** Sending `GET /api/menu?delayMs=1500` requests continuously transitioned the rule cleanly:
  `Normal` -> `Pending` -> `Firing` (`activeAt: 2026-12-18T08:59:30Z`, `alerting: 1`).

![Grafana Alert Rule](screenshots/05-grafana-alert-rule.png)
![Grafana Alert Rule Firing](screenshots/05b-grafana-alert-firing.png)
