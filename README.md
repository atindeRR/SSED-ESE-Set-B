# Online Food Ordering System — SSED End Semester Examination (AI316B) Set B

## 1. Project Title & Objective

**Title:** Containerization, Kubernetes Deployment, Prometheus Monitoring, Grafana Dashboarding, and Latency Alerting for an Online Food Ordering System (Set B)

**Objective:** Containerize the full-stack Campus Eats Online Food Ordering application (Angular 18 frontend, Java 17 Spring Boot 3.3.5 REST backend, and MySQL 8.0 database) using multi-stage Docker builds, deploy it cleanly on Kubernetes with persistent storage, ConfigMaps, Secrets, resource limits, and health probes, and implement full-stack observability with Spring Boot Actuator, Micrometer Prometheus histograms, PromQL analysis, a Grafana dashboard, and a Grafana-managed P95 latency alert rule.

---

## 2. Student Details

| Field | Details |
|---|---|
| **Student Name** | Krishna Varshney |
| **University Roll Number** | `202401100400109` |
| **Course / Subject Code** | SSED (`AI316B`) — Set B |
| **GitHub Fork** | https://github.com/KRISH2104NA/SSED-ESE-Set-B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Pull Request** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/58 |

---

## 3. Technology Stack

- **Frontend:** Angular 18 (`@angular/core`, `@angular/forms`), Nginx `1.27-alpine` reverse proxy
- **Backend:** Java 17 (`eclipse-temurin:17-jre-alpine`), Spring Boot `3.3.5`, Spring JDBC, Spring Boot Actuator, Micrometer Prometheus Registry
- **Database:** MySQL `8.0` with `ReadWriteOnce` PersistentVolumeClaim (`1Gi`)
- **Containerization & Registry:** Docker multi-stage builds, Docker Hub (`krishnav2104`)
- **Orchestration:** Kubernetes (`kind-ssed-lab`, v1.32.2, `rancher.io/local-path` default StorageClass `standard`)
- **Monitoring & Alerting:** Prometheus `v2.55.1`, `kube-state-metrics` `v2.13.0`, Grafana `v11.3.0`

---

## 4. Architecture Diagram

```mermaid
flowchart LR
    User["Browser / PowerShell Client<br/>http://localhost:8088"] -->|"Port-Forward 8088:80<br/>or NodePort 30081"| Frontend["Frontend Pod (Nginx + Angular)<br/>svc/frontend :80"]
    Frontend -->|"Static Assets"| User
    Frontend -->|"Proxy /api/, /health, /actuator/<br/>http://backend:8080"| Backend["Backend Pod (Spring Boot 3.3.5)<br/>svc/backend :8080"]
    Backend -->|"JDBC over K8s DNS<br/>mysql:3306"| MySQL["MySQL 8.0 Pod<br/>svc/mysql :3306"]
    MySQL -->|"Mount /var/lib/mysql"| PVC["PersistentVolumeClaim<br/>mysql-pvc (1Gi RWO)"]

    subgraph Monitoring["Namespace: monitoring"]
        Prom["Prometheus v2.55.1<br/>svc/prometheus :9090<br/>(Local :9091)"] -->|"Scrape /actuator/prometheus<br/>every 10s"| Backend
        Prom -->|"Scrape /metrics<br/>every 15s"| KSM["kube-state-metrics v2.13.0<br/>svc/kube-state-metrics :8080"]
        Grafana["Grafana v11.3.0<br/>svc/grafana :3000<br/>(Local :3003)"] -->|"PromQL & Alert Eval (30s)<br/>http://prometheus.monitoring.svc.cluster.local:9090"| Prom
    end
```

---

## 5. Prerequisites

- Windows 11 with PowerShell and WSL2 (`Ubuntu` running `kind-ssed-lab` v1.32.2)
- Docker Desktop / Docker Engine logged into Docker Hub (`krishnav2104`)
- `kubectl` configured for `kind-ssed-lab`
- Git configured with `origin` (fork) and `upstream` (`atindeRR/SSED-ESE-Set-B`)
- Python 3.11 (optional, for automated Grafana setup, screenshots, and report generation)

---

## 6. Repository Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java
│       └── resources/application.properties
├── frontend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── angular.json
│   ├── nginx.conf
│   ├── package.json
│   └── src/
│       ├── index.html
│       ├── main.ts
│       └── styles.css
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── prometheus/
│   ├── 00-namespace.yaml
│   ├── 01-prometheus-rbac.yaml
│   ├── 02-prometheus-configmap.yaml
│   ├── 03-prometheus-deployment.yaml
│   ├── 04-kube-state-metrics.yaml
│   └── prometheus.yml
├── grafana/
│   ├── 00-grafana-secret.yaml
│   ├── 01-grafana-datasource-configmap.yaml
│   ├── 02-grafana-deployment.yaml
│   ├── food-ordering-dashboard.json
│   └── food-ordering-alert-rule.json
├── scripts/
│   ├── generate-k8s-secret.ps1
│   ├── generate-traffic.ps1
│   ├── setup-grafana.py
│   ├── capture-screenshots.py
│   └── generate-reports.py
├── docs/
│   └── QUESTION_PAPER.md
├── screenshots/
├── .env.example
├── .gitignore
├── docker-compose.yml
├── PROMQL.md
├── VERIFICATION.md
├── SUBMISSION.md
├── SSED_ESE_Set_B_Report.docx
├── SSED_ESE_Set_B_Report.pdf
└── README.md
```

---

## 7. Docker Build & Push Commands

```powershell
# Build multi-stage images
docker build -t krishnav2104/food-ordering-backend:v1 ./backend
docker build -t krishnav2104/food-ordering-frontend:v1 ./frontend

# Verify local images
docker images --filter "reference=krishnav2104/food-ordering*"

# Push images to Docker Hub
docker push krishnav2104/food-ordering-backend:v1
docker push krishnav2104/food-ordering-frontend:v1

# Verify remote registry manifests
docker manifest inspect krishnav2104/food-ordering-backend:v1
docker manifest inspect krishnav2104/food-ordering-frontend:v1
```

---

## 8. Actual Docker Hub Image Links

- **Frontend Image (`krishnav2104/food-ordering-frontend:v1`):** https://hub.docker.com/r/krishnav2104/food-ordering-frontend
- **Backend Image (`krishnav2104/food-ordering-backend:v1`):** https://hub.docker.com/r/krishnav2104/food-ordering-backend

---

## 9. Kubernetes Deployment Commands

```powershell
# 1. Create namespace and generate local Secrets (no real passwords in Git)
kubectl apply -f .\k8s\00-namespace.yaml
.\scripts\generate-k8s-secret.ps1

# 2. Apply ConfigMap, MySQL PVC, and MySQL Deployment + Service
kubectl apply -f .\k8s\01-configmap.yaml
kubectl apply -f .\k8s\03-database-pvc.yaml
kubectl apply -f .\k8s\04-database.yaml

# 3. Deploy Spring Boot Backend, Angular Frontend, and Ingress
kubectl apply -f .\k8s\05-backend.yaml
kubectl apply -f .\k8s\06-frontend.yaml
kubectl apply -f .\k8s\07-ingress.yaml

# 4. Wait for Pods to become Ready
kubectl wait --for=condition=ready pod --all -n food-ordering --timeout=180s

# 5. Verify resources
kubectl get all,pvc,configmap,secret -n food-ordering
```

---

## 10. ConfigMap, Secret & PVC Explanation

- **ConfigMap (`food-ordering-config`):** Stores non-sensitive runtime settings (`MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL` pointing to Kubernetes Service DNS `mysql:3306`, and Actuator/Micrometer configuration).
- **Secret (`food-ordering-secret`):** `k8s/02-secret.yaml` is committed only as a safe placeholder template. Real credentials (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`) are generated securely at runtime via `scripts/generate-k8s-secret.ps1`.
- **PVC (`mysql-pvc`):** Requests `1Gi` `ReadWriteOnce` storage from the cluster's default `standard` (`rancher.io/local-path`) StorageClass and mounts at `/var/lib/mysql`, ensuring `menu_items` and `orders` persist across Pod restarts.

---

## 11. Application Access URLs

Because port `30080` is already allocated to existing Set A deployments in `default`, the `food-ordering` frontend uses NodePort `30081` alongside local `kubectl port-forward` bindings:

```powershell
kubectl port-forward -n food-ordering svc/frontend 8088:80 --address 127.0.0.1
kubectl port-forward -n monitoring svc/prometheus 9091:9090 --address 127.0.0.1
kubectl port-forward -n monitoring svc/grafana 3003:3000 --address 127.0.0.1
```

| Service | Local Access URL | In-Cluster Service DNS |
|---|---|---|
| **Frontend (Campus Eats UI)** | http://localhost:8088 | `frontend.food-ordering.svc.cluster.local:80` |
| **Backend Health** | http://localhost:8088/health | `backend.food-ordering.svc.cluster.local:8080/health` |
| **Backend Prometheus Metrics** | http://localhost:8088/actuator/prometheus | `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` |
| **Prometheus UI** | http://localhost:9091 | `prometheus.monitoring.svc.cluster.local:9090` |
| **Grafana UI** | http://localhost:3003 | `grafana.monitoring.svc.cluster.local:3000` |
| **Grafana Dashboard** | http://localhost:3003/d/food-ordering-perf/food-ordering-application-performance | — |

---

## 12. API Testing Commands

```powershell
# Health check (verifies MySQL SELECT 1)
Invoke-RestMethod -Uri "http://localhost:8088/health"

# Fetch menu items from MySQL
Invoke-RestMethod -Uri "http://localhost:8088/api/menu"

# Submit a demo order (persists to MySQL orders table)
$body = @{
  customerName = "Krishna Varshney"
  items = @(@{ id = 1; name = "Margherita Pizza"; price = 249; quantity = 1 })
} | ConvertTo-Json -Depth 4
Invoke-RestMethod -Uri "http://localhost:8088/api/orders" -Method Post -ContentType "application/json" -Body $body

# List persisted orders
Invoke-RestMethod -Uri "http://localhost:8088/api/orders"

# Inspect Prometheus metrics & histogram buckets
(Invoke-WebRequest -Uri "http://localhost:8088/actuator/prometheus" -UseBasicParsing).Content -split "`n" | Select-String "http_server_requests_seconds_bucket" | Select-Object -First 5
```

---

## 13. Prometheus Setup & Verification

```powershell
kubectl apply -f .\prometheus\00-namespace.yaml
kubectl apply -f .\prometheus\01-prometheus-rbac.yaml
kubectl apply -f .\prometheus\02-prometheus-configmap.yaml
kubectl apply -f .\prometheus\03-prometheus-deployment.yaml
kubectl apply -f .\prometheus\04-kube-state-metrics.yaml
kubectl wait --for=condition=ready pod --all -n monitoring --timeout=180s
```

Verify targets at http://localhost:9091/targets:
- `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) — **UP**
- `kube-state-metrics` (`http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`) — **UP**
- `prometheus` (`http://localhost:9090/metrics`) — **UP**

---

## 14. Three PromQL Queries & Explanations

See [PROMQL.md](PROMQL.md) for full details and observed values:

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the cluster-wide per-second HTTP request rate across all endpoints (`0.6256 req/s` observed during traffic test).

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Interpolates the 95th percentile request duration in seconds from Micrometer `le` buckets (`0.0288 s` / `~28.8 ms` under normal load).

3. **HTTP 5xx Error Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Computes per-second server error rate for HTTP 500–599 responses (`0.0338 req/s` observed during controlled `/api/error-test` run; `0` during normal traffic).

---

## 15. Grafana Dashboard Setup

```powershell
kubectl apply -f .\grafana\01-grafana-datasource-configmap.yaml
kubectl apply -f .\grafana\02-grafana-deployment.yaml
kubectl wait --for=condition=ready pod -l app=grafana -n monitoring --timeout=180s
python .\scripts\setup-grafana.py
```

The dashboard **Food Ordering Application Performance** (`grafana/food-ordering-dashboard.json`) connects to `http://prometheus.monitoring.svc.cluster.local:9090` and displays:
1. **HTTP Request Rate Over Time** (`reqps`)
2. **95th Percentile HTTP Response Latency** (`s`, thresholds at `0.5s` yellow and `1.0s` red)
3. **HTTP 5xx Response Rate** (`reqps`)
4. **Backend Pod Availability and Readiness** (`kube_pod_status_ready` via `kube-state-metrics`)

---

## 16. Alert Rule Configuration & Demonstration

Alert Rule: **High Backend P95 Response Latency** (`grafana/food-ordering-alert-rule.json`)
- **Condition:** P95 response latency (`2m` window) `> 1s` AND minimum request rate `>= 0.1 req/s` (with `replaceNN(0)` to prevent `NaN`/false alerts during zero traffic)
- **Evaluation Interval:** `30s` | **For:** `2m` | **No Data:** `OK` | **Execution Error:** `Error`

Controlled demonstration commands:
```powershell
# Normal + controlled 5xx traffic
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode normal -Count 40
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode errors -Count 15

# Controlled latency test (>1s for 2+ minutes -> Pending -> Firing)
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode latency -DurationSeconds 200

# Restore normal traffic (-> Recovery to Normal/inactive)
.\scripts\generate-traffic.ps1 -BaseUrl "http://localhost:8088" -Mode normal -Count 80
```

Observed alert transitions:
- `Normal (inactive)` -> `Pending` (`09:09:10Z`) -> `Firing` (`09:11:10Z`, P95 `1.76s`) -> `Recovered / Normal` (`09:14:40Z`, P95 `0.00958s`).

---

## 17. Evidence Screenshots

| # | Evidence | Preview |
|---|---|---|
| 01 | GitHub Fork | ![GitHub Fork](screenshots/01-github-fork.png) |
| 02 | Local Docker Images | ![Docker Images](screenshots/02-docker-images.png) |
| 03 | Docker Hub Frontend | ![Docker Hub Frontend](screenshots/03-dockerhub-frontend.png) |
| 04 | Docker Hub Backend | ![Docker Hub Backend](screenshots/04-dockerhub-backend.png) |
| 05 | Kubernetes Namespaces | ![Namespaces](screenshots/05-kubernetes-namespace.png) |
| 06 | Running Pods | ![Running Pods](screenshots/06-running-pods.png) |
| 07 | Kubernetes Services | ![Services](screenshots/07-kubernetes-services.png) |
| 08 | Deployments | ![Deployments](screenshots/08-deployments.png) |
| 09 | Bound MySQL PVC | ![PVC Bound](screenshots/09-pvc-bound.png) |
| 10 | ConfigMap & Secret | ![ConfigMap and Secret](screenshots/10-configmap-secret.png) |
| 11 | Frontend Menu | ![Frontend Menu](screenshots/11-frontend-menu.png) |
| 12 | Successful Order | ![Successful Order](screenshots/12-successful-order.png) |
| 13 | Backend Health | ![Backend Health](screenshots/13-backend-health.png) |
| 14 | Actuator Prometheus | ![Actuator Prometheus](screenshots/14-actuator-prometheus.png) |
| 15 | Prometheus Targets UP | ![Prometheus Targets](screenshots/15-prometheus-target-up.png) |
| 16 | PromQL Request Rate | ![PromQL Request Rate](screenshots/16-promql-request-rate.png) |
| 17 | PromQL P95 Latency | ![PromQL P95 Latency](screenshots/17-promql-p95-latency.png) |
| 18 | PromQL 5xx Errors | ![PromQL 5xx](screenshots/18-promql-5xx-errors.png) |
| 19 | Grafana Datasource | ![Grafana Datasource](screenshots/19-grafana-datasource.png) |
| 20 | Grafana Dashboard | ![Grafana Dashboard](screenshots/20-grafana-dashboard.png) |
| 21 | Grafana Alert Rule | ![Alert Rule](screenshots/21-grafana-alert-rule.png) |
| 22 | Alert Pending | ![Alert Pending](screenshots/22-alert-pending.png) |
| 23 | Alert Firing | ![Alert Firing](screenshots/23-alert-firing.png) |
| 23b | Alert Recovered | ![Alert Recovered](screenshots/23b-alert-recovered.png) |
| 24 | Git Final Push | ![Final Push](screenshots/24-github-final-push.png) |
| 25 | GitHub Pull Request | ![Pull Request](screenshots/25-github-pull-request.png) |

---

## 18. Troubleshooting Steps

1. **MySQL 8 `Public Key Retrieval is not allowed`:** Added `useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` to `SPRING_DATASOURCE_URL` in `application.properties` and `k8s/01-configmap.yaml`.
2. **Backend starting before MySQL is ready:** Added `initContainers: [wait-for-mysql]` in `k8s/05-backend.yaml` waiting on `nc -z mysql 3306`.
3. **Angular 18 build output path:** `@angular-devkit/build-angular:application` writes to `dist/food-ui/browser`; `frontend/Dockerfile` copies `dist/food-ui/browser` into `/usr/share/nginx/html`.
4. **Missing Prometheus histogram buckets:** Enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so `http_server_requests_seconds_bucket` is emitted for P95 `histogram_quantile`.
5. **NodePort conflict with Set A (`30080`):** Assigned `nodePort: 30081` for `food-ordering/frontend`, `30091` for `monitoring/prometheus`, and `30092` for `monitoring/grafana`, plus non-conflicting local port-forwards (`8088`, `9091`, `3003`).
6. **WSL2 idle shutdown:** Kept `wsl -d Ubuntu -e sleep infinity` active while running `kind-ssed-lab` so the control-plane container stays up continuously.

---

## 19. GitHub Repository & Pull Request Links

- **Forked Repository:** https://github.com/KRISH2104NA/SSED-ESE-Set-B
- **Upstream Repository:** https://github.com/atindeRR/SSED-ESE-Set-B
- **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/58

---

## 20. Reproduction & Verification Instructions

1. Ensure WSL2 `Ubuntu` and `kind-ssed-lab` are running (`kubectl get nodes` shows `Ready`).
2. Run `.\scripts\generate-k8s-secret.ps1` and apply `k8s\`, `prometheus\`, and `grafana\` manifests.
3. Start port-forwards for `frontend` (`8088:80`), `prometheus` (`9091:9090`), and `grafana` (`3003:3000`).
4. Run `python .\scripts\setup-grafana.py` to provision the dashboard and alert rule.
5. Verify endpoints, PromQL queries, and alert lifecycle with `.\scripts\generate-traffic.ps1`. See [VERIFICATION.md](VERIFICATION.md) and [SUBMISSION.md](SUBMISSION.md) for full details.
