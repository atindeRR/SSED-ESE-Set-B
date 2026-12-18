# Online Food Ordering System — SSED ESE Set B (AI316B)

## 1. Project Overview

Complete containerized deployment and observability solution for the **Online Food Ordering System (Campus Eats)**, fulfilling **Q1 (Containerization & Kubernetes Deployment)** and **Q2 (Prometheus Monitoring, Grafana Dashboarding & Latency Alerting)** of the SSED ESE Set B examination.

- **Forked Repository:** https://github.com/shivam810-star/SSED-ESE-Set-B
- **Upstream Reference Repository:** https://github.com/atindeRR/SSED-ESE-Set-B

---

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Angular 18, Nginx (`1.27-alpine`) |
| Backend | Java 17, Spring Boot `3.3.5`, Spring Web, Spring JDBC, Spring Boot Actuator, Micrometer Prometheus |
| Database | MySQL `8.0` (with Kubernetes `PersistentVolumeClaim`) |
| Containerization | Docker (multi-stage builds), Docker Compose |
| Orchestration | Kubernetes (Minikube) |
| Monitoring & Alerting | Prometheus (`v2.55.1`), Grafana (`11.3.0`) |

---

## 3. Architecture Overview

- **Frontend (`frontend` Deployment + `NodePort` Service `30088`)**: Serves the Angular production bundle via Nginx and proxies `/api/` and `/actuator/` requests to `http://backend:8080`.
- **Backend (`backend` Deployment + `ClusterIP` Service `8080`)**: Spring Boot REST API exposing `/api/menu`, `/api/orders`, `/health`, and `/actuator/prometheus`. Connects to MySQL via Kubernetes Service DNS (`mysql:3306`).
- **Database (`mysql` Deployment + `ClusterIP` Service `3306` + `mysql-pvc` 1Gi)**: Persists demo orders in the `food.orders` table on a dynamically provisioned `standard` StorageClass volume.
- **Prometheus (`monitoring` namespace + `NodePort` `30090`)**: Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 15 seconds.
- **Grafana (`monitoring` namespace + `NodePort` `30300`)**: Connects to Prometheus, visualizes the **Food Ordering Application Performance** dashboard, and evaluates the `FoodOrderingHighResponseLatency` alert rule.

---

## 4. Project Folder Structure

```text
.
├── backend/
│   ├── src/main/java/edu/lab/food/
│   │   ├── FoodApiApplication.java
│   │   └── MenuController.java
│   ├── src/main/resources/application.properties
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── angular.json
│   ├── Dockerfile
│   ├── nginx.conf
│   └── package.json
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   ├── 07-ingress.yaml
│   └── monitoring/
│       ├── 00-namespace.yaml
│       ├── 01-prometheus.yaml
│       ├── 02-grafana.yaml
│       └── 03-kube-state-metrics.yaml
├── prometheus/
│   ├── prometheus.yml
│   └── grafana/dashboards/
│       └── food-ordering-performance.json
├── evidence/
│   ├── q1/ (docker, kubernetes, application)
│   ├── q2/ (actuator, prometheus, grafana, alerts)
│   └── verification/
├── .env.example
├── .gitignore
├── docker-compose.yml
└── README.md
```

---

## 5. Prerequisites

- Git
- Docker Desktop (with Docker Hub authentication for pushing images)
- Minikube & `kubectl`
- PowerShell / curl (for verification)

---

## 6. Docker Hub Image Names & Build / Push Commands

### Image Names
- **Frontend:** `shivamsingh2428/food-ordering-frontend:v1` (`latest`)
- **Backend:** `shivamsingh2428/food-ordering-backend:v1` (`latest`)

### Build Commands
```powershell
docker build -t shivamsingh2428/food-ordering-backend:v1 -t shivamsingh2428/food-ordering-backend:latest ./backend
docker build -t shivamsingh2428/food-ordering-frontend:v1 -t shivamsingh2428/food-ordering-frontend:latest ./frontend
```

### Push Commands
```powershell
docker login
docker push shivamsingh2428/food-ordering-backend:v1
docker push shivamsingh2428/food-ordering-backend:latest
docker push shivamsingh2428/food-ordering-frontend:v1
docker push shivamsingh2428/food-ordering-frontend:latest
```

---

## 7. Kubernetes Deployment Commands (Q1)

Start Minikube and apply all manifests:
```powershell
minikube start --driver=docker
kubectl apply -f k8s/
```

Check deployment status:
```powershell
kubectl get namespaces
kubectl get pods -n food-ordering
kubectl get deployments -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl describe pods -n food-ordering
```

### Application Access URL
Port-forward the frontend service to access via browser:
```powershell
kubectl port-forward -n food-ordering svc/frontend 8088:80
```
Open: `http://localhost:8088` (or via Minikube NodePort `30088`).

### Backend API Endpoints
- `GET /api/menu` — Returns the sample food menu (supports optional `?delayMs=` for controlled latency testing).
- `POST /api/orders` — Places a demo order and persists it to MySQL `food.orders`.
- `GET /api/orders` — Lists persisted demo orders from MySQL.
- `GET /health` — Application health check used by Kubernetes liveness and readiness probes.
- `GET /actuator/prometheus` — Exposes Prometheus/Micrometer metrics including `http_server_requests_seconds_bucket`.

### MySQL Configuration
- Non-sensitive DB settings (`MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SPRING_DATASOURCE_URL`) are stored in `k8s/01-configmap.yaml`.
- Credentials (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`) are stored in `k8s/02-secret.yaml` (template values only; never commit real production passwords).
- Persistent storage is provisioned via `k8s/03-database-pvc.yaml` (`mysql-pvc`, `1Gi`, `ReadWriteOnce`, `standard` StorageClass).
- Backend connects to MySQL using Kubernetes Service DNS `mysql:3306`.

---

## 8. Prometheus Setup & PromQL Queries (Q2)

Deploy Prometheus and Grafana in the `monitoring` namespace:
```powershell
kubectl apply -f k8s/monitoring/00-namespace.yaml
kubectl apply -f k8s/monitoring/01-prometheus.yaml
kubectl apply -f k8s/monitoring/02-grafana.yaml
```

Port-forward Prometheus:
```powershell
kubectl port-forward -n monitoring svc/prometheus 9091:9090
```
Open: `http://localhost:9091/targets` and verify `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) is **UP**.

### Required PromQL Queries

1. **HTTP Request Rate** (measures total HTTP requests per second across all endpoints over a 5-minute window):
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
2. **95th Percentile HTTP Response Latency** (measures the 95th percentile response time in seconds using Micrometer histogram buckets enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`):
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
3. **HTTP 5xx Response Rate** (measures server error responses per second with HTTP status 500–599):
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```

---

## 9. Grafana Setup, Dashboard & Alerting (Q2)

Port-forward Grafana:
```powershell
kubectl port-forward -n monitoring svc/grafana 3001:3000
```
Open: `http://localhost:3001` (default credentials: `admin` / `admin`).

### Dashboard: `Food Ordering Application Performance`
Exported JSON: [`prometheus/grafana/dashboards/food-ordering-performance.json`](prometheus/grafana/dashboards/food-ordering-performance.json)

Panels:
1. **HTTP Request Rate** (`reqps` time-series)
2. **95th Percentile HTTP Response Latency** (`s` time-series with 1s threshold)
3. **HTTP 5xx Response Rate** (`reqps` time-series)
4. **Backend Pod Availability / Readiness** (`kube_pod_status_ready` — *Note: `kube-state-metrics` requires pulling from `registry.k8s.io`, which was unreachable in the local cluster network; Panel 4 is configured in the dashboard JSON and this limitation is documented per Examiner Note #4.*)

### Alert Rule: `FoodOrderingHighResponseLatency`
- **Condition:** 95th percentile HTTP response latency (`$A`) > `1` second **AND** HTTP request rate (`$B`) > `0.05` req/s (minimum-traffic guard to prevent false alerts when no requests are arriving).
- **Evaluation Interval:** `1m` | **Pending Period (`for`):** `2m`
- **Controlled Demonstration:** Sending `/api/menu?delayMs=1500` raised p95 latency to `1.755s`, transitioning the alert from `Inactive` → `Pending` → `Firing`.

---

## 10. Verification Commands

```powershell
# Functional API tests
Invoke-RestMethod http://localhost:8088/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:8088/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Database persistence verification
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -pchange-me -e "USE food; SELECT * FROM orders;"

# Actuator metrics verification
kubectl port-forward -n food-ordering svc/backend 8081:8080
Invoke-WebRequest -UseBasicParsing http://localhost:8081/actuator/prometheus | Select-String "http_server_requests_seconds_bucket"
```

---

## 11. Evidence Directory

All collected screenshots and command verification logs are organized in [`evidence/`](evidence/):
- `evidence/q1/docker/` — Docker image listings
- `evidence/q1/kubernetes/` — Namespace, Pods, Deployments, Services, PVC outputs
- `evidence/q1/application/` — Live Angular UI & order confirmation screenshot
- `evidence/q2/actuator/` — Spring Boot `/actuator/prometheus` histogram output
- `evidence/q2/prometheus/` — Targets UP screenshot, PromQL latency graph screenshot, and query outputs
- `evidence/q2/grafana/` — Grafana 4-panel dashboard screenshot
- `evidence/q2/alerts/` — Alert evaluation JSON and firing alert screenshot

---

## 12. Troubleshooting

- **`http_server_requests_seconds_bucket` missing:** Ensure `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is enabled (set via `application.properties` and `SPRING_APPLICATION_JSON` in `k8s/05-backend.yaml`).
- **Minikube `registry.k8s.io` unreachable:** Ingress-nginx and `kube-state-metrics` images from `registry.k8s.io` may fail to pull on restricted networks. The frontend is exposed via `NodePort` (`30088`) and `kubectl port-forward`, and Panel 4 limitation is documented.
- **Port conflicts on `9090` / `3000`:** Use alternate local ports (`9091:9090` for Prometheus and `3001:3000` for Grafana) with `kubectl port-forward`.
