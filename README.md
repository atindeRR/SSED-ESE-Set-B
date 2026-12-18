# SET B — ESE Question Paper SSED (AI316B)

## Task: Deployment of Fullstack Applications in Kubernetes

| Particular | Details |
|---|---|
| Task | Deployment and Monitoring of an Online Food Ordering System |
| Duration | 3 Hours |
| Maximum Marks | 100 |
| Questions | 2 (50 marks each) |

## General Instructions

1. Attempt both questions. Both questions are based on the **same Online Food Ordering application** supplied in the Set B starter project.
2. Use Minikube, Kind, or any available Kubernetes cluster.
3. Build and push application images to Docker Hub or another accessible container registry.
4. Use standard Kubernetes resources and YAML manifests. Do not use cloud-provider-specific services.
5. Use Ingress where available; otherwise use NodePort or `kubectl port-forward`.
6. Use the supplied Angular frontend, Java Spring Boot backend, and MySQL database as the application baseline.
7. You may modify the supplied source code and configuration to complete the tasks.
8. Submit source code, Dockerfiles, Kubernetes manifests, Prometheus configuration, Grafana dashboard export, screenshots, and a README containing commands and URLs.
9. **Fork the Repository:** Before cloning the starter project, students must fork the official Set A repository into their own GitHub account.

10. **Clone Your Fork:** Clone the forked repository to your local system. Do not directly clone the instructor's original repository.

11. **Work on Your Fork:** Complete all tasks, including Dockerfiles, Kubernetes manifests, Prometheus configuration, Grafana dashboard exports, and documentation, within your forked repository.

12. **Commit and Push:** Commit your changes regularly with meaningful commit messages and push them to your forked GitHub repository.

13. **Create a Pull Request:** Once all tasks are completed, create a Pull Request (PR) from your forked repository to the original instructor repository.

14. **PR Documentation:** Include your name, university roll number, deployment details, application URL, and a summary of completed tasks in the Pull Request description.

15. **Final Submission:** Submit the following on Moodle:
    - GitHub repository URL (forked repository).
    - Pull Request URL.
    - Completed project source code and configuration files.
    - Screenshots and evidence of successful deployment and monitoring.
    - README.md containing setup instructions, application URLs, and verification steps.

**Important:** Submission through a GitHub Pull Request is mandatory. Submissions without a valid Pull Request will be considered incomplete.

---

# Q1. Containerization and Kubernetes Deployment of the Online Food Ordering System (50 Marks)

## Scenario

A food delivery company wants to deploy an Online Food Ordering System. Customers can browse a sample menu, select food items, and place demo orders.

The supplied starter application contains:

- **Frontend:** Angular application.
- **Backend:** Java Spring Boot REST API.
- **Database:** MySQL configuration and service.
- **API endpoints:** `/api/menu`, `/api/orders`, `/health`, and `/actuator/prometheus`.

Your task is to containerize the application and deploy it on Kubernetes.

### Part A — Docker Containerization (10 Marks)

1. Review the supplied Angular and Spring Boot source code.
2. Create or optimize Dockerfiles for the Angular frontend and Spring Boot backend.
3. Use multi-stage builds to separate build-time and runtime environments.
4. Build and tag both images.
5. Push both images to Docker Hub or another accessible registry.
6. Configure the backend's MySQL connection using environment variables.

### Part B — Kubernetes Deployment (30 Marks)

Create and apply Kubernetes manifests to deploy the application.

1. Create a Namespace named `food-ordering`.
2. Create Deployments for frontend, backend, and MySQL.
3. Create ClusterIP Services for backend and MySQL.
4. Expose the frontend using Ingress or NodePort.
5. Create a ConfigMap for non-sensitive configuration such as database host, database name, and application port.
6. Create a Secret for MySQL credentials.
7. Create a PVC for MySQL data persistence.
8. Configure CPU and memory requests and limits for frontend and backend.
9. Configure liveness and readiness probes for the Spring Boot backend using `/health`.
10. Configure the backend to use Kubernetes Service DNS to connect to MySQL.
11. Verify that the frontend can retrieve the menu and submit a demo order through the backend.

### Verification

- `kubectl get pods -n food-ordering` shows the application Pods Running/Ready.
- `kubectl get svc -n food-ordering` shows the expected Services.
- `kubectl get pvc -n food-ordering` shows the database PVC Bound, where dynamic provisioning is available.
- The frontend is accessible through the configured URL or port-forward.
- The menu loads and a demo order request returns a successful response.

### Q1 Deliverables

- Angular and Spring Boot Dockerfiles.
- Docker image names and registry links.
- Namespace, Deployment, Service, ConfigMap, Secret, PVC, and Ingress/NodePort manifests.
- Screenshots or command output showing successful deployment.
- Application URL and test evidence for menu retrieval and demo order submission.

**Expected Outcome:** The Online Food Ordering frontend, backend, and MySQL database are containerized and deployed on Kubernetes, with working service connectivity, configuration, health probes, and persistent database storage.

### Q1 Marking Scheme

| Component | Marks |
|---|---:|
| Frontend and backend Dockerfiles/builds | 6 |
| Image tagging and registry push | 4 |
| Namespace, Deployments and Services | 10 |
| ConfigMap and Secret | 4 |
| MySQL PVC and persistence configuration | 4 |
| Ingress/NodePort and application connectivity | 4 |
| Resource requests/limits and health probes | 4 |
| Demonstration and deployment evidence | 4 |
| Documentation and submission quality | 4 |
| **Total** | **50** |

---

# Q2. Performance Monitoring, Dashboarding and Alerting for the Online Food Ordering System (50 Marks)

## Scenario

The Online Food Ordering System has been deployed successfully. The company wants to monitor API traffic, response latency, and server errors to ensure a responsive customer experience.

Continue working with the **same Online Food Ordering deployment from Q1**. Do not create a different application.

### Part A — Application Metrics and Prometheus (20 Marks)

1. Verify that the Spring Boot application exposes Prometheus-compatible metrics at `/actuator/prometheus`.
2. Ensure Spring Boot Actuator and the Micrometer Prometheus registry are enabled.
3. Configure Prometheus to scrape the backend Service in the `food-ordering` Namespace.
4. Verify that the backend scrape target is `UP`.
5. Execute and explain these PromQL queries. The metric names below are standard Micrometer HTTP server metric names; adapt them only if the deployed instrumentation differs.

**Query 1 — HTTP request rate**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**Query 2 — 95th percentile HTTP response latency**
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

**Query 3 — HTTP 5xx response rate**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

### Part B — Grafana Dashboard (15 Marks)

Connect Grafana to Prometheus and create a dashboard named **Food Ordering Application Performance**.

Include the following panels:

1. HTTP request rate over time.
2. 95th percentile HTTP response latency.
3. HTTP 5xx response rate.
4. Backend Pod availability or readiness, if kube-state-metrics is available.

For each panel, provide a meaningful title, correct query, and suitable visualization.

### Part C — Alerting (10 Marks)

Create one Grafana alert rule:

- Alert condition: 95th percentile HTTP response latency exceeds 1 second for 2 consecutive minutes.
- Use a minimum-traffic condition or explain how you avoid false alerts when there are no requests.
- Configure an alert evaluation interval and a meaningful rule name.
- Demonstrate the alert rule using a controlled test condition or simulated metric if necessary. External email delivery is not required.

### Part D — Verification and Documentation (5 Marks)

1. Demonstrate the Prometheus target status.
2. Demonstrate all dashboard panels with collected data.
3. Show the configured alert rule and its evaluation status.
4. Submit the Prometheus configuration, Grafana dashboard JSON export, screenshots, and PromQL queries.

### Q2 Deliverables

- Spring Boot metrics endpoint evidence.
- Prometheus scrape configuration.
- Three PromQL queries and their output screenshots.
- Grafana dashboard JSON export.
- Dashboard screenshots showing the required panels.
- Alert rule configuration and screenshot.
- Short README explaining how to reproduce the monitoring setup.

**Expected Outcome:** The deployed Online Food Ordering application is monitored through Prometheus, visualized in Grafana, and protected by a latency alert rule.

### Q2 Marking Scheme

| Component | Marks |
|---|---:|
| Spring Boot Actuator and Prometheus metrics | 6 |
| Prometheus scrape configuration and target verification | 6 |
| Three PromQL queries and interpretation | 8 |
| Grafana data source and dashboard panels | 15 |
| Alert rule configuration and demonstration | 10 |
| Documentation and evidence | 5 |
| **Total** | **50** |

---

## Examiner Notes

1. Students may use `kube-prometheus-stack` or manually deployed Prometheus and Grafana.
2. Prometheus must be able to reach the Spring Boot metrics endpoint through a Kubernetes Service or another documented in-cluster target.
3. Micrometer metric names and labels may vary with application versions and configuration. Accept equivalent working PromQL queries when students document the metrics exposed by their application.
4. Pod readiness metrics may require kube-state-metrics. If it is not available in the examination cluster, assess the application metrics panels and allow students to document the missing cluster-level exporter.
5. HPA is not required in this Set B paper.
6. Use the cluster's default StorageClass for PVC provisioning where available. If dynamic provisioning is unavailable, assess the PVC manifest and documented storage limitation fairly.
7. Award marks for working, verifiable configurations rather than the mere presence of YAML files.

---
---

# Submission — Set B: Online Food Ordering on Kubernetes + Monitoring

> Everything above this line is the unchanged exam statement. Everything below is the submission.
> **Student:** Saumya Sharma · **University roll no.:** 202401100400168 · **Branch/section:** 3rd-AIML-C
> **Fork:** https://github.com/pseud039/SSED-ESE-Set-B · **Report:** `docs/SSED-ESE-SetB-Report-Saumya-Sharma.docx`

## TL;DR — run it

```bash
# 0. cluster (kind) — maps NodePort 30080 (app) to localhost
kind create cluster --name food --config kind-config.yaml

# 1. Q1: app (images are public on Docker Hub)
kubectl apply -f k8s/
kubectl -n food-ordering rollout status deploy/mysql deploy/backend deploy/frontend
open http://localhost:30080            # or: kubectl -n food-ordering port-forward svc/frontend 8081:80

# 2. Q2: monitoring (kube-prometheus-stack via Helm + ServiceMonitor + dashboard + alert)
./scripts/deploy-monitoring.sh
kubectl -n monitoring port-forward svc/monitoring-grafana 3000:80 &                    # Grafana  admin/admin
kubectl -n monitoring port-forward svc/monitoring-kube-prometheus-prometheus 9091:9090 &  # Prometheus

# 3. traffic, checks, alert demo
./scripts/traffic.sh normal 300        # menu + orders, ~4 req/s
./scripts/verify.sh                    # all acceptance checks, exits non-zero on failure
./scripts/alert-demo.sh                # p95 > 1s -> Pending -> Firing -> back to Normal

# teardown
helm -n monitoring uninstall monitoring; kubectl delete ns food-ordering monitoring
kind delete cluster --name food
```

## URLs

| What | URL |
|---|---|
| Application (frontend, proxies `/api` and `/actuator` to the backend) | http://localhost:30080 (kind NodePort 30080) |
| Menu API / order API | http://localhost:30080/api/menu · `POST` http://localhost:30080/api/orders |
| Backend metrics | http://localhost:30080/actuator/prometheus |
| Grafana (admin / admin) | http://localhost:3000 → *Dashboards → Food Ordering → Food Ordering Application Performance* |
| Prometheus | http://localhost:9091 (port-forward; 9091 because 9090 was taken by a host Prometheus) |
| Ingress (only if an Ingress controller is installed) | http://food.localtest.me |

## Docker images (Q1 Part A)

| Image | Registry link |
|---|---|
| `pseud039/food-backend:1.0.0` (also `:latest`) | https://hub.docker.com/r/pseud039/food-backend |
| `pseud039/food-frontend:1.0.0` (also `:latest`) | https://hub.docker.com/r/pseud039/food-frontend |

```bash
docker build -t pseud039/food-backend:1.0.0  backend/
docker build -t pseud039/food-frontend:1.0.0 frontend/
docker push pseud039/food-backend:1.0.0 && docker push pseud039/food-frontend:1.0.0
```

- **Backend** (`backend/Dockerfile`): stage 1 `maven:3.9-eclipse-temurin-17` builds the jar (dependencies cached in their own layer); stage 2 `eclipse-temurin:17-jre-alpine` runs it as non-root user `app`. No Maven/JDK in the runtime image (96 MB compressed).
- **Frontend** (`frontend/Dockerfile`): stage 1 `node:20-alpine` runs `ng build --configuration production`; stage 2 `nginx:1.27-alpine` serves `dist/food-ui/browser` with the repo's `nginx.conf`. No Node in the runtime image (21 MB compressed).
- **MySQL connection via environment variables:** `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` (read by `application.properties`), set from the ConfigMap and Secret.

## Kubernetes design (Q1 Part B)

| File | Resources | Notes |
|---|---|---|
| `k8s/00-namespace.yaml` | Namespace `food-ordering` | |
| `k8s/01-configmap.yaml` | ConfigMap `food-config` | `DB_HOST`, `DB_PORT`, `DB_NAME`, `SERVER_PORT`, `SPRING_DATASOURCE_URL` (non-sensitive) |
| `k8s/02-secret.yaml` | Secret `mysql-secret` | `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` — **placeholder values from `.env.example`, not real credentials** |
| `k8s/03-database-pvc.yaml` | PVC `mysql-data` (1Gi, RWO) | default StorageClass (kind: `standard`, local-path) → Bound |
| `k8s/04-database.yaml` | Deployment + ClusterIP Service `mysql` | PVC at `/var/lib/mysql`, `Recreate` strategy, `mysqladmin ping` readiness |
| `k8s/05-backend.yaml` | Deployment + ClusterIP Service `backend` | requests 100m/256Mi, limits 1 CPU/512Mi; startup, readiness and liveness probes on `GET /health`; preStop delay |
| `k8s/06-frontend.yaml` | Deployment + NodePort Service `frontend` (30080) | requests 50m/32Mi, limits 250m/128Mi |
| `k8s/07-ingress.yaml` | Ingress `food.localtest.me` → `frontend:80` | needs an Ingress controller (see limitations) |

- **Service DNS:** the backend connects to `jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food`. The frontend's nginx proxies to `http://backend:8080`, which is why the Services are named `backend` and `mysql`.
- **Probes:** `/health` is the exam-required probe endpoint. It does **not** touch MySQL (verified: it stayed healthy while MySQL was scaled to 0). DB connectivity is proven separately by `GET /api/db-check`, which runs `SELECT 1` through the datasource.

## Q1 verification (evidence in `evidence/`)

```text
$ kubectl get pods -n food-ordering              # mysql, backend, frontend: 1/1 Running, 0 restarts
$ kubectl get svc  -n food-ordering              # backend ClusterIP 8080, mysql ClusterIP 3306, frontend NodePort 80:30080
$ kubectl get pvc  -n food-ordering              # mysql-data Bound 1Gi standard
$ curl -s localhost:30080/api/menu               # 3 items: Margherita Pizza, Veg Burger, Pasta Alfredo
$ curl -s -X POST localhost:30080/api/orders -H 'content-type: application/json' -d '{"items":[{"id":1}]}'
{"message":"Demo order received","items":[{"id":1}],"orderId":"FOOD-1797585042281"}
$ curl -s localhost:30080/api/db-check
{"database":"UP","select1":1,"schema":"food"}
```

- **Persistence:** a row written to MySQL survived `kubectl delete pod -l app=mysql` (`evidence/q1-persistence.txt`).
- **Cold start:** `kubectl delete ns food-ordering` then `kubectl apply -f k8s/` → all Pods Ready in 25 s, 0 restarts, no manual step (`evidence/q1-cold-start.txt`). The backend does not need MySQL to start (the connection pool is lazy), so there is no startup ordering deadlock.
- **Graceful degradation:** with the backend scaled to 0, the UI is still served (`200`) and `/api/menu` returns `502`, which the Angular error handler turns into a "Backend unavailable" message instead of a blank page (`evidence/q1-graceful-degradation.txt`).

## Q2 — Monitoring

### Part A — Metrics and Prometheus

- Actuator + `micrometer-registry-prometheus` are in `pom.xml`; `management.endpoints.web.exposure.include=health,info,prometheus`.
- **Source change:** `management.metrics.distribution.percentiles-histogram.http.server.requests=true` in `application.properties`. Without it Spring Boot does not emit `http_server_requests_seconds_bucket`, and Query 2 / the alert would have no data.
- **Scrape config:** `monitoring/servicemonitor-backend.yaml` (ServiceMonitor selecting Service `backend` port `http`, path `/actuator/prometheus`, every 15s in namespace `food-ordering`). `prometheus/prometheus.yml` is the equivalent standalone config targeting `backend.food-ordering.svc.cluster.local:8080` (`promtool check config` passes).
- **Target:** `serviceMonitor/food-ordering/food-backend/0  http://<pod-ip>:8080/actuator/prometheus  up` (`evidence/q2-promql.txt`).

### The three PromQL queries (results captured under ~2.4–11 req/s of generated traffic)

| # | Query | Result | What it means |
|---|---|---|---|
| 1 | `sum(rate(http_server_requests_seconds_count[5m]))` | `2.45` req/s under normal traffic; `6.45` in `q2-query1.png` (alert-test traffic still in the 5m window) | Total HTTP requests per second handled by the backend, averaged over the last 5 minutes and summed over all endpoints/status codes. It is the throughput / load indicator. |
| 2 | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `≈0.001–0.002` s normally (`q2-query2.png`: 0.00097 s); `≈1.7` s during the slow-traffic test | 95% of requests in the last 5 minutes finished faster than this. Buckets from all series are summed per `le` and the 95th percentile is interpolated. It is the user-facing (perceived) latency, and much more sensitive to slow outliers than an average. |
| 3 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | `0.138` errors/s during the fault test; `0` in `q2-query3.png` (taken >5 min after it) | Rate of server-error responses (status 500–599). An empty result means no 5xx happened, not that the query is broken; the dashboard uses `... or vector(0)` to show 0 instead of "No data". |

5xx fault test (`evidence/q2-5xx-demo.txt`): MySQL scaled to 0 → `/api/db-check` returned 40 × `503` → Query 3 = 0.138/s, all `{uri="/api/db-check", status="503"}` → MySQL scaled back to 1 and the backend reconnected on its own.

### Part B — Grafana dashboard "Food Ordering Application Performance"

Data source: Prometheus (`uid: prometheus`, `http://monitoring-kube-prometheus-prometheus.monitoring:9090`). Export: `grafana/food-ordering-dashboard.json` (provisioned from a ConfigMap labelled `grafana_dashboard=1`).

| Panel | Visualization | Query |
|---|---|---|
| HTTP request rate (req/s) | Time series, unit req/s | Query 1 |
| p95 HTTP response latency (user-facing) | Time series, unit seconds, red 1 s threshold line | Query 2 |
| HTTP 5xx error rate (errors/s) | Time series, unit req/s | Query 3 `or vector(0)` |
| Backend Pods Ready | Stat (red < 1, green ≥ 1) | `sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})` (kube-state-metrics) and `sum(up{namespace="food-ordering",service="backend"})` |

### Part C — Alert rule

File: `grafana/alert-rule.yaml` (Grafana-managed rule, provisioned from a ConfigMap labelled `grafana_alert=1`).

| Setting | Value |
|---|---|
| Name | **Food Ordering - p95 HTTP latency above 1s** (folder *Food Ordering*, group `food-ordering-latency`) |
| Evaluation interval | every **30s** |
| Condition | p95 latency (Query 2) **> 1 s** |
| Pending period (`for`) | **2m**: must stay above 1 s for 2 consecutive minutes |
| Minimum-traffic guard | `... and on() sum(rate(http_server_requests_seconds_count[5m])) > 0.1` |
| No data / error | `noDataState: OK`, `execErrState: Error` |

**Avoiding false alerts:** with no or very little traffic, `histogram_quantile` is computed from almost no samples (or returns NaN), so one slow request could push "p95" above 1 s. The `and on() ... > 0.1` clause returns an empty result unless traffic is above 0.1 req/s (6 requests/min), and an empty result is treated as **OK** (`noDataState: OK`), so an idle system never fires. The 2-minute pending period filters short spikes.

**Demonstration** (`scripts/alert-demo.sh`, log in `evidence/q2-alert-demo.txt`): normal traffic plus 3 req/s to the demo-only endpoint `/api/slow?ms=1500`:

```text
14:58:19 >>> starting slow traffic       p95 0.002 s   Normal
14:58:49                                 p95 1.627 s   Normal   (condition true, next evaluation)
14:59:20                                 p95 1.685 s   Pending
15:01:20                                 p95 1.712 s   Firing   (2 min after Pending)
15:04:20 >>> slow traffic stopped
15:08:53                                 p95 0.004 s   Firing   (slow requests left the 5m window)
15:09:23                                 p95 0.001 s   Normal   (resolved on the next evaluation)
```

Email delivery was not configured (not required). Alertmanager is disabled; alerting is Grafana-managed.

## Source changes (allowed by the exam, rule 7)

1. `application.properties`: latency histogram enabled (required for Query 2 and the alert); `application` metric tag.
2. `DiagnosticsController.java`: `GET /api/db-check` (SELECT 1, proves MySQL connectivity over Service DNS) and `GET /api/slow?ms=` (demo-only, capped at 5 s, used to trigger the latency alert). Probes still use `/health`.
3. No change to the menu/order logic or the Angular UI.

## Marking scheme → evidence

| Q | Component | Marks | Evidence |
|---|---|---:|---|
| Q1 | Frontend and backend Dockerfiles/builds | 6 | `backend/Dockerfile`, `frontend/Dockerfile`, `evidence/q1-docker-images.txt` |
| Q1 | Image tagging and registry push | 4 | `evidence/q1-docker-push.txt`, `evidence/q1-dockerhub-backend.png`, `evidence/q1-dockerhub-frontend.png`, Docker Hub links above |
| Q1 | Namespace, Deployments and Services | 10 | `k8s/00,04,05,06`, `evidence/q1-get-all.txt`, `evidence/q1-cold-start.txt` |
| Q1 | ConfigMap and Secret | 4 | `k8s/01,02`, `evidence/q1-config.txt` |
| Q1 | MySQL PVC and persistence configuration | 4 | `k8s/03,04`, `evidence/q1-pvc.txt`, `evidence/q1-persistence.txt` |
| Q1 | Ingress/NodePort and application connectivity | 4 | `k8s/06,07`, `evidence/q1-curl.txt`, `evidence/q1-ui-menu.png`, `evidence/q1-ui-order.png` |
| Q1 | Resource requests/limits and health probes | 4 | `k8s/05,06`, `evidence/q1-describe-backend.txt` |
| Q1 | Demonstration and deployment evidence | 4 | `evidence/q1-*`, `scripts/verify.sh` output in `evidence/verify.txt` |
| Q1 | Documentation and submission quality | 4 | this README, PR description |
| Q2 | Spring Boot Actuator and Prometheus metrics | 6 | `pom.xml`, `application.properties`, `evidence/q1-curl.txt`, `evidence/verify.txt` |
| Q2 | Prometheus scrape configuration and target verification | 6 | `monitoring/servicemonitor-backend.yaml`, `prometheus/prometheus.yml`, `evidence/q2-promql.txt`, `evidence/q2-prometheus-target.png` |
| Q2 | Three PromQL queries and interpretation | 8 | table above, `evidence/q2-promql.txt`, `evidence/q2-5xx-demo.txt`, `evidence/q2-query{1,2,3}.png` |
| Q2 | Grafana data source and dashboard panels | 15 | `grafana/food-ordering-dashboard.json`, `evidence/q2-dashboard.png` |
| Q2 | Alert rule configuration and demonstration | 10 | `grafana/alert-rule.yaml`, `evidence/q2-alert-rule.png`, `evidence/q2-alert-firing.png`, `evidence/q2-alert-normal.png`, `evidence/q2-alert-demo.txt` |
| Q2 | Documentation and evidence | 5 | this README (TL;DR + Q2 sections), `scripts/deploy-monitoring.sh` |
| | **Total** | **100** | |

## Assumptions and limitations

- **Cluster:** kind (single node, Kubernetes v1.37) on a 7.5 GB RAM laptop. `kind-config.yaml` maps NodePort 30080 to localhost.
- **Ingress:** `k8s/07-ingress.yaml` is valid (server-side dry run passes) but no Ingress controller was installed, to save memory, so the frontend is served through the **NodePort** (allowed by General Instruction 5). To use the Ingress: install ingress-nginx for kind; `kind-config.yaml` already maps port 80 and labels the node `ingress-ready=true`.
- **Images in kind:** the cluster runs the same images that were pushed to Docker Hub (`kind load docker-image`, `imagePullPolicy: IfNotPresent`). On another cluster they are pulled from Docker Hub.
- **Secret:** committed with placeholder values from `.env.example`. For real use: `kubectl create secret generic mysql-secret -n food-ordering --from-env-file=.env`.
- **Monitoring stack:** kube-prometheus-stack trimmed for a small cluster (`monitoring/kube-prometheus-stack-values.yaml`): no Alertmanager, no node-exporter, no default rules. kube-state-metrics is enabled for the Pod-readiness panel.
- **`/health` does not check MySQL**; DB connectivity is shown with `/api/db-check`.
- **Orders are not persisted** (starter app behaviour, unchanged). The MySQL PVC is proven with a marker table. `orderId` uses a millisecond timestamp, so two orders in the same millisecond could share an ID.
- **HPA:** not required in Set B; none added.
