# SSED (AI316B) ESE — SET B: Online Food Ordering System in Kubernetes

## Student & Submission Details

| Particular | Details |
|---|---|
| **Student Name** | Aavighan Sharma |
| **University Registration No.** | `202401100400002` |
| **University Roll No.** | `2400291530002` |
| **Branch / Section** | CSE (AI & ML) / `AIML-A` |
| **KIET Email** | aavighan.2428cseaiml@kiet.edu |
| **GitHub Username & Email** | `AavighanOfficial` — aavighansharma2006@gmail.com |
| **Docker Hub Username** | `aavighan2345` |
| **Course / Exam** | SSED (AI316B) — End Semester Examination (SET B, 100 Marks: Q1 = 50, Q2 = 50) |

---

## Live Links & Published Artifacts

- **Forked GitHub Repository:** https://github.com/AavighanOfficial/SSED-ESE-Set-B
- **Upstream Instructor Repository:** https://github.com/atindeRR/SSED-ESE-Set-B
- **Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/10
- **Docker Hub Backend Image:** https://hub.docker.com/r/aavighan2345/food-ordering-backend (`aavighan2345/food-ordering-backend:1.0`, `:latest`)
- **Docker Hub Frontend Image:** https://hub.docker.com/r/aavighan2345/food-ordering-frontend (`aavighan2345/food-ordering-frontend:1.0`, `:latest`)
- **PDF Evidence Report:** [`SSED_ESE_SetB_Aavighan_Sharma_2400291530002_Report.pdf`](./SSED_ESE_SetB_Aavighan_Sharma_2400291530002_Report.pdf)

---

## Architecture Overview & Directory Layout

The **Campus Eats** Online Food Ordering System uses the supplied **Angular 18** frontend, **Java 17 / Spring Boot 3.3.5** REST API, and **MySQL 8.0** database deployed on Kubernetes (Kind `v1.32.2` on Docker Desktop WSL 2):

- **Namespace `food-ordering`:**
  - `mysql` Deployment (`strategy: Recreate`, `mysql:8.0`, `mysql-pvc` `1Gi` `ReadWriteOnce` mounted with `subPath: mysql`, `mysqladmin ping` probes) + `ClusterIP` Service `mysql:3306`.
  - `backend` Deployment (`aavighan2345/food-ordering-backend:1.0`, `wait-for-mysql` initContainer, ConfigMap + Secret env vars, CPU/memory requests `200m`/`384Mi` & limits `750m`/`768Mi`, `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=70.0`, `/health` startup/readiness/liveness probes, Prometheus scrape annotations) + `ClusterIP` Service `backend-service:8080`.
  - `frontend` Deployment (`aavighan2345/food-ordering-frontend:1.0`, Nginx serving `dist/food-ui/browser` and proxying `/api/`, `/health`, `/actuator/` to `backend-service.food-ordering.svc.cluster.local:8080`) + `NodePort` Service `frontend-service:80 -> 30080` + standard `Ingress` (`k8s/ingress.yaml`).
- **Namespace `monitoring`:**
  - `kube-state-metrics` (`v2.13.0`, RBAC + `ClusterIP :8080`)
  - `prometheus` (`v2.54.1`, RBAC + ConfigMap scraping `food-ordering-backend`, `kube-state-metrics`, and `prometheus`, `NodePort :30090`)
  - `grafana` (`v11.2.2`, provisioned Prometheus datasource, Unified Alerting enabled, `NodePort :30300`)

```text
├── backend/
│   ├── Dockerfile                    # Multi-stage Maven (Java 17) -> JRE Alpine non-root
│   ├── .dockerignore
│   ├── pom.xml                       # Spring Boot 3.3.5, Actuator, Micrometer Prometheus, JDBC, MySQL
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java   # MySQL schema init/seeding, /api/menu, /api/orders, /health, gated /api/debug/*
│       └── resources/application.properties
├── frontend/
│   ├── Dockerfile                    # Multi-stage Node 20 -> Nginx 1.27 Alpine
│   ├── .dockerignore
│   ├── nginx.conf                    # SPA fallback + reverse proxy to backend-service.food-ordering.svc.cluster.local:8080
│   └── src/main.ts                   # Angular 18 UI using relative /api/menu & /api/orders
├── k8s/                              # Standard Kubernetes YAML manifests (food-ordering namespace)
├── monitoring/                       # Prometheus, kube-state-metrics, Grafana manifests & JSON exports
│   └── grafana/
│       ├── food-ordering-application-performance.json
│       └── alert-rule-latency.json
├── prometheus/prometheus.yml         # Synchronized Prometheus scrape configuration
├── scripts/
│   ├── kind-config.yaml              # Kind cluster port mappings (30080, 30090, 30300)
│   ├── generate-traffic.mjs          # Baseline mixed traffic + controlled 5xx rate generator
│   └── trigger-latency-alert.mjs     # Controlled slow traffic to demonstrate p95 > 1s alert
├── screenshots/                      # 17 live verification screenshots
└── SSED_ESE_SetB_Aavighan_Sharma_2400291530002_Report.pdf
```

---

## Application & Monitoring URLs

| Service | NodePort / Kind Host URL | `kubectl port-forward` Alternative |
|---|---|---|
| **Food Ordering Frontend (Campus Eats)** | `http://localhost:30080` | `kubectl port-forward svc/frontend-service 8080:80 -n food-ordering` |
| **Backend Health & Metrics (via Nginx proxy)** | `http://localhost:30080/health`, `http://localhost:30080/actuator/prometheus` | `kubectl port-forward svc/backend-service 8080:8080 -n food-ordering` |
| **Prometheus UI** | `http://localhost:30090` | `kubectl port-forward svc/prometheus 9090:9090 -n monitoring` |
| **Grafana UI** | `http://localhost:30300` | `kubectl port-forward svc/grafana 3000:3000 -n monitoring` |

> **Demo Credentials Disclaimer:** Credentials stored in [`k8s/secret.yaml`](./k8s/secret.yaml) (`food` / `food-demo-pass-2026`, `root` / `food-root-demo-2026`) and [`monitoring/grafana-deployment.yaml`](./monitoring/grafana-deployment.yaml) (`admin` / `grafana-demo-pass-2026`) are **non-production lab-only demo values**. Replace them via external secret management before any production use.

---

## Q1 — Reproducible Setup: Docker & Kubernetes Deployment

### 1. Build, Tag & Push Multi-Stage Docker Images

```powershell
docker build -t aavighan2345/food-ordering-backend:1.0 -t aavighan2345/food-ordering-backend:latest ./backend
docker build -t aavighan2345/food-ordering-frontend:1.0 -t aavighan2345/food-ordering-frontend:latest ./frontend

docker login --username aavighan2345
docker push aavighan2345/food-ordering-backend:1.0
docker push aavighan2345/food-ordering-backend:latest
docker push aavighan2345/food-ordering-frontend:1.0
docker push aavighan2345/food-ordering-frontend:latest
```

### 2. Create Cluster & Deploy Kubernetes Manifests

```powershell
kind create cluster --config scripts/kind-config.yaml
# Optional: preload local images into Kind to avoid registry pull delay
kind load docker-image aavighan2345/food-ordering-backend:1.0 --name food-ordering
kind load docker-image aavighan2345/food-ordering-frontend:1.0 --name food-ordering

kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/
kubectl rollout status deployment/mysql -n food-ordering --timeout=300s
kubectl rollout status deployment/backend -n food-ordering --timeout=300s
kubectl rollout status deployment/frontend -n food-ordering --timeout=300s
```

### 3. Verify Cluster, DNS, API & MySQL Persistence

```powershell
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl describe deployment backend -n food-ordering

# Verify Kubernetes Service DNS resolution from backend Pod
$pod = kubectl get pod -n food-ordering -l app=backend -o jsonpath='{.items[0].metadata.name}'
kubectl exec -n food-ordering $pod -- getent hosts mysql.food-ordering.svc.cluster.local

# Verify API endpoints
curl.exe -sS http://127.0.0.1:30080/health
curl.exe -sS http://127.0.0.1:30080/api/menu
Invoke-RestMethod -Method Post -Uri http://127.0.0.1:30080/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Persistence test: delete MySQL Pod and verify order survives
kubectl delete pod -l app=mysql -n food-ordering
kubectl wait --for=condition=Ready pod -l app=mysql -n food-ordering --timeout=180s
Invoke-RestMethod -Uri http://127.0.0.1:30080/api/orders
```

---

## Q2 — Reproducible Setup: Prometheus, Grafana & Alerting

### 1. Deploy Prometheus, `kube-state-metrics` & Grafana

```powershell
kubectl apply -f monitoring/namespace.yaml
kubectl apply -f monitoring/
kubectl rollout status deployment/kube-state-metrics deployment/prometheus deployment/grafana -n monitoring --timeout=300s
```

### 2. Generate Mixed Baseline Traffic & Inspect PromQL Queries

```powershell
node scripts/generate-traffic.mjs http://127.0.0.1:30080 130
```

| Query | PromQL | Observed Value | Interpretation |
|---|---|---|---|
| **Query 1** (HTTP Request Rate) | `sum(rate(http_server_requests_seconds_count[5m]))` | `0.4826 req/s` (peak ~`1.9 req/s`) | Total requests/sec handled by the Spring Boot backend across all endpoints over a 5-minute rate window. |
| **Query 2** (p95 Latency) | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `0.171 s` baseline (`1.982 s` alert test) | Estimates the 95th percentile HTTP response latency in seconds from Micrometer's cumulative histogram `le` buckets. |
| **Query 3** (HTTP 5xx Rate) | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | `0.0121 req/s` | Measures the per-second rate of HTTP `5xx` server errors over 5 minutes to isolate backend failures. |

### 3. Import Grafana Dashboard & Alert Rule

- **Dashboard:** Import [`monitoring/grafana/food-ordering-application-performance.json`](./monitoring/grafana/food-ordering-application-performance.json) into Grafana (`Dashboards → Import`) using datasource UID `prometheus-food-ordering`. Dashboard title: **`Food Ordering Application Performance`** (4 panels: HTTP Request Rate Over Time, 95th Percentile HTTP Response Latency, HTTP 5xx Response Rate, Backend Pod Availability / Readiness).
- **Alert Rule:** [`monitoring/grafana/alert-rule-latency.json`](./monitoring/grafana/alert-rule-latency.json) defines **`Food Ordering High p95 Latency`** (`folder: food-ordering-alerts`, `group: latency-eval-group`, evaluation interval `30s`, pending period `for: 2m`, `noDataState: OK`):

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
and
(sum(rate(http_server_requests_seconds_count[5m])) >= 0.05)
```

> **How False Alerts on Idle Traffic Are Avoided:** When request rate is zero, `histogram_quantile` returns `NaN` or can spike from a single stray probe. Intersecting with `and (sum(rate(http_server_requests_seconds_count[5m])) >= 0.05)` suppresses evaluation unless at least ~15 requests occur per 5-minute window, and `noDataState: OK` keeps idle evaluations `Normal`.

### 4. Demonstrate Alert Firing & Disable Test Endpoints

```powershell
# Trigger Normal -> Pending -> Firing (~2.5 minutes)
node scripts/trigger-latency-alert.mjs http://127.0.0.1:30080 240
```

Both `/api/debug/slow?ms=1800` and `/api/debug/simulate-error` are exam-only controlled verification helpers gated behind `ENABLE_ALERT_TEST`. To disable them outside testing (returning HTTP `404`):

```powershell
kubectl set env deployment/backend ENABLE_ALERT_TEST=false -n food-ordering
# or set ENABLE_ALERT_TEST: "false" in k8s/configmap.yaml and reapply
```

---

## Screenshots & Evidence

| # | Evidence | Preview |
|---|---|---|
| 1 | Forked GitHub Repository | [`01_github_fork_repo.png`](./screenshots/01_github_fork_repo.png) |
| 2 | Docker Multi-Stage Build & Docker Hub Push | [`02_docker_images_and_push.png`](./screenshots/02_docker_images_and_push.png) |
| 3 | Kubernetes Pods, Services, Bound PVC & Ingress | [`03_k8s_pods_svc_pvc.png`](./screenshots/03_k8s_pods_svc_pvc.png) |
| 4 | ConfigMap, Masked Secret, Probes, Limits & DNS | [`04_k8s_probes_limits_cm_secret.png`](./screenshots/04_k8s_probes_limits_cm_secret.png) |
| 5 | Campus Eats Menu UI | [`05_food_ordering_menu_ui.png`](./screenshots/05_food_ordering_menu_ui.png) |
| 6 | Placed Demo Order & MySQL Recent Orders UI | [`06_food_ordering_order_placed.png`](./screenshots/06_food_ordering_order_placed.png) |
| 7 | API Tests & MySQL Persistence After Pod Restart | [`07_api_tests_and_mysql_persistence.png`](./screenshots/07_api_tests_and_mysql_persistence.png) |
| 8 | Spring Boot `/actuator/prometheus` Metrics | [`08_actuator_prometheus_metrics.png`](./screenshots/08_actuator_prometheus_metrics.png) |
| 9 | Prometheus Scrape Targets (`UP`) | [`09_prometheus_targets_up.png`](./screenshots/09_prometheus_targets_up.png) |
| 10 | PromQL Query 1 — HTTP Request Rate | [`10_promql_query1_request_rate.png`](./screenshots/10_promql_query1_request_rate.png) |
| 11 | PromQL Query 2 — p95 HTTP Latency | [`11_promql_query2_p95_latency.png`](./screenshots/11_promql_query2_p95_latency.png) |
| 12 | PromQL Query 3 — HTTP 5xx Rate | [`12_promql_query3_5xx_rate.png`](./screenshots/12_promql_query3_5xx_rate.png) |
| 13 | Grafana Prometheus Data Source Test | [`13_grafana_datasource.png`](./screenshots/13_grafana_datasource.png) |
| 14 | Grafana Dashboard (`Food Ordering Application Performance`) | [`14_grafana_dashboard_full.png`](./screenshots/14_grafana_dashboard_full.png) |
| 15 | Grafana Alert Rule (`Normal`) | [`15_grafana_alert_normal.png`](./screenshots/15_grafana_alert_normal.png) |
| 16 | Grafana Alert Rule (`Firing`) | [`16_grafana_alert_firing.png`](./screenshots/16_grafana_alert_firing.png) |
| 17 | Mandatory GitHub Pull Request Submission | [`17_github_pr_submission.png`](./screenshots/17_github_pr_submission.png) |
