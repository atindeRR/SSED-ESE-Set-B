# DELIVERABLES — Q1/Q2 Mapping (Actual)

Legend: **PASS** = verified with real evidence in this workspace/run. **FAIL** = attempted and failed. **BLOCKED** = cannot execute due to missing environment/tool/access. **NOT TESTED** = not executed.

## Q1 — Containerization and Kubernetes Deployment (50)

| Criterion (marks) | Deliverable / File | Verification / Evidence | Status |
|---|---|---|---|
| Frontend & backend Dockerfiles/builds (6) | `backend/Dockerfile`, `frontend/Dockerfile`, `backend/.dockerignore`, `frontend/.dockerignore`, `frontend/nginx.conf` | Static review: multi-stage builds present; backend runtime non-root + healthcheck; frontend builds Angular and serves via Nginx with SPA fallback + `/api` proxy. **No Docker daemon available to build images.** | BLOCKED (files ready) |
| Image tagging and registry push (4) | `README.md` (commands), image names use placeholder `DOCKERHUB_USERNAME/food-ordering-*:1.0.0` | **No Docker daemon / no registry credentials.** No push performed. Real image names/registry URLs must be recorded after push. | BLOCKED |
| Namespace, Deployments and Services (10) | `k8s/00-namespace.yaml`, `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` | YAML parse validation PASS (`evidence/q2/manifest-validation.txt`). Live `kubectl apply/get` BLOCKED (no cluster). | BLOCKED (manifests validated) |
| ConfigMap and Secret (4) | `k8s/01-configmap.yaml`, `k8s/02-secret.yaml` (demo template) | YAML parse PASS. Secret contains demo placeholders only + generation instructions; no real secrets committed. | PASS (manifest/template) / BLOCKED (runtime) |
| MySQL PVC and persistence (4) | `k8s/03-database-pvc.yaml`, PVC mount in `k8s/04-database.yaml` | YAML parse PASS. Uses default StorageClass (omitted `storageClassName`). PVC binding not verifiable without cluster. | BLOCKED (runtime) |
| Ingress/NodePort and app connectivity (4) | `k8s/06-frontend.yaml` (NodePort 30080), `k8s/07-ingress.yaml` (nginx ingress) | YAML parse PASS. Live connectivity not verifiable. | BLOCKED (runtime) |
| Resource requests/limits and health probes (4) | `k8s/05-backend.yaml`, `k8s/06-frontend.yaml`, `k8s/04-database.yaml` | Static check: frontend/backend CPU+memory requests/limits set; backend readiness+liveness probes use HTTP GET `/health:8080`. | PASS (manifest) / BLOCKED (runtime) |
| Demonstration and deployment evidence (4) | `evidence/q1/` (placeholder for real outputs) | No live deployment possible. No screenshots fabricated. | BLOCKED |
| Documentation and submission quality (4) | `README.md`, `DELIVERABLES.md`, `SUBMISSION.md`, `.env.example`, `.gitignore` | Docs created with real commands, architecture, troubleshooting, limitations. | PASS |

## Q2 — Performance Monitoring, Dashboarding and Alerting (50)

| Criterion (marks) | Deliverable / File | Verification / Evidence | Status |
|---|---|---|---|
| Spring Boot Actuator & Prometheus metrics (6) | `backend/src/main/resources/application.properties`, `backend/pom.xml` | Config enables actuator health/info/prometheus, health probes, prometheus export, and HTTP histogram buckets. `/actuator/prometheus` endpoint not runtime-verified (no running app). | PASS (config) / BLOCKED (runtime) |
| Prometheus scrape config & target verification (6) | `prometheus/prometheus.yml`, `k8s/08-monitoring-prometheus.yaml` | Scrape job `food-ordering-backend` targets `backend.food-ordering.svc.cluster.local:8080` with `metrics_path: /actuator/prometheus`. YAML parse PASS. Target UP not verifiable without cluster. | PASS (config) / BLOCKED (runtime) |
| Three PromQL queries and interpretation (8) | `README.md` (queries + explanations + units) | Queries present and match required metrics; interpretations documented. Actual query outputs not captured (no running Prometheus). | PASS (documented) / BLOCKED (live output) |
| Grafana data source and dashboard panels (15) | `grafana/dashboards/food-ordering-dashboard.json`, `grafana/provisioning/datasources/datasource.yaml`, `grafana/provisioning/dashboards/dashboards.yaml`, `k8s/09-monitoring-grafana.yaml`, `k8s/10-grafana-dashboard-configmap.yaml` | Dashboard JSON valid; 4 panels: request rate, p95 latency, 5xx rate, backend pod readiness/availability (kube-state-metrics noted). Units/thresholds/titles set. Live Grafana screenshots BLOCKED. | PASS (artifact) / BLOCKED (runtime) |
| Alert rule configuration and demonstration (10) | `grafana/alert-rule-high-backend-p95-latency.yaml`, `k8s/09-monitoring-grafana.yaml` | Rule "High Backend P95 Latency": p95 > 1s for 2m, eval every 30s, min-traffic guard (`rate(...) > 0.01`). No-data = OK. Live firing demonstration BLOCKED. | PASS (config) / BLOCKED (demo) |
| Documentation and evidence (5) | `README.md`, `evidence/environment-status.txt`, `evidence/q2/manifest-validation.txt` | Real environment/validation evidence captured. Runtime evidence missing due to blockers. | PARTIAL |

## Files Delivered

- Source/config: `backend/`, `frontend/`
- Docker: `backend/Dockerfile`, `backend/.dockerignore`, `frontend/Dockerfile`, `frontend/.dockerignore`, `frontend/nginx.conf`
- Kubernetes: `k8s/*.yaml`
- Monitoring: `prometheus/prometheus.yml`, `grafana/dashboards/food-ordering-dashboard.json`, `grafana/provisioning/**`, `grafana/alert-rule-high-backend-p95-latency.yaml`
- Docs/evidence: `README.md`, `DELIVERABLES.md`, `SUBMISSION.md`, `evidence/**`
- Safety: `.gitignore`, `.env.example` (no real secrets)
