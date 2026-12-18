# Food Ordering System — SET B ESE SSED (AI316B)

Deployment and monitoring of the supplied Online Food Ordering System (Angular frontend + Spring Boot backend + MySQL) on Kubernetes, with Prometheus metrics and a Grafana dashboard/alert.

> **Status note (real):** This workspace was completed on Windows with no running Docker daemon and no reachable Kubernetes cluster. All source/config/manifests were implemented and statically validated. Live build/push/deploy/Prometheus/Grafana runtime evidence is **BLOCKED** by environment constraints (see `evidence/environment-status.txt`). No screenshots, URLs, or runtime results are fabricated.

## Repository / Starter Verification

- Exam paper in this repo: `README.md` (Set B paper content was present in the starter; replaced by this project README as the required deliverable). Original paper is preserved in git history (`git show 6a84d00:README.md`).
- Git remote (`origin`): `https://github.com/gravity0309/SSED-ESE-Set-B.git` (current workspace remote). **Upstream/fork verification is BLOCKED** — no GitHub CLI/auth available in this environment and no explicit instructor/fork identity was provided. Confirm before opening a PR:
  - If this is the instructor repo, fork it to your GitHub account, set `origin` to your fork, and add `upstream` to the instructor repo.
  - If this is already your fork, add `upstream` pointing to the verified instructor Set B repository.
- The paper contains an instruction typo ("fork the official Set A repository"). Treat **Set B** as authoritative and verify the instructor's actual Set B repo URL before PR submission.

## Architecture

```mermaid
flowchart LR
  U[User Browser] -->|NodePort/Ingress :30080 or :80| FE[Angular Frontend\nNginx container]
  FE -->|/api/* proxy| BESVC[backend Service\nClusterIP :8080]
  U -->|/api, /actuator via Ingress| BESVC
  BESVC --> BE[Spring Boot Backend\n/health, /api/menu, /api/orders\n/actuator/prometheus]
  BE -->|JDBC via K8s DNS\nmysql.food-ordering.svc.cluster.local:3306| DBSVC[mysql Service\nClusterIP :3306]
  DBSVC --> DB[(MySQL 8.0)]
  DB --- PVC[(PVC: mysql-pvc\n1Gi, default StorageClass)]

  subgraph food-ordering namespace
    FE
    BESVC
    BE
    DBSVC
    DB
    PVC
  end

  PROM[Prometheus\n:9090] -->|scrape /actuator/prometheus| BESVC
  GRAF[Grafana\n:3000] -->|PromQL datasource| PROM
  GRAF --> DASH[Dashboard: Food Ordering Application Performance]
  GRAF --> ALERT[Alert: High Backend P95 Latency\np95 > 1s for 2m, min traffic guard]

  subgraph monitoring namespace
    PROM
    GRAF
    DASH
    ALERT
  end
```

## What Was Implemented (Code/Config)

### Q1 — Containerization & Kubernetes
- **Backend Dockerfile** (`backend/Dockerfile`): multi-stage (`maven:3.9.9-eclipse-temurin-17` build -> `eclipse-temurin:17-jre-alpine` runtime), non-root user, healthcheck, dependency caching layer.
- **Frontend Dockerfile** (`frontend/Dockerfile`): multi-stage (`node:20-alpine` build -> `nginx:1.27-alpine` runtime), handles Angular application-builder output (`dist/food-ui/browser`), SPA serving.
- **.dockerignore** files: `backend/.dockerignore`, `frontend/.dockerignore`.
- **Nginx** (`frontend/nginx.conf`): serves Angular SPA (`try_files` fallback), proxies `/api/` to `http://backend:8080/api/` and `/actuator/`.
- **Spring Boot config** (`backend/src/main/resources/application.properties`): MySQL connection via env vars (`SPRING_DATASOURCE_URL/USERNAME/PASSWORD`), actuator/prometheus exposed, **HTTP histogram buckets enabled** (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) for `histogram_quantile`.
- **Kubernetes manifests** (`k8s/`):
  - `00-namespace.yaml` — `food-ordering` namespace
  - `01-configmap.yaml` — non-sensitive config (DB host/name/port, app port, datasource URL using K8s DNS `mysql.food-ordering.svc.cluster.local`)
  - `02-secret.yaml` — **safe demo template** for MySQL credentials (replace before real use)
  - `03-database-pvc.yaml` — 1Gi PVC (default StorageClass)
  - `04-database.yaml` — MySQL 8.0 Deployment + ClusterIP Service, PVC mount, probes, resources
  - `05-backend.yaml` — backend Deployment + ClusterIP Service, env from ConfigMap/Secret, CPU/memory requests+limits, `/health` readiness+liveness probes
  - `06-frontend.yaml` — frontend Deployment + NodePort Service (`30080`), CPU/memory requests+limits, probes
  - `07-ingress.yaml` — Ingress for `food-ordering.local` (routes `/`, `/api`, `/actuator`)
  - `08-monitoring-prometheus.yaml` — monitoring namespace + Prometheus config/deployment/service (NodePort `30090`)
  - `09-monitoring-grafana.yaml` — Grafana provisioning (datasource/dashboard/alert) + deployment/service (NodePort `30300`)
  - `10-grafana-dashboard-configmap.yaml` — dashboard JSON ConfigMap

### Q2 — Metrics, Prometheus, Grafana, Alert
- **Prometheus scrape config** (`prometheus/prometheus.yml` and in-cluster ConfigMap): scrapes `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` (job `food-ordering-backend`).
- **Grafana dashboard** (`grafana/dashboards/food-ordering-dashboard.json`): "Food Ordering Application Performance" with 4 panels (request rate, p95 latency, 5xx rate, backend pod readiness/availability). Units and thresholds included.
- **Grafana alert rule** (`grafana/alert-rule-high-backend-p95-latency.yaml`, also provisioned in `k8s/09-monitoring-grafana.yaml`): "High Backend P95 Latency" — fires when p95 > 1s for 2 minutes, evaluated every 30s, with minimum-traffic guard `sum(rate(http_server_requests_seconds_count[5m])) > 0.01`.

## Prerequisites

- Docker Desktop / Docker Engine (running)
- kubectl
- A Kubernetes cluster (Minikube / Kind / Docker Desktop Kubernetes)
- (Optional) Ingress controller for `k8s/07-ingress.yaml` (nginx ingress)
- Docker Hub account (or accessible registry)
- Node.js/npm and Java/Maven only needed for local (non-Docker) dev builds

## Safe Secret Handling (no real secrets in Git)

`k8s/02-secret.yaml` contains **demo placeholders only** (same style as `.env.example`). Replace before real deployment. Recommended:

```bash
kubectl -n food-ordering create secret generic food-ordering-secret \
  --from-literal=MYSQL_USER=food \
  --from-literal=MYSQL_PASSWORD='<strong-password>' \
  --from-literal=MYSQL_ROOT_PASSWORD='<strong-root-password>' \
  --from-literal=SPRING_DATASOURCE_USERNAME=food \
  --from-literal=SPRING_DATASOURCE_PASSWORD='<strong-password>' \
  --dry-run=client -o yaml > k8s/02-secret.generated.yaml
# Apply the generated file (it is gitignored).
```

## Q1 — Build, Tag, Push (Docker)

Replace `DOCKERHUB_USERNAME` with your registry username (e.g. `saksh`). Record the real names/URLs after push.

```bash
# Backend
docker build -t DOCKERHUB_USERNAME/food-ordering-backend:1.0.0 ./backend
docker push DOCKERHUB_USERNAME/food-ordering-backend:1.0.0

# Frontend
docker build -t DOCKERHUB_USERNAME/food-ordering-frontend:1.0.0 ./frontend
docker push DOCKERHUB_USERNAME/food-ordering-frontend:1.0.0
```

Then update image names in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml` (or `kubectl set image ...`).

## Q1 — Kubernetes Deployment

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml            # or your generated secret
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml            # requires ingress controller

# Verify
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
```

### Application Access / Verification

```bash
# NodePort (works on Minikube/Kind/node IP)
# http://<node-ip>:30080

# Or port-forward (always works)
kubectl port-forward -n food-ordering svc/frontend 8081:80
# Open http://localhost:8081

# API verification (via port-forward to backend or through frontend proxy)
kubectl port-forward -n food-ordering svc/backend 8080:8080
curl http://localhost:8080/health
curl http://localhost:8080/api/menu
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

Expected: `/health` returns `{"status":"ok"}` (or UP details), `/api/menu` returns menu JSON, `/api/orders` returns a demo order confirmation with `orderId`.

## Q2 — Monitoring (Prometheus + Grafana)

```bash
kubectl apply -f k8s/08-monitoring-prometheus.yaml
kubectl apply -f k8s/10-grafana-dashboard-configmap.yaml
kubectl apply -f k8s/09-monitoring-grafana.yaml

kubectl get pods -n monitoring
kubectl rollout status deployment/prometheus -n monitoring
kubectl rollout status deployment/grafana -n monitoring
```

Access:
- Prometheus: `http://<node-ip>:30090` (or `kubectl port-forward -n monitoring svc/prometheus 9090:9090`)
- Grafana: `http://<node-ip>:30300` (or `kubectl port-forward -n monitoring svc/grafana 3000:3000`, default demo login `admin` / `admin` — change on first real use)

### Prometheus Target Verification
- Open Prometheus -> **Status > Targets** and confirm `food-ordering-backend` is **UP**.
- Or: `curl http://localhost:9090/api/v1/targets`

### Metrics Endpoint Verification
```bash
curl http://localhost:8080/actuator/prometheus | head
```

### PromQL Queries (required) + Interpretation

1. **HTTP request rate (req/s, 5m window)**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
*Interpretation:* Total incoming HTTP request throughput across backend instances over the last 5 minutes. Unit: requests/second.

2. **95th percentile HTTP response latency (seconds)**
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```
*Interpretation:* 95% of requests completed faster than this value (5m window). Unit: seconds. Requires histogram buckets (enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`). If metric names differ (Micrometer version/config), use the exposed `http_server_requests_seconds_bucket` equivalent shown by `/actuator/prometheus`.

3. **HTTP 5xx response rate (req/s)**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
*Interpretation:* Rate of server-error responses (HTTP 5xx). Unit: requests/second. Should be near 0 in normal operation.

### Generate Controlled Traffic (for dashboard/alert evidence)

```bash
# Normal traffic (menu + orders)
for i in $(seq 1 200); do curl -s http://localhost:8080/api/menu > /dev/null; done
for i in $(seq 1 50); do curl -s -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' > /dev/null; done
```

For alert testing (p95 > 1s for 2m), use a controlled local load against the running service (e.g. add a temporary slow endpoint/test profile, or run load that saturates the pod's CPU limit) and document the method used. **Restore normal behavior after testing** (remove temporary delay/load, redeploy original image).

## Grafana Dashboard

- Name: **Food Ordering Application Performance**
- Panels: HTTP request rate (time series, req/s), 95th percentile HTTP response latency (time series, seconds, threshold 1s), HTTP 5xx response rate (time series, req/s), Backend Pod readiness/availability (stat; requires `kube-state-metrics`).
- Export: `grafana/dashboards/food-ordering-dashboard.json`

## Alert Rule

- Name: **High Backend P95 Latency**
- Condition: p95 latency > 1 second continuously for 2 minutes
- Evaluation interval: 30 seconds
- Minimum-traffic guard: `sum(rate(http_server_requests_seconds_count[5m])) > 0.01 req/s` to avoid false positives when there is no traffic
- No-data state: OK (no traffic/no data does not page)
- Config: `grafana/alert-rule-high-backend-p95-latency.yaml` (also provisioned in `k8s/09-monitoring-grafana.yaml`)

## Troubleshooting

| Symptom | Check |
|---|---|
| Backend CrashLoopBackOff | `kubectl logs -n food-ordering deploy/backend`; verify MySQL is ready and secret/config values match |
| MySQL not ready | `kubectl describe pod -n food-ordering -l app=mysql`; PVC bound? `kubectl get pvc -n food-ordering` |
| Frontend loads but API fails | Check nginx proxy (`/api` -> `backend:8080`), backend service endpoints: `kubectl get endpoints -n food-ordering` |
| Prometheus target DOWN | Confirm backend service DNS/port, metrics endpoint reachable from Prometheus pod: `kubectl exec -n monitoring deploy/prometheus -- wget -qO- http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus | head` |
| No histogram_quantile data | Ensure `percentiles-histogram.http.server.requests=true` is set and traffic has been generated |
| Grafana dashboard empty | Check datasource URL (`http://prometheus.monitoring.svc.cluster.local:9090`) and Prometheus has scraped data |
| PVC Pending | No default StorageClass; set `storageClassName` or document limitation (per examiner note #6) |

## Evidence

- `evidence/environment-status.txt` — real environment/tooling/blocker status
- `evidence/q2/manifest-validation.txt` — real YAML/JSON parse validation output
- `evidence/q1/` — place real build/push/kubectl/app verification outputs here
- `evidence/q2/` — place real Prometheus target/query/dashboard/alert evidence here

See `DELIVERABLES.md` and `SUBMISSION.md` for the criterion-to-evidence map and actual status.

## Cleanup

```bash
kubectl delete -f k8s/09-monitoring-grafana.yaml --ignore-not-found
kubectl delete -f k8s/10-grafana-dashboard-configmap.yaml --ignore-not-found
kubectl delete -f k8s/08-monitoring-prometheus.yaml --ignore-not-found
kubectl delete -f k8s/07-ingress.yaml --ignore-not-found
kubectl delete -f k8s/06-frontend.yaml --ignore-not-found
kubectl delete -f k8s/05-backend.yaml --ignore-not-found
kubectl delete -f k8s/04-database.yaml --ignore-not-found
kubectl delete -f k8s/03-database-pvc.yaml --ignore-not-found
kubectl delete -f k8s/02-secret.yaml --ignore-not-found
kubectl delete -f k8s/01-configmap.yaml --ignore-not-found
kubectl delete -f k8s/00-namespace.yaml --ignore-not-found
```
