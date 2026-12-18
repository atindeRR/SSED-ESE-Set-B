# Pull Request — SSED-ESE Set B: Deployment and Monitoring of the Online Food Ordering System

**Name:** <YOUR NAME>
**University Roll Number:** <YOUR ROLL NUMBER>

## Summary of completed tasks

### Q1 — Containerization and Kubernetes Deployment
- Multi-stage Dockerfiles for the Angular frontend (`frontend/Dockerfile`, Node build → nginx)
  and the Spring Boot backend (`backend/Dockerfile`, Maven build → JRE runtime image).
- Images built and tagged: `radhey777/food-backend:1.0.0` (481MB),
  `radhey777/food-frontend:1.0.0` (73.9MB) — see `docs/evidence/q1-images.txt`.
- Backend MySQL wiring fully environment-variable driven (`SPRING_DATASOURCE_URL`,
  `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`); menu and demo orders are
  stored in MySQL via an idempotent `schema.sql`.
- Complete Kubernetes manifests in `k8s/`:
  - `00-namespace.yaml` — Namespace `food-ordering`
  - `01-configmap.yaml` — DB host/port/name, app port, JDBC URL via Service DNS
  - `02-secret.yaml` — MySQL credentials
  - `03-database-pvc.yaml` — `mysql-data` PVC (2Gi, RWO)
  - `04-database.yaml` — MySQL Deployment + ClusterIP Service, probes, PVC mount
  - `05-backend.yaml` — Backend Deployment + ClusterIP Service, env from ConfigMap/Secret,
    CPU/memory requests/limits, startup/liveness/readiness probes on `/health`
  - `06-frontend.yaml` — Frontend Deployment + NodePort Service (30080)
  - `07-ingress.yaml` — Ingress `food-ordering.local` routing `/`, `/api`, `/actuator`, `/health`
  - `08-monitoring.yaml` — Q2 stack (Prometheus NodePort 30900, Grafana NodePort 30300)
- All YAML validated (multi-document parse and `kubectl apply --dry-run=client` parse).

### Q2 — Monitoring, Dashboarding and Alerting
- Spring Boot Actuator + Micrometer Prometheus registry enabled; histogram buckets enabled so
  `http_server_requests_seconds_bucket` exists for p95 queries
  (`docs/evidence/q2-metrics-http.txt`).
- Prometheus scrape config for job `food-ordering-spring` against the backend Service
  (`prometheus/prometheus.yml` for compose, `prometheus/prometheus-k8s.yml` and the ConfigMap
  in `k8s/08-monitoring.yaml` for the cluster). Scrape target verified healthy
  (`docs/evidence/q2-prom-target-summary.txt`).
- Grafana datasource, dashboard provider, dashboard export and alert rule provisioned from
  `grafana/provisioning/`; dashboard JSON export at
  `grafana/dashboards/food-ordering-performance.json`.
- Dashboard **Food Ordering Application Performance** contains the request-rate, p95 latency,
  5xx rate and Pod availability/readiness panels (plus a status-code breakdown panel).
- Alert rule **Food Ordering p95 HTTP latency above 1s** (evaluation every 30s, `for: 2m`,
  minimum-traffic gate `and on() sum(rate(http_server_requests_seconds_count[5m])) > 0.01`,
  `noDataState: OK`) provisioned from file and visible in the Grafana ruler API output
  (`docs/evidence/q2-grafana-alert-rules.json`).

## Evidence collected in this repo (docs/evidence/)
- `q1-images.txt` — built image list with IDs and sizes
- `q1-compose-ps.txt` — full stack containers Running/Healthy
- `q1-menu-frontend.txt`, `q1-menu-backend.txt` — menu retrieval via frontend proxy and backend
- `q1-order-post.txt` — demo order accepted and stored in MySQL
- `q1-mysql-menu.txt`, `q1-mysql-orders.txt` — MySQL table dumps proving persistence
- `q1-health.txt` — backend health endpoint output
- `q2-metrics-full.txt`, `q2-metrics-http.txt` — `/actuator/prometheus` output with
  `http_server_requests_seconds_bucket/count` series
- `q2-prom-targets.json`, `q2-prom-target-summary.txt` — scrape target health
- `q2-promql-1-request-rate.json`, `q2-promql-2-p95-latency.json`,
  `q2-promql-3-5xx-rate.json` — outputs of the three required PromQL queries
- `q2-grafana-dashboards.json` — provisioned dashboard (uid `food-perf`)
- `q2-grafana-alert-rules.json`, `q2-grafana-rule-state.json` — provisioned alert rule and state

## How to reproduce
See the "Solution Guide" section of `README.md` (build/push commands, `kubectl apply` order,
access URLs, PromQL interpretations, alert demonstration and the evidence checklist).

## Application URLs (local verification run)
- Frontend: http://localhost:8081
- Backend: http://localhost:18080 (`/api/menu`, `/api/orders`, `/health`, `/actuator/prometheus`)
- Prometheus: http://localhost:19090 (targets and queries)
- Grafana: http://localhost:13000 (admin/admin), dashboard `Food Ordering Application Performance`

Kubernetes access (when a cluster is reachable): frontend NodePort 30080, Ingress host
`food-ordering.local`, Prometheus NodePort 30900, Grafana NodePort 30300.
