# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED-ESE Set B)

## 1. Project Overview

This repository contains the containerized, Kubernetes-deployed, and Prometheus/Grafana-monitored **Online Food Ordering System ("Campus Eats")** built on the Set B starter baseline (Angular 18 frontend, Java 17 Spring Boot 3.3.5 REST API, and MySQL 8.0 database).

The solution covers both parts of the practical assessment:
- **Q1:** Multi-stage Docker containerization, Docker Hub image publishing, and Kubernetes deployment in the `food-ordering` namespace with ConfigMap, Secret, PersistentVolumeClaim, health probes, resource requests/limits, and verified MySQL persistence.
- **Q2:** Spring Boot Actuator & Micrometer Prometheus instrumentation with HTTP latency histograms, Prometheus scraping via Kubernetes Service DNS, `kube-state-metrics` Pod readiness telemetry, an auto-provisioned **Food Ordering Application Performance** Grafana dashboard, and a tested **FoodOrderingHighP95Latency** alert rule.

---

## 2. Application Architecture

```text
Browser / Client
   │
   ▼  http://localhost:8081  (kubectl port-forward -> svc/frontend:80, NodePort 30180)
┌─────────────────────────────────────────────────┐
│ Angular 18 + Nginx 1.27.3 (food-ordering ns)    │
│  - Serves static SPA (/usr/share/nginx/html)    │
│  - Proxies /api/* & /actuator/* -> backend:8080 │
└───────────────────────┬─────────────────────────┘
                        │ Kubernetes ClusterIP DNS (backend:8080)
                        ▼
┌─────────────────────────────────────────────────┐
│ Spring Boot 3.3.5 Backend (backend:8080)        │
│  - GET  /api/menu                               │
│  - GET  /api/orders, POST /api/orders           │
│  - GET  /health, /api/health                    │
│  - GET  /actuator/prometheus                    │
└───────────────────────┬─────────────────────────┘
                        │ JDBC (mysql.food-ordering.svc.cluster.local:3306)
                        ▼
┌─────────────────────────────────────────────────┐
│ MySQL 8.0.40 (mysql:3306) + 1Gi PVC (mysql-pvc) │
└─────────────────────────────────────────────────┘

Monitoring Stack (food-ordering namespace):
  Prometheus (prometheus:9090)
     ├── scrapes backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
     └── scrapes kube-state-metrics.food-ordering.svc.cluster.local:8080/metrics
  Grafana (grafana:3000)
     ├── Datasource: http://prometheus.food-ordering.svc.cluster.local:9090
     ├── Dashboard:  Food Ordering Application Performance (4 panels)
     └── Alert Rule: FoodOrderingHighP95Latency (P95 > 1s for 2m, rate > 0.1 req/s)
```

---

## 3. Technology Stack

| Layer | Technology | Version / Image |
|---|---|---|
| Frontend | Angular + Nginx | Angular `18.2.0`, `node:22-alpine` (build), `nginx:1.27.3-alpine` (runtime) |
| Backend | Java + Spring Boot + Micrometer | Java `17`, Spring Boot `3.3.5`, `maven:3.9.9-eclipse-temurin-17-alpine` (build), `eclipse-temurin:17-jre-alpine` (runtime) |
| Database | MySQL | `mysql:8.0.40` with `1Gi` `ReadWriteOnce` PVC (`standard` StorageClass) |
| Orchestration | Kubernetes (Minikube) | Kubernetes `v1.37.0` (`minikube` Docker driver, `kubectl` `v1.36.1`) |
| Metrics | Prometheus + kube-state-metrics | `prom/prometheus:v2.54.1`, `registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.13.0` |
| Dashboards & Alerting | Grafana | `grafana/grafana:11.2.2` |

---

## 4. Prerequisites

- Docker Desktop / Docker Engine (`29.8.1`) with Docker Hub authentication
- Minikube (`v1.39.0`+) and `kubectl` (`v1.36.1`+)
- PowerShell 5.1+ / Windows 11 (or Bash on Linux/macOS)

---

## 5. Docker Image Names, Registry Links & Build/Push Commands

### Published Images
- **Frontend:** `rishu2304/food-ordering-frontend:1.0.0`
  - Docker Hub: https://hub.docker.com/r/rishu2304/food-ordering-frontend
  - Digest: `sha256:9c66c555b7afb88a2a1a18899d470f225e96410548d83b641867227bf9e4af79`
  - Multi-stage Dockerfile: [frontend/Dockerfile](frontend/Dockerfile)
- **Backend:** `rishu2304/food-ordering-backend:1.0.0`
  - Docker Hub: https://hub.docker.com/r/rishu2304/food-ordering-backend
  - Digest: `sha256:5c28b08884eb424ba58b67ef908a3e6d7f9a0fb94e4f5f5931d4cbf82759561d`
  - Multi-stage Dockerfile: [backend/Dockerfile](backend/Dockerfile)

### Build & Push Commands
```powershell
# Build multi-stage images
docker build -t rishu2304/food-ordering-backend:1.0.0 ./backend
docker build -t rishu2304/food-ordering-frontend:1.0.0 ./frontend

# Verify images
docker images rishu2304/food-ordering-*

# Push to Docker Hub (requires prior `docker login`)
docker push rishu2304/food-ordering-frontend:1.0.0
docker push rishu2304/food-ordering-backend:1.0.0
```

---

## 6. Setup & Kubernetes Deployment Commands

### Start Minikube & Deploy Q1 Application
```powershell
minikube start --driver=docker

# Deploy Namespace, ConfigMap, Secret, PVC, MySQL, Backend, Frontend, and Ingress
kubectl apply -f k8s/

# Wait for Pods to become Ready
kubectl wait --for=condition=ready pod -l app=mysql -n food-ordering --timeout=180s
kubectl wait --for=condition=ready pod -l app=backend -n food-ordering --timeout=180s
kubectl wait --for=condition=ready pod -l app=frontend -n food-ordering --timeout=120s
```

### Deploy Q2 Monitoring Stack (kube-state-metrics, Prometheus, Grafana)
```powershell
kubectl apply -f k8s/monitoring/

kubectl wait --for=condition=ready pod -l app=kube-state-metrics -n food-ordering --timeout=180s
kubectl wait --for=condition=ready pod -l app=prometheus -n food-ordering --timeout=180s
kubectl wait --for=condition=ready pod -l app=grafana -n food-ordering --timeout=180s
```

### Expose Services Locally via Port-Forward
```powershell
# Run each in a separate terminal (or background job)
kubectl port-forward -n food-ordering svc/frontend 8081:80
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```

---

## 7. Kubernetes Resource Descriptions

### Core Application Manifests (`k8s/`)
| Manifest | Resource(s) | Purpose |
|---|---|---|
| [k8s/00-namespace.yaml](k8s/00-namespace.yaml) | `Namespace/food-ordering` | Isolates all application and monitoring resources |
| [k8s/01-configmap.yaml](k8s/01-configmap.yaml) | `ConfigMap/food-ordering-config` | Non-sensitive config (`MYSQL_HOST=mysql.food-ordering.svc.cluster.local`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL`) |
| [k8s/02-secret.yaml](k8s/02-secret.yaml) | `Secret/mysql-secret` | Database credential keys (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`) |
| [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) | `PersistentVolumeClaim/mysql-pvc` | `1Gi` `ReadWriteOnce` volume bound to Minikube's `standard` StorageClass |
| [k8s/04-database.yaml](k8s/04-database.yaml) | `Deployment/mysql`, `Service/mysql` | Pinned `mysql:8.0.40` with `Recreate` strategy, `mysqladmin ping` probes, PVC mount `/var/lib/mysql`, ClusterIP `3306` |
| [k8s/05-backend.yaml](k8s/05-backend.yaml) | `Deployment/backend`, `Service/backend` | `wait-for-mysql` initContainer, env vars from ConfigMap/Secret, CPU/memory requests (`100m`/`256Mi`) & limits (`500m`/`512Mi`), `/health` liveness & readiness probes, ClusterIP `8080` |
| [k8s/06-frontend.yaml](k8s/06-frontend.yaml) | `Deployment/frontend`, `Service/frontend` | Nginx serving Angular production bundle, CPU/memory requests (`50m`/`64Mi`) & limits (`250m`/`192Mi`), NodePort `30180` (port `30080` was already allocated in `default` namespace) |
| [k8s/07-ingress.yaml](k8s/07-ingress.yaml) | `Ingress/food-ordering-ingress` | Host `food-ordering.local` routing `/` to `frontend:80` |

### Monitoring Manifests (`k8s/monitoring/`)
| Manifest | Resource(s) | Purpose |
|---|---|---|
| [k8s/monitoring/00-kube-state-metrics.yaml](k8s/monitoring/00-kube-state-metrics.yaml) | `ServiceAccount`, `ClusterRole`, `ClusterRoleBinding`, `Deployment`, `Service` | Exports Kubernetes Pod/Deployment readiness metrics on port `8080` |
| [k8s/monitoring/01-prometheus.yaml](k8s/monitoring/01-prometheus.yaml) | `ConfigMap/prometheus-config`, `Deployment/prometheus`, `Service/prometheus` | Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics.food-ordering.svc.cluster.local:8080/metrics` every `15s` |
| [k8s/monitoring/02-grafana.yaml](k8s/monitoring/02-grafana.yaml) | `ConfigMap/grafana-provisioning`, `ConfigMap/grafana-dashboards`, `Deployment/grafana`, `Service/grafana` | Auto-provisions Prometheus datasource, dashboard, and alert rule on port `3000` |

---

## 8. MySQL Configuration & Persistence

- **Schema & Seed Data:** [backend/src/main/resources/schema.sql](backend/src/main/resources/schema.sql) and [backend/src/main/resources/data.sql](backend/src/main/resources/data.sql) initialize `menu_items` (`Margherita Pizza` ₹249, `Veg Burger` ₹129, `Pasta Alfredo` ₹199) and `orders` idempotently (`spring.sql.init.mode=always`).
- **Kubernetes DNS Connectivity:** Backend connects via `jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?allowPublicKeyRetrieval=true&useSSL=false` injected from `food-ordering-config` and credentials from `mysql-secret`.
- **Persistence Verification:** Order `FOOD-1797586300763` was created via `POST /api/orders`, the MySQL Pod (`mysql-6bf5999966-fh42l`) was deleted, Kubernetes recreated `mysql-6bf5999966-kzzm2` mounting the same `mysql-pvc`, and `GET /api/orders` confirmed the order survived intact.

---

## 9. Prometheus Setup & PromQL Queries

### Spring Boot Instrumentation
In [backend/src/main/resources/application.properties](backend/src/main/resources/application.properties):
- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.endpoint.health.probes.enabled=true`
- `management.prometheus.metrics.export.enabled=true`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (emits `http_server_requests_seconds_bucket` histograms required for `histogram_quantile`)

### Scrape Configuration
Defined in [prometheus/prometheus.yml](prometheus/prometheus.yml) and `ConfigMap/prometheus-config`:
- Job `food-ordering-spring`: scrapes `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` every `15s`.
- Job `kube-state-metrics`: scrapes `kube-state-metrics.food-ordering.svc.cluster.local:8080` at `/metrics` every `15s`.

### Required PromQL Queries & Explanations

1. **HTTP Request Rate (requests/sec over 5m):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the per-second rate of all incoming HTTP requests across all URIs, methods, and status codes over a 5-minute sliding window and sums them into total application throughput (`req/s`).
   *Observed output:* `0.613 req/s` during load test (`0.351 req/s` post-test).

2. **95th Percentile HTTP Response Latency (seconds over 5m):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates per-bucket request rates across all endpoints by the upper-bound `le` label and interpolates the 95th percentile (`0.95`) response duration in seconds (`95%` of requests complete faster than this value).
   *Observed output:* `0.125s` under normal traffic; `2.102s` during the controlled latency spike.

3. **HTTP 5xx Response Rate (errors/sec over 5m):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Filters `http_server_requests_seconds_count` for server-side error status codes matching regex `5..` and computes the total 5xx error rate per second.
   *Observed output:* `Empty query result` (`0` server errors; dashboard Panel 3 uses `or vector(0)` to render a `0 req/s` baseline).

---

## 10. Grafana Dashboard & Alert Rule

### Provisioned Dashboard
- **Dashboard Name:** `Food Ordering Application Performance` (UID: `food-ordering-perf`)
- **JSON Export:** [grafana/dashboards/food-ordering-performance.json](grafana/dashboards/food-ordering-performance.json)
- **Datasource:** [grafana/provisioning/datasources/datasource.yml](grafana/provisioning/datasources/datasource.yml) (`http://prometheus.food-ordering.svc.cluster.local:9090`)
- **Panels:**
  1. **HTTP Request Rate Over Time** (`timeseries`, unit `reqps`)
  2. **95th Percentile HTTP Response Latency** (`timeseries`, unit `s`, red threshold at `1s`)
  3. **HTTP 5xx Response Rate** (`timeseries`, unit `reqps`)
  4. **Backend Pod Readiness** (`stat`, PromQL: `kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}`)

### Grafana Alert Rule
- **Rule Name:** `FoodOrderingHighP95Latency`
- **Provisioning Config:** [grafana/provisioning/alerting/alert-rules.yaml](grafana/provisioning/alerting/alert-rules.yaml)
- **Evaluation Interval:** `30s` | **Pending Duration (`for`):** `2m`
- **Queries & Condition:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - `C` (Math): `$A > 1 && $B > 0.1`
- **False-Alert Prevention:** Requiring `$B > 0.1` (>0.1 req/s minimum traffic) together with `noDataState: OK` prevents false alerts during idle periods when zero or negligible requests are arriving.
- **Controlled Verification:** Sending controlled requests to `/api/menu?delayMs=1800` raised P95 latency to `2.105s` at `0.536 req/s`. `FoodOrderingHighP95Latency` transitioned `Normal` → `Pending` (at `15:05:53`) → **`Firing` / `Alerting`** (at `15:07:51` after 2 consecutive minutes).

---

## 11. Application & Monitoring URLs

| Service | Local URL (via `kubectl port-forward`) | In-Cluster Service DNS |
|---|---|---|
| **Online Food Ordering UI** | http://localhost:8081 | `http://frontend.food-ordering.svc.cluster.local:80` (NodePort `30180`) |
| **Backend API / Health / Metrics** | http://localhost:8081/api/menu, `/api/orders`, `/actuator/prometheus` | `http://backend.food-ordering.svc.cluster.local:8080` |
| **Prometheus UI** | http://localhost:9090 | `http://prometheus.food-ordering.svc.cluster.local:9090` |
| **Grafana UI** | http://localhost:3000 | `http://grafana.food-ordering.svc.cluster.local:3000` |

---

## 12. Verification Commands

Run the automated end-to-end verification script (with port-forwards active on `8081`, `9090`, and `3000`):
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

Manual Kubernetes & API checks:
```powershell
kubectl get namespaces
kubectl get deployments,pods,svc,cm,secret,pvc -n food-ordering
kubectl logs -n food-ordering deployment/backend --tail=50
Invoke-RestMethod http://localhost:8081/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-WebRequest -UseBasicParsing http://localhost:8081/actuator/prometheus | Select-Object -ExpandProperty Content | Select-String "http_server_requests_seconds_bucket"
```

---

## 13. Screenshots & Evidence (`evidence/`)

Full verification log: [evidence/verification-output.txt](evidence/verification-output.txt)

| # | Evidence | File |
|---|---|---|
| 1 | Docker image builds | [evidence/01-docker-builds.png](evidence/01-docker-builds.png) |
| 2 | Docker Hub frontend repository | [evidence/02-dockerhub-frontend.png](evidence/02-dockerhub-frontend.png) |
| 3 | Docker Hub backend repository | [evidence/03-dockerhub-backend.png](evidence/03-dockerhub-backend.png) |
| 4 | Kubernetes namespace | [evidence/04-k8s-namespace.png](evidence/04-k8s-namespace.png) |
| 5 | Kubernetes Pods & Deployments | [evidence/05-k8s-pods-deployments.png](evidence/05-k8s-pods-deployments.png) |
| 6 | Kubernetes Services | [evidence/06-k8s-services.png](evidence/06-k8s-services.png) |
| 7 | MySQL PVC (`Bound`) | [evidence/07-k8s-pvc.png](evidence/07-k8s-pvc.png) |
| 8 | Application running & menu retrieval | [evidence/08-app-menu.png](evidence/08-app-menu.png) |
| 9 | Successful demo order in browser | [evidence/09-app-demo-order.png](evidence/09-app-demo-order.png) |
| 10 | Prometheus targets `UP` | [evidence/10-prometheus-targets.png](evidence/10-prometheus-targets.png) |
| 11 | PromQL Query 1 (HTTP request rate) | [evidence/11-promql-q1-rate.png](evidence/11-promql-q1-rate.png) |
| 12 | PromQL Query 2 (95th percentile latency) | [evidence/12-promql-q2-p95.png](evidence/12-promql-q2-p95.png) |
| 13 | PromQL Query 3 (HTTP 5xx rate) | [evidence/13-promql-q3-5xx.png](evidence/13-promql-q3-5xx.png) |
| 14 | Grafana dashboard (4 panels) | [evidence/14-grafana-dashboard.png](evidence/14-grafana-dashboard.png) |
| 15 | Grafana alert rule (`Firing`) | [evidence/15-grafana-alert.png](evidence/15-grafana-alert.png) |

---

## 14. Cleanup Commands

```powershell
# Remove monitoring and application resources in the food-ordering namespace
kubectl delete -f k8s/monitoring/
kubectl delete -f k8s/
```

---

## 15. Original Assignment Specification (SET B — ESE Question Paper SSED AI316B)

| Particular | Details |
|---|---|
| Task | Deployment and Monitoring of an Online Food Ordering System |
| Duration | 3 Hours |
| Maximum Marks | 100 |
| Questions | 2 (50 marks each) |

### General Instructions Summary
- **Baseline:** Supplied Angular frontend, Java Spring Boot backend, and MySQL database (`/api/menu`, `/api/orders`, `/health`, `/actuator/prometheus`).
- **Kubernetes & Registry:** Standard Kubernetes YAML manifests (no cloud-provider-specific services) on Minikube/Kind, images published to Docker Hub, exposed via Ingress/NodePort/`kubectl port-forward`.
- **Submission Workflow:** Fork the official Set B repository, complete work in your fork, commit and push regularly, open a Pull Request with student name, roll number, deployment details, application URL, and summary, and submit links/evidence on Moodle.

### Marking Scheme Reference
- **Q1 (50 Marks):** Dockerfiles/builds (6), image tagging & push (4), Namespace/Deployments/Services (10), ConfigMap & Secret (4), MySQL PVC & persistence (4), Ingress/NodePort & connectivity (4), resource requests/limits & health probes (4), demonstration & deployment evidence (4), documentation & submission quality (4).
- **Q2 (50 Marks):** Spring Boot Actuator & Prometheus metrics (6), Prometheus scrape configuration & target verification (6), three PromQL queries & interpretation (8), Grafana datasource & dashboard panels (15), alert rule configuration & demonstration (10), documentation & evidence (5).
