# Evidence collected on the submission machine

All artifacts below were generated during the final verification run of this project
(docker compose stack: MySQL + Spring Boot backend + Angular frontend + Prometheus + Grafana).

| File | What it proves |
|---|---|
| q1-images.txt | Both application images built and tagged with the intended registry names |
| q1-compose-ps.txt | Full stack containers Running (MySQL healthy) |
| q1-menu-frontend.txt | Menu retrieved through the frontend nginx proxy (`/api/menu`) |
| q1-menu-backend.txt | Menu retrieved directly from the backend service |
| q1-order-post.txt | Demo order accepted, persisted in MySQL with order id |
| q1-mysql-menu.txt | MySQL `menu` table contents |
| q1-mysql-orders.txt | MySQL `orders` table contents (order stored by the API) |
| q1-health.txt | Backend `/health` endpoint returns `{"status":"ok"}` |
| q2-metrics-full.txt | Full `/actuator/prometheus` exposition |
| q2-metrics-http.txt | `http_server_requests_seconds_bucket/count` series (histogram enabled) |
| q2-prom-targets.json / q2-prom-target-summary.txt | Prometheus scrape target for `food-ordering-spring` and its health |
| q2-promql-1-request-rate.json | Query 1 result (HTTP request rate) |
| q2-promql-2-p95-latency.json | Query 2 result (95th percentile latency) |
| q2-promql-3-5xx-rate.json | Query 3 result (HTTP 5xx rate) |
| q2-grafana-dashboards.json | Grafana dashboard `Food Ordering Application Performance` provisioned (uid `food-perf`) |
| q2-grafana-alert-rules.json | Grafana alert rule provisioned from file with expr, `for: 2m`, `noDataState: OK` |
| q2-grafana-rule-state.json | Alert rule evaluation state reported by the Grafana API |

Observed values at capture time: HTTP request rate ≈ 4.27 req/s, p95 latency ≈ 0.047 s,
HTTP 5xx rate empty (zero server errors), alert rule state Normal (no data resolves to OK).

Browser screenshots still to be attached by the student before Moodle submission:
frontend menu page, Grafana dashboard panels with data, Prometheus targets page,
Prometheus graph page for each of the three queries, and the Grafana alert rule page.

The Kubernetes cluster deployment could not be executed on this machine within the exam
window because image downloads for `minikube start` (~1.5 GB) were progressing at well under
1 MB/s. The manifests are complete and YAML-validated; `README.md` documents the exact
`kubectl apply` sequence, access URLs and verification commands to reproduce the deployment
on any available cluster, and `docker compose` verification of the same images, configuration,
schema, metrics, dashboard and alert rule is captured above.
