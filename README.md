# Food Ordering System — SET B ESE SSED (AI316B)

Deployment and monitoring of the supplied Online Food Ordering System (Angular frontend + Spring Boot backend + MySQL) on Kubernetes, with Prometheus metrics, a Grafana dashboard and a p95-latency alert.

## Student / Repository Identity

| Field | Value |
|---|---|
| Student name | Sakshi Kumari |
| University roll number | 202401100400163 |
| Docker Hub username | `gravity0309` |
| GitHub username | `gravity0309` |
| Fork | https://github.com/gravity0309/SSED-ESE-Set-B |
| Instructor repository (upstream) | https://github.com/atindeRR/SSED-ESE-Set-B |
| Mandatory Pull Request | https://github.com/atindeRR/SSED-ESE-Set-B/pull/124 (open) |

## Runtime Status — VERIFIED (do not clean up)

The deployment is intentionally left running for demonstration.

- Docker Desktop daemon and registry authentication: **working** (hello-world pull and both image pushes succeeded).
- Kubernetes cluster: **Kind** cluster `ssed-setb`, context `kind-ssed-setb`, node `ssed-setb-control-plane Ready`.
- Application: `frontend`, `backend` and `mysql` pods **Running 1/1**; PVC `mysql-pvc` **Bound**.
- Monitoring: `prometheus`, `grafana` and `kube-state-metrics` pods **Running 1/1**; Prometheus targets `food-ordering-backend` and `kube-state-metrics` are **UP**.
- Grafana alert rule **restored** to the real PromQL expressions after the permitted simulated-metrics firing demo.
- Full captured output: `evidence/runtime-status.txt`.

### Live URLs

| Component | Verified URL | Notes |
|---|---|---|
| Application (frontend) | **http://localhost:30080** | Kind hostPort mapping to frontend NodePort 30080. |
| Backend API via port-forward | http://127.0.0.1:18080 | Use this, not `localhost:8080` (8080 was occupied by another local process). |
| Prometheus NodePort | http://localhost:30090 | `/-/ready` returned HTTP 200. |
| Prometheus via port-forward | http://127.0.0.1:19090 | Used for target/query evidence. |
| Grafana NodePort | http://localhost:30300 | `/api/health` returned HTTP 200 (Grafana 11.2.0). |
| Grafana via port-forward | **http://127.0.0.1:13001** | Login `admin` / `admin` (demo credentials). Used for dashboard/alert screenshots. |

### Docker Hub Images

| Image | Tag | Digest | URL |
|---|---|---|---|
| Backend | `gravity0309/food-ordering-backend:1.0.0` | `sha256:b4b4462dcb2403dbd71db7ef40d5148a6359092cd5f95077e556d1533f6ea546` | https://hub.docker.com/r/gravity0309/food-ordering-backend |
| Frontend | `gravity0309/food-ordering-frontend:1.0.0` | `sha256:90d67a7aed526608aebef0462e861e680a32d45aa48a14bb54ef9bc14715a2ce` | https://hub.docker.com/r/gravity0309/food-ordering-frontend |

Prometheus uses `quay.io/prometheus/prometheus:v2.54.1` because the Kind node hit a Docker Hub `429 Too Many Requests` rate limit during image pull. The image was mirrored to `gravity0309/prometheus:v2.54.1` first, but Docker Hub still rate-limited the node, so the official Quay.io image was used and is documented in `k8s/08-monitoring-prometheus.yaml`.

## Architecture

```mermaid
flowchart LR
  U[Browser] -->|NodePort :30080| FE[Angular Frontend / Nginx]
  FE -->|/api/* proxy| BESVC[backend Service :8080]
  U -->|/health, /api, /actuator| BESVC
  BESVC --> BE[Spring Boot Backend]
  BE -->|JDBC via K8s DNS| DBSVC[mysql Service :3306]
  DBSVC --> DB[(MySQL 8.0 + PVC)]

  PROM[Prometheus] -->|scrape /actuator/prometheus| BE
  KSM[kube-state-metrics] -->|pod metrics| PROM
  GRAF[Grafana] -->|PromQL| PROM
  GRAF --> DASH[Dashboard: 4 panels]
  GRAF --> ALERT[Alert: p95 > 1s for 2m]

  subgraph food-ordering namespace
    FE
    BESVC
    BE
    DBSVC
    DB
  end

  subgraph monitoring namespace
    PROM
    KSM
    GRAF
    DASH
    ALERT
  end
```

## What Was Implemented

### Q1 — Containerization and Kubernetes

- `backend/Dockerfile`: multi-stage Maven build -> JRE 17 runtime, non-root user, healthcheck, dependency layer caching.
- `frontend/Dockerfile`: multi-stage Node 20 build -> Nginx runtime; handles Angular application-builder output and SPA fallback.
- `frontend/nginx.conf`: serves the Angular SPA and proxies `/api/` and `/actuator/` to the backend service.
- `backend/src/main/java/edu/lab/food/MenuController.java`: MySQL-backed order persistence via `JdbcTemplate` (`CREATE TABLE IF NOT EXISTS orders`, `INSERT`, and `GET /api/orders` for verification). The menu remains an in-memory demo catalogue, as supplied.
- `backend/src/main/resources/application.properties`: MySQL env-var datasource, Actuator health/info/prometheus exposure, HTTP histogram buckets for `histogram_quantile`, and Hikari startup tolerance while MySQL boots.
- Kubernetes manifests in `k8s/`: namespace, ConfigMap, generated Secret (gitignored), 1Gi PVC, MySQL Deployment/Service, backend Deployment/Service, frontend Deployment/NodePort Service, Ingress, Prometheus, Grafana, dashboard/datasource/alert provisioning, and kube-state-metrics.
- `kind-config.yaml`: Kind cluster with hostPorts `30080`, `30090`, `30300`. Port `80`/`443` mappings were removed because those host ports were already in use.
- Real image names replaced in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml`.

### Q2 — Monitoring, Dashboard and Alert

- `prometheus/prometheus.yml` and `k8s/08-monitoring-prometheus.yaml`: scrape jobs for `backend.food-ordering.svc.cluster.local:8080` (`/actuator/prometheus`) and `kube-state-metrics.monitoring.svc.cluster.local:8080`.
- `grafana/dashboards/food-ordering-dashboard.json`: **Food Ordering Application Performance** dashboard with 4 panels:
  1. HTTP Request Rate
  2. 95th Percentile HTTP Response Latency
  3. HTTP 5xx Response Rate
  4. Backend Pod Readiness / Availability (using kube-state-metrics)
- `grafana/alert-rule-high-backend-p95-latency.yaml` and `k8s/09-monitoring-grafana.yaml`: alert **High Backend P95 Latency**, condition `($A > 1) && ($B > 0.01)`, `for: 2m`, evaluated every 30s. The second expression is a minimum-traffic guard.

## Commands Actually Used

### Cluster, images and secret

```powershell
# Kind cluster
kind create cluster --config kind-config.yaml --wait=300s
kubectl config current-context                 # kind-ssed-setb

# Images (built from supplied starter source)
docker build -t gravity0309/food-ordering-backend:1.0.0 ./backend
docker build -t gravity0309/food-ordering-frontend:1.0.0 ./frontend
docker push gravity0309/food-ordering-backend:1.0.0
docker push gravity0309/food-ordering-frontend:1.0.0

# Secure DB credentials: generated randomly, written only to gitignored
# k8s/02-secret.generated.yaml and applied to the cluster. No real secret is committed.
```

### Deployment

```powershell
kubectl apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml `
  -f k8s/02-secret.generated.yaml -f k8s/03-database-pvc.yaml `
  -f k8s/04-database.yaml -f k8s/05-backend.yaml `
  -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml

kubectl -n food-ordering rollout status deployment/mysql
kubectl -n food-ordering rollout status deployment/backend
kubectl -n food-ordering rollout status deployment/frontend

kubectl apply -f k8s/08-monitoring-prometheus.yaml `
  -f k8s/10-grafana-dashboard-configmap.yaml `
  -f k8s/09-monitoring-grafana.yaml `
  -f k8s/11-kube-state-metrics.yaml
```

To reproduce local access after a restart:

```powershell
kubectl port-forward -n food-ordering svc/backend 18080:8080 --address 127.0.0.1
kubectl port-forward -n monitoring svc/prometheus 19090:9090 --address 127.0.0.1
kubectl port-forward -n monitoring svc/grafana 13001:3000 --address 127.0.0.1
```

## Verification Results (real outputs)

| Check | Result | Evidence |
|---|---|---|
| Docker builds/pushes | SUCCESS; digests recorded above | `evidence/q1/docker-build-backend.txt`, `docker-build-frontend.txt`, `docker-push-backend.txt`, `docker-push-frontend.txt` |
| Pods Running/Ready | All 6 pods 1/1 Running | `evidence/q1/pods.txt`, `evidence/q2/monitoring-pods.txt`, `evidence/runtime-status.txt` |
| Services | backend ClusterIP, frontend NodePort 30080, mysql ClusterIP | `evidence/q1/services.txt` |
| PVC | `mysql-pvc` Bound, 1Gi, RWO, `standard` | `evidence/q1/pvc.txt` |
| Health / menu | `/health` = `{"status":"ok"}`; `/api/menu` returned 3 items | `evidence/q1/api-verification.txt` |
| Demo order + MySQL persistence | Order `FOOD-1797585689063` inserted; verified by `GET /api/orders` and direct `mysql SELECT` | `evidence/q1/api-verification.txt` |
| Browser UI | 3 menu cards rendered; order confirmation shown | `evidence/q1/frontend-menu.png`, `evidence/q1/frontend-order.png` |
| Prometheus targets | `food-ordering-backend=up`, `kube-state-metrics=up` | `evidence/q2/prometheus-targets.txt`, `prometheus-targets.png`, `evidence/runtime-status.txt` |
| Controlled traffic | 300 menu GETs + 60 order POSTs in 6.5s | `evidence/q2/traffic-generation.txt` |
| PromQL results | rate `1.4696395750842557`; p95 `0.010995149791557187`; 5xx empty (no errors) | `evidence/q2/promql-results.txt`, `q1-request-rate.png`, `q2-p95-latency.png`, `q3-5xx-rate.png` |
| Dashboard panels | 3 panels show data; 5xx panel shows **No data** because there were no 5xx responses; readiness panel shows `Ready` | `evidence/q2/grafana-dashboard.png`, `grafana-dashboard-panels.txt` |
| Alert fired | UI showed `Firing | for 2m | High Backend P95 Latency` and `1 firing` | `evidence/q2/grafana-alert-firing.png`, `alert-firing-state.txt`, `alert-simulated-rule.json` |
| Alert restored | Original PromQL restored; UI shows `Normal`, `1 normal` | `evidence/q2/grafana-alert-restored.png`, `alert-restored-state.txt`, `alert-rules-restored.json` |

### Required PromQL Queries

```promql
# 1. HTTP request rate (req/s)
sum(rate(http_server_requests_seconds_count[5m]))
# measured: 1.4696395750842557

# 2. 95th percentile HTTP response latency (seconds)
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
# measured: 0.010995149791557187

# 3. HTTP 5xx response rate (req/s)
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
# measured: empty result because no 5xx responses occurred (expected)
```

## Alert Demonstration — Important Caveat

The normal measured p95 was about **0.011 s**, far below the 1 s threshold. Building a temporary slow backend endpoint was attempted, but the Docker build failed because Maven Central returned `429 Too Many Requests` for `org.slf4j:slf4j-api:2.0.16`. Per the permitted simulated-metrics approach and the instruction not to spend time rebuilding the backend, the alert demonstration was performed by temporarily provisioning the same rule with simulated expressions:

- `A = vector(1.5)` (p95 = 1.5 s)
- `B = vector(0.1)` (request rate = 0.1 req/s, satisfying the minimum-traffic guard)
- condition unchanged: `($A > 1) && ($B > 0.01)`, `for: 2m`

Grafana showed the rule **Firing for 2m** with `1 firing`, captured in `evidence/q2/grafana-alert-firing.png`. The original ConfigMap was then reapplied and Grafana restarted; the restored rule uses real PromQL again and the UI shows **Normal**. This is explicitly a simulated alert demo, not a fabricated latency measurement.

## Known Limitations / Not Tested

- **Ingress host `food-ordering.local`**: `k8s/07-ingress.yaml` was applied, but no Ingress controller was installed; verification used the frontend NodePort instead. Ingress hostname routing is **NOT TESTED**.
- **Natural 1 s p95 firing**: **NOT TESTED** because the application is fast and the backend rebuild needed for a slow endpoint was blocked by Maven Central rate limiting. The permitted simulated-metrics demo covers the alert-state requirement.
- Grafana admin credentials are demo-only and should be changed outside this lab environment.
- Cleanup was intentionally **not** run; the deployment remains live.

## Evidence Index

- `evidence/runtime-status.txt` — final live status of Docker, Kubernetes, endpoints, targets and alert rule.
- `evidence/environment-status.txt` — historical early environment blockers, superseded by runtime-status.txt.
- `evidence/q1/` — Docker build/push logs, kubectl apply/rollout/pods/services/PVC, API + direct MySQL proof, frontend screenshots.
- `evidence/q2/` — monitoring apply/rollout, Prometheus targets and PromQL screenshots/results, traffic generation, kube-state-metrics, Grafana dashboard, firing and restored alert evidence.
- `DELIVERABLES.md` — criterion-by-criterion status map.
- `SUBMISSION.md` — student identity, links, checklist and PR description.

## Troubleshooting Notes

| Symptom | Resolution used |
|---|---|
| `localhost:8080` returned 404 for backend API | Port 8080 was occupied by an unrelated process; used `127.0.0.1:18080` port-forward instead. |
| Prometheus pod `ImagePullBackOff` | Docker Hub 429 on the Kind node; switched to `quay.io/prometheus/prometheus:v2.54.1`. |
| Readiness panel showed No data | Deployed kube-state-metrics and added its Prometheus scrape job. |
| 5xx panel shows No data | Expected: generated traffic produced no server errors. |
| Grafana port-forward broke after restart | Restarted the port-forward on `127.0.0.1:13001`. |
| PVC Pending | Kind's `standard` StorageClass (rancher.io/local-path) bound the PVC. |

---

## Appendix A - Upstream Set B Examination Instructions (preserved from instructor `master`)

The following content is the official Set B question paper and general instructions from the instructor repository's latest `master` branch. It is preserved verbatim from upstream (whose latest change removed the former "Examiner Notes" section). The project documentation above remains the submitted implementation record.

**Note on instruction 9:** the upstream text says "official Set A repository"; for this Set B submission, **Set B** is authoritative. This discrepancy was already noted in the original project documentation.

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

