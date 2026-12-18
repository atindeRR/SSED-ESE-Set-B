# SSED (AI316B) ESE — SET B: Online Food Ordering System in Kubernetes

> **Course / Exam:** SSED (AI316B) — End Semester Examination (SET B, 100 Marks: Q1 = 50, Q2 = 50)  
> **Task:** Containerization, Kubernetes Deployment, Prometheus Monitoring, Grafana Dashboarding & Latency Alerting for an Online Food Ordering System

---

## Student & Submission Details

| Field | Value |
|---|---|
| **Student Name** | Ayushi Mishra |
| **University Registration No.** | `202401100400069` |
| **University Roll No.** | `202401100400069` |
| **Branch & Section** | CSE (AI & ML) — Section A (`CSEAIML SEC A`) |
| **KIET Email** | [ayushi.2428cseaiml23@kiet.edu](mailto:ayushi.2428cseaiml23@kiet.edu) |
| **GitHub Username & Email** | [`Ayushi398`](https://github.com/Ayushi398) ([ayushimishra.2228@gmail.com](mailto:ayushimishra.2228@gmail.com)) |
| **Docker Hub Username** | [`beelu32`](https://hub.docker.com/u/beelu32) |
| **Forked GitHub Repository** | [https://github.com/Ayushi398/SSED-ESE-Set-B](https://github.com/Ayushi398/SSED-ESE-Set-B) |
| **Upstream Instructor Repository** | [https://github.com/atindeRR/SSED-ESE-Set-B](https://github.com/atindeRR/SSED-ESE-Set-B) |
| **Pull Request URL** | [https://github.com/atindeRR/SSED-ESE-Set-B/pull/76](https://github.com/atindeRR/SSED-ESE-Set-B/pull/76) |
| **Docker Hub Backend Image** | [`beelu32/food-ordering-backend:1.0`](https://hub.docker.com/r/beelu32/food-ordering-backend) (`:latest`) |
| **Docker Hub Frontend Image** | [`beelu32/food-ordering-frontend:1.0`](https://hub.docker.com/r/beelu32/food-ordering-frontend) (`:latest`) |
| **PDF Evidence Report** | [SSED_ESE_SetB_Ayushi_Mishra_202401100400069_Report.pdf](./SSED_ESE_SetB_Ayushi_Mishra_202401100400069_Report.pdf) |

---

## Architecture & Directory Layout

The solution preserves the supplied **Angular 18** (*Campus Eats*), **Java 17 / Spring Boot 3.3.5**, and **MySQL 8.0** baseline and deploys it across two standard Kubernetes namespaces (`food-ordering` and `monitoring`) on a local `kind` (`v1.31.2`) cluster.

```text
.
├── backend/                          # Spring Boot 3.3.5 REST API + JDBC MySQL persistence + Micrometer histograms
│   ├── Dockerfile                    # Multi-stage Maven 3.9 + Temurin 17 JRE Alpine (non-root)
│   ├── .dockerignore
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   ├── MenuController.java   # /api/menu, /api/orders (MySQL), /health
│       │   └── DebugController.java  # Env-gated /api/debug/slow & /api/debug/simulate-error
│       └── resources/
│           ├── application.properties
│           ├── schema.sql            # Idempotent DDL for menu_items & orders
│           └── data.sql              # Idempotent seed menu items
├── frontend/                         # Angular 18.2.0 standalone app + Nginx reverse proxy
│   ├── Dockerfile                    # Multi-stage Node 20 Alpine -> Nginx 1.27 Alpine
│   ├── .dockerignore
│   ├── nginx.conf                    # Proxies /api/, /health, /actuator/ -> backend-service.food-ordering.svc.cluster.local:8080
│   └── src/
├── k8s/                              # Standard Kubernetes manifests (namespace: food-ordering)
│   ├── namespace.yaml
│   ├── configmap.yaml
│   ├── secret.yaml                   # Lab-only demo credentials (non-production)
│   ├── mysql-pvc.yaml                # 1Gi ReadWriteOnce PVC
│   ├── mysql-deployment.yaml         # MySQL 8.0 Deployment (Recreate strategy, subPath: mysql)
│   ├── mysql-service.yaml            # ClusterIP :3306
│   ├── backend-deployment.yaml       # InitContainer + resource requests/limits + /health probes
│   ├── backend-service.yaml          # ClusterIP :8080
│   ├── frontend-deployment.yaml
│   ├── frontend-service.yaml         # NodePort :30080
│   └── ingress.yaml                  # Standard networking.k8s.io/v1 Ingress
├── monitoring/                       # Standard monitoring manifests (namespace: monitoring)
│   ├── namespace.yaml
│   ├── kube-state-metrics.yaml
│   ├── prometheus-rbac.yaml
│   ├── prometheus-config.yaml
│   ├── prometheus-deployment.yaml
│   ├── grafana-datasource.yaml
│   ├── grafana-deployment.yaml
│   └── grafana/
│       ├── food-ordering-application-performance.json
│       └── alert-rule-latency.json
├── scripts/
│   ├── generate-traffic.py           # Mixed baseline traffic generator (incl. controlled ~4% 5xx)
│   └── trigger-latency-alert.py      # Deterministic p95 > 1s latency alert trigger
├── screenshots/                      # 17 real verification screenshots
└── SSED_ESE_SetB_Ayushi_Mishra_202401100400069_Report.pdf
```

### Live Access URLs (Local `kind` Cluster)

| Component | Access Method | URL / Endpoint |
|---|---|---|
| **Frontend (Campus Eats)** | NodePort (`30080`) or `kubectl port-forward svc/frontend-service 8080:80 -n food-ordering` | [http://localhost:30080](http://localhost:30080) |
| **Backend Health & API** | Proxied through Frontend Nginx ([/health](http://localhost:30080/health), [/api/menu](http://localhost:30080/api/menu), [/api/orders](http://localhost:30080/api/orders)) | [http://localhost:30080/api/menu](http://localhost:30080/api/menu) |
| **Actuator Prometheus** | Proxied or `kubectl port-forward svc/backend-service 8080:8080 -n food-ordering` | [http://localhost:30080/actuator/prometheus](http://localhost:30080/actuator/prometheus) |
| **Prometheus UI** | `kubectl port-forward svc/prometheus 9090:9090 -n monitoring` | [http://localhost:9090](http://localhost:9090) |
| **Grafana UI** | `kubectl port-forward svc/grafana 3000:3000 -n monitoring` | [http://localhost:3000](http://localhost:3000) |

> **Lab-Only Demo Credentials Disclaimer:** All credentials in `k8s/secret.yaml` (`food` / `demo-food-password-123` / `demo-root-password-123`) and `monitoring/grafana-deployment.yaml` (`admin` / `demo-grafana-pass`) are **non-production lab demo credentials** created solely for local ESE evaluation. Do not reuse them in production environments.

---

## Q1 — Containerization & Kubernetes Deployment (Reproducible Steps)

### 1. Build, Tag & Push Multi-Stage Docker Images

```powershell
docker build -t beelu32/food-ordering-backend:1.0 -t beelu32/food-ordering-backend:latest ./backend
docker build -t beelu32/food-ordering-frontend:1.0 -t beelu32/food-ordering-frontend:latest ./frontend

docker push beelu32/food-ordering-backend:1.0
docker push beelu32/food-ordering-backend:latest
docker push beelu32/food-ordering-frontend:1.0
docker push beelu32/food-ordering-frontend:latest
```

### 2. Deploy Standard Kubernetes Manifests

*(Note: On local `kind` / Windows setups without an active Ingress controller, `frontend-service` is exposed via `NodePort` `30080` alongside `k8s/ingress.yaml`.)*

```powershell
# If using kind, load local images (optional if pulling from Docker Hub)
kind load docker-image beelu32/food-ordering-backend:1.0 beelu32/food-ordering-frontend:1.0 --name food-ordering-cluster

kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/
kubectl rollout status deployment/mysql deployment/backend deployment/frontend -n food-ordering --timeout=300s
```

### 3. Verify Q1 Resources, DNS & MySQL Persistence

```powershell
kubectl get pods -n food-ordering -o wide
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
kubectl describe deployment backend -n food-ordering

# Verify Service DNS resolution inside backend pod
$bp = (kubectl get pods -n food-ordering -l app=backend -o jsonpath='{.items[0].metadata.name}')
kubectl exec -n food-ordering $bp -- getent hosts mysql.food-ordering.svc.cluster.local

# Test APIs & place demo order
curl http://localhost:30080/health
curl http://localhost:30080/api/menu
curl -X POST http://localhost:30080/api/orders -H "Content-Type: application/json" -d '{"customerName":"Ayushi Mishra","items":[{"id":1,"name":"Margherita Pizza","price":249,"quantity":1}]}'

# Persistence test: delete MySQL Pod and verify order survives
kubectl delete pod -l app=mysql -n food-ordering
kubectl rollout status deployment/mysql -n food-ordering --timeout=180s
curl http://localhost:30080/api/orders
```

---

## Q2 — Monitoring, PromQL, Grafana Dashboard & Latency Alerting

### 1. Deploy Prometheus, `kube-state-metrics` & Grafana

```powershell
kubectl apply -f monitoring/namespace.yaml
kubectl apply -f monitoring/
kubectl rollout status deployment/kube-state-metrics deployment/prometheus deployment/grafana -n monitoring --timeout=300s

# Port-forward monitoring UIs in separate terminals
kubectl port-forward svc/prometheus 9090:9090 -n monitoring
kubectl port-forward svc/grafana 3000:3000 -n monitoring
```

### 2. Generate Mixed Baseline Traffic

```powershell
python scripts/generate-traffic.py --base-url http://127.0.0.1:30080 --duration 120 --rps 4
```

### 3. Verified PromQL Queries & Explanations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   *Observed baseline:* `1.7581 req/s`. Calculates the per-second rate of all HTTP requests across the backend over a 5-minute rolling window.

2. **95th Percentile HTTP Response Latency (seconds):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   *Observed baseline:* `0.0158 s` (~15.8 ms); *during alert demo:* `2.1226 s`. Estimates the latency threshold below which 95% of requests finish using Micrometer histogram buckets (`percentiles-histogram.http.server.requests=true`).

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   *Observed baseline:* `0.0692 req/s`. Measures server-side `5xx` errors per second over the 5-minute window.

### 4. Grafana Dashboard (`Food Ordering Application Performance`)

Import [monitoring/grafana/food-ordering-application-performance.json](./monitoring/grafana/food-ordering-application-performance.json) into Grafana (`Dashboards -> Import`) or provision via the Grafana API. It contains:
1. **HTTP Request Rate Over Time** (`reqps`)
2. **95th Percentile HTTP Response Latency** (`s`)
3. **HTTP 5xx Response Rate** (`reqps`)
4. **Backend Pod Availability / Readiness** (`sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`)

### 5. Grafana Alert Rule & Controlled Verification

- **Rule Name:** `Food Ordering High p95 Latency` (exported in [monitoring/grafana/alert-rule-latency.json](./monitoring/grafana/alert-rule-latency.json))
- **Condition:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) and (sum(rate(http_server_requests_seconds_count[5m])) >= 0.05)` is above `1` second for `2m` (`evaluation interval: 30s`, `noDataState: OK`).
- **False-Alert Guard:** Requiring `sum(rate(http_server_requests_seconds_count[5m])) >= 0.05` (~15 requests per 5-minute window) and `noDataState: OK` prevents `NaN` or spurious spikes from triggering false alerts when traffic is idle.
- **Exam-Only Verification Helpers:** `DebugController.java` exposes `GET /api/debug/slow?ms=1800` and `GET /api/debug/simulate-error` **only** when `ENABLE_ALERT_TEST=true` (returning `404` otherwise). To disable them in `k8s/configmap.yaml`:
  ```powershell
  kubectl patch configmap food-ordering-config -n food-ordering --type merge -p '{"data":{"ENABLE_ALERT_TEST":"false"}}'
  kubectl rollout restart deployment/backend -n food-ordering
  ```
- **Trigger & Recovery Demo:**
  ```powershell
  python scripts/trigger-latency-alert.py --base-url http://127.0.0.1:30080 --duration 270 --slow-ms 2000
  ```
  Wait ~2.5 minutes for the rule to transition `Normal -> Pending -> Firing`, then press `Ctrl+C` (or wait for the script to stop) so p95 latency drops back below `1 s` and the alert automatically resolves to `Normal`.

---

## Verification Screenshots

| # | Evidence | Preview |
|---|---|---|
| 01 | Forked Repository (`Ayushi398/SSED-ESE-Set-B`) | ![GitHub Fork](screenshots/01_github_fork_repo.png) |
| 02 | Multi-Stage Docker Images & Docker Hub Manifest | ![Docker Images](screenshots/02_docker_images_and_push.png) |
| 03 | Kubernetes Pods, Services, PVC (`Bound`) & Ingress | ![K8s Resources](screenshots/03_k8s_pods_svc_pvc.png) |
| 04 | ConfigMap, Masked Secret, Probes, Limits & DNS | ![Probes & DNS](screenshots/04_k8s_probes_limits_cm_secret.png) |
| 05 | Food Ordering Angular UI — Menu | ![Menu UI](screenshots/05_food_ordering_menu_ui.png) |
| 06 | Food Ordering Angular UI — Demo Order Placed | ![Order Placed](screenshots/06_food_ordering_order_placed.png) |
| 07 | API Tests & MySQL Pod Restart Persistence | ![API Persistence](screenshots/07_api_tests_and_mysql_persistence.png) |
| 08 | Spring Boot `/actuator/prometheus` Metrics | ![Actuator Metrics](screenshots/08_actuator_prometheus_metrics.png) |
| 09 | Prometheus Scrape Targets (`UP`) | ![Prometheus Targets](screenshots/09_prometheus_targets_up.png) |
| 10 | PromQL Query 1 — HTTP Request Rate | ![Query 1](screenshots/10_promql_query1_request_rate.png) |
| 11 | PromQL Query 2 — p95 Response Latency | ![Query 2](screenshots/11_promql_query2_p95_latency.png) |
| 12 | PromQL Query 3 — HTTP 5xx Error Rate | ![Query 3](screenshots/12_promql_query3_5xx_rate.png) |
| 13 | Grafana Prometheus Data Source Health Check | ![Grafana DS](screenshots/13_grafana_datasource.png) |
| 14 | Grafana Dashboard (`Food Ordering Application Performance`) | ![Grafana Dashboard](screenshots/14_grafana_dashboard_full.png) |
| 15 | Grafana Alert Rule — `Normal` State | ![Alert Normal](screenshots/15_grafana_alert_normal.png) |
| 16 | Grafana Alert Rule — `Firing` State (`> 1s` for `2m`) | ![Alert Firing](screenshots/16_grafana_alert_firing.png) |
| 17 | Mandatory GitHub Pull Request Submission | ![GitHub PR](screenshots/17_github_pr_submission.png) |
