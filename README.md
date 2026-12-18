# Online Food Ordering System — Kubernetes Deployment & Monitoring (SSED ESE Set B)

**Student:** Siddhant Tiwari

**Roll Number:** AIMLC 202401100400185

**Fork Repository:** https://github.com/siddhanttiwari19/SSED-ESE-Set-B

**Upstream Repository:** https://github.com/atindeRR/SSED-ESE-Set-B

---

## 1. Assignment Overview

This project implements **SSED (AI316B) ESE Set B**:

- **Q1 (Containerization & Kubernetes Deployment):** Multi-stage Docker builds for the Angular 18 frontend and Spring Boot 3.3.5 backend, deployed in the `food-ordering` Kubernetes namespace alongside MySQL 8.0 with persistent storage (`PersistentVolumeClaim`), `ConfigMap`, `Secret`, health probes, resource requests/limits, NGINX reverse proxy, and `NodePort` / `Ingress` exposure.
- **Q2 (Performance Monitoring, Dashboarding & Alerting):** Spring Boot Actuator + Micrometer Prometheus metrics (`/actuator/prometheus`), Prometheus scraping of the backend Kubernetes Service, PromQL queries for traffic/latency/errors, an importable **Food Ordering Application Performance** Grafana dashboard, and a Grafana high-latency alert (`p95 > 1s` for `2m` with minimum-traffic guard).

---

## 2. Architecture

```text
User Browser
   │
   ▼  (NodePort :30081 or Ingress /)
┌──────────────────────────────────────┐
│ Frontend Pod (NGINX + Angular 18)    │
│ - Static SPA: /usr/share/nginx/html  │
│ - Reverse proxy: /api/*, /actuator/* │
└──────────────────┬───────────────────┘
                   │ http://backend:8080 (ClusterIP Service DNS)
                   ▼
┌──────────────────────────────────────┐       ┌───────────────────────────┐
│ Backend Pod (Spring Boot 3.3.5)      │──────▶│ MySQL 8.0 Pod + Service   │
│ - GET  /api/menu                     │ :3306 │ - PVC: mysql-pvc (1Gi RWO)│
│ - POST /api/orders                   │       └───────────────────────────┘
│ - GET  /health                       │
│ - GET  /actuator/prometheus          │
└──────────────────▲───────────────────┘
                   │ scrapes backend.food-ordering.svc.cluster.local:8080
┌──────────────────┴───────────────────┐       ┌───────────────────────────┐
│ Prometheus Pod (:9090 / :30091)      │◀──────│ Grafana Pod (:3000/:30301)│
└──────────────────────────────────────┘       │ - Dashboard + Alert Rule  │
                                               └───────────────────────────┘
```

### Frontend-to-Backend Communication Design

Browsers cannot resolve cluster-internal Kubernetes DNS names such as `backend.food-ordering.svc.cluster.local`. Therefore:
- Angular (`frontend/src/main.ts`) issues relative HTTP requests to `/api/menu` and `/api/orders`.
- NGINX (`frontend/nginx.conf`) serves the Angular bundle and reverse-proxies `/api/`, `/actuator/`, and `/health` internally to `http://backend:8080` inside the `food-ordering` namespace.

---

## 3. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Angular 18.2 (`@angular-devkit/build-angular:application`), NGINX 1.27 Alpine |
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring JDBC, Spring Boot Actuator, Micrometer Prometheus Registry |
| Database | MySQL 8.0 (`mysql-connector-j`) |
| Containers | Docker (multi-stage builds) |
| Orchestration | Kubernetes (`food-ordering` namespace, Docker Desktop / Minikube / Kind) |
| Monitoring | Prometheus v2.54.1, Grafana 11.2.2 |

---

## 4. Repository Structure

```text
.
├── backend/
│   ├── Dockerfile                          # Multi-stage Maven + Temurin JRE 17 build
│   ├── pom.xml                             # Spring Boot 3.3.5 + Actuator + Micrometer Prometheus
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java     # Spring Boot entrypoint
│       │   └── MenuController.java         # /api/menu, /api/orders, /api/health, /health
│       └── resources/application.properties
├── frontend/
│   ├── Dockerfile                          # Multi-stage Node 20 + NGINX 1.27 Alpine build
│   ├── angular.json                        # Output path dist/food-ui (browser bundle in dist/food-ui/browser)
│   ├── nginx.conf                          # SPA routing + reverse proxy to backend:8080
│   ├── package.json
│   ├── package-lock.json
│   └── src/main.ts                         # Standalone Angular app calling /api/menu & /api/orders
├── k8s/
│   ├── 00-namespace.yaml                   # Namespace: food-ordering
│   ├── 01-configmap.yaml                   # Non-sensitive DB and server settings
│   ├── 02-secret.yaml                      # Example MySQL Secret (replace placeholders for prod)
│   ├── 03-database-pvc.yaml                # 1Gi ReadWriteOnce PVC for MySQL
│   ├── 04-database.yaml                    # MySQL Deployment + ClusterIP Service
│   ├── 05-backend.yaml                     # Backend Deployment + ClusterIP Service + probes
│   ├── 06-frontend.yaml                    # Frontend Deployment + NodePort Service (30081)
│   ├── 07-ingress.yaml                     # Optional NGINX Ingress
│   └── monitoring/
│       ├── 01-prometheus.yaml              # Prometheus ConfigMap + Deployment + NodePort (30091)
│       └── 02-grafana.yaml                 # Grafana Deployment + NodePort (30301)
├── prometheus/
│   └── prometheus.yml                      # Scrape config for backend.food-ordering.svc.cluster.local:8080
├── grafana/
│   ├── alerts/high-latency-alert.yaml      # Grafana Unified Alerting rule (p95 > 1s for 2m)
│   ├── dashboards/food-ordering-performance.json
│   └── provisioning/
│       ├── datasources/prometheus.yaml
│       └── dashboards/dashboards.yaml
├── scripts/
│   ├── deploy-monitoring.ps1 / .sh         # Creates Grafana ConfigMaps and deploys monitoring stack
│   └── set-image.ps1 / .sh                 # Updates DOCKERHUB_USERNAME and tag in k8s manifests
├── docs/
│   ├── EVIDENCE_CHECKLIST.md               # Manual screenshot & evidence capture checklist
│   └── screenshots/                        # Directory for deployment & monitoring screenshots
├── docker-compose.yml                      # Local Compose stack for quick testing
├── .env.example                            # Example database environment variables
└── README.md
```

---

## 5. Prerequisites

- Docker Desktop (with Kubernetes enabled) or Minikube / Kind
- `kubectl` CLI
- Node.js 20+ and npm (optional for local frontend builds outside Docker)
- Java 17 and Maven 3.9+ (optional for local backend builds outside Docker)
- Docker Hub account (set `DOCKERHUB_USERNAME`)

---

## 6. Local Application Setup

### Backend Setup

Environment variables supported by `backend/src/main/resources/application.properties`:

- `SERVER_PORT` (default `8080`)
- `MYSQL_HOST` (default `mysql`)
- `MYSQL_PORT` (default `3306`)
- `MYSQL_DATABASE` (default `food`)
- `SPRING_DATASOURCE_URL` (default `jdbc:mysql://${MYSQL_HOST:mysql}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:food}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `SPRING_DATASOURCE_USERNAME` / `MYSQL_USER` (default `food`)
- `SPRING_DATASOURCE_PASSWORD` / `MYSQL_PASSWORD` (default `change-me`)

### Frontend Setup

```bash
cd frontend
npm ci
npm run build -- --configuration production
```

With Angular 18's `@angular-devkit/build-angular:application` builder and `outputPath: "dist/food-ui"`, the compiled static files are emitted to `frontend/dist/food-ui/browser`.

---

## 7. Docker Build, Tag & Push

Set your Docker Hub username and version tag:

```bash
export DOCKERHUB_USERNAME=siddhanttiwari19
export IMAGE_TAG=1.0.0
```

PowerShell:
```powershell
$env:DOCKERHUB_USERNAME = "siddhanttiwari19"
$env:IMAGE_TAG = "1.0.0"
```

### Build Images

```bash
docker build -t ${DOCKERHUB_USERNAME}/food-ordering-backend:${IMAGE_TAG} ./backend
docker build -t ${DOCKERHUB_USERNAME}/food-ordering-frontend:${IMAGE_TAG} ./frontend
```

### Image Names

- Backend: `<DOCKERHUB_USERNAME>/food-ordering-backend:1.0.0` (e.g., `siddhanttiwari19/food-ordering-backend:1.0.0`)
- Frontend: `<DOCKERHUB_USERNAME>/food-ordering-frontend:1.0.0` (e.g., `siddhanttiwari19/food-ordering-frontend:1.0.0`)

### Push Images to Docker Hub

```bash
docker login
docker push ${DOCKERHUB_USERNAME}/food-ordering-backend:${IMAGE_TAG}
docker push ${DOCKERHUB_USERNAME}/food-ordering-frontend:${IMAGE_TAG}
```

If using a different `DOCKERHUB_USERNAME`, update the manifests before deploying:

```bash
./scripts/set-image.sh "$DOCKERHUB_USERNAME" "$IMAGE_TAG"
```
(Or on Windows PowerShell: `.\scripts\set-image.ps1 -DockerHubUsername $env:DOCKERHUB_USERNAME -Tag $env:IMAGE_TAG`)

---

## 8. Kubernetes Deployment (`food-ordering` Namespace)

### Secret Setup

`k8s/02-secret.yaml` contains example placeholders (`change-me`, `change-root-me`). Do **not** commit real passwords. For shared or production environments, create the Secret imperatively instead:

```bash
kubectl create namespace food-ordering --dry-run=client -o yaml | kubectl apply -f -
kubectl create secret generic food-ordering-secret -n food-ordering \
  --from-literal=MYSQL_USER=food \
  --from-literal=MYSQL_PASSWORD='<replace-with-strong-password>' \
  --from-literal=MYSQL_ROOT_PASSWORD='<replace-with-strong-root-password>'
```

### Deploy Application Resources

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
# Optional if NGINX Ingress Controller is installed:
kubectl apply -f k8s/07-ingress.yaml
```

### Resource Summary

| Resource | Name | Details |
|---|---|---|
| Namespace | `food-ordering` | Isolates all application and monitoring resources |
| ConfigMap | `food-ordering-config` | `MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL` |
| Secret | `food-ordering-secret` | `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` |
| PVC | `mysql-pvc` | `ReadWriteOnce`, `1Gi` using the cluster's default `StorageClass` |
| Services | `mysql` (`ClusterIP:3306`), `backend` (`ClusterIP:8080`), `frontend` (`NodePort:30081`) | Internal DNS + external NodePort access |
| Probes | Backend `/health`, MySQL `mysqladmin ping`, Frontend `/` | Liveness and readiness probes configured |
| Resources | CPU & memory requests/limits | Configured on `mysql`, `backend`, `frontend`, `prometheus`, `grafana` |

### Rollout & Status Verification

```bash
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
kubectl get pods,svc,pvc -n food-ordering
```

---

## 9. Accessing & Verifying the Application

### Frontend Access URL

- **Docker Desktop / Kind with NodePort:** `http://localhost:30081`
- **Minikube:**
  ```bash
  minikube service frontend -n food-ordering --url
  ```
- **Port-forward fallback:**
  ```bash
  kubectl port-forward svc/frontend -n food-ordering 8081:80
  # Open http://localhost:8081
  ```

### Backend Functional Verification

Through the frontend NGINX proxy (or `kubectl port-forward svc/backend -n food-ordering 8080:8080`):

```bash
# Health check
curl http://localhost:30081/health

# Menu retrieval
curl http://localhost:30081/api/menu

# Demo order submission
curl -X POST http://localhost:30081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Prometheus metrics endpoint
curl http://localhost:30081/actuator/prometheus | head -n 30
```

---

## 10. Prometheus Monitoring

### Setup

`backend/pom.xml` includes `spring-boot-starter-actuator` and `micrometer-registry-prometheus`.

`backend/src/main/resources/application.properties` enables `/actuator/prometheus` and histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) so `http_server_requests_seconds_bucket` is published for latency quantiles.

`prometheus/prometheus.yml` scrapes the backend via Kubernetes Service DNS:

```yaml
- job_name: food-ordering-spring
  metrics_path: /actuator/prometheus
  scrape_interval: 15s
  static_configs:
    - targets:
        - backend.food-ordering.svc.cluster.local:8080
```

Deploy Prometheus & Grafana using the helper script:

```bash
./scripts/deploy-monitoring.sh
```
(Or on Windows PowerShell: `.\scripts\deploy-monitoring.ps1`)

### Verify Prometheus Target

Open `http://localhost:30091/targets` (or `kubectl port-forward svc/prometheus -n food-ordering 9090:9090`) and verify `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) shows state **UP**.

### Required PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second rate of incoming HTTP requests across all URIs, methods, and status codes over a 5-minute rolling window.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Computes the 95th percentile (p95) response time in seconds from the Micrometer histogram buckets aggregated by `le` (bucket upper bound) over the last 5 minutes. Requires `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of HTTP server errors (`500`–`599` status codes) over the last 5 minutes.

---

## 11. Grafana Dashboard & Alerting

### Access Grafana

- URL: `http://localhost:30301` (or `kubectl port-forward svc/grafana -n food-ordering 3000:3000`)
- Default demo login: `admin` / `admin`

### Dashboard Import

Provisioned automatically via `k8s/monitoring/02-grafana.yaml`, or import manually in Grafana UI (**Dashboards → New → Import**) using [`grafana/dashboards/food-ordering-performance.json`](grafana/dashboards/food-ordering-performance.json).

Dashboard Title: **`Food Ordering Application Performance`**

Panels included:
1. **HTTP Request Rate** (`reqps`)
2. **95th Percentile HTTP Response Latency** (`s`, with threshold line at `1s`)
3. **HTTP 5xx Response Rate** (`reqps`)
4. **Backend Pod Availability / Readiness** (uses `kube_pod_status_ready` when `kube-state-metrics` is installed, plus `sum(up{job="food-ordering-spring"})` so backend availability still renders cleanly on clusters without `kube-state-metrics`).

> **Note on `kube-state-metrics`:** `kube_pod_status_ready` requires `kube-state-metrics` in the cluster. If `kube-state-metrics` is not deployed, the panel continues to display live backend target availability via Prometheus's built-in `up` metric.

### Alert Configuration

Configured in [`grafana/alerts/high-latency-alert.yaml`](grafana/alerts/high-latency-alert.yaml):

- **Rule Name:** `High 95th Percentile HTTP Latency`
- **Condition (`C`):** `$A > 1 && $B > 0`
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B`: `sum(rate(http_server_requests_seconds_count[5m]))` (minimum traffic guard to prevent false alerts when there is no traffic)
- **Evaluation Interval:** `30s`
- **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Severity Label:** `warning`

### Controlled Alert Verification Method

To verify the alert without permanently modifying the application:
1. Send normal traffic using the loop in [`docs/EVIDENCE_CHECKLIST.md`](docs/EVIDENCE_CHECKLIST.md) so `$B > 0`.
2. Either temporarily test with a lower threshold (e.g., `0.001s` in Grafana UI Alert Rules edit view) or send controlled slow requests / test rule evaluation in Grafana's **Alerting → Alert rules → Test** view.
3. Observe the rule transition `Normal` → `Pending` (for `2m`) → `Firing`, then restore the `1s` threshold.

---

## 12. Troubleshooting

| Symptom | Likely Cause | Fix |
|---|---|---|
| Backend pod `CrashLoopBackOff` or `/actuator/health` `DOWN` | MySQL pod not ready or wrong Secret credentials | Check `kubectl logs deploy/backend -n food-ordering` and verify `food-ordering-secret` matches MySQL |
| Frontend shows `Backend unavailable` | NGINX cannot reach `backend:8080` | Verify `kubectl get endpoints backend -n food-ordering` has pod IP |
| `p95 latency` returns `No data` in Prometheus | Missing histogram buckets or zero traffic | Ensure `management.metrics.distribution.percentiles-histogram.http.server.requests=true` and generate requests |
| PVC stays `Pending` | Cluster lacks a default `StorageClass` | Run `kubectl get storageclass`; enable default provisioner (e.g., Minikube `storage-provisioner` or Docker Desktop storage) |

---

## 13. Cleanup

```bash
kubectl delete -f k8s/monitoring/ --ignore-not-found
kubectl delete -f k8s/ --ignore-not-found
```

---

## 14. Evidence & Screenshots

Captured deployment and monitoring evidence is stored in [`docs/screenshots/`](docs/screenshots/) and [`docs/VERIFICATION_OUTPUT.txt`](docs/VERIFICATION_OUTPUT.txt) (checklist in [`docs/EVIDENCE_CHECKLIST.md`](docs/EVIDENCE_CHECKLIST.md)):

- `docs/screenshots/04-frontend-menu.png` — Angular frontend menu loaded
- `docs/screenshots/05-demo-order-response.png` — Demo order submission confirmation
- `docs/screenshots/08-prometheus-targets.png` — Prometheus `food-ordering-spring` target `UP`
- `docs/screenshots/09-promql-request-rate.png` — PromQL HTTP request rate graph
- `docs/screenshots/10-promql-p95-latency.png` — PromQL 95th percentile latency graph
- `docs/screenshots/11-promql-5xx-rate.png` — PromQL HTTP 5xx error rate graph
- `docs/screenshots/12-grafana-dashboard.png` — Grafana **Food Ordering Application Performance** dashboard
- `docs/screenshots/13-grafana-alert-rule.png` — Grafana **High 95th Percentile HTTP Latency** alert rule
- `docs/VERIFICATION_OUTPUT.txt` — Captured `kubectl get pods,svc,pvc`, `/health`, `/api/menu`, `/api/orders`, `/actuator/prometheus`, and PromQL API outputs

---

## 15. Pull Request Summary

- **From:** `siddhanttiwari19/SSED-ESE-Set-B` (`feature/ese-set-b-kubernetes-monitoring`)
- **To:** `atindeRR/SSED-ESE-Set-B` (`master`)
- **Summary:** Completes Q1 (Dockerfiles, `food-ordering` Kubernetes manifests, ConfigMap, Secret, PVC, probes, resource limits, NGINX reverse proxy) and Q2 (Actuator Prometheus histogram metrics, Prometheus scrape config, 3 PromQL queries, Grafana dashboard JSON, and p95 > 1s latency alert with minimum-traffic guard).
