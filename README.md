# SSED (AI316B) ESE — SET B: Online Food Ordering System in Kubernetes

> **Submission Artifact for SSED (AI316B) End-Semester Examination (100 Marks: Q1 = 50, Q2 = 50)**

## Student & Repository Metadata

| Field | Value |
|---|---|
| **Student Name** | Aditi Sharma |
| **University Registration No.** | `202401100400013` |
| **University Roll No.** | `202401100400013` |
| **Branch & Section** | CSE (AI & ML) — Section A (`CSEAIML SEC A`) |
| **KIET / GitHub Email** | `aditi.2428cseaiml271@kiet.edu` |
| **GitHub Username** | [`aditiSharma55555`](https://github.com/aditiSharma55555) |
| **Forked Repository URL** | `https://github.com/aditiSharma55555/SSED-ESE-Set-B` |
| **Upstream Repository URL** | `https://github.com/atindeRR/SSED-ESE-Set-B` |
| **Pull Request URL** | [`https://github.com/atindeRR/SSED-ESE-Set-B/pull/69`](https://github.com/atindeRR/SSED-ESE-Set-B/pull/69) |
| **Docker Hub Namespace** | `aditiis24` |
| **Backend Docker Image** | [`aditiis24/food-ordering-backend:1.0`](https://hub.docker.com/r/aditiis24/food-ordering-backend) (also `:latest`) |
| **Frontend Docker Image** | [`aditiis24/food-ordering-frontend:1.0`](https://hub.docker.com/r/aditiis24/food-ordering-frontend) (also `:latest`) |
| **PDF Evidence Report** | [`SSED_ESE_SetB_Aditi_Sharma_202401100400013_Report.pdf`](./SSED_ESE_SetB_Aditi_Sharma_202401100400013_Report.pdf) |

---

## Architecture Overview

The **Campus Eats** Online Food Ordering System runs as a three-tier containerized stack on a local **Kind (`v1.32.2`)** Kubernetes cluster (`ssed-ese`), paired with a full observability stack:

- **Namespace `food-ordering`:**
  - **Frontend (`frontend` Deployment + `frontend-service` NodePort `80:30080`):** Angular 18 production SPA served by Nginx (`nginx:1.27-alpine`), proxying `/api/`, `/health`, and `/actuator/` to `backend-service.food-ordering.svc.cluster.local:8080`.
  - **Backend (`backend` Deployment + `backend-service` ClusterIP `8080`):** Java 17 / Spring Boot `3.3.5` REST API (`aditiis24/food-ordering-backend:1.0`) using `JdbcTemplate` + MySQL 8.0, `initContainer` waiting for `mysql:3306`, CPU/memory requests (`200m`/`384Mi`) and limits (`750m`/`768Mi`), `/health` startup/readiness/liveness probes, and Micrometer Prometheus histograms (`/actuator/prometheus`).
  - **Database (`mysql` Deployment + `mysql` ClusterIP `3306` + `mysql-pvc` 1Gi `ReadWriteOnce`):** MySQL 8.0 with `strategy: type: Recreate` and `subPath: mysql` mount for persistent storage of `menu_items` and `food_orders`.
  - **Ingress (`food-ordering-ingress`):** Standard `networking.k8s.io/v1` manifest routing `/api` -> `backend-service:8080` and `/` -> `frontend-service:80` (with NodePort `30080` mapped to `localhost:30080` on Windows Kind).
- **Namespace `monitoring`:**
  - **`kube-state-metrics` (`v2.13.0`):** Exposes Kubernetes Pod/Deployment readiness metrics (`kube_pod_status_ready`).
  - **Prometheus (`v2.54.1`):** Scrapes `food-ordering-backend` (`/actuator/prometheus`), `kube-state-metrics`, `kubernetes-cadvisor`, and `prometheus` every `15s`.
  - **Grafana (`11.2.2`):** Provisioned with Prometheus datasource (`http://prometheus.monitoring.svc.cluster.local:9090`), dashboard **`Food Ordering Application Performance`**, and Unified Alerting rule **`Food Ordering High p95 Latency`**.

### Repository Structure

```text
.
├── backend/                     # Spring Boot 3.3.5 + Actuator + Micrometer + MySQL JDBC + multi-stage Dockerfile
├── frontend/                    # Angular 18 SPA + Nginx reverse proxy + multi-stage Dockerfile
├── k8s/                         # Standard Kubernetes manifests (namespace, configmap, secret, pvc, deployments, services, ingress)
├── monitoring/                  # Monitoring manifests (namespace, kube-state-metrics, Prometheus RBAC/config/deployment, Grafana)
│   └── grafana/
│       ├── food-ordering-application-performance.json
│       └── alert-rule-latency.json
├── prometheus/prometheus.yml    # Prometheus scrape config copy
├── scripts/                     # Kind cluster config, baseline traffic generator, and p95 latency alert demo script
├── screenshots/                 # Real captured evidence PNGs (01 through 17)
├── README.md
└── SSED_ESE_SetB_Aditi_Sharma_202401100400013_Report.pdf
```

### Live Access URLs (Local Cluster)

- **Online Food Ordering Frontend (NodePort):** `http://localhost:30080`
- **Backend Health Endpoint:** `http://localhost:30080/health`
- **Menu & Orders API:** `http://localhost:30080/api/menu`, `http://localhost:30080/api/orders`
- **Spring Boot Prometheus Metrics:** `http://localhost:30080/actuator/prometheus`
- **Prometheus Web UI (`kubectl port-forward -n monitoring svc/prometheus 9090:9090`):** `http://localhost:9090`
- **Grafana Web UI (`kubectl port-forward -n monitoring svc/grafana 3000:3000`):** `http://localhost:3000`

> **Demo Credentials Disclaimer:** All credentials inside [`k8s/secret.yaml`](./k8s/secret.yaml) (`MYSQL_USER=food`, `MYSQL_PASSWORD=food-demo-pass-2026`, `MYSQL_ROOT_PASSWORD=food-root-demo-2026`) and [`monitoring/grafana-deployment.yaml`](./monitoring/grafana-deployment.yaml) (`admin` / `grafana-demo-admin-2026`) are **strictly non-production lab-only demo values** created for this academic exam environment. No personal passwords, tokens, or real secrets are committed.

---

## Q1: Reproducible Setup — Containerization & Kubernetes Deployment (50 Marks)

### 1. Build & Push Multi-Stage Docker Images

```powershell
# Backend multi-stage build (maven:3.9.9-eclipse-temurin-17 -> eclipse-temurin:17-jre-alpine)
docker build -t aditiis24/food-ordering-backend:1.0 -t aditiis24/food-ordering-backend:latest ./backend
docker push aditiis24/food-ordering-backend:1.0
docker push aditiis24/food-ordering-backend:latest

# Frontend multi-stage build (node:20-alpine -> nginx:1.27-alpine)
docker build -t aditiis24/food-ordering-frontend:1.0 -t aditiis24/food-ordering-frontend:latest ./frontend
docker push aditiis24/food-ordering-frontend:1.0
docker push aditiis24/food-ordering-frontend:latest
```

### 2. Create Cluster & Deploy Kubernetes Manifests

```powershell
kind create cluster --config scripts/kind-config.yaml --wait 120s
kind load docker-image aditiis24/food-ordering-backend:1.0 aditiis24/food-ordering-frontend:1.0 --name ssed-ese

kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/
kubectl rollout status deployment/mysql deployment/backend deployment/frontend -n food-ordering --timeout=300s
```

### 3. Verify Deployment, Probes, DNS & MySQL Persistence

```powershell
kubectl get pods,svc,pvc,ingress -n food-ordering -o wide
kubectl describe deployment backend -n food-ordering
kubectl exec -n food-ordering deploy/backend -- getent hosts mysql.food-ordering.svc.cluster.local

# Functional API tests & persistence across MySQL Pod restart
curl.exe -s http://127.0.0.1:30080/health
curl.exe -s http://127.0.0.1:30080/api/menu
curl.exe -s -X POST http://127.0.0.1:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":2,"name":"Veg Burger","price":129}]}'

kubectl delete pod -l app=mysql -n food-ordering
kubectl wait --for=condition=ready pod -l app=mysql -n food-ordering --timeout=180s
curl.exe -s http://127.0.0.1:30080/api/orders
```

---

## Q2: Reproducible Setup — Monitoring, PromQL, Grafana & Alerting (50 Marks)

### 1. Deploy Prometheus, `kube-state-metrics` & Grafana

```powershell
kubectl apply -f monitoring/namespace.yaml
kubectl apply -f monitoring/
kubectl rollout status deployment/kube-state-metrics deployment/prometheus deployment/grafana -n monitoring --timeout=300s

# Port-forward Prometheus & Grafana in separate terminals
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

### 2. Generate Mixed Baseline Traffic

```powershell
python scripts/generate-traffic.py --url http://127.0.0.1:30080 --duration 150 --rps 2.0
```

### 3. Exam PromQL Queries (Verified Outputs & Explanations)

| # | PromQL Query | Observed Baseline Output | Technical Interpretation |
|---|---|---|---|
| **1** | `sum(rate(http_server_requests_seconds_count[5m]))` | `0.4676` req/s (peaking ~`1.02` req/s during burst) | Computes the instantaneous per-second rate of all HTTP requests handled by the Spring Boot backend across all routes and status codes over a 5-minute sliding window. |
| **2** | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `0.01355` s (~13.6 ms) | Aggregates per-bucket request rates across all `le` boundaries (`percentiles-histogram.http.server.requests=true`) and interpolates the 95th percentile response time in seconds—95% of requests complete faster than this latency. |
| **3** | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | `0.01095` req/s | Filters the HTTP request counter to `5xx` server errors (`status=~"5.."`) and computes errors per second over `[5m]`, enabling immediate detection of server-side failures. |
| **4** | `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` | `1` Ready Pod | Queries `kube-state-metrics` for the count of backend Pods in `food-ordering` whose `Ready` condition is `true` (used in Grafana Dashboard Panel 4). |

### 4. Grafana Dashboard & p95 Latency Alert Rule

- **Dashboard JSON:** [`monitoring/grafana/food-ordering-application-performance.json`](./monitoring/grafana/food-ordering-application-performance.json) (`Food Ordering Application Performance` with all 4 required panels).
- **Alert Rule JSON:** [`monitoring/grafana/alert-rule-latency.json`](./monitoring/grafana/alert-rule-latency.json) (`Food Ordering High p95 Latency`, `folder: food-ordering-alerts`, `group: latency-eval-group`, `interval: 30s`, `for: 2m`, `noDataState: OK`).
- **Alert Condition & Minimum-Traffic Guard:**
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
  Threshold condition: **`IS ABOVE 1`** (1 second) for **`2m`** (`for: 2m`). The `and (sum(rate(http_server_requests_seconds_count[5m])) >= 0.05)` guard requires at least `0.05 req/s` (~15 requests per 5-minute window), and `noDataState: OK` ensures that idle or zero-traffic periods yield no series rather than `NaN` spikes or false alerts.

#### Reproducing the Normal → Pending → Firing Transition

```powershell
# Drive ~45% controlled slow requests (/api/debug/slow?ms=1800) for ~4 minutes
python scripts/trigger-latency-alert.py --url http://127.0.0.1:30080 --duration 260 --delay-ms 1800 --slow-ratio 0.45
```

> **Exam-Only Verification Endpoints:** `GET /api/debug/slow?ms=1800` and `GET /api/debug/simulate-error` are strictly gated behind `ENABLE_ALERT_TEST=true` (`app.alert-test.enabled`) and return `HTTP 404` when disabled. To disable them outside testing, set `ENABLE_ALERT_TEST: "false"` in [`k8s/configmap.yaml`](./k8s/configmap.yaml) and run:
> ```powershell
> kubectl apply -f k8s/configmap.yaml
> kubectl rollout restart deployment/backend -n food-ordering
> ```

---

## Verification Evidence Screenshots

| # | Evidence | Preview |
|---|---|---|
| 01 | GitHub Fork Repository | `screenshots/01_github_fork_repo.png` |
| 02 | Docker Images & Hub Push (`aditiis24`) | `screenshots/02_docker_images_and_push.png` |
| 03 | Kubernetes Pods, Services, PVC & Ingress | `screenshots/03_k8s_pods_svc_pvc.png` |
| 04 | Probes, Limits, ConfigMap, Secret & DNS | `screenshots/04_k8s_probes_limits_cm_secret.png` |
| 05 | Food Ordering Menu UI | `screenshots/05_food_ordering_menu_ui.png` |
| 06 | Demo Order Placed in UI | `screenshots/06_food_ordering_order_placed.png` |
| 07 | API Tests & MySQL Persistence Across Restart | `screenshots/07_api_tests_and_mysql_persistence.png` |
| 08 | Spring Boot `/actuator/prometheus` Metrics | `screenshots/08_actuator_prometheus_metrics.png` |
| 09 | Prometheus Targets (`UP`) | `screenshots/09_prometheus_targets_up.png` |
| 10 | PromQL Query 1 — HTTP Request Rate | `screenshots/10_promql_query1_request_rate.png` |
| 11 | PromQL Query 2 — p95 Latency | `screenshots/11_promql_query2_p95_latency.png` |
| 12 | PromQL Query 3 — HTTP 5xx Rate | `screenshots/12_promql_query3_5xx_rate.png` |
| 13 | Grafana Prometheus Data Source Health Check | `screenshots/13_grafana_datasource.png` |
| 14 | Grafana Dashboard (`Food Ordering Application Performance`) | `screenshots/14_grafana_dashboard_full.png` |
| 15 | Grafana Alert Rule (`Normal` State) | `screenshots/15_grafana_alert_normal.png` |
| 16 | Grafana Alert Rule (`Firing` State, p95 ≈ 1.97s > 1s) | `screenshots/16_grafana_alert_firing.png` |
| 17 | GitHub Pull Request Submission | `screenshots/17_github_pr_submission.png` |
