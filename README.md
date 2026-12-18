# Online Food Ordering System — Kubernetes Deployment & Monitoring (ESE Set B)

A containerized full-stack **Online Food Ordering System ("Campus Eats")** deployed on **Kubernetes (Minikube)** with **MySQL persistent storage (PVC)**, **Spring Boot Actuator & Micrometer Prometheus metrics**, **Prometheus** scraping, and **Grafana** performance dashboarding & latency alerting.

---

## 1. Architecture Overview

```text
User (Windows Browser)
   │  http://127.0.0.1:4200 (kubectl port-forward -> NodePort 30080)
   ▼
[Frontend Pod: Nginx + Angular 18]  (Namespace: food-ordering)
   │  /api/*, /health, /actuator/* -> http://backend:8080
   ▼
[Backend Pod: Spring Boot 3.3.5]    (Namespace: food-ordering, Service: backend:8080)
   │  JDBC -> mysql.food-ordering.svc.cluster.local:3306
   ▼
[MySQL 8.0 Pod + mysql-pvc (1Gi)]   (Namespace: food-ordering, Service: mysql:3306)

Monitoring Stack (Namespace: monitoring)
   ├── [Prometheus v2.54.1] scrapes http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
   └── [Grafana v11.2.2]    queries Prometheus, renders 4-panel dashboard & evaluates FoodOrdering_High_API_Latency
```

- **Namespace Isolation:** Application workloads run in `food-ordering`; Prometheus and Grafana run in `monitoring`.
- **Service Discovery:** Backend connects to MySQL using `mysql.food-ordering.svc.cluster.local:3306`; Nginx proxies `/api/` to `backend:8080`; Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`.
- **Configuration & Secrets:** Non-sensitive config (`SERVER_PORT`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_DATASOURCE_URL`) is stored in ConfigMap `food-config`; database credentials are stored in Secret `food-secret`.
- **Persistence:** MySQL mounts PersistentVolumeClaim `mysql-pvc` (`1Gi`, `ReadWriteOnce`, `standard` storage class) at `/var/lib/mysql`.

---

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Angular 18.2 (`@angular-devkit/build-angular:application`), Nginx (`nginx:alpine`) |
| Backend | Java 17 (`eclipse-temurin:17-jre-alpine`), Spring Boot 3.3.5, Spring JDBC |
| Database | MySQL 8.0 |
| Metrics | Spring Boot Actuator, Micrometer Prometheus Registry |
| Containerization | Multi-stage Dockerfiles (Docker Desktop 29.8.1) |
| Orchestration | Kubernetes v1.38 / Minikube v1.39.0 |
| Monitoring & Alerting | Prometheus v2.54.1, Grafana v11.2.2 |

---

## 3. Repository Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/...
├── frontend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf
│   ├── package.json
│   └── src/...
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── monitoring/
│   ├── k8s/
│   │   └── monitoring-stack.yaml
│   ├── prometheus/
│   │   └── prometheus.yml
│   └── grafana/
│       ├── food-ordering-dashboard.json
│       ├── provisioning/
│       │   ├── datasources/datasource.yml
│       │   └── dashboards/dashboard.yml
│       └── alert-rules/
│           └── high-latency-alert.yml
├── prometheus/
│   └── prometheus.yml
├── screenshots/
├── docker-compose.yml
└── README.md
```

---

## 4. Docker Image Names & Build Commands (Q1 Part A)

### Image Names
- **Frontend:** `abhay936/food-ordering-frontend:latest` (built size: 93.9 MB disk / 26.4 MB content)
- **Backend:** `abhay936/food-ordering-backend:latest` (built size: 319 MB disk / 96.2 MB content)

### Build, Tag & Load into Minikube (PowerShell)
```powershell
# Build multi-stage images
docker build -t abhay936/food-ordering-frontend:latest ./frontend
docker build -t abhay936/food-ordering-backend:latest ./backend

# Load images into Minikube local cache
minikube image load abhay936/food-ordering-frontend:latest
minikube image load abhay936/food-ordering-backend:latest

# Optional: push to Docker Hub after `docker login`
docker push abhay936/food-ordering-frontend:latest
docker push abhay936/food-ordering-backend:latest
```

---

## 5. Minikube Startup & Kubernetes Deployment Commands (Q1 Part B)

```powershell
# 1. Start Minikube (if not already running)
minikube start --driver=docker

# 2. Apply Kubernetes manifests in order
kubectl apply -f ./k8s/00-namespace.yaml
kubectl apply -f ./k8s/01-configmap.yaml
kubectl apply -f ./k8s/02-secret.yaml
kubectl apply -f ./k8s/03-database-pvc.yaml
kubectl apply -f ./k8s/04-database.yaml
kubectl apply -f ./k8s/05-backend.yaml
kubectl apply -f ./k8s/06-frontend.yaml
kubectl apply -f ./k8s/07-ingress.yaml

# 3. Wait for rollouts
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering

# 4. Inspect resources
kubectl get pods,svc,pvc,ingress -n food-ordering -o wide
```

---

## 6. Monitoring Setup Commands (Q2 Part A, B, C)

```powershell
# Create monitoring namespace and ConfigMaps from repo files
kubectl create namespace monitoring --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap prometheus-config -n monitoring --from-file=prometheus.yml=./monitoring/prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-datasources -n monitoring --from-file=datasource.yml=./monitoring/grafana/provisioning/datasources/datasource.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards-prov -n monitoring --from-file=dashboard.yml=./monitoring/grafana/provisioning/dashboards/dashboard.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alerting -n monitoring --from-file=high-latency-alert.yml=./monitoring/grafana/alert-rules/high-latency-alert.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards -n monitoring --from-file=food-ordering-dashboard.json=./monitoring/grafana/food-ordering-dashboard.json --dry-run=client -o yaml | kubectl apply -f -

# Deploy Prometheus & Grafana
kubectl apply -f ./monitoring/k8s/monitoring-stack.yaml
kubectl get pods,svc -n monitoring -o wide
```

---

## 7. Application & Monitoring URLs (Windows Localhost Access)

> [!NOTE]
> All `http://127.0.0.1:<port>` URLs below are **temporary localhost tunnels** on the Windows host created by `minikube service ... --url` or `kubectl port-forward`. They remain active only while the tunnel terminal is running, dynamically change across tunnel sessions, and are **not publicly accessible**.

### Monitoring Access Commands (Minikube Tunnel)

Run each command in a separate PowerShell window and keep it open:

```powershell
# Prometheus tunnel (generated http://127.0.0.1:52406 during verification)
minikube service prometheus -n monitoring --url

# Grafana tunnel (generated http://127.0.0.1:55587 during verification)
minikube service grafana -n monitoring --url
```

### Application Access Command (Port-Forward)

```powershell
kubectl port-forward -n food-ordering svc/frontend 4200:80 --address 127.0.0.1
```

| Service | Verified Local Tunnel URL | Cluster Service / NodePort | Authentication |
|---|---|---|---|
| **Frontend (Angular + Nginx)** | http://127.0.0.1:4200 | `frontend.food-ordering` (`80:30080`) | None |
| **Backend Health Probe** | http://127.0.0.1:4200/health | `backend.food-ordering:8080/health` | None |
| **Backend Menu API** | http://127.0.0.1:4200/api/menu | `backend.food-ordering:8080/api/menu` | None |
| **Backend Orders API** | http://127.0.0.1:4200/api/orders | `backend.food-ordering:8080/api/orders` | None |
| **Spring Actuator Metrics** | http://127.0.0.1:4200/actuator/prometheus | `backend.food-ordering:8080/actuator/prometheus` | None |
| **Prometheus UI** | http://127.0.0.1:52406 ([Graph](http://127.0.0.1:52406/graph?g0.expr=&g0.tab=1&g0.display_mode=lines&g0.show_exemplars=0&g0.range_input=1h)) | `prometheus.monitoring` (`9090:30090`) | None |
| **Grafana Dashboard & Alerts** | http://127.0.0.1:55587/login | `grafana.monitoring` (`3000:30300`) | Configured in `monitoring/k8s/monitoring-stack.yaml` |

---

## 8. PromQL Queries & Explanations (Q2 Part A)

Spring Boot Actuator exposes histogram buckets (`http_server_requests_seconds_bucket`) because `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is enabled in `application.properties`.

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second HTTP request rate across all endpoints over a 5-minute rate window. Observed value via Prometheus UI (`http://127.0.0.1:52406`): `0.2656 req/s` (`0.3285 req/s` during burst traffic).

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Aggregates Prometheus histogram bucket rates by `le` boundary and estimates the 95th percentile response duration in seconds. Observed value via Prometheus UI (`http://127.0.0.1:52406`): `0.0928s` (`1.65s–2.95s` during controlled `delayMs=1500` alert testing).

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Filters request counters to HTTP `5xx` status codes and computes server error requests per second (`0` under normal healthy operation).

---

## 9. Grafana Dashboard & Latency Alert Rule (Q2 Part B & C)

### Dashboard: `Food Ordering Application Performance`
Exported to `monitoring/grafana/food-ordering-dashboard.json` and auto-provisioned into Grafana with 4 panels:
1. **HTTP Request Rate** (Time Series, `reqps`)
2. **95th Percentile HTTP Response Latency** (Time Series, `s`, red threshold line at `1s`)
3. **HTTP 5xx Response Rate** (Time Series, `reqps`)
4. **Backend Pod Availability / Readiness** (Stat panel using `up{job="food-ordering-spring"}`)

### Alert Rule: `FoodOrdering_High_API_Latency`
Defined in `monitoring/grafana/alert-rules/high-latency-alert.yml`:
- **Evaluation Interval:** `30s`
- **Pending Period (`for`):** `2m` (4 consecutive evaluation ticks)
- **Condition (`C`):** `($A > 1) && ($B > 0.05)` where:
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*"}[2m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count{uri!~"/actuator.*"}[2m]))`
- **False-Alert Prevention:** Requiring `$B > 0.05` (at least 3 API requests/min) and excluding `/actuator.*` prevents false positives during idle periods with zero user traffic.
- **Verification:** Controlled slow traffic (`GET /api/menu?delayMs=1500`) transitioned the rule from `pending` to `firing` (`health: ok`).

---

## 10. Verification Steps & Results

```powershell
# Health check
Invoke-RestMethod -Uri "http://127.0.0.1:4200/health"
# -> status: ok, database: up

# Menu retrieval
Invoke-RestMethod -Uri "http://127.0.0.1:4200/api/menu"

# Demo order submission
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:4200/api/orders" -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Verify MySQL PVC persistence across pod deletion
kubectl delete pod -n food-ordering -l app=mysql
kubectl rollout status deployment/mysql -n food-ordering
Invoke-RestMethod -Uri "http://127.0.0.1:4200/api/orders"
# -> Previously submitted order remains persisted in MySQL via mysql-pvc
```

---

## 11. Troubleshooting Notes

1. **Frontend Nginx `host not found in upstream "backend"`:** If `06-frontend.yaml` is applied before `05-backend.yaml`, Nginx exits because `backend` DNS does not exist yet. Apply manifests in numeric order (`00` -> `07`) or run `kubectl rollout restart deployment/frontend -n food-ordering` after `service/backend` is created.
2. **Missing `http_server_requests_seconds_bucket`:** Micrometer does not emit histogram buckets unless `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is configured in `application.properties`.
3. **Minikube Tunnel Ports:** On Windows with the Docker driver, `minikube service <name> -n monitoring --url` assigns ephemeral localhost ports (e.g., `http://127.0.0.1:52406` for Prometheus and `http://127.0.0.1:55587` for Grafana). These tunnel processes must stay running while accessing the UIs and are not externally reachable.

---

## 12. Screenshot Checklist

- [x] `screenshots/01-frontend-app.png` — Angular UI showing menu items, submitted demo order banner, and persisted orders from MySQL
- [x] `screenshots/02-prometheus-targets.png` — Prometheus `/targets` showing `food-ordering-spring` target `UP`
- [x] `screenshots/03-prometheus-promql.png` — Prometheus `/graph` evaluating the three PromQL queries
- [x] `screenshots/04-grafana-dashboard.png` — Grafana `Food Ordering Application Performance` dashboard with all 4 panels populated
- [x] `screenshots/05-grafana-alert-firing.png` — Grafana Alerting rule view showing `FoodOrdering_High_API_Latency` conditions and thresholds
- [x] `screenshots/06-grafana-alert-history.png` — Grafana Alerting state history showing `Normal (Nodata)` -> `Pending` -> `Alerting` -> `Normal` transitions

---

## 13. GitHub Fork & Pull Request Submission

- **Fork Repository:** https://github.com/Abhay936/SSED-ESE-Set-B
- **Submitted Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/67

1. Fork `https://github.com/atindeRR/SSED-ESE-Set-B` into your GitHub account (`Abhay936`).
2. Configure remotes in the local repository:
   ```powershell
   git remote rename origin upstream
   git remote add origin https://github.com/<YOUR_GITHUB_USERNAME>/SSED-ESE-Set-B.git
   ```
3. Commit and push to your fork:
   ```powershell
   git add .
   git commit -m "Implement Dockerfiles, k8s manifests, Prometheus & Grafana monitoring for Set B"
   git push -u origin master
   ```
4. Open a Pull Request from `<YOUR_GITHUB_USERNAME>/SSED-ESE-Set-B:master` to `atindeRR/SSED-ESE-Set-B:master` with your name, roll number, deployed tunnel details, and summary of verified deliverables.
