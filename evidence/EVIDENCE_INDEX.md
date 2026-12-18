# Evidence Index — SSED ESE Practical Examination (Set B / AI316B)

All screenshots below are genuine, full-screen captures from the live local environment stored in `evidence/`. Each file was individually opened and inspected for readability and accuracy.

| # | Screenshot Filename | What It Demonstrates | Corresponding Set B Requirement |
|---|---|---|---|
| 1 | `01-frontend-docker-build.png` | Multi-stage Angular 18 + Nginx 1.27 Alpine Docker build succeeding (`ayushuu/food-ordering-frontend:1.0.0`) | Q1 Part A — Frontend Dockerfile & Build |
| 2 | `02-backend-docker-build.png` | Multi-stage Maven 3.9 + Temurin 17 Docker build succeeding (`ayushuu/food-ordering-backend:1.0.0`) | Q1 Part A — Backend Dockerfile & Build |
| 3 | `03-docker-images.png` | Both tagged Docker images present locally with sizes (`73.9MB` frontend, `319MB` backend) | Q1 Part A — Image Tagging |
| 4 | `04-registry-images.png` | Both `ayushuu/food-ordering-frontend` and `ayushuu/food-ordering-backend` repositories published on Docker Hub | Q1 Part A — Registry Push |
| 5 | `05-namespace.png` | `food-ordering` Kubernetes Namespace `Active` | Q1 Part B — Namespace Creation |
| 6 | `06-pods.png` | All 3 Pods (`backend`, `frontend`, `mysql`) `1/1 Running` with `0` restarts | Q1 Part B — Pod Health & Readiness |
| 7 | `07-services.png` | `backend` (`ClusterIP :8080`), `mysql` (`ClusterIP :3306`), and `frontend` (`NodePort :30081`) Services | Q1 Part B — Kubernetes Services |
| 8 | `08-pvc.png` | `mysql-pvc` `Bound` to `standard` StorageClass (`1Gi`, `RWO`) | Q1 Part B — MySQL PVC & Persistence |
| 9 | `09-deployments.png` | `backend`, `frontend`, and `mysql` Deployments all `1/1` Ready and Available | Q1 Part B — Deployments |
| 10 | `10-application.png` | Campus Eats Angular frontend at `http://localhost:18080` showing menu items and live demo order confirmation (`FOOD-...`) | Q1 Part B — Frontend Accessibility & End-to-End Flow |
| 11 | `11-menu-api.png` | `GET /api/menu` via Nginx proxy returning 3 menu items | Q1 Part B — Menu API Verification |
| 12 | `12-demo-order.png` | `POST /api/orders` returning `Demo order received` with generated `FOOD-...` order ID (in-memory demo behavior) | Q1 Part B — Demo Order Verification |
| 13 | `13-actuator-metrics.png` | `/actuator/prometheus` exposing `http_server_requests_seconds_bucket` histogram metrics | Q2 Part A — Actuator & Micrometer Prometheus |
| 14 | `14-prometheus-targets.png` | Prometheus `/targets` showing `food-ordering-spring` and `kube-state-metrics` `UP` | Q2 Part A — Prometheus Scrape Configuration |
| 15 | `15-promql-request-rate.png` | PromQL Query 1 (`sum(rate(http_server_requests_seconds_count[5m]))`) graphed with live request rate data | Q2 Part A — PromQL Query 1 |
| 16 | `16-promql-p95-latency.png` | PromQL Query 2 (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`) graphed with live latency | Q2 Part A — PromQL Query 2 |
| 17 | `17-promql-5xx.png` | PromQL Query 3 (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`) showing empty/zero `5xx` error rate | Q2 Part A — PromQL Query 3 |
| 18 | `18-grafana-datasource.png` | Authenticated Grafana Prometheus data source (`http://prometheus.monitoring.svc.cluster.local:9090`) | Q2 Part B — Grafana Data Source |
| 19 | `19-grafana-dashboard.png` | Authenticated `Food Ordering Application Performance` dashboard showing all 4 populated panels | Q2 Part B — Grafana 4-Panel Dashboard |
| 20 | `20-grafana-alert-rule.png` | `Food Ordering High p95 Latency` alert rule (`> 1s` for `2m`, `> 0.01 req/s` traffic guard, `Normal` at `0.02121s`) | Q2 Part C — Grafana Alert Rule |
| 21 | `21-grafana-alert-evaluation.png` | Grafana Alerting rules list showing `Food Ordering Alerts` (`1 normal`, `1m` interval, `Provisioned`) | Q2 Part C & D — Alert Evaluation Status |
| 22 | `22-actuator-health-db.png` | `/actuator/health` showing `components.db` `UP` (`MySQL`, `validationQuery: isValid()`) | Q1 & Q2 — Verified Spring Boot JDBC MySQL Connection |
