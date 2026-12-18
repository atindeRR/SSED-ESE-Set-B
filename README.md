# Online Food Ordering System (Campus Eats) — Kubernetes Deployment & Monitoring (SSED AI316B Set B)

## Overview

End-to-end containerization, Kubernetes deployment, and Prometheus + Grafana observability setup for the **Online Food Ordering System (Campus Eats)** using:

- **Frontend:** Angular 18 SPA served via Nginx (`frontend/`)
- **Backend:** Java 17 Spring Boot 3.3.5 REST API with Spring Boot Actuator & Micrometer Prometheus registry (`backend/`)
- **Database:** MySQL 8.4 with PersistentVolumeClaim (`k8s/03-database-pvc.yaml`, `k8s/04-database.yaml`)
- **Monitoring:** Prometheus v2.55.1, `kube-state-metrics` v2.13.0, and Grafana 11.3.0 (`monitoring/`, `prometheus/`)

---

## Application & Monitoring URLs

| Service | Access Method | URL / Endpoint |
|---|---|---|
| **Frontend (Campus Eats UI)** | NodePort (`30080`) | `http://localhost:30080` |
| **Backend Health Probe** | Proxied via Frontend / ClusterIP | `http://localhost:30080/health` (`http://backend.food-ordering.svc.cluster.local:8080/health`) |
| **Backend Menu API** | Proxied via Frontend | `http://localhost:30080/api/menu` |
| **Backend Orders API** | Proxied via Frontend | `http://localhost:30080/api/orders` |
| **Prometheus Metrics Endpoint** | Proxied via Frontend / ClusterIP | `http://localhost:30080/actuator/prometheus` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) |
| **Prometheus UI** | `kubectl port-forward` / NodePort `30090` | `http://localhost:9090` |
| **Grafana UI** | `kubectl port-forward` / NodePort `30300` | `http://localhost:3001` (credentials: `admin` / `admin`) |

---

## Q1 — Containerization & Kubernetes Deployment

### Part A — Docker Images (Multi-Stage Builds)

- **Backend Dockerfile:** [`backend/Dockerfile`](backend/Dockerfile)
  - Stage 1 (`maven:3.9.9-eclipse-temurin-17-alpine`): Resolves dependencies and builds `food-api-1.0.0.jar`.
  - Stage 2 (`eclipse-temurin:17-jre-alpine`): Runs the JAR as a non-root user (`appuser`) on port `8080`.
  - Configures MySQL connectivity via environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `SERVER_PORT`).
- **Frontend Dockerfile:** [`frontend/Dockerfile`](frontend/Dockerfile)
  - Stage 1 (`node:20-alpine`): Installs dependencies and builds the Angular production bundle (`dist/food-ui/browser`).
  - Stage 2 (`nginx:1.27-alpine`): Serves static files and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080` via [`frontend/nginx.conf`](frontend/nginx.conf).

**Build, Tag, and Push Commands:**

```bash
docker build -t shavyam/food-ordering-backend:1.0.0 -t shavyam/food-ordering-backend:latest ./backend
docker build -t shavyam/food-ordering-frontend:1.0.0 -t shavyam/food-ordering-frontend:latest ./frontend

docker push shavyam/food-ordering-backend:1.0.0
docker push shavyam/food-ordering-backend:latest
docker push shavyam/food-ordering-frontend:1.0.0
docker push shavyam/food-ordering-frontend:latest
```

**Published Docker Hub Images:**
- Backend: `shavyam/food-ordering-backend:1.0.0` — https://hub.docker.com/r/shavyam/food-ordering-backend
- Frontend: `shavyam/food-ordering-frontend:1.0.0` — https://hub.docker.com/r/shavyam/food-ordering-frontend

---

### Part B — Kubernetes Manifests (`k8s/`)

| File | Resource(s) | Purpose |
|---|---|---|
| [`k8s/00-namespace.yaml`](k8s/00-namespace.yaml) | `Namespace/food-ordering` | Isolates all application workloads |
| [`k8s/01-configmap.yaml`](k8s/01-configmap.yaml) | `ConfigMap/food-ordering-config` | Non-sensitive config (`DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `DB_NAME=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL`) |
| [`k8s/02-secret.yaml`](k8s/02-secret.yaml) | `Secret/food-ordering-secret` | MySQL credentials (`MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`) |
| [`k8s/03-database-pvc.yaml`](k8s/03-database-pvc.yaml) | `PersistentVolumeClaim/mysql-pvc` | `1Gi` `ReadWriteOnce` storage using the cluster default StorageClass (`standard`) |
| [`k8s/04-database.yaml`](k8s/04-database.yaml) | `Deployment/mysql`, `Service/mysql` (ClusterIP `:3306`) | MySQL 8.4 with PVC mount at `/var/lib/mysql` and `mysqladmin ping` probes |
| [`k8s/05-backend.yaml`](k8s/05-backend.yaml) | `Deployment/backend`, `Service/backend` (ClusterIP `:8080`) | Spring Boot API with resource requests/limits, `/health` liveness & readiness probes, and Prometheus scrape annotations |
| [`k8s/06-frontend.yaml`](k8s/06-frontend.yaml) | `Deployment/frontend`, `Service/frontend` (NodePort `:30080`) | Angular + Nginx frontend with CPU/memory requests/limits and HTTP `/` probes |
| [`k8s/07-ingress.yaml`](k8s/07-ingress.yaml) | `Ingress/food-ordering-ingress` | Standard `nginx` Ingress rule routing `/` to `frontend:80` |

**Deploy & Verify:**

```bash
kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
```

**Observed Output:**
```text
NAME                            READY   STATUS    RESTARTS   AGE
pod/backend-596688d69-lqkxb     1/1     Running   0          24m
pod/frontend-776b9b7759-g8ml4   1/1     Running   0          23m
pod/mysql-86dd69c775-hwqtp      1/1     Running   0          11m

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.154.165   <none>        8080/TCP       24m
service/frontend   NodePort    10.96.237.102   <none>        80:30080/TCP   23m
service/mysql      ClusterIP   10.96.234.139   <none>        3306/TCP       24m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-05fb50a8-da55-419a-b92b-c32a3778192d   1Gi        RWO            standard       24m
```

**API & MySQL Persistence Verification:**

```powershell
Invoke-RestMethod -Uri "http://localhost:30080/api/menu"
Invoke-RestMethod -Method Post -Uri "http://localhost:30080/api/orders" `
  -ContentType "application/json" `
  -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod -Uri "http://localhost:30080/api/orders"
```

Orders submitted from the frontend or REST API are persisted into the `demo_orders` table in MySQL (`"persisted": true`).

![Frontend Application](screenshots/01-frontend-app.png)

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A — Spring Boot Metrics & Prometheus

- Enabled histogram buckets in [`backend/src/main/resources/application.properties`](backend/src/main/resources/application.properties) via:
  ```properties
  management.endpoints.web.exposure.include=health,info,prometheus
  management.endpoint.health.probes.enabled=true
  management.prometheus.metrics.export.enabled=true
  management.metrics.distribution.percentiles-histogram.http.server.requests=true
  ```
- Configured Prometheus in [`prometheus/prometheus.yml`](prometheus/prometheus.yml) and [`monitoring/02-prometheus.yaml`](monitoring/02-prometheus.yaml) to scrape `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` every `15s`, plus `kube-state-metrics.monitoring.svc.cluster.local:8080`.

**Deploy Monitoring Stack:**

```bash
kubectl apply -f monitoring/
kubectl get pods,svc -n monitoring
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3001:3000
```

**Prometheus Targets (`food-ordering-spring`, `kube-state-metrics`, and `prometheus` all `UP`):**

![Prometheus Targets](screenshots/02-prometheus-targets.png)

#### PromQL Queries & Interpretation

1. **HTTP Request Rate (`sum(rate(http_server_requests_seconds_count[5m]))`):**
   - Computes the per-second rate of all HTTP requests handled by the Spring Boot backend averaged over a 5-minute sliding window.
   - Observed value during traffic: `~0.12 - 0.68 req/s`.
   ![PromQL Request Rate](screenshots/03-promql-request-rate.png)

2. **95th Percentile HTTP Response Latency (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`):**
   - Aggregates per-bucket request rates across all endpoints/statuses by upper bound `le`, then interpolates the 95th percentile response time in seconds.
   - Observed baseline latency: `~0.085 s` (85 ms); increased to `~1.76 s` during the controlled latency test (`?delayMs=1500`).
   ![PromQL p95 Latency](screenshots/04-promql-p95-latency.png)

3. **HTTP 5xx Response Rate (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`):**
   - Filters `http_server_requests_seconds_count` for `5xx` HTTP status codes and calculates the per-second server error rate over 5 minutes.
   - Observed result: `Empty query result` (0 server-side 5xx errors).
   ![PromQL 5xx Rate](screenshots/05-promql-5xx-rate.png)

---

### Part B — Grafana Dashboard

- **Dashboard Title:** `Food Ordering Application Performance`
- **Exported Dashboard JSON:** [`monitoring/grafana-dashboard.json`](monitoring/grafana-dashboard.json)
- **Provisioning Manifest:** [`monitoring/03-grafana.yaml`](monitoring/03-grafana.yaml)
- **Panels:**
  1. **HTTP Request Rate Over Time** (`timeseries`, unit `reqps`) — `sum(rate(http_server_requests_seconds_count[5m]))`
  2. **95th Percentile HTTP Response Latency** (`timeseries`, unit `s`, red threshold at `1s`) — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  3. **HTTP 5xx Response Rate** (`timeseries`, unit `reqps`) — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`
  4. **Backend Pod Readiness** (`stat`, via `kube-state-metrics`) — `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`

![Grafana Dashboard](screenshots/06-grafana-dashboard.png)

---

### Part C — Grafana Alert Rule

- **Rule Name:** `High 95th Percentile HTTP Latency`
- **Alert Rule Manifest:** [`monitoring/grafana-alert-rule.yaml`](monitoring/grafana-alert-rule.yaml)
- **Evaluation Interval:** `30s` | **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Condition & False-Alert Prevention:**
  - **Query A (p95 latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - **Query B (minimum traffic guard):** `sum(rate(http_server_requests_seconds_count[2m]))`
  - **Math Expression C:** `$A > 1 && $B > 0.05`
  - `noDataState: OK` and `execErrState: OK` ensure idle periods (no requests or `NaN` histogram quantiles) evaluate to `Normal`/`OK` instead of triggering false alerts.
- **Controlled Latency Test Demonstration:**
  ```powershell
  for ($i=1; $i -le 120; $i++) {
    Invoke-RestMethod -Uri "http://localhost:30080/api/menu?delayMs=1500" | Out-Null
  }
  ```
  During the test, p95 latency rose to `1.76 s` (`> 1s`) with request rate `> 0.05 req/s`, transitioning the alert from `Inactive` -> `Pending` -> **`Firing`** (`Alerting`).

![Grafana Alert Firing](screenshots/07-grafana-alert-firing.png)
