# SSED (AI316B) — ESE Set B Submission Report

## Online Food Ordering System: Containerization, Kubernetes Deployment & Monitoring

| Field | Details |
|---|---|
| **Student Name** | Siddhant Tiwari |
| **Roll Number** | AIMLC 202401100400185 |
| **Course** | SSED (AI316B) — End Semester Examination (Set B) |
| **Fork Repository** | https://github.com/siddhanttiwari19/SSED-ESE-Set-B |
| **Feature Branch** | `feature/ese-set-b-kubernetes-monitoring` |
| **Pull Request** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/105 |

---

## 1. Executive Summary

This submission implements the complete **Online Food Ordering System ("Campus Eats")** deployment and observability pipeline across two parts:

- **Q1 (Containerization & Kubernetes):** Built multi-stage Docker images for the Angular 18 frontend and Java 17 / Spring Boot 3.3.5 backend, configured an NGINX reverse proxy (`/api/`, `/actuator/`, `/health` -> `http://backend:8080`), and deployed the full stack (`frontend`, `backend`, `mysql`) in the `food-ordering` Kubernetes namespace with `ConfigMap`, `Secret`, `1Gi` `ReadWriteOnce` `PersistentVolumeClaim`, resource requests/limits, and `/health` probes.
- **Q2 (Monitoring, Dashboarding & Alerting):** Enabled Spring Boot Actuator + Micrometer Prometheus histogram buckets (`/actuator/prometheus`), configured Prometheus to scrape `backend.food-ordering.svc.cluster.local:8080`, executed the three required PromQL queries, built and verified the **Food Ordering Application Performance** Grafana dashboard, and provisioned the **High 95th Percentile HTTP Latency** alert rule (`p95 > 1s` for `2m` with a minimum-traffic guard).

---

## 2. System Architecture

```text
Browser ──(NodePort :30081 / Ingress /)──▶ Frontend Pod (NGINX + Angular 18)
                                                │  /api/*, /actuator/*, /health
                                                ▼  http://backend:8080 (ClusterIP)
                                           Backend Pod (Spring Boot 3.3.5) ──▶ MySQL 8.0 (:3306 + 1Gi PVC)
                                                ▲
                                                │  scrapes /actuator/prometheus
                                           Prometheus (:9090 / :30091) ◀── Grafana (:3000 / :30301)
```

---

## 3. Q1 — Containerization & Kubernetes Deployment

### 3.1 Docker Images & Multi-Stage Builds

- **Backend (`backend/Dockerfile`):** Stage 1 (`maven:3.9.9-eclipse-temurin-17-alpine`) resolves Maven dependencies and builds `food-api-1.0.0.jar`; Stage 2 (`eclipse-temurin:17-jre-alpine`) runs the JAR as non-root user `appuser` on port `8080`.
- **Frontend (`frontend/Dockerfile`):** Stage 1 (`node:20-alpine`) runs `npm ci` and `npm run build -- --configuration production` (producing `dist/food-ui/browser`); Stage 2 (`nginx:1.27-alpine`) serves the SPA and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.

```bash
docker build -t siddhanttiwari19/food-ordering-backend:1.0.0 ./backend
docker build -t siddhanttiwari19/food-ordering-frontend:1.0.0 ./frontend
```

### 3.2 Kubernetes Resources (`food-ordering` Namespace)

| Resource | Manifest | Configuration |
|---|---|---|
| Namespace | `k8s/00-namespace.yaml` | `food-ordering` |
| ConfigMap | `k8s/01-configmap.yaml` | `MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL` |
| Secret | `k8s/02-secret.yaml` | `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` (example placeholders) |
| PVC | `k8s/03-database-pvc.yaml` | `mysql-pvc`, `ReadWriteOnce`, `1Gi` (`standard` StorageClass) |
| Database | `k8s/04-database.yaml` | `mysql:8.0` Deployment + `ClusterIP` Service `:3306` + `mysqladmin ping` probes |
| Backend | `k8s/05-backend.yaml` | `siddhanttiwari19/food-ordering-backend:1.0.0`, `ClusterIP` `:8080`, `/health` liveness & readiness probes, CPU/Mem limits |
| Frontend | `k8s/06-frontend.yaml` | `siddhanttiwari19/food-ordering-frontend:1.0.0`, `NodePort` `:30081`, CPU/Mem limits |
| Ingress | `k8s/07-ingress.yaml` | `food-ordering-ingress` routing `/` -> `frontend:80` |

### 3.3 Live Cluster Verification Output

```text
NAME                              READY   STATUS    RESTARTS   AGE   IP            NODE
pod/backend-54745c4676-2d898      1/1     Running   0          13m   10.244.0.19   desktop-control-plane
pod/frontend-864c7fbb87-zbqfp     1/1     Running   0          13m   10.244.0.22   desktop-control-plane
pod/grafana-66d7c7b958-xg4p5      1/1     Running   0          16m   10.244.0.17   desktop-control-plane
pod/mysql-849cbc5fbb-878sg        1/1     Running   0          13m   10.244.0.21   desktop-control-plane
pod/prometheus-698b95b74c-vcggp   1/1     Running   0          13m   10.244.0.20   desktop-control-plane

NAME                 TYPE        CLUSTER-IP      PORT(S)
service/backend      ClusterIP   10.96.209.124   8080/TCP
service/frontend     NodePort    10.96.114.98    80:30081/TCP
service/grafana      NodePort    10.96.2.103     3000:30301/TCP
service/mysql        ClusterIP   10.96.178.180   3306/TCP
service/prometheus   NodePort    10.96.229.117   9090:30091/TCP

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
persistentvolumeclaim/mysql-pvc   Bound    pvc-26dc8e13-bd47-4c82-8348-ee1b6166da46   1Gi        RWO            standard
```

### 3.4 Functional Test & Frontend Evidence

- `GET /health` -> `{"status":"ok"}`
- `GET /api/menu` -> `[{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]`
- `POST /api/orders` -> `{"message":"Demo order received","items":[{"id":1,"name":"Margherita Pizza","price":249}],"orderId":"FOOD-1797587280612"}`

![Frontend Menu Loaded](screenshots/04-frontend-menu.png)

![Demo Order Confirmation](screenshots/05-demo-order-response.png)

---

## 4. Q2 — Performance Monitoring, Dashboarding & Alerting

### 4.1 Spring Boot Actuator & Prometheus Scraping

`backend/src/main/resources/application.properties` exposes `health,info,prometheus` and enables `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so Micrometer publishes `http_server_requests_seconds_bucket` alongside `http_server_requests_seconds_count`.

Prometheus (`prometheus/prometheus.yml` & `k8s/monitoring/01-prometheus.yaml`) scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`.

![Prometheus Targets UP](screenshots/08-prometheus-targets.png)

### 4.2 PromQL Queries & Observed Results

| Metric | PromQL Query | Observed Value |
|---|---|---|
| **HTTP Request Rate** | `sum(rate(http_server_requests_seconds_count[5m]))` | `0.242` req/s (`0.407` peak) |
| **95th Percentile Latency** | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `0.00893` s (`8.93` ms) |
| **HTTP 5xx Response Rate** | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Empty (`0` server errors) |

![PromQL HTTP Request Rate](screenshots/09-promql-request-rate.png)

![PromQL 95th Percentile Latency](screenshots/10-promql-p95-latency.png)

![PromQL HTTP 5xx Rate](screenshots/11-promql-5xx-rate.png)

### 4.3 Grafana Dashboard (`Food Ordering Application Performance`)

Exported in `grafana/dashboards/food-ordering-performance.json` and provisioned automatically via `k8s/monitoring/02-grafana.yaml`:

1. **HTTP Request Rate** — `0.235 req/s` last, `0.467 req/s` max
2. **95th Percentile HTTP Response Latency** — `9.31 ms` last, `339 ms` max (threshold line at `1s`)
3. **HTTP 5xx Response Rate** — `No data` (0 server errors)
4. **Backend Pod Availability / Readiness** — `1` (supports `kube_pod_status_ready` when `kube-state-metrics` is scraped, plus `sum(up{job="food-ordering-spring"})` fallback)

![Grafana Dashboard](screenshots/12-grafana-dashboard.png)

### 4.4 Grafana Alert Rule (`High 95th Percentile HTTP Latency`)

Configured in `grafana/alerts/high-latency-alert.yaml`:

- **Condition (`C`):** `$A > 1 && $B > 0`
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))` (minimum traffic guard preventing false positives when traffic is zero)
- **Evaluation Interval:** `30s` | **Pending Period (`for`):** `2m` | **Severity:** `warning`
- **Status:** Provisioned, `health: ok`, `state: Normal`

![Grafana Latency Alert Rule](screenshots/13-grafana-alert-rule.png)

---

## 5. Submission Links

- **Fork Repository:** https://github.com/siddhanttiwari19/SSED-ESE-Set-B
- **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/105
- **Verification Log:** `docs/VERIFICATION_OUTPUT.txt`
