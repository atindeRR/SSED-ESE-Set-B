# Submission Evidence Index

All required examination evidence has been captured and verified.

| Folder | Captured Files | Description |
|---|---|---|
| `01-docker/` | `dockerhub-backend.png`, `dockerhub-frontend.png`, `docker-images.txt`, `docker-compose-ps.txt` | Docker Hub repository pages (`ren66612/campus-eats-backend`, `ren66612/campus-eats-frontend`), local image IDs, and running Docker Compose containers. |
| `02-kubernetes/` | `kubectl-pods.txt`, `kubectl-resources.txt`, `kubectl-deployed-images.txt` | `kubectl get pods`, deployments/services/PVCs/ConfigMap/Secret/Ingress, and published Docker Hub image references in `food-ordering`. |
| `03-application/` | `campus-eats-homepage.png`, `api-menu-response.txt`, `demo-order-response.txt` | Campus Eats frontend UI showing all 3 menu items, plus `/api/menu` and `POST /api/orders` JSON responses through Nginx proxy. |
| `04-prometheus/` | `prometheus-targets.png`, `promql-request-rate.png`, `promql-p95-latency.png`, `promql-5xx-rate.png` | Prometheus `/targets` (`food-ordering-backend` `UP`) and all 3 PromQL queries. |
| `05-grafana-dashboard/` | `grafana-dashboard.png`, `dashboard-summary.txt` | Rendered **Food Ordering Application Performance** dashboard (`ad4rp6g`) showing Request Rate, P95 Response Latency, HTTP 5xx Error Rate (`0 req/s`), and Pod Availability (`UP`), plus API metadata. |
| `06-grafana-alert/` | `grafana-alert-rule.png`, `alert-rule-verified.txt` | Rendered **High P95 API Latency** alert rule (`dg7mzpr6345j4b`) showing `Every 1m` evaluation, `2m` pending period, P95 latency query `A`, traffic safeguard query `B`, and API verification. |
