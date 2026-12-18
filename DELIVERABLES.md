# DELIVERABLES — Q1/Q2 Mapping (Verified)

**Student:** Sakshi Kumari — Roll `202401100400163`

Legend: **PASS** = verified with real runtime evidence in this workspace/run. **PASS (simulated)** = requirement demonstrated via the permitted simulated-metrics approach, clearly documented. **PARTIAL** = artifact exists but one sub-check was not runtime-verified. **NOT TESTED** = not executed.

## Q1 — Containerization and Kubernetes Deployment (50)

| Criterion (marks) | Deliverable / File | Verification / Evidence | Status |
|---|---|---|---|
| Frontend & backend Dockerfiles/builds (6) | `backend/Dockerfile`, `frontend/Dockerfile`, `backend/.dockerignore`, `frontend/.dockerignore`, `frontend/nginx.conf` | Both multi-stage builds completed successfully. Nginx serves SPA and proxies `/api`/`/actuator`. | **PASS** |
| Image tagging and registry push (4) | `k8s/05-backend.yaml`, `k8s/06-frontend.yaml`, Docker Hub links in `README.md` | Pushed `gravity0309/food-ordering-backend:1.0.0` (`sha256:b4b4...546`) and `gravity0309/food-ordering-frontend:1.0.0` (`sha256:90d6...2ce`). Placeholders replaced in manifests. | **PASS** |
| Namespace, Deployments and Services (10) | `k8s/00-namespace.yaml`, `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` | `kubectl apply` succeeded; all rollouts succeeded; all pods 1/1 Running; services listed with correct ports. Evidence: `evidence/q1/kubectl-apply.txt`, `rollout-*.txt`, `pods.txt`, `services.txt`. | **PASS** |
| ConfigMap and Secret (4) | `k8s/01-configmap.yaml`, `k8s/02-secret.yaml`, gitignored `k8s/02-secret.generated.yaml` | ConfigMap applied. Random 24/28-character alphanumeric credentials generated, written only to gitignored generated file, and applied as a Kubernetes Secret. No real secret committed. | **PASS** |
| MySQL PVC and persistence (4) | `k8s/03-database-pvc.yaml`, `k8s/04-database.yaml`, `MenuController.java` | PVC `mysql-pvc` Bound (1Gi, RWO, `standard`). Order inserted via API, read back via `GET /api/orders` and direct `mysql SELECT`. Orders persist through `JdbcTemplate`, not in-memory. | **PASS** |
| Ingress/NodePort and app connectivity (4) | `k8s/06-frontend.yaml`, `k8s/07-ingress.yaml`, `kind-config.yaml` | Frontend NodePort `http://localhost:30080` returned HTTP 200; browser screenshots show menu and order confirmation. Ingress manifest applied, but no ingress controller installed. | **PARTIAL** — NodePort PASS; Ingress host routing NOT TESTED |
| Resource requests/limits and health probes (4) | `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` | Deployments rolled out and readiness/liveness probes satisfied; `/health` returned `{"status":"ok"}`. | **PASS** |
| Demonstration and deployment evidence (4) | `evidence/q1/` | Real build/push logs, kubectl outputs, API/DB verification and two browser screenshots captured. | **PASS** |
| Documentation and submission quality (4) | `README.md`, `DELIVERABLES.md`, `SUBMISSION.md` | Actual URLs, digests, commands, evidence index, honest caveats and final checklist documented. | **PASS** |

## Q2 — Performance Monitoring, Dashboarding and Alerting (50)

| Criterion (marks) | Deliverable / File | Verification / Evidence | Status |
|---|---|---|---|
| Spring Boot Actuator & Prometheus metrics (6) | `backend/src/main/resources/application.properties`, `backend/pom.xml` | `/actuator/health` showed `db: UP`; `/actuator/prometheus` scraped successfully; histogram buckets enabled and p95 query returned data. | **PASS** |
| Prometheus scrape config & target verification (6) | `prometheus/prometheus.yml`, `k8s/08-monitoring-prometheus.yaml`, `k8s/11-kube-state-metrics.yaml` | Targets API shows `food-ordering-backend=up` and `kube-state-metrics=up`; browser screenshot captured. | **PASS** |
| Three PromQL queries and interpretation (8) | `README.md`, `evidence/q2/promql-results.txt`, `q1-request-rate.png`, `q2-p95-latency.png`, `q3-5xx-rate.png` | Real query outputs: rate `1.4696395750842557`, p95 `0.010995149791557187`, 5xx empty (no errors). Units and interpretation documented. | **PASS** |
| Grafana data source and dashboard panels (15) | `grafana/dashboards/food-ordering-dashboard.json`, `grafana/provisioning/**`, `k8s/09-monitoring-grafana.yaml`, `k8s/10-grafana-dashboard-configmap.yaml` | Datasource `Prometheus` verified via API. Dashboard loaded with 4 panels. Rate, p95 and readiness panels show data; 5xx panel correctly shows **No data** because there were no 5xx responses. Screenshot: `evidence/q2/grafana-dashboard.png`. | **PASS** |
| Alert rule configuration and demonstration (10) | `grafana/alert-rule-high-backend-p95-latency.yaml`, `k8s/09-monitoring-grafana.yaml`, `evidence/q2/grafana-alert-firing.png` | Rule provisioned with condition `($A > 1) && ($B > 0.01)`, `for: 2m`, 30s evaluation, min-traffic guard. Simulated expressions `vector(1.5)`/`vector(0.1)` produced UI state `Firing | for 2m` and `1 firing`. Original rule restored and UI returned to `Normal`. | **PASS (simulated)** |
| Documentation and evidence (5) | `README.md`, `evidence/runtime-status.txt`, `evidence/q1/**`, `evidence/q2/**` | Final runtime status plus all real command outputs/screenshots are committed. No fabricated evidence. | **PASS** |

## Summary

- Q1: 7 criteria PASS, 1 PARTIAL (Ingress routing not runtime-tested; NodePort connectivity passed).
- Q2: all 6 criteria PASS; alert demonstration is explicitly marked simulated because the backend rebuild was blocked by Maven Central `429` and the instruction was to preserve the working deployment.
- Natural p95 firing above 1 second: **NOT TESTED**. Normal measured p95 was ~0.011 s.
- Cleanup: **not executed** — deployment remains running for demonstration.

## Files Delivered

- Source/config: `backend/`, `frontend/`, `grafana/`, `prometheus/`
- Kubernetes: `k8s/*.yaml` (excluding the gitignored generated Secret)
- Cluster config: `kind-config.yaml`
- Docs/evidence: `README.md`, `DELIVERABLES.md`, `SUBMISSION.md`, `evidence/**`
- Safety: `.gitignore`, `.env.example` (no real secrets in Git)
