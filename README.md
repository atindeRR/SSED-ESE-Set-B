# Online Food Ordering System — Kubernetes Deployment & Performance Monitoring

**SSED (AI316B) End-Semester Examination — Set B**

---

## 1. Project Overview

This project containerizes, deploys, verifies, and monitors an **Online Food Ordering System ("Campus Eats")** on Kubernetes. Customers can browse the food menu, retrieve items from a MySQL-backed Spring Boot REST API, and place demo food orders that persist in MySQL. The deployment is instrumented with Spring Boot Actuator and Micrometer Prometheus metrics, scraped by Prometheus, visualized in a 4-panel Grafana performance dashboard, and guarded by a latency alert rule.

---

## 2. Assignment Details

| Particular | Details |
|---|---|
| Course / Assignment | AI316B — SSED ESE Set B |
| Project | Online Food Ordering System |
| Total Marks | 100 (Q1: 50 Marks, Q2: 50 Marks) |
| Instructor Repository | https://github.com/atindeRR/SSED-ESE-Set-B |
| Student Fork Repository | https://github.com/Nidhi23-mn/SSED-ESE-Set-B |
| Working Branch | `submission/set-b-kubernetes-monitoring` |

---

## 3. Student Details

- **Student Name:** Nidhi
- **University Roll Number:** `202401100400124`
- **GitHub Username:** `Nidhi23-mn`
- **GitHub Profile:** https://github.com/Nidhi23-mn

---

## 4. Technologies Used

- **Frontend:** Angular 18 (`@angular/core ^18.2.0`), TypeScript 5.5, Nginx 1.27 Alpine (reverse proxy + static SPA)
- **Backend:** Java 17 (Eclipse Temurin), Spring Boot 3.3.5, Spring Web, Spring JDBC, Spring Boot Actuator, Micrometer Prometheus Registry
- **Database:** MySQL 8.0 with Kubernetes PersistentVolumeClaim (`standard` hostpath provisioner)
- **Containerization:** Docker multi-stage builds (`node:20-alpine` -> `nginx:1.27-alpine`, `maven:3.9.9-eclipse-temurin-17-alpine` -> `eclipse-temurin:17-jre-alpine`)
- **Orchestration:** Kubernetes (Minikube v1.39.0 / Kubernetes v1.37.0)
- **Monitoring & Alerting:** Prometheus v2.55.1, `kube-state-metrics` v2.13.0, Grafana v11.3.0

---

## 5. Application Architecture

```text
Browser / Client
   │
   ▼  (Port-Forward :8081 / NodePort :30080 / Ingress)
┌───────────────────────────────────────┐
│  frontend (Nginx 1.27 + Angular 18)   │  Namespace: food-ordering
│  - Serves SPA static files (/)        │
│  - Proxies /api/, /health, /actuator/ │
└──────────────────┬────────────────────┘
                   │ ClusterIP (backend:8080)
                   ▼
┌───────────────────────────────────────┐
│  backend (Spring Boot 3.3.5 REST API) │  Namespace: food-ordering
│  - GET  /api/menu                     │
│  - POST /api/orders, GET /api/orders  │
│  - GET  /health, /actuator/health     │
│  - GET  /actuator/prometheus          │
└──────────┬───────────────────┬────────┘
           │ JDBC (mysql:3306) │ Scraped every 10s
           ▼                   │
┌────────────────────┐         │
│ mysql:8.0 + PVC    │         │
│ (food DB, 1Gi RWO) │         │
└────────────────────┘         │
                               ▼
┌──────────────────────────────────────────────────────────┐
│ Monitoring Stack (Namespace: monitoring)                 │
│  - Prometheus (:9090 / NodePort :30090)                  │
│    scrapes backend.food-ordering.svc.cluster.local:8080  │
│    and kube-state-metrics.monitoring.svc.cluster.local   │
│  - Grafana (:3000 / NodePort :30300)                     │
│    Dashboard + "High HTTP Response Latency" Alert Rule   │
└──────────────────────────────────────────────────────────┘
```

---

## 6. Project Folder Structure

```text
SSED-ESE-Set-B/
├── frontend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf
│   ├── angular.json
│   ├── package.json
│   └── src/
├── backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/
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
│   │   ├── 00-monitoring-namespace.yaml
│   │   ├── 01-kube-state-metrics.yaml
│   │   ├── 02-prometheus.yaml
│   │   └── 03-grafana.yaml
│   ├── prometheus/
│   │   ├── prometheus.yml
│   │   └── promql-queries.md
│   └── grafana/
│       ├── food-ordering-dashboard.json
│       └── alert-rule.md
├── prometheus/
│   └── prometheus.yml
├── docs/
│   └── screenshots/
├── docker-compose.yml
├── .env.example
├── .gitignore
├── .dockerignore
└── README.md
```

---

## 7. Prerequisites

- Docker Desktop (with Docker Hub login)
- Minikube (`v1.39.0` or compatible) and `kubectl` (`v1.36+`)
- Git
- (Optional for local builds without Docker) Java 17, Maven 3.9+, Node.js 20+, npm

---

## 8. Docker Image Names

- **Frontend Image:** `anweshasinghal/food-ordering-frontend:latest` (73.9 MB disk / 21 MB content)
- **Backend Image:** `anweshasinghal/food-ordering-backend:latest` (319 MB disk / 96.2 MB content)

---

## 9. Docker Build Commands

```bash
# Build Angular + Nginx multi-stage frontend image
docker build -t anweshasinghal/food-ordering-frontend:latest ./frontend

# Build Maven + Eclipse Temurin JRE 17 multi-stage backend image
docker build -t anweshasinghal/food-ordering-backend:latest ./backend
```

---

## 10. Docker Push Commands

```bash
docker login
docker push anweshasinghal/food-ordering-frontend:latest
docker push anweshasinghal/food-ordering-backend:latest
```

---

## 11. Kubernetes Setup

Verify Minikube and default StorageClass (`standard` / `k8s.io/minikube-hostpath`):

```bash
minikube status
kubectl get nodes
kubectl get sc
```

---

## 12. Namespace Creation

```bash
kubectl apply -f k8s/00-namespace.yaml
```

Creates the `food-ordering` namespace.

---

## 13. Deployment Commands

Create a local `.env` file from `.env.example` (never commit `.env` to Git):

```bash
cp .env.example .env
# Edit .env with your chosen local database passwords
```

Apply manifests in dependency order:

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl create secret generic mysql-secret --from-env-file=.env -n food-ordering --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

Verify resources:

```bash
kubectl get all -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
```

---

## 14. Service Information

| Service | Namespace | Type | Port | TargetPort | NodePort / DNS |
|---|---|---|---|---|---|
| `mysql` | `food-ordering` | `ClusterIP` | `3306` | `3306` | `mysql.food-ordering.svc.cluster.local:3306` |
| `backend` | `food-ordering` | `ClusterIP` | `8080` | `8080` | `backend.food-ordering.svc.cluster.local:8080` |
| `frontend` | `food-ordering` | `NodePort` | `80` | `80` | NodePort `30080` |
| `prometheus` | `monitoring` | `NodePort` | `9090` | `9090` | NodePort `30090` |
| `grafana` | `monitoring` | `NodePort` | `3000` | `3000` | NodePort `30300` |
| `kube-state-metrics` | `monitoring` | `ClusterIP` | `8080` | `8080` | `kube-state-metrics.monitoring.svc.cluster.local:8080` |

---

## 15. ConfigMap and Secret Configuration

- **ConfigMap (`k8s/01-configmap.yaml`, `food-config`):** Stores `MYSQL_DATABASE=food`, `DB_HOST=mysql`, `DB_PORT=3306`, `DB_NAME=food`, `SERVER_PORT=8080`, and `SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/food`.
- **Secret (`k8s/02-secret.yaml`, `mysql-secret`):** Committed manifest contains safe placeholder values (`REPLACE_WITH_ROOT_PASSWORD`, `REPLACE_WITH_DB_PASSWORD`). Real credentials are injected locally from the gitignored `.env` file via `kubectl create secret generic mysql-secret --from-env-file=.env -n food-ordering`.

---

## 16. PVC Information

- **PVC Name:** `mysql-pvc`
- **Namespace:** `food-ordering`
- **Access Mode:** `ReadWriteOnce`
- **Storage Request:** `1Gi`
- **StorageClass:** `standard` (`k8s.io/minikube-hostpath`)
- **Status:** `Bound` (mounted at `/var/lib/mysql` in the `mysql` container)

---

## 17. Frontend Access URL

Start port-forwarding (for Docker-driver Minikube on Windows):

```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

- **Frontend Application URL:** http://localhost:8081/
- **NodePort URL (in-cluster/Linux driver):** `http://<minikube-ip>:30080`

---

## 18. Backend API URL

```bash
kubectl port-forward -n food-ordering svc/backend 8082:8080
```

- **Direct Backend URL (port-forward):** http://localhost:8082
- **Via Frontend Nginx Reverse Proxy:** http://localhost:8081/api/

---

## 19. Menu API Testing

```bash
curl http://localhost:8081/api/menu
```

Expected response:
```json
[
  {"id":1,"name":"Margherita Pizza","price":249},
  {"id":2,"name":"Veg Burger","price":129},
  {"id":3,"name":"Pasta Alfredo","price":199}
]
```

---

## 20. Demo Order API Testing

Submit a demo order (matches the Angular frontend payload schema):

```bash
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

Expected response:
```json
{
  "message": "Demo order received",
  "orderId": "FOOD-1797593076214",
  "items": [{"id": 1, "name": "Margherita Pizza", "price": 249}],
  "persisted": true
}
```

Verify MySQL persistence:
```bash
curl http://localhost:8081/api/orders
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -p<MYSQL_PASSWORD> food -e "SELECT * FROM menu_items; SELECT * FROM orders;"
```

---

## 21. Health Endpoint

```bash
curl http://localhost:8082/health
# {"status":"ok","database":"UP"}

curl http://localhost:8082/actuator/health
# {"status":"UP","groups":["liveness","readiness"]}
```

Both `livenessProbe` and `readinessProbe` (as well as `startupProbe`) on the backend Deployment target `/health` on port `8080`.

---

## 22. Prometheus Installation and Configuration

Deploy the monitoring namespace, `kube-state-metrics`, Prometheus, and Grafana:

```bash
kubectl apply -f monitoring/k8s/00-monitoring-namespace.yaml
kubectl apply -f monitoring/k8s/01-kube-state-metrics.yaml
kubectl apply -f monitoring/k8s/02-prometheus.yaml
kubectl apply -f monitoring/k8s/03-grafana.yaml
```

Port-forward Prometheus:
```bash
kubectl port-forward -n monitoring svc/prometheus 9090:9090
```

- **Prometheus URL:** http://localhost:9090
- **Targets Page:** http://localhost:9090/targets
- **Scrape Job:** `food-ordering-spring` scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every `10s` (`UP`).
- Configuration files: [monitoring/prometheus/prometheus.yml](monitoring/prometheus/prometheus.yml) and [prometheus/prometheus.yml](prometheus/prometheus.yml).

---

## 23. Metrics Endpoint

```bash
curl http://localhost:8082/actuator/prometheus
```

In `backend/src/main/resources/application.properties`:
- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true`

This exposes `http_server_requests_seconds_count`, `http_server_requests_seconds_sum`, and `http_server_requests_seconds_bucket` for PromQL rate and percentile queries.

---

## 24. PromQL Queries and Explanations

Full documented queries and observed results are in [monitoring/prometheus/promql-queries.md](monitoring/prometheus/promql-queries.md):

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes total per-second HTTP request rate across all endpoints over a 5-minute sliding window, handling counter resets via `rate()`.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Interpolates the 95th percentile response duration across cumulative histogram buckets; `sum by (le)` aggregates across URI/method/status dimensions while preserving bucket bounds (`le`).

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Filters request counters to HTTP `5xx` status codes (`status=~"5.."`) to track server-side errors per second.

---

## 25. Grafana Setup

Port-forward Grafana:
```bash
kubectl port-forward -n monitoring svc/grafana 3001:3000
```

- **Grafana URL:** http://localhost:3001
- **Default Credentials:** `admin` / `admin` (change on first login in production)
- **Data Source:** `Prometheus` (`http://prometheus.monitoring.svc.cluster.local:9090`, Access: Server/proxy)

---

## 26. Dashboard Description

Dashboard Name: **Food Ordering Application Performance**  
Exported JSON: [monitoring/grafana/food-ordering-dashboard.json](monitoring/grafana/food-ordering-dashboard.json)

| Panel | Title | PromQL Query | Visualization | Unit |
|---|---|---|---|---|
| 1 | HTTP Request Rate | `sum(rate(http_server_requests_seconds_count[5m]))` | Time series | `reqps` |
| 2 | 95th Percentile HTTP Response Latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | Time series | `s` |
| 3 | HTTP 5XX Response Rate | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)` | Time series | `reqps` |
| 4 | Backend Pod Availability / Readiness | `kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"}` | Time series | `short` (`0`–`1`) |

---

## 27. Alert Configuration

Rule Name: **High HTTP Response Latency**  
Documentation: [monitoring/grafana/alert-rule.md](monitoring/grafana/alert-rule.md)

- **Condition:** `$C > 1 && $D > 0.05`
  - `A` / `C`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` (`> 1s`)
  - `B` / `D`: `sum(rate(http_server_requests_seconds_count[5m]))` (`> 0.05 req/s` minimum-traffic guard to avoid false alerts during idle/zero-traffic periods)
- **Evaluation Interval:** `10s`
- **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Verification:** Controlled slow requests (`GET /api/menu?delayMs=2500`) transitioned the rule through `Pending` to `Firing`, after which normal fast requests restored the state to `Normal`.

---

## 28. Screenshot References

All genuine evidence screenshots are stored under [docs/screenshots/](docs/screenshots/):

| File | Evidence |
|---|---|
| [01-docker-frontend-build.png](docs/screenshots/01-docker-frontend-build.png) | Docker multi-stage build for `food-ordering-frontend` |
| [02-docker-backend-build.png](docs/screenshots/02-docker-backend-build.png) | Docker multi-stage build for `food-ordering-backend` |
| [03-dockerhub-images.png](docs/screenshots/03-dockerhub-images.png) | Docker Hub repositories & tags |
| [04-k8s-pods.png](docs/screenshots/04-k8s-pods.png) | Running Kubernetes Pods (`food-ordering` & `monitoring`) |
| [05-k8s-services.png](docs/screenshots/05-k8s-services.png) | Kubernetes Services & Ingress |
| [06-k8s-pvc-bound.png](docs/screenshots/06-k8s-pvc-bound.png) | PersistentVolumeClaim `mysql-pvc` Bound (`1Gi`, `RWO`) |
| [07-frontend-browser.png](docs/screenshots/07-frontend-browser.png) | Campus Eats Angular frontend loaded in browser |
| [08-food-menu-displayed.png](docs/screenshots/08-food-menu-displayed.png) | Food menu & demo order confirmation (`FOOD-1797593378318`) |
| [09-api-menu-response.png](docs/screenshots/09-api-menu-response.png) | `GET /api/menu` JSON response |
| [10-api-order-response.png](docs/screenshots/10-api-order-response.png) | `GET /api/orders` persisted MySQL orders JSON |
| [11-backend-health.png](docs/screenshots/11-backend-health.png) | `GET /health` response (`status: ok, database: UP`) |
| [12-prometheus-metrics-endpoint.png](docs/screenshots/12-prometheus-metrics-endpoint.png) | `GET /actuator/prometheus` live Micrometer metrics |
| [13-prometheus-target-up.png](docs/screenshots/13-prometheus-target-up.png) | Prometheus Targets (`food-ordering-spring` & `kube-state-metrics` UP) |
| [14-promql-request-rate.png](docs/screenshots/14-promql-request-rate.png) | PromQL Query 1 (HTTP Request Rate) |
| [15-promql-p95-latency.png](docs/screenshots/15-promql-p95-latency.png) | PromQL Query 2 (95th Percentile HTTP Latency) |
| [16-promql-5xx-rate.png](docs/screenshots/16-promql-5xx-rate.png) | PromQL Query 3 (HTTP 5xx Rate) |
| [17-grafana-datasource.png](docs/screenshots/17-grafana-datasource.png) | Grafana Prometheus data source connection test |
| [18-grafana-dashboard.png](docs/screenshots/18-grafana-dashboard.png) | Grafana dashboard (`Food Ordering Application Performance`) |
| [19-grafana-alert-rule.png](docs/screenshots/19-grafana-alert-rule.png) | Grafana alert rule configuration (`Pending`) |
| [20-grafana-alert-evaluation.png](docs/screenshots/20-grafana-alert-evaluation.png) | Grafana alert rule evaluation (`Firing`) |

---

## 29. Troubleshooting

1. **Spring Boot / MySQL restarted mid-startup:**
   - Under Minikube resource constraints, initial MySQL data-directory initialization and Spring Boot startup exceeded a 30s `livenessProbe` delay. Adding a `startupProbe` (`failureThreshold: 18`, `periodSeconds: 10`) on both `mysql` and `backend` prevented premature restarts.
2. **Stale hostpath data on PVC recreation:**
   - Minikube's `minikube-hostpath` provisioner reuses `/tmp/hostpath-provisioner/<namespace>/<pvc>` if not cleaned after an interrupted MySQL init. Clearing that path before recreating the MySQL deployment ensured clean database/user creation.
3. **Frontend Nginx upstream DNS:**
   - `frontend/nginx.conf` proxies `/api/` and `/actuator/` to `http://backend:8080`, which resolves via Kubernetes CoreDNS inside the `food-ordering` namespace once `service/backend` is created.

---

## 30. Complete Cleanup Commands

```bash
kubectl delete -f monitoring/k8s/03-grafana.yaml
kubectl delete -f monitoring/k8s/02-prometheus.yaml
kubectl delete -f monitoring/k8s/01-kube-state-metrics.yaml
kubectl delete -f monitoring/k8s/00-monitoring-namespace.yaml

kubectl delete -f k8s/07-ingress.yaml
kubectl delete -f k8s/06-frontend.yaml
kubectl delete -f k8s/05-backend.yaml
kubectl delete -f k8s/04-database.yaml
kubectl delete -f k8s/03-database-pvc.yaml
kubectl delete -f k8s/01-configmap.yaml
kubectl delete secret mysql-secret -n food-ordering
kubectl delete -f k8s/00-namespace.yaml
```
