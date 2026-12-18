# SSED (AI316B) — ESE SET B: Online Food Ordering System in Kubernetes

Complete end-to-end implementation, containerization, Kubernetes deployment, Prometheus + `kube-state-metrics` + Grafana observability, alerting, and evidence documentation for **SET B — ESE Question Paper SSED (AI316B)**.

---

## Student & Submission Metadata

| Field | Details |
|---|---|
| **Student Name** | Abhinendra Kumar |
| **University Registration No.** | `202401100400008` |
| **University Roll No.** | `2400291530008` |
| **Branch / Section** | CSE AIML A |
| **KIET Email** | `abhinendra.2428cseai@kiet.edu` |
| **GitHub Username & Email** | [`Abhinendra-githu`](https://github.com/Abhinendra-githu) (`raj857265@gmail.com`) |
| **Docker Hub Username** | [`abhinendrakumar`](https://hub.docker.com/u/abhinendrakumar) |
| **Upstream Instructor Repo** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Forked Repository URL** | https://github.com/Abhinendra-githu/SSED-ESE-Set-B |
| **Pull Request URL** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/102 |
| **Docker Hub Backend Image** | https://hub.docker.com/r/abhinendrakumar/food-ordering-backend (`:1.0`, `:latest`) |
| **Docker Hub Frontend Image** | https://hub.docker.com/r/abhinendrakumar/food-ordering-frontend (`:1.0`, `:latest`) |
| **Evidence PDF Report** | [`SSED_ESE_SetB_Abhinendra_Kumar_2400291530008_Report.pdf`](./SSED_ESE_SetB_Abhinendra_Kumar_2400291530008_Report.pdf) |

---

## Architecture Overview

```text
Browser / Traffic Client
   │  http://localhost:30080 (NodePort 30080 / Ingress)
   ▼
frontend-service (NodePort :80 -> :30080) ──► frontend Pod (Nginx 1.27 Alpine + Angular 18)
   │  /api/* , /health, /actuator/*
   ▼
backend-service (ClusterIP :8080) ─────────► backend Pod (Spring Boot 3.3.5 + Actuator + Micrometer)
   │  JDBC via mysql.food-ordering.svc.cluster.local:3306
   ▼
mysql (ClusterIP :3306) ───────────────────► mysql Pod (MySQL 8.0 + PVC mysql-pvc 1Gi RWO)

monitoring namespace:
  kube-state-metrics (:8080) ◄──┐
  backend-service (:8080) ──────┼── Prometheus v2.55.1 (:9090 / NodePort 30090) ──► Grafana 11.3.1 (:3000 / NodePort 30300)
                                                                                     └─ Alert: Food Ordering High p95 Latency (>1s for 2m)
```

### Repository Structure

```text
SSED-ESE-Set-B/
├── backend/                     # Spring Boot 3.3.5 (Java 17) REST API + Actuator/Micrometer + Dockerfile
├── frontend/                    # Angular 18.2 SPA + Nginx reverse proxy + multi-stage Dockerfile
├── k8s/                         # Standard Kubernetes manifests (namespace food-ordering)
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml           # Non-production lab-only demo credentials
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── monitoring/                  # Prometheus, kube-state-metrics, Grafana & exported JSON/YAML
│   ├── namespace.yaml
│   ├── kube-state-metrics.yaml
│   ├── prometheus-rbac.yaml
│   ├── prometheus-config.yaml
│   ├── prometheus-deployment.yaml
│   ├── grafana-datasource.yaml
│   ├── grafana-deployment.yaml
│   └── grafana/
│       ├── food-ordering-application-performance.json
│       ├── alert-rule-latency.json
│       └── alerting-rules.yaml
├── scripts/
│   ├── generate-traffic.mjs     # Baseline mixed traffic generator (GET/POST + controlled 5xx)
│   └── trigger-latency-alert.mjs # Slow-request traffic generator for p95 > 1s alert demo
├── screenshots/                 # Real captured evidence screenshots (01..17)
├── docker-compose.yml           # Local multi-container compose workflow
└── SSED_ESE_SetB_Abhinendra_Kumar_2400291530008_Report.pdf
```

### Live Service URLs (Local Minikube `v1.39.0` / Kubernetes `v1.37.0`)

| Service | Namespace | Service Type | Local Access (`port-forward` / NodePort) |
|---|---|---|---|
| **Food Ordering Frontend** | `food-ordering` | `NodePort` (`80:30080`) | `http://localhost:30080` (`kubectl port-forward -n food-ordering svc/frontend-service 30080:80`) |
| **Backend REST & Actuator** | `food-ordering` | `ClusterIP` (`8080`) | Proxied via frontend `/api/*`, `/health`, `/actuator/prometheus` |
| **MySQL Database** | `food-ordering` | `ClusterIP` (`3306`) | In-cluster DNS `mysql.food-ordering.svc.cluster.local:3306` |
| **Prometheus** | `monitoring` | `NodePort` (`9090:30090`) | `http://localhost:30090` (`kubectl port-forward -n monitoring svc/prometheus 30090:9090`) |
| **Grafana** | `monitoring` | `NodePort` (`3000:30300`) | `http://localhost:30300` (`kubectl port-forward -n monitoring svc/grafana 30300:3000`) |

> **Non-Production Lab Credentials Disclaimer:** MySQL credentials in `k8s/02-secret.yaml` (`fooduser` / `demo-food-password-lab`) and Grafana credentials in `monitoring/grafana-deployment.yaml` (`admin` / `admin-demo-lab`) are non-production lab-only demo values created solely for this examination.
>
> **Windows Docker-Driver Ingress Note:** `k8s/07-ingress.yaml` defines the standard `networking.k8s.io/v1` Ingress routing `/api` to `backend-service:8080` and `/` to `frontend-service:80`. Because Minikube's built-in ingress addon is Linux-only on Docker Desktop for Windows, external host access and automated verification use `NodePort` (`30080`) and `kubectl port-forward`.

---

## Q1: Containerization & Kubernetes Deployment (50 Marks)

### 1. Build, Tag & Push Multi-Stage Docker Images

```powershell
docker build -t abhinendrakumar/food-ordering-backend:1.0 -t abhinendrakumar/food-ordering-backend:latest ./backend
docker build -t abhinendrakumar/food-ordering-frontend:1.0 -t abhinendrakumar/food-ordering-frontend:latest ./frontend

docker push abhinendrakumar/food-ordering-backend:1.0
docker push abhinendrakumar/food-ordering-backend:latest
docker push abhinendrakumar/food-ordering-frontend:1.0
docker push abhinendrakumar/food-ordering-frontend:latest
```

### 2. Deploy Standard Kubernetes Manifests

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/

kubectl rollout status deployment/mysql -n food-ordering --timeout=300s
kubectl rollout status deployment/backend -n food-ordering --timeout=300s
kubectl rollout status deployment/frontend -n food-ordering --timeout=300s
```

### 3. Verify Resources, Probes, DNS & MySQL Persistence

```powershell
kubectl get pods,svc,pvc,ingress -n food-ordering -o wide
kubectl describe deployment backend frontend -n food-ordering

# Verify Service DNS from inside backend pod
$bp = kubectl get pod -l app=backend -n food-ordering -o jsonpath='{.items[0].metadata.name}'
kubectl exec -n food-ordering $bp -- getent hosts mysql.food-ordering.svc.cluster.local

# Forward frontend port 30080 and test REST API + MySQL persistence across Pod restart
kubectl port-forward --address 127.0.0.1 -n food-ordering svc/frontend-service 30080:80
curl.exe -s http://127.0.0.1:30080/health
curl.exe -s http://127.0.0.1:30080/api/menu
curl.exe -s -X POST http://127.0.0.1:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

kubectl delete pod -l app=mysql -n food-ordering
kubectl wait --for=condition=ready pod -l app=mysql -n food-ordering --timeout=180s
curl.exe -s http://127.0.0.1:30080/api/orders
```

---

## Q2: Actuator Metrics, Prometheus, Grafana & Alerting (50 Marks)

### 1. Deploy Monitoring Stack (`monitoring` Namespace)

```powershell
kubectl apply -f monitoring/namespace.yaml
kubectl apply -f monitoring/kube-state-metrics.yaml
kubectl apply -f monitoring/prometheus-rbac.yaml
kubectl apply -f monitoring/prometheus-config.yaml
kubectl apply -f monitoring/prometheus-deployment.yaml
kubectl apply -f monitoring/grafana-datasource.yaml
kubectl apply -f monitoring/grafana-deployment.yaml

kubectl rollout status deployment/kube-state-metrics -n monitoring --timeout=300s
kubectl rollout status deployment/prometheus -n monitoring --timeout=300s
kubectl rollout status deployment/grafana -n monitoring --timeout=300s
kubectl get pods,svc -n monitoring -o wide
```

### 2. Generate Mixed Baseline Traffic

```powershell
node scripts/generate-traffic.mjs --url http://127.0.0.1:30080 --duration 150 --rps 2.5 --error-rate 0.04
```

### 3. Exam PromQL Queries & Observed Baseline Values

| Query | PromQL | Observed Baseline | Explanation |
|---|---|---|---|
| **Query 1 — HTTP Request Rate** | `sum(rate(http_server_requests_seconds_count[5m]))` | `1.5184 req/s` | Total per-second rate of HTTP requests processed by Spring Boot across all endpoints over a 5-minute window. |
| **Query 2 — 95th Percentile Latency** | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `0.00778 s` (~7.8 ms) | Estimates the 95th percentile HTTP server latency in seconds from Micrometer `http_server_requests_seconds_bucket` histograms (`percentiles-histogram.http.server.requests=true`). |
| **Query 3 — HTTP 5xx Error Rate** | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | `0.03373 req/s` | Per-second rate of HTTP `5xx` server errors (`status=~"5.."`) over the 5-minute window. |

### 4. Grafana Dashboard & p95 Latency Alert Rule

- **Dashboard:** Import [`monitoring/grafana/food-ordering-application-performance.json`](./monitoring/grafana/food-ordering-application-performance.json) via Grafana **Dashboards -> New -> Import** (or API `/api/dashboards/db`). Title: **Food Ordering Application Performance**.
- **Alert Rule:** Exported in [`monitoring/grafana/alert-rule-latency.json`](./monitoring/grafana/alert-rule-latency.json) and [`monitoring/grafana/alerting-rules.yaml`](./monitoring/grafana/alerting-rules.yaml).
  - **Name:** `Food Ordering High p95 Latency` (`food-ordering-alerts` / `latency-eval-group`)
  - **Evaluation Interval:** `30s`, **Pending Period (`for`):** `2m`, **Threshold:** `IS ABOVE 1` (seconds)
  - **Minimum-Traffic Guard & `noDataState: OK`:**
    ```promql
    histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
    and
    (sum(rate(http_server_requests_seconds_count[5m])) >= 0.05)
    ```
    Intersecting with `sum(rate(http_server_requests_seconds_count[5m])) >= 0.05` (~15 requests per 5m) ensures idle periods return empty vectors rather than sparse-bucket `NaN` spikes, and `noDataState: OK` keeps the alert `Normal` when there is no active traffic.

### 5. Controlled Alert Demonstration & Disabling Exam Test Endpoints

```powershell
# Trigger Normal -> Pending -> Firing (p95 > 1.0s for 2m)
node scripts/trigger-latency-alert.mjs --url http://127.0.0.1:30080 --duration 210 --rps 3 --slow-ratio 0.5 --delay-ms 1800
```

The backend exposes `/api/debug/slow?ms=1800` and `/api/debug/simulate-error` **only** when `ENABLE_ALERT_TEST=true`. To disable both exam-only verification endpoints outside Q2 testing:

```powershell
kubectl patch configmap food-ordering-config -n food-ordering --type merge -p '{"data":{"ENABLE_ALERT_TEST":"false"}}'
kubectl rollout restart deployment/backend -n food-ordering
```

---

## Verification Evidence & Screenshots

| Figure | Description | File |
|---|---|---|
| Fig 1 | Forked GitHub Repository | [`screenshots/01_github_fork_repo.png`](./screenshots/01_github_fork_repo.png) |
| Fig 2 | Multi-Stage Docker Images & Docker Hub Verification | [`screenshots/02_docker_images_and_push.png`](./screenshots/02_docker_images_and_push.png) |
| Fig 3 | Kubernetes Pods, Services, Bound PVC & Ingress | [`screenshots/03_k8s_pods_svc_pvc.png`](./screenshots/03_k8s_pods_svc_pvc.png) |
| Fig 4 | ConfigMap, Secret Metadata, Resource Limits, Probes & DNS | [`screenshots/04_k8s_probes_limits_cm_secret.png`](./screenshots/04_k8s_probes_limits_cm_secret.png) |
| Fig 5 | Campus Eats Menu UI | [`screenshots/05_food_ordering_menu_ui.png`](./screenshots/05_food_ordering_menu_ui.png) |
| Fig 6 | Demo Order Confirmation UI | [`screenshots/06_food_ordering_order_placed.png`](./screenshots/06_food_ordering_order_placed.png) |
| Fig 7 | REST API Tests & MySQL PVC Persistence | [`screenshots/07_api_tests_and_mysql_persistence.png`](./screenshots/07_api_tests_and_mysql_persistence.png) |
| Fig 8 | Spring Boot `/actuator/prometheus` Histogram Metrics | [`screenshots/08_actuator_prometheus_metrics.png`](./screenshots/08_actuator_prometheus_metrics.png) |
| Fig 9 | Prometheus Targets (`UP`) | [`screenshots/09_prometheus_targets_up.png`](./screenshots/09_prometheus_targets_up.png) |
| Fig 10 | PromQL Query 1 — Request Rate | [`screenshots/10_promql_query1_request_rate.png`](./screenshots/10_promql_query1_request_rate.png) |
| Fig 11 | PromQL Query 2 — p95 Latency | [`screenshots/11_promql_query2_p95_latency.png`](./screenshots/11_promql_query2_p95_latency.png) |
| Fig 12 | PromQL Query 3 — 5xx Error Rate | [`screenshots/12_promql_query3_5xx_rate.png`](./screenshots/12_promql_query3_5xx_rate.png) |
| Fig 13 | Grafana Prometheus Data Source Health Check | [`screenshots/13_grafana_datasource.png`](./screenshots/13_grafana_datasource.png) |
| Fig 14 | Grafana Dashboard (`Food Ordering Application Performance`) | [`screenshots/14_grafana_dashboard_full.png`](./screenshots/14_grafana_dashboard_full.png) |
| Fig 15 | Grafana Alert Rule (`Normal` State) | [`screenshots/15_grafana_alert_normal.png`](./screenshots/15_grafana_alert_normal.png) |
| Fig 16 | Grafana Alert Rule (`Firing` State) | [`screenshots/16_grafana_alert_firing.png`](./screenshots/16_grafana_alert_firing.png) |
| Fig 17 | Submitted GitHub Pull Request | [`screenshots/17_github_pr_submission.png`](./screenshots/17_github_pr_submission.png) |
