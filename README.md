# SSED ESE Set-B — Online Food Ordering System (Kubernetes Deployment & Monitoring)

## Student Details

| Field | Details |
|---|---|
| **Full Name** | Sunny Kumar |
| **University Roll Number** | 202401100400195 |
| **Branch** | CSE (AI & ML) |
| **GitHub Username** | Sunny6ara |
| **Docker Hub Username** | sunny7ai |
| **Forked Repository** | https://github.com/Sunny6ara/SSED-ESE-Set-B |
| **Official Instructor Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Course / Exam** | SSED ESE Set-B (AI316B) |

---

## Project Overview

This project implements the complete containerization, Kubernetes deployment, performance monitoring, dashboarding, and alerting for the supplied **Online Food Ordering System** (`Campus Eats`).

### Application Architecture

```text
Browser (http://localhost:8081)
   │
   ▼
[Frontend Service: NodePort 30080 -> 80]
   │  (Angular 18 SPA served by Nginx 1.27 Alpine)
   │  Proxies /api/*, /actuator/*, /health ──► http://backend:8080
   ▼
[Backend Service: ClusterIP 8080]
   │  (Spring Boot 3.3.5, Java 17, Actuator + Micrometer Prometheus)
   │  JDBC over Kubernetes Service DNS (mysql:3306)
   ▼
[MySQL Service: ClusterIP 3306]
   │  (MySQL 8.0)
   ▼
[PersistentVolumeClaim: mysql-pvc (1Gi, ReadWriteOnce, StorageClass: standard)]

Monitoring Namespace (`monitoring`):
  Prometheus (v2.55.1) ──scrapes──► http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
  Grafana (v11.3.0)    ──queries──► http://prometheus.monitoring.svc.cluster.local:9090
```

### Technology Stack

- **Frontend:** Angular 18 (`@angular/core ^18.2.0`), Nginx `1.27-alpine`
- **Backend:** Java 17, Spring Boot `3.3.5`, Spring Boot Actuator, Micrometer Prometheus Registry
- **Database:** MySQL `8.0` with Kubernetes PersistentVolumeClaim
- **Containerization:** Docker Multi-stage builds, Docker Hub (`sunny7ai`)
- **Orchestration:** Kubernetes (Minikube `ssed-setb`, Kubernetes `v1.37.0`)
- **Monitoring & Alerting:** Prometheus `v2.55.1`, Grafana `11.3.0`

---

## Repository Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── src/main/java/edu/lab/food/
│   │   ├── FoodApiApplication.java
│   │   └── MenuController.java
│   ├── src/main/resources/application.properties
│   ├── Dockerfile
│   ├── .dockerignore
│   └── pom.xml
├── frontend/
│   ├── src/
│   ├── angular.json
│   ├── nginx.conf
│   ├── package.json
│   ├── Dockerfile
│   └── .dockerignore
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
│       └── 02-grafana.yaml
├── prometheus/
│   └── prometheus.yml
├── grafana/
│   ├── food-ordering-dashboard.json
│   └── p95-latency-alert.json
├── evidence/
│   └── ... (screenshots and command verification outputs)
├── docker-compose.yml
├── .env.example
├── .gitignore
└── README.md
```

---

## Question 1 — Containerization and Kubernetes Deployment (50 Marks)

### 1. Docker Containerization

- **Frontend (`frontend/Dockerfile`)**: Multi-stage build using `node:20-alpine` to compile the Angular 18 production bundle (`/app/dist/food-ui/browser`) and `nginx:1.27-alpine` to serve static files and reverse-proxy `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
- **Backend (`backend/Dockerfile`)**: Multi-stage build using `maven:3.9.9-eclipse-temurin-17-alpine` to build the Spring Boot JAR and `eclipse-temurin:17-jre-alpine` running as a non-root user (`appuser`).
- **Metrics Histogram Support (`backend/src/main/resources/application.properties`)**: Enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so Micrometer exports `http_server_requests_seconds_bucket` for P95 latency queries.

#### Build & Push Commands

```powershell
# Build images
docker build -t sunny7ai/food-ordering-frontend:1.0.0 -t sunny7ai/food-ordering-frontend:latest ./frontend
docker build -t sunny7ai/food-ordering-backend:1.0.0 -t sunny7ai/food-ordering-backend:latest ./backend

# Push to Docker Hub
docker push sunny7ai/food-ordering-frontend:1.0.0
docker push sunny7ai/food-ordering-frontend:latest
docker push sunny7ai/food-ordering-backend:1.0.0
docker push sunny7ai/food-ordering-backend:latest
```

#### Docker Hub Images

| Component | Image & Tag | Docker Hub URL |
|---|---|---|
| Frontend | `sunny7ai/food-ordering-frontend:1.0.0` (`latest`) | https://hub.docker.com/r/sunny7ai/food-ordering-frontend |
| Backend | `sunny7ai/food-ordering-backend:1.0.0` (`latest`) | https://hub.docker.com/r/sunny7ai/food-ordering-backend |

### 2. Kubernetes Deployment (`food-ordering` Namespace)

#### Manifests Overview

| File | Resource(s) | Purpose |
|---|---|---|
| `k8s/00-namespace.yaml` | Namespace `food-ordering` | Isolates application resources |
| `k8s/01-configmap.yaml` | ConfigMap `food-ordering-config` | Non-sensitive DB host (`mysql`), port (`3306`), DB name (`food`), `SERVER_PORT` (`8080`), `SPRING_DATASOURCE_URL` |
| `k8s/02-secret.yaml` | Secret `food-ordering-secret` | Demo MySQL credentials (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`) |
| `k8s/03-database-pvc.yaml` | PVC `mysql-pvc` | `1Gi` `ReadWriteOnce` using cluster default StorageClass (`standard`) |
| `k8s/04-database.yaml` | Deployment & ClusterIP Service `mysql` | MySQL 8.0 mounted at `/var/lib/mysql` with `mysqladmin ping` probes |
| `k8s/05-backend.yaml` | Deployment & ClusterIP Service `backend` | Spring Boot API with `wait-for-mysql` initContainer, resource requests/limits, `/health` liveness & readiness probes |
| `k8s/06-frontend.yaml` | Deployment & NodePort Service `frontend` | Angular/Nginx UI exposed on NodePort `30080` with resource requests/limits |
| `k8s/07-ingress.yaml` | Ingress `food-ordering-ingress` | Optional Ingress rule for `food-ordering.local` |

#### Resource Requests, Limits, and Probes

| Container | CPU Request / Limit | Memory Request / Limit | Liveness Probe | Readiness Probe |
|---|---|---|---|---|
| `frontend` | `50m` / `200m` | `64Mi` / `128Mi` | `HTTP GET / :80` | `HTTP GET / :80` |
| `backend` | `200m` / `800m` | `256Mi` / `512Mi` | `HTTP GET /health :8080` (`initialDelaySeconds: 75`) | `HTTP GET /health :8080` (`initialDelaySeconds: 30`) |
| `mysql` | `100m` / `500m` | `256Mi` / `512Mi` | `mysqladmin ping` | `mysqladmin ping` |

#### Deployment Commands

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml

# Expose locally on Windows
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

### 3. Application Access & Functional Verification

- **Application URL:** http://localhost:8081
- **Endpoints Verified:**
  - `GET /api/menu` → Returns 3 menu items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`)
  - `POST /api/orders` → Accepts `{"items":[...]}`, returns `{"message":"Demo order received","orderId":"FOOD-..."}`
  - `GET /health` → Returns `{"status":"ok"}`
  - `GET /actuator/prometheus` → Returns Micrometer/Prometheus metrics including `http_server_requests_seconds_bucket`
- **MySQL Persistence Verified:** Created test table `food.persistence_test`, deleted the `mysql` Pod (`kubectl delete pod`), waited for replacement Pod to become Ready, and verified row `(1, 'pvc-verified')` persisted on `mysql-pvc`.

---

## Question 2 — Performance Monitoring, Dashboarding and Alerting (50 Marks)

### 1. Prometheus Configuration & Scraping

- **Manifests:** `k8s/monitoring/00-namespace.yaml`, `k8s/monitoring/01-prometheus.yaml`
- **Config File:** `prometheus/prometheus.yml`
- **Scrape Target:** `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (Job: `food-ordering-spring`, Scrape Interval: `15s`)
- **Prometheus URL:** http://localhost:9090 (via `kubectl port-forward -n monitoring svc/prometheus 9090:9090`)

```powershell
kubectl apply -f k8s/monitoring/00-namespace.yaml
kubectl apply -f k8s/monitoring/01-prometheus.yaml
kubectl apply -f k8s/monitoring/02-grafana.yaml
```

### 2. Required PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   *Explanation:* Measures the average number of HTTP requests per second handled by the backend over the previous 5 minutes. Observed live value during traffic test: `~0.32–0.42 req/s`.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   *Explanation:* Estimates the response latency (in seconds) below which 95% of HTTP requests complete, computed from Micrometer histogram buckets. Observed live value: `~0.072–0.079 s` (~72–79 ms).

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   *Explanation:* Measures server-side HTTP 5xx error responses per second. When no 5xx responses have occurred, Prometheus returns an empty vector; in the Grafana dashboard we use `... or vector(0)` so the panel renders `0` cleanly without fabricating error metrics.

### 3. Grafana Dashboard

- **Grafana URL:** http://localhost:3000 (`admin` / `admin`)
- **Prometheus Data Source:** Provisioned at `http://prometheus.monitoring.svc.cluster.local:9090` (`uid: prometheus`), verified `OK`.
- **Dashboard Title:** `Food Ordering Application Performance`
- **Exported JSON:** [grafana/food-ordering-dashboard.json](grafana/food-ordering-dashboard.json)
- **Panels:**
  1. **HTTP Request Rate** (Time series, unit: `reqps`)
  2. **95th Percentile HTTP Response Latency** (Time series, unit: `s`)
  3. **HTTP 5xx Response Rate** (Time series, unit: `reqps`, zero-fallback `or vector(0)`)
  4. **Backend Scrape Availability (Prometheus up)** (Stat panel using `up{job="food-ordering-spring"}`). *Note:* `kube-state-metrics` was not deployed in this lightweight Minikube cluster; per Examiner Note 4, scrape availability is shown instead without mislabeling it as Kubernetes Pod readiness.

### 4. Grafana Alert Rule & Controlled Demonstration

- **Alert Rule Name:** `Food Ordering High P95 HTTP Response Latency`
- **Exported Configuration:** [grafana/p95-latency-alert.json](grafana/p95-latency-alert.json)
- **Evaluation Interval:** `30s`
- **Pending Duration (`for`):** `2m` (2 consecutive minutes)
- **Condition (`C`):** `$A > 1 && $B > 0.05`
  - **Query A (P95 Latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) > 1` (1 second)
  - **Query B (Minimum-Traffic Guard):** `sum(rate(http_server_requests_seconds_count[5m])) > 0.05` (at least 0.05 req/s = 3 req/min, preventing false alerts during idle/zero-traffic periods)
- **Controlled Demonstration:**
  1. Normal evaluation confirmed `state: "Normal"` with live P95 latency `0.0689s` and request rate `0.3139 req/s` (`evidence/21-grafana-alert-evaluation.txt`).
  2. Temporarily lowered threshold to `0.01s` (`for: 0s`) against live traffic; after 35s evaluation, the rule transitioned to `firing: 1` (`evidence/22-alert-demonstration.txt`).
  3. Restored the final rule to `> 1s` for `2m` (`evidence/20-grafana-alert-configuration.txt`).

---

## Evidence Screenshots

| Evidence | Screenshot |
|---|---|
| Online Food Ordering Frontend (`http://localhost:8081`) | ![Frontend Menu](evidence/09-food-ordering-frontend.png) |
| Demo Order Confirmation (`POST /api/orders`) | ![Demo Order Success](evidence/11-demo-order-success.png) |
| Prometheus Target `food-ordering-spring` UP | ![Prometheus Target UP](evidence/14-prometheus-target-up.png) |
| PromQL Query 1 — HTTP Request Rate | ![PromQL Request Rate](evidence/15-promql-request-rate.png) |
| PromQL Query 2 — P95 HTTP Response Latency | ![PromQL P95 Latency](evidence/16-promql-p95-latency.png) |
| PromQL Query 3 — HTTP 5xx Response Rate | ![PromQL 5xx Rate](evidence/17-promql-5xx-rate.png) |
| Grafana Dashboard — Food Ordering Application Performance | ![Grafana Dashboard](evidence/19-grafana-dashboard.png) |
| Grafana Alert Rule — Food Ordering High P95 HTTP Response Latency | ![Grafana Alert Rule](evidence/20-grafana-alert-configuration.png) |

---

## Troubleshooting & Limitations

1. **Docker Hub Anonymous Pull Rate Limit (`429 Too Many Requests` in Minikube):** Minikube's containerd hit Docker Hub's anonymous rate limit when pulling images. Resolved by pulling/building on authenticated host Docker (`sunny7ai`) and loading images into Minikube via `minikube -p ssed-setb image load`.
2. **Backend Liveness Probe Startup Timeout:** On a 2-CPU Minikube node, Spring Boot took ~58s to start, causing the initial `initialDelaySeconds: 30` liveness probe to restart the pod. Resolved by tuning `livenessProbe.initialDelaySeconds: 75` and `readinessProbe.initialDelaySeconds: 30` in `k8s/05-backend.yaml`.
3. **Limitation (`kube-state-metrics`):** `kube-state-metrics` was omitted to keep cluster memory footprint within 2.2 GB; backend scrape availability (`up{job="food-ordering-spring"}`) is monitored in Panel 4 per Examiner Note 4.

---

## Requirement Checklist

- [x] Q1: Multi-stage Angular & Spring Boot Dockerfiles (`frontend/Dockerfile`, `backend/Dockerfile`)
- [x] Q1: Images built, tagged, and pushed to Docker Hub (`sunny7ai/food-ordering-frontend:1.0.0`, `sunny7ai/food-ordering-backend:1.0.0`)
- [x] Q1: Namespace `food-ordering`, Deployments, ClusterIP Services, NodePort Service, Ingress manifest
- [x] Q1: ConfigMap, Secret, MySQL PVC (`Bound`), resource requests/limits, `/health` liveness & readiness probes
- [x] Q1: End-to-end verification of frontend UI, `/api/menu`, `/api/orders`, `/health`, and MySQL persistence
- [x] Q2: Spring Boot Actuator + Micrometer Prometheus + HTTP histogram buckets enabled
- [x] Q2: Prometheus scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`UP`)
- [x] Q2: All 3 PromQL queries executed and documented
- [x] Q2: Grafana dashboard `Food Ordering Application Performance` created, verified, and exported to JSON
- [x] Q2: Grafana alert `Food Ordering High P95 HTTP Response Latency` (`> 1s`, `for: 2m`, `30s` eval, minimum-traffic guard `> 0.05 req/s`) configured, demonstrated, and restored
