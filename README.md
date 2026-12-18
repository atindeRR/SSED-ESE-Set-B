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


# Solution Implementation, Setup & Verification (Set B)

## 1. Repository & Docker Images

- **Forked Repository:** `https://github.com/CrackdCoder/SSED-ESE-Set-B`
- **Backend Image (Multi-stage Maven + Temurin 17 JRE Alpine):**
  - `ayush21chaudhary/food-ordering-backend:1.0.0` (`https://hub.docker.com/r/ayush21chaudhary/food-ordering-backend`)
- **Frontend Image (Multi-stage Node 20 Alpine + Nginx 1.27 Alpine):**
  - `ayush21chaudhary/food-ordering-frontend:1.0.0` (`https://hub.docker.com/r/ayush21chaudhary/food-ordering-frontend`)

### Build & Push Commands

```bash
docker build -t ayush21chaudhary/food-ordering-backend:1.0.0 -t ayush21chaudhary/food-ordering-backend:latest ./backend
docker build -t ayush21chaudhary/food-ordering-frontend:1.0.0 -t ayush21chaudhary/food-ordering-frontend:latest ./frontend

docker push ayush21chaudhary/food-ordering-backend:1.0.0
docker push ayush21chaudhary/food-ordering-backend:latest
docker push ayush21chaudhary/food-ordering-frontend:1.0.0
docker push ayush21chaudhary/food-ordering-frontend:latest
```

### Source & Configuration Updates

- [backend/Dockerfile](backend/Dockerfile) and [frontend/Dockerfile](frontend/Dockerfile): Multi-stage Docker builds separating build-time dependencies from minimal runtime images (non-root user in backend, Nginx reverse proxy in frontend).
- [backend/src/main/resources/application.properties](backend/src/main/resources/application.properties): Enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so Micrometer exports `http_server_requests_seconds_bucket` histograms at `/actuator/prometheus` alongside environment-variable-driven MySQL configuration.
- [backend/src/main/java/edu/lab/food/MenuController.java](backend/src/main/java/edu/lab/food/MenuController.java): Preserved all supplied endpoints (`/api/menu`, `/api/orders`, `/api/health`, `/health`) and added an optional `delayMs` query parameter (default `0`) on `/api/menu` for controlled latency-alert testing.
- [docker-compose.yml](docker-compose.yml): Configured local Compose stack (`mysql`, `backend`, `frontend`) with persistent volume and healthcheck.

---

## 2. Q1 — Kubernetes Deployment (`food-ordering` Namespace)

### Manifests (`k8s/`)

- [k8s/00-namespace.yaml](k8s/00-namespace.yaml): Namespace `food-ordering`
- [k8s/01-configmap.yaml](k8s/01-configmap.yaml): `food-config` (`DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL`)
- [k8s/02-secret.yaml](k8s/02-secret.yaml): `mysql-secret` (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`)
- [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml): `mysql-pvc` (`1Gi`, `ReadWriteOnce`, default StorageClass `standard`)
- [k8s/04-database.yaml](k8s/04-database.yaml): `mysql:8.0` Deployment (PVC mounted at `/var/lib/mysql`, `mysqladmin ping` probes) + ClusterIP Service `mysql:3306`
- [k8s/05-backend.yaml](k8s/05-backend.yaml): Spring Boot Deployment (env from `food-config` and `mysql-secret`, CPU/memory requests & limits, `livenessProbe` & `readinessProbe` on `/health:8080`, Prometheus scrape annotations) + ClusterIP Service `backend:8080`
- [k8s/06-frontend.yaml](k8s/06-frontend.yaml): Angular/Nginx Deployment (CPU/memory requests & limits, HTTP probes on `/`) + NodePort Service `frontend` (`80:30080`)
- [k8s/07-ingress.yaml](k8s/07-ingress.yaml): `food-ordering-ingress` routing `/` to `frontend:80`

### Cluster Setup & Deployment Commands

```bash
kind create cluster --name food-ordering --config kind-config.yaml
kubectl apply -f k8s/
kubectl rollout status deployment/mysql deployment/backend deployment/frontend -n food-ordering
kubectl get pods,svc,pvc,ingress -n food-ordering
```

### Verified Application URLs & API Checks

- **Frontend UI (NodePort):** `http://localhost:30080`
- **Menu API:** `GET http://localhost:30080/api/menu` -> returns 3 menu items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`)
- **Demo Order API:** `POST http://localhost:30080/api/orders` -> returns `{"orderId":"FOOD-...","items":[...],"message":"Demo order received"}`
- **Health Endpoints:**
  - `GET http://localhost:30080/api/health` -> `{"status":"ok"}`
  - `GET http://localhost:30080/actuator/health` -> `{"status":"UP","groups":["liveness","readiness"]}`
- **Prometheus Metrics:** `GET http://localhost:30080/actuator/prometheus` -> exposes `http_server_requests_seconds_bucket`, `http_server_requests_seconds_count`, and `http_server_requests_seconds_sum`.

---

## 3. Q2 — Monitoring, Grafana Dashboard & Alerting (`monitoring` Namespace)

### Monitoring Files

- [prometheus/prometheus.yml](prometheus/prometheus.yml): Scrape configuration for `food-ordering-spring` (`backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`), `kube-state-metrics`, and `prometheus`.
- [monitoring/00-namespace.yaml](monitoring/00-namespace.yaml): Namespace `monitoring`
- [monitoring/01-kube-state-metrics.yaml](monitoring/01-kube-state-metrics.yaml): `kube-state-metrics` v2.13.0 Deployment, RBAC, and Service
- [monitoring/02-prometheus.yaml](monitoring/02-prometheus.yaml): Prometheus v2.55.1 Deployment, ConfigMap, and NodePort Service (`9090:30090`)
- [monitoring/03-grafana-datasource-and-dashboards.yaml](monitoring/03-grafana-datasource-and-dashboards.yaml) & [monitoring/03b-grafana-dashboard-cm.yaml](monitoring/03b-grafana-dashboard-cm.yaml): Provisioned Prometheus datasource (`prometheus-ds`) and dashboard provider
- [grafana/food-ordering-dashboard.json](grafana/food-ordering-dashboard.json): Exported JSON for dashboard **Food Ordering Application Performance**
- [monitoring/04-grafana-alerting.yaml](monitoring/04-grafana-alerting.yaml) & [grafana/alert-rule.yaml](grafana/alert-rule.yaml): Provisioned Grafana Unified Alerting rule **High Backend p95 Latency (> 1s for 2m)**
- [monitoring/05-grafana.yaml](monitoring/05-grafana.yaml): Grafana v11.3.0 Deployment and NodePort Service (`3000:30030`, login `admin` / `admin`)

### Deploy Monitoring Stack

```bash
kubectl apply -f monitoring/
kubectl rollout status deployment/kube-state-metrics deployment/prometheus deployment/grafana -n monitoring
kubectl get pods,svc -n monitoring
```

- **Prometheus UI:** `http://localhost:30090` (Targets: `http://localhost:30090/targets` — `food-ordering-spring`, `kube-state-metrics`, and `prometheus` all `UP`)
- **Grafana UI:** `http://localhost:30030` (Dashboard: **Food Ordering Application Performance**, Alerting: `/alerting/list`)

### PromQL Queries & Interpretation

1. **HTTP request rate (req/s):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second HTTP request rate across all Spring Boot endpoints and status codes averaged over a 5-minute window (observed `~0.54 req/s` during load testing).

2. **95th percentile HTTP response latency (seconds):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates cumulative Micrometer latency histogram buckets across all routes and computes the 95th percentile latency in seconds (observed `~0.47s` baseline, `~1.76s` during controlled latency test).

3. **HTTP 5xx response rate (req/s):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures server-side `5xx` error throughput per second. Returns empty (`0` via `or vector(0)` in the dashboard panel) when no 5xx responses have occurred.

4. **Backend Pod readiness (via `kube-state-metrics`):**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Reports the number of Ready backend pods (`1`).

### Alert Rule Configuration & Controlled Test

- **Rule Name:** `High Backend p95 Latency (> 1s for 2m)` (`food-ordering-alerts`, evaluation interval `30s`, pending duration `for: 2m`)
- **Expressions:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - `C` (Math): `$A > 1 && $B > 0.05`
- **False-Alert Prevention:** Combining `$A > 1` with the minimum-traffic guard `$B > 0.05` (and `noDataState: OK`) ensures the alert will not trigger on idle traffic, `NaN` histogram divisions, or isolated cold-start spikes.
- **Controlled Latency Demonstration:**
  ```powershell
  $end = (Get-Date).AddSeconds(165)
  while ((Get-Date) -lt $end) {
    Invoke-RestMethod -Uri "http://localhost:30080/api/menu?delayMs=1600" | Out-Null
  }
  ```
  Verified via `/api/prometheus/grafana/api/v1/rules`: the rule transitioned from `Normal` -> `Pending` -> `Firing` (`p95 latency = 1.758s`, `request rate = 0.497 req/s`).
