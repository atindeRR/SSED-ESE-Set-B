# SSED ESE Set B (AI316B) — Online Food Ordering System: Containerization, Kubernetes Deployment, Monitoring & Alerting

> **Course:** System Software & Engineering DevOps (SSED — AI316B)  
> **Student Name:** Anushka Jaiswal  
> **University Roll Number:** 202401100400044  
> **Task:** Deployment and Monitoring of an Online Food Ordering System ("Campus Eats")  
> **Upstream Starter Repository:** https://github.com/atindeRR/SSED-ESE-Set-B  
> **Student Fork Repository:** https://github.com/aaaanushka/SSED-ESE-Set-B  
> **Note on Upstream Specification:** General Instruction #9 in the original starter README refers to "Set A", whereas this repository and assessment are **Set B** (`atindeRR/SSED-ESE-Set-B`). All work and Pull Request submission target the Set B repository.

---

## 1. Project Overview

This repository implements both **Question 1 (Containerization & Kubernetes Deployment — 50 Marks)** and **Question 2 (Performance Monitoring, Dashboarding & Alerting — 50 Marks)** for the **Campus Eats** Online Food Ordering System.

Customers can browse a demo food menu (`GET /api/menu`) and submit demo orders (`POST /api/orders`) through an Angular single-page application served by Nginx, backed by a Java Spring Boot REST API connected to MySQL, deployed on Kubernetes, and monitored end-to-end with Prometheus, `kube-state-metrics`, and Grafana.

---

## 2. Architecture

```text
                        ┌──────────────────────────────────────────────┐
                        │           Kind Cluster: ssed-lab               │
                        │                                              │
  Browser / curl        │   Namespace: food-ordering                   │
  localhost:8088 ───────┼──► Service: frontend (NodePort 30080)        │
  (port-forward)        │     └─ Pod: Angular 18 + Nginx (:80)         │
                        │          ├─ /         -> Static SPA          │
                        │          ├─ /api/     -> proxy_pass          │
                        │          ├─ /health   -> proxy_pass          │
                        │          └─ /actuator -> proxy_pass          │
                        │                     │                        │
                        │                     ▼                        │
                        │        Service: backend (ClusterIP :8080)    │
                        │          └─ Pod: Spring Boot 3.3.5 (:8080)   │
                        │               ├─ /api/menu, /api/orders      │
                        │               ├─ /health, /actuator/health   │
                        │               └─ /actuator/prometheus        │
                        │                     │                        │
                        │                     ▼ (Service DNS)          │
                        │        Service: mysql (ClusterIP :3306)      │
                        │          └─ Pod: MySQL 8.0 (:3306)           │
                        │               └─ PVC: mysql-pvc (1Gi, Bound) │
                        │                                              │
                        │   Namespace: monitoring                      │
  localhost:9090 ───────┼──► Service: prometheus (ClusterIP :9090)     │
                        │     └─ Scrapes backend.food-ordering:8080    │
                        │        and kube-state-metrics.monitoring:8080│
  localhost:3001 ───────┼──► Service: grafana (ClusterIP :3000)        │
                        │     ├─ Datasource: Prometheus                │
                        │     ├─ Dashboard: Food Ordering Performance  │
                        │     └─ Alert: High P95 HTTP Latency (>1s/2m) │
                        └──────────────────────────────────────────────┘
```

---

## 3. Technology Stack

| Layer | Technology | Version / Image |
|---|---|---|
| Frontend | Angular (standalone SPA) + Nginx | Angular `18.2.0`, `node:20-alpine`, `nginx:1.27-alpine` |
| Backend | Java Spring Boot + Actuator + Micrometer + JDBC | Java `17`, Spring Boot `3.3.5`, `maven:3.9.9-eclipse-temurin-17-alpine`, `eclipse-temurin:17-jre-alpine` |
| Database | MySQL | `mysql:8.0` (`mysql-connector-j`) |
| Containerization | Docker & Docker Compose | Docker `29.9.3`, Compose `v5.7.0` |
| Orchestration | Kubernetes (Kind) | `ssed-lab` (`v1.37.0`), `rancher.io/local-path` StorageClass (`standard`) |
| Monitoring | Prometheus + kube-state-metrics | `quay.io/prometheus/prometheus:v2.55.1`, `kube-state-metrics:v2.13.0` |
| Visualization & Alerting | Grafana Unified Alerting | `grafana/grafana:11.3.0` |

---

## 4. Prerequisites

- Docker Desktop / Docker Engine with `docker build`, `docker compose`, and `docker push`
- Docker Hub account (`anushkajai`) authenticated via `docker login`
- Kubernetes cluster (tested on WSL2 Ubuntu with Kind cluster `ssed-lab`)
- `kubectl` configured against the active cluster context

---

## 5. Repository Structure

```text
SSED-ESE-Set-B/
├── .env.example
├── .gitignore
├── README.md
├── docker-compose.yml
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java
│       └── resources/application.properties
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── angular.json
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
│   ├── 07-ingress.yaml
│   └── monitoring/
│       ├── 00-namespace.yaml
│       ├── 01-kube-state-metrics.yaml
│       ├── 02-prometheus.yaml
│       └── 03-grafana.yaml
├── prometheus/
│   └── prometheus.yml
├── grafana/
│   ├── food-ordering-dashboard.json
│   └── alert-rules.yaml
└── submission/
    ├── PROGRESS.md
    ├── SSED_ESE_Set_B_Report.html
    ├── SSED_ESE_Set_B_Report.pdf
    └── evidence/
        └── 01-project-structure.png ... 22-grafana-alert-evaluation.png
```

---

## 6. Docker Build, Local Test & Push Commands

### Build Multi-Stage Images

```bash
docker build -t anushkajai/food-ordering-backend:latest ./backend
docker build -t anushkajai/food-ordering-frontend:latest ./frontend
```

- [backend/Dockerfile](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/backend/Dockerfile): Multi-stage build using `maven:3.9.9-eclipse-temurin-17-alpine` to compile `food-api-1.0.0.jar` and `eclipse-temurin:17-jre-alpine` running as non-root `appuser` with a `/health` `HEALTHCHECK`.
- [frontend/Dockerfile](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/frontend/Dockerfile): Multi-stage build using `node:20-alpine` (`ng build --configuration production`) and `nginx:1.27-alpine` copying `/app/dist/food-ui/browser` and [nginx.conf](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/frontend/nginx.conf). Relative `/api/` paths in Angular avoid hardcoded `localhost` URLs.

### Test Locally with Docker Compose

```bash
docker compose up -d
# Frontend: http://localhost:8090
# Backend:  http://localhost:8091/health
docker compose down -v
```

### Authenticate & Push to Docker Hub

```bash
docker login
docker push anushkajai/food-ordering-backend:latest
docker push anushkajai/food-ordering-frontend:latest
```

---

## 7. Docker Hub Image Names and Links

| Component | Image Tag | Docker Hub URL |
|---|---|---|
| Backend | `anushkajai/food-ordering-backend:latest` | https://hub.docker.com/r/anushkajai/food-ordering-backend |
| Frontend | `anushkajai/food-ordering-frontend:latest` | https://hub.docker.com/r/anushkajai/food-ordering-frontend |

---

## 8. Kubernetes Deployment Commands

If using Kind behind Docker Hub rate limits, preload local images into the Kind node (`ssed-lab`) before applying manifests:

```bash
kind load docker-image anushkajai/food-ordering-backend:latest --name ssed-lab
kind load docker-image anushkajai/food-ordering-frontend:latest --name ssed-lab
```

Deploy all Q1 application manifests:

```bash
kubectl apply -f k8s/
kubectl rollout status deployment/mysql -n food-ordering --timeout=180s
kubectl rollout status deployment/backend -n food-ordering --timeout=180s
kubectl rollout status deployment/frontend -n food-ordering --timeout=120s
```

Deploy the Q2 monitoring stack (`kube-state-metrics`, Prometheus, Grafana):

```bash
kubectl apply -f k8s/monitoring/00-namespace.yaml
kubectl create configmap grafana-dashboard-food-ordering -n monitoring \
  --from-file=food-ordering-dashboard.json=grafana/food-ordering-dashboard.json \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alerting-rules -n monitoring \
  --from-file=alert-rules.yaml=grafana/alert-rules.yaml \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/monitoring/01-kube-state-metrics.yaml \
              -f k8s/monitoring/02-prometheus.yaml \
              -f k8s/monitoring/03-grafana.yaml
```

---

## 9. Namespace and Kubernetes Resources

All application resources reside in namespace **`food-ordering`** ([k8s/00-namespace.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/00-namespace.yaml)):

- **ConfigMap** ([k8s/01-configmap.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/01-configmap.yaml)): `food-ordering-config` (`DB_HOST=mysql`, `DB_PORT=3306`, `DB_NAME=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL=jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?...`)
- **Secret** ([k8s/02-secret.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/02-secret.yaml)): `mysql-secret` (template keys `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`; override via `kubectl create secret` for production)
- **PVC** ([k8s/03-database-pvc.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/03-database-pvc.yaml)): `mysql-pvc` (`1Gi`, `ReadWriteOnce`, `storageClassName: standard`)
- **MySQL Deployment & ClusterIP Service** ([k8s/04-database.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/04-database.yaml)): `mysql` on port `3306`
- **Backend Deployment & ClusterIP Service** ([k8s/05-backend.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/05-backend.yaml)): `backend` on port `8080`, CPU `200m`–`500m`, Memory `256Mi`–`512Mi`, liveness & readiness probes on `/health`
- **Frontend Deployment & NodePort Service** ([k8s/06-frontend.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/06-frontend.yaml)): `frontend` on port `80` (`NodePort 30080`), CPU `100m`–`250m`, Memory `128Mi`–`256Mi`
- **Ingress** ([k8s/07-ingress.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/07-ingress.yaml)): `food-ordering-ingress` routing `/api` -> `backend:8080` and `/` -> `frontend:80`

---

## 10. Application Access URLs

Because the existing Kind cluster `ssed-lab` control-plane container only maps `127.0.0.1:41253->6443/tcp` on the host, services are accessed locally using `kubectl port-forward` alongside `NodePort 30080`:

```bash
kubectl port-forward --address 0.0.0.0 -n food-ordering svc/frontend 8088:80
kubectl port-forward --address 0.0.0.0 -n food-ordering svc/backend 8089:8080
kubectl port-forward --address 0.0.0.0 -n monitoring svc/prometheus 9090:9090
kubectl port-forward --address 0.0.0.0 -n monitoring svc/grafana 3001:3000
```

| Service | Local Access URL | Notes |
|---|---|---|
| Frontend UI (Campus Eats) | http://localhost:8088 | Also exposed via `NodePort 30080` |
| Backend API & Actuator | http://localhost:8089 | Also proxied through frontend `/api/`, `/health`, `/actuator/` |
| Prometheus UI | http://localhost:9090 | Targets & PromQL Graph |
| Grafana UI | http://localhost:3001 | Sign in using locally configured Grafana credentials |

---

## 11. API Endpoints

| Method | Path | Description | Verified Response |
|---|---|---|---|
| `GET` | `/api/menu` | Retrieve demo menu items (supports optional `?delayMs=` for controlled latency testing) | `200 OK` JSON array (3 items) |
| `POST` | `/api/orders` | Submit a demo order | `200 OK` JSON with `orderId: "FOOD-..."` |
| `GET` | `/health` | Application liveness/readiness health endpoint | `{"status":"ok"}` |
| `GET` | `/actuator/health` | Detailed Spring Boot Actuator health (`db`, `livenessState`, `readinessState`) | `{"status":"UP","components":{"db":{"status":"UP","details":{"database":"MySQL"}}...}}` |
| `GET` | `/actuator/prometheus` | Micrometer Prometheus metrics exposition | `200 OK` with `http_server_requests_seconds_bucket` |

---

## 12. MySQL Persistence

- [k8s/03-database-pvc.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/03-database-pvc.yaml) requests `1Gi` (`ReadWriteOnce`) from the cluster's default `standard` StorageClass (`rancher.io/local-path`).
- [k8s/04-database.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/04-database.yaml) uses `strategy: Recreate` and mounts `mysql-pvc` at `/var/lib/mysql`.
- Backend connects via Kubernetes Service DNS `jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`, verified via `/actuator/health` (`db.status = UP`, `database = MySQL`).

---

## 13. Prometheus Configuration

- Spring Boot [application.properties](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/backend/src/main/resources/application.properties) enables:
  - `management.endpoints.web.exposure.include=health,info,prometheus`
  - `management.prometheus.metrics.export.enabled=true`
  - `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (emits `http_server_requests_seconds_bucket` histograms needed for `histogram_quantile`)
- [prometheus/prometheus.yml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/prometheus/prometheus.yml) scrapes:
  - `food-ordering-spring`: `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every `15s`
  - `kube-state-metrics`: `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`

---

## 14. Prometheus Target Verification

Verified via `http://localhost:9090/targets` and `/api/v1/targets`:
- `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`): **UP**
- `kube-state-metrics` (`http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`): **UP**
- `prometheus` (`http://localhost:9090/metrics`): **UP**

---

## 15. PromQL Queries and Explanations

1. **Query 1 — HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the per-second rate of all HTTP requests handled by the Spring Boot backend over a 5-minute sliding window, summed across all endpoints and status codes.

2. **Query 2 — 95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates the Micrometer histogram bucket rates (`le` upper bounds) over 5 minutes and estimates the 95th percentile response duration in seconds (95% of requests complete faster than this value).

3. **Query 3 — HTTP 5xx Error Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of HTTP `5xx` server errors per second over 5 minutes. When no `5xx` responses have occurred, Prometheus returns an empty result (and the Grafana dashboard panel uses `or vector(0)` so `0 req/s` is plotted cleanly).

---

## 16. Grafana Data Source

Provisioned automatically via `grafana-datasources` in [k8s/monitoring/03-grafana.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/k8s/monitoring/03-grafana.yaml):
- **Name:** `Prometheus` (`uid: prometheus`, `Default: true`)
- **URL:** `http://prometheus.monitoring.svc.cluster.local:9090`
- Verified via Grafana UI **Save & test** (`Successfully queried the Prometheus API`).

---

## 17. Grafana Dashboard Panels

Exported dashboard JSON: [grafana/food-ordering-dashboard.json](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/grafana/food-ordering-dashboard.json)  
Dashboard Title: **Food Ordering Application Performance**

| # | Panel Title | PromQL Query | Unit / Type |
|---|---|---|---|
| 1 | HTTP Request Rate | `sum(rate(http_server_requests_seconds_count[5m]))` | `reqps` / Time series |
| 2 | 95th Percentile HTTP Response Latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `s` / Time series (threshold line at `1s`) |
| 3 | HTTP 5xx Response Rate | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)` | `reqps` / Time series |
| 4 | Backend Pod Availability / Readiness | `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` | `short` / Stat |

---

## 18. Alert Configuration

Provisioned alert rule saved in [grafana/alert-rules.yaml](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/grafana/alert-rules.yaml):
- **Rule Name:** `High P95 HTTP Latency (>1s for 2m)` (`folder: Food Ordering`)
- **Evaluation Interval:** `30s`
- **Pending Duration (`for`):** `2m` (2 consecutive minutes)
- **Queries & Minimum-Traffic Guard:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[2m]))`
  - `C` (Condition): `($A > 1) && ($B > 0.05)` with `noDataState: OK` and `execErrState: OK`
  - **False-Alert Prevention:** Requiring `$B > 0.05` req/s plus `noDataState: OK` prevents idle/zero-traffic `NaN` values from triggering false alerts.
- **Controlled Demonstration:** Sending `/api/menu?delayMs=1800` traffic raised p95 latency to `~2.1s`, transitioning the rule `Normal` -> `Pending` -> `Firing` after 2 consecutive minutes.

---

## 19. Verification Commands

```bash
kubectl get ns food-ordering monitoring
kubectl get pods,svc,pvc,cm,secret,ingress -n food-ordering
kubectl get pods,svc -n monitoring
curl -s http://localhost:8088/api/menu
curl -s -X POST http://localhost:8088/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl -s http://localhost:8089/health
curl -s http://localhost:8089/actuator/health
curl -s http://localhost:8089/actuator/prometheus | grep http_server_requests_seconds_bucket | head
```

---

## 20. Troubleshooting

- **Docker Hub `429 Too Many Requests` inside Kind:** Pre-pull images on Docker Desktop (authenticated) and load them into the Kind node (`kind load docker-image ... --name ssed-lab`, or `docker save --platform linux/amd64 ...` piped to `ctr --namespace=k8s.io images import` for multi-arch official images like `mysql:8.0`).
- **Missing `http_server_requests_seconds_bucket`:** Ensure `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is present in `application.properties`.
- **MySQL 8 `Public Key Retrieval is not allowed`:** Include `useSSL=false&allowPublicKeyRetrieval=true` in `SPRING_DATASOURCE_URL`.

---

## 21. Screenshot Evidence Index

All 22 genuine screenshots are stored in [submission/evidence/](file:///c:/Users/Anushka%20jaiswal/OneDrive/Desktop/SSED-ESE-Set-B/submission/evidence/):

| # | Filename | What It Proves | Status |
|---|---|---|---|
| 1 | `01-project-structure.png` | Complete repository directory layout | Verified |
| 2 | `02-frontend-dockerfile.png` | Multi-stage Angular + Nginx Dockerfile & proxy config | Verified |
| 3 | `03-backend-dockerfile.png` | Multi-stage Maven + Temurin 17 JRE Dockerfile | Verified |
| 4 | `04-docker-build-success.png` | Successful Docker builds & local image list | Verified |
| 5 | `05-dockerhub-images.png` | Both repositories published on Docker Hub (`anushkajai`) | Verified |
| 6 | `06-kubernetes-namespace.png` | `food-ordering` namespace & deployed resources | Verified |
| 7 | `07-kubernetes-pods.png` | All application & monitoring pods `Running` & `1/1 Ready` | Verified |
| 8 | `08-kubernetes-services.png` | Backend/MySQL ClusterIP, Frontend NodePort & Ingress | Verified |
| 9 | `09-configmap-secret.png` | ConfigMap keys & Secret metadata (no secret values exposed) | Verified |
| 10 | `10-mysql-pvc-bound.png` | `mysql-pvc` `Bound` to dynamic local-path PV | Verified |
| 11 | `11-frontend-running.png` | Campus Eats Angular UI running in browser | Verified |
| 12 | `12-menu-api-and-order-test.png` | Menu loaded & demo order submitted (`FOOD-...`) | Verified |
| 13 | `13-backend-health.png` | `/actuator/health` `UP` including MySQL DB check | Verified |
| 14 | `14-prometheus-metrics.png` | `/actuator/prometheus` exposing `http_server_requests_seconds_bucket` | Verified |
| 15 | `15-prometheus-target-up.png` | Prometheus Targets showing `food-ordering-spring` `UP` | Verified |
| 16 | `16-promql-request-rate.png` | PromQL Query 1 graph & series output | Verified |
| 17 | `17-promql-p95-latency.png` | PromQL Query 2 p95 latency graph | Verified |
| 18 | `18-promql-5xx-rate.png` | PromQL Query 3 (0 server errors) | Verified |
| 19 | `19-grafana-datasource.png` | Grafana Prometheus data source configured & tested | Verified |
| 20 | `20-grafana-dashboard.png` | `Food Ordering Application Performance` 4-panel dashboard | Verified |
| 21 | `21-grafana-alert-configuration.png` | Grafana alert rule (`>1s`, `2m`, `30s`, traffic guard) | Verified |
| 22 | `22-grafana-alert-evaluation.png` | Grafana alert evaluation showing `Firing` state | Verified |

---

## 22. GitHub Fork & Pull Request Links

- **Fork Repository:** https://github.com/aaaanushka/SSED-ESE-Set-B
- **Upstream Target (Set B):** https://github.com/atindeRR/SSED-ESE-Set-B
- **Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/110
