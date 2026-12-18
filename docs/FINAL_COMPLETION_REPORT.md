# Final Completion Report — SSED ESE Practical Examination (Set B / AI316B)

## 1. Executive Summary

All requirements for **Set B — ESE Question Paper SSED (AI316B)** (Q1: Containerization & Kubernetes Deployment, Q2: Monitoring, Dashboarding & Alerting) have been implemented, deployed on a live Minikube Kubernetes cluster, verified end-to-end, and documented with 21 genuine screenshots in `evidence/`.

## 2. Assignment Requirements & Implementation Details

### Q1 — Docker Containerization (10 Marks)
- **Frontend (`frontend/Dockerfile`):** Multi-stage build using `node:20-alpine` (installs dependencies, builds Angular 18 production bundle to `dist/food-ui/browser`) and `nginx:1.27-alpine` (copies `nginx.conf` and static assets, exposes port `80`).
- **Backend (`backend/Dockerfile`):** Multi-stage build using `maven:3.9-eclipse-temurin-17` (resolves dependencies, packages `food-api-1.0.0.jar`) and `eclipse-temurin:17-jre-alpine` (lightweight JRE runtime, exposes port `8080`).
- **Published Images (Docker Hub):**
  - `ayushuu/food-ordering-frontend:1.0.0` (73.9 MB, digest `sha256:5e344dfa3a3416c5eac2401d7fdc71e1f3f0367383e6f7573a8c417ec8676bbf`)
  - `ayushuu/food-ordering-backend:1.0.0` (319 MB, digest `sha256:85f40374ba39aee87cd0ddbc39003467d1c5e4e7750a128d9c9b3cfa81e4aa83`)

### Q1 — Kubernetes Deployment (30 Marks)
Deployed in namespace `food-ordering` using standard manifests in `k8s/`:
- `k8s/00-namespace.yaml`: Creates `food-ordering` namespace.
- `k8s/01-configmap.yaml`: Stores non-sensitive config (`DB_HOST`, `DB_PORT`, `MYSQL_DATABASE`, `SERVER_PORT`, `SPRING_DATASOURCE_URL`, `MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE`, and `SPRING_APPLICATION_JSON` to enable Micrometer histogram buckets).
- `k8s/02-secret.yaml` & `k8s/secret.example.yaml`: Both contain safe placeholder values (`<REPLACE_WITH_*>`) so no credentials are committed to Git; `kubectl apply -f k8s/02-secret.yaml --dry-run=server` passed (`secret/food-secret configured (server dry run)`), and `food-secret` is injected into the cluster at deploy time.
- `k8s/03-database-pvc.yaml`: `mysql-pvc` (`1Gi`, `ReadWriteOnce`, `standard` StorageClass — verified `Bound`).
- `k8s/04-database.yaml`: `mysql:8.0` Deployment with `/var/lib/mysql` volume mount, `mysqladmin ping` readiness/liveness probes, and ClusterIP Service `mysql:3306`.
- `k8s/05-backend.yaml`: Spring Boot Deployment (`ayushuu/food-ordering-backend:1.0.0`) with ConfigMap/Secret env injection, `/health` readiness & liveness probes, CPU/memory requests (`250m`/`256Mi`) & limits (`500m`/`512Mi`), and ClusterIP Service `backend:8080`.
- `k8s/06-frontend.yaml`: Angular/Nginx Deployment (`ayushuu/food-ordering-frontend:1.0.0`) with resource requests/limits and NodePort Service `frontend` (`80:30081/TCP`). NodePort `30081` is used because Minikube's ingress addon is disabled and `30080` was pre-allocated in the `default` namespace.
- `k8s/07-ingress.yaml`: Standard `networking.k8s.io/v1` Ingress manifest included for clusters with NGINX Ingress Controller enabled.

### Q2 — Prometheus Metrics & PromQL (20 Marks)
- **Actuator & Micrometer:** Enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` in `backend/src/main/resources/application.properties` and via `SPRING_APPLICATION_JSON` in `k8s/01-configmap.yaml`, exposing `http_server_requests_seconds_bucket`, `_count`, and `_sum` at `/actuator/prometheus`.
- **Prometheus (`prometheus/prometheus.yml`, `monitoring/02-prometheus.yaml`):** Scrapes `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080` every `15s`. Both targets show `UP`.
- **PromQL Queries Verified:**
  1. **Request rate:** `sum(rate(http_server_requests_seconds_count[5m]))` → `0.2456 req/s`
  2. **p95 latency:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` → `0.2328 s`
  3. **5xx error rate:** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` → empty (`0` errors observed)

### Q2 — Grafana Dashboard (15 Marks)
- Deployed Grafana (`grafana/grafana:11.2.0`) and `kube-state-metrics` (`v2.13.0`) in `monitoring` namespace, with anonymous access disabled (`401` on unauthenticated API requests) and admin credentials sourced from Kubernetes Secret `grafana-secret` using a generated strong password (template in `monitoring/grafana-secret.example.yaml`; no password stored in Git or docs).
- Created dashboard **`Food Ordering Application Performance`** (`grafana/food-ordering-dashboard.json`, UID `food-ordering-perf`) with 4 populated panels:
  1. HTTP Request Rate Over Time (`req/s`)
  2. 95th Percentile HTTP Response Latency (`s`)
  3. HTTP 5xx Response Rate (`req/s`, with `or vector(0)` fallback)
  4. Backend Pod Availability / Readiness (`kube_pod_status_ready`)

### Q2 — Grafana Alerting (10 Marks)
- Created rule **`Food Ordering High p95 Latency`** (UID `bg7mqn3034zk0c`) in folder `Food Ordering Alerts`:
  - **Query:** `(histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))) and (sum(rate(http_server_requests_seconds_count[5m])) > 0.01)`
  - **Threshold:** `> 1` second
  - **Evaluation:** Every `1m`, Pending period (`for`): `2m`
  - **Minimum-traffic guard:** `sum(rate(http_server_requests_seconds_count[5m])) > 0.01` + `noDataState: OK` prevents false alerts during zero-traffic periods.
  - **Observed Status:** Actively evaluated as `Normal` (`0.02181 s` < `1 s`).

## 3. Test Results & Evidence

- Full test matrix: [TEST_RESULTS.md](file:///c:/SSED-ESE/docs/TEST_RESULTS.md)
- Screenshot index (21 screenshots): [EVIDENCE_INDEX.md](file:///c:/SSED-ESE/evidence/EVIDENCE_INDEX.md)

## 4. Known Limitations

1. **Ingress Controller Disabled:** Minikube's `ingress` addon is disabled, so the frontend is exposed via NodePort (`30081`) and `kubectl port-forward` (`18080:80`). `k8s/07-ingress.yaml` is provided for ingress-enabled clusters.
2. **Demo In-Memory Menu/Orders & Verified MySQL JDBC Connection:** Per the supplied `MenuController.java`, `/api/menu` is served from an in-memory `CopyOnWriteArrayList` and `POST /api/orders` returns a demo `FOOD-<timestamp>` order ID without persisting orders to MySQL. Actual Spring Boot-to-MySQL authentication and JDBC query execution are verified via Actuator `/actuator/health` (`components.db`: `{"status":"UP","details":{"database":"MySQL","validationQuery":"isValid()"}}`), and `mysql-pvc` is `Bound`.
3. **Alert Firing Simulation:** The latency alert rule is saved and actively evaluating (`Normal` at ~`0.022 s`); it was not artificially forced into `Firing` state because the backend's `/api/menu` and `/api/orders` endpoints respond in ~2–20 ms without artificial sleep injection.
4. **Git Repository:** `c:\SSED-ESE` does not contain a `.git` folder; the user will handle Git fork/commit/push/PR manually.

## 5. Final Completion Status

**COMPLETE** — All Q1 and Q2 deliverables are implemented, live-verified, and backed by genuine evidence.
