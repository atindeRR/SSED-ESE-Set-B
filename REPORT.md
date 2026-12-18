# SSED (AI316B) — SET B ESE Project Report
## Deployment and Monitoring of an Online Food Ordering System in Kubernetes

| Field | Details |
|---|---|
| **Student Name** | Sudhanshu Singh |
| **University Roll Number** | `202401100400192` |
| **Section** | `AIML-3C` |
| **Course / Subject** | SSED (`AI316B`) — SET B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Forked Repository** | https://github.com/Sudhanshu-Singh-K/-192_Sudhanshu_Singh_SSED_ESE_AIML_3C |
| **Pull Request URL** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/84 |
| **PR Title** | `SSED ESE Set B - Sudhanshu Singh(202401100400192)` |
| **Docker Hub — Backend** | https://hub.docker.com/r/sudhanshu2428/food-ordering-backend (`sudhanshu2428/food-ordering-backend:1.0`) |
| **Docker Hub — Frontend** | https://hub.docker.com/r/sudhanshu2428/food-ordering-frontend (`sudhanshu2428/food-ordering-frontend:1.0`) |

---

## 1. System & Kubernetes Architecture

The Online Food Ordering System ("Campus Eats") runs across two Kubernetes namespaces on Docker Desktop Kubernetes (`v1.36.1`):

- **`food-ordering` Namespace:** Angular 18 SPA served by Nginx (`NodePort 30080`), Java 17 Spring Boot `3.3.5` REST API (`ClusterIP :8080`), and MySQL `8.0` (`ClusterIP :3306`) backed by a `1Gi` dynamically provisioned `PersistentVolumeClaim` (`standard` / `rancher.io/local-path`).
- **`monitoring` Namespace:** Prometheus (`v2.54.1`, `NodePort 30090`), `kube-state-metrics` (`v2.13.0`, `ClusterIP :8080`), and Grafana (`11.2.2`, `NodePort 30300`).

```mermaid
flowchart LR
    User["User Browser / Port-Forward"] -->|"http://localhost:4200 (NodePort 30080)"| FE["Angular + Nginx Pod (frontend:80)"]
    FE -->|"/api/* & /actuator/* reverse proxy"| BE["Spring Boot 3.3.5 Pod (backend:8080)"]
    BE -->|"JDBC via Service DNS (mysql.food-ordering.svc.cluster.local:3306)"| DB["MySQL 8.0 Pod (mysql:3306)"]
    DB --- PVC["PersistentVolumeClaim (mysql-pvc 1Gi)"]

    Prom["Prometheus Pod (monitoring:9090)"] -->|"Scrape /actuator/prometheus (15s)"| BE
    Prom -->|"Scrape /metrics (15s)"| KSM["kube-state-metrics Pod (monitoring:8080)"]
    Graf["Grafana Pod (monitoring:3000)"] -->|"PromQL & Alert Evaluation (30s)"| Prom
```

---

## 2. Repository & Kubernetes File Structure

```text
-192_Sudhanshu_Singh_SSED_ESE_AIML_3C/
├── .env.example
├── README.md
├── REPORT.md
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
│   ├── angular.json
│   ├── nginx.conf
│   ├── package.json
│   └── src/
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
├── monitoring/
│   ├── grafana-alert-rule.json
│   └── grafana-dashboard.json
├── prometheus/
│   └── prometheus.yml
└── screenshots/
    ├── actuator-prometheus.png
    ├── prometheus-targets.png
    └── Screenshot 2026-12-18 *.png
```

| Component | Repository Path | Purpose |
|---|---|---|
| Backend Multi-Stage Dockerfile | [`backend/Dockerfile`](backend/Dockerfile) | Maven 3.9 + Temurin 17 build → non-root JRE 17 Alpine runtime |
| Frontend Multi-Stage Dockerfile | [`frontend/Dockerfile`](frontend/Dockerfile) | Node 20 Alpine Angular build → Nginx 1.27 Alpine runtime |
| Backend Configuration | [`backend/src/main/resources/application.properties`](backend/src/main/resources/application.properties) | Env-var JDBC connection, Actuator probes, Prometheus histograms |
| Backend REST Controller | [`backend/src/main/java/edu/lab/food/MenuController.java`](backend/src/main/java/edu/lab/food/MenuController.java) | `/api/menu`, `/api/orders`, `/health`, plus optional `delayMs` / `fail` test params |
| Frontend Nginx Config | [`frontend/nginx.conf`](frontend/nginx.conf) | SPA fallback + reverse proxy `/api/` and `/actuator/` to `backend:8080` |
| Kubernetes App Manifests | [`k8s/`](k8s) | Namespace, ConfigMap, Secret, PVC, MySQL, Backend, Frontend, Ingress |
| Kubernetes Monitoring Manifests | [`k8s/monitoring/`](k8s/monitoring) | `monitoring` namespace, `kube-state-metrics`, Prometheus, Grafana |
| Prometheus Scrape Config | [`prometheus/prometheus.yml`](prometheus/prometheus.yml) | Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` |
| Grafana Dashboard Export | [`monitoring/grafana-dashboard.json`](monitoring/grafana-dashboard.json) | `Food Ordering Application Performance` 4-panel dashboard JSON |
| Grafana Alert Rule Export | [`monitoring/grafana-alert-rule.json`](monitoring/grafana-alert-rule.json) | `High 95th Percentile API Latency (>1s)` rule JSON |

---

## 3. Question 1 — Containerization and Kubernetes Deployment (50 Marks)

### Part A — Docker Containerization (10 Marks)
1. **Multi-Stage Dockerfiles:**
   - Backend (`backend/Dockerfile`): Uses `maven:3.9.9-eclipse-temurin-17-alpine` to build the fat JAR and copies it into `eclipse-temurin:17-jre-alpine` running as non-root `appuser`.
   - Frontend (`frontend/Dockerfile`): Uses `node:20-alpine` to compile `ng build --configuration production` (`/app/dist/food-ui/browser`) and serves static files via `nginx:1.27-alpine`.
2. **Environment-Variable DB Configuration:** `DB_HOST`, `DB_PORT`, `DB_NAME`, `APP_PORT`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` are injected from Kubernetes ConfigMap and Secret.
3. **Build & Push to Docker Hub:**
   - `sudhanshu2428/food-ordering-backend:1.0`
   - `sudhanshu2428/food-ordering-frontend:1.0`

![Docker Hub Frontend](screenshots/Screenshot%202026-12-18%20142937.png)

![Docker Hub Backend](screenshots/Screenshot%202026-12-18%20143015.png)

### Part B — Kubernetes Deployment & Connectivity (40 Marks)
- **Namespace:** `food-ordering`
- **ConfigMap (`food-ordering-config`):** Sets `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `DB_NAME=food`, `APP_PORT=8080`.
- **Secret (`mysql-secret`):** Stores MySQL root/user credentials and datasource username/password.
- **Storage (`mysql-pvc`):** `1Gi` `ReadWriteOnce` PVC on `standard` StorageClass, `Bound`.
- **Resource Limits & Probes:** Backend (`100m`/`256Mi` req, `500m`/`512Mi` limit) with `/health` liveness and readiness probes; Frontend (`50m`/`64Mi` req, `250m`/`128Mi` limit).
- **Networking:** ClusterIP Services for `mysql:3306` and `backend:8080`; NodePort `30080` for `frontend:80` + `07-ingress.yaml` Ingress manifest.

![Kubernetes Resources in food-ordering](screenshots/Screenshot%202026-12-18%20143101.png)

- **Menu & Demo Order Verification:** `GET /api/menu` returned 3 menu items and `POST /api/orders` returned `Demo order received — FOOD-1797584518147` on `http://localhost:4200`.

![Campus Eats Demo Order](screenshots/Screenshot%202026-12-18%20143202.png)

---

## 4. Question 2 — Performance Monitoring, Dashboarding and Alerting (50 Marks)

### Part A — Application Metrics & Prometheus (20 Marks)
- Spring Boot Actuator + Micrometer Prometheus registry expose `/actuator/prometheus` with histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).

![Spring Boot /actuator/prometheus](screenshots/actuator-prometheus.png)

- Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`food-ordering-spring`) and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (`kube-state-metrics`), both **UP**.

![Prometheus Targets UP](screenshots/prometheus-targets.png)

#### PromQL Queries & Explanations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second HTTP request rate across all endpoints and status codes over a 5-minute window (`0.3721`–`0.4656` req/s observed).

   ![PromQL Query 1 Table](screenshots/Screenshot%202026-12-18%20144414.png)
   ![PromQL Query 1 Graph](screenshots/Screenshot%202026-12-18%20144620.png)

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Aggregates histogram buckets (`le`) over 5 minutes and interpolates the 95th percentile latency in seconds (`~0.012s` normal; `~1.70s` during the controlled latency spike).

   ![PromQL Query 2 Table](screenshots/Screenshot%202026-12-18%20144444.png)
   ![PromQL Query 2 Graph](screenshots/Screenshot%202026-12-18%20144542.png)

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures per-second HTTP `5xx` server error rate (`0` normally; `0.0072` req/s during `?fail=true` test).

   ![PromQL Query 3 Table](screenshots/Screenshot%202026-12-18%20144511.png)
   ![PromQL Query 3 Graph](screenshots/Screenshot%202026-12-18%20144533.png)

### Part B — Grafana Dashboard (15 Marks)
Dashboard **Food Ordering Application Performance** ([`monitoring/grafana-dashboard.json`](monitoring/grafana-dashboard.json)) includes HTTP Request Rate, 95th Percentile Latency (with 1s threshold line), HTTP 5xx Rate, and Backend Pod Readiness (`Ready (1)` via `kube-state-metrics`).

![Grafana Dashboard](screenshots/Screenshot%202026-12-18%20144741.png)

### Part C — Grafana Alert Rule (10 Marks)
Rule **High 95th Percentile API Latency (>1s)** ([`monitoring/grafana-alert-rule.json`](monitoring/grafana-alert-rule.json)) evaluates every `30s` with `for: 2m`, guarded by `sum(rate(http_server_requests_seconds_count[5m])) > 0.05` and `noDataState: OK` to avoid false alerts at zero/low traffic. Verified transitioning `pending` → `firing` under controlled `1500ms` latency (`?delayMs=1500`).

![Grafana Alert Rule](screenshots/Screenshot%202026-12-18%20144839.png)
