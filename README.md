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

# Implementation, Deployment & Verification Documentation

## Architecture Overview

- **Frontend (`frontend/`)**: Angular 18 (`food-ordering-ui`) built with multi-stage Node 22 + Nginx 1.27 Alpine (`frontend/Dockerfile`). Nginx serves the static SPA and reverse-proxies `/api/` and `/actuator/` to `http://backend:8080`.
- **Backend (`backend/`)**: Spring Boot 3.3.5 (Java 17) REST API (`edu.lab.food.FoodApiApplication`, `edu.lab.food.MenuController`) built with multi-stage Maven 3.9.9 + Eclipse Temurin 17 JRE Alpine (`backend/Dockerfile`).
  - Endpoints: `/api/menu`, `/api/orders` (`GET`/`POST` persisted to MySQL), `/api/simulate-error`, `/api/health`, `/health`, `/actuator/health`, and `/actuator/prometheus`.
  - Micrometer HTTP server histograms (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) and SLO buckets (`50ms, 100ms, 250ms, 500ms, 1s, 2s, 5s`) are enabled for `http_server_requests_seconds_bucket`.
- **Database**: MySQL 8.0 with `ReadWriteOnce` PersistentVolumeClaim (`mysql-pvc`, 1Gi) in Kubernetes and named volume `mysql_data` in Docker Compose.
- **Monitoring**: Prometheus (`prom/prometheus:v2.55.1`), `kube-state-metrics` (`v2.13.0`), and Grafana (`grafana/grafana:11.3.0`) provisioned with the Prometheus datasource, the **Food Ordering Application Performance** dashboard (`grafana/dashboards/food-ordering-performance.json`), and the P95 latency alert rule (`grafana/provisioning/alerting/latency-alert.yaml`).

---

## Q1 — Docker & Kubernetes Setup

### 1. Docker Build & Docker Compose

```powershell
# Configure environment variables (customize passwords before use)
Copy-Item .env.example .env

# Build images and start full stack (mysql, backend, frontend, prometheus, grafana)
docker compose build
docker compose up -d
docker compose ps
```

- **Published Docker Hub Images**:
  - **Backend**: `mandiranirankari/food-ordering-backend:1.0` — https://hub.docker.com/r/mandiranirankari/food-ordering-backend
  - **Frontend**: `mandiranirankari/food-ordering-frontend:1.0` — https://hub.docker.com/r/mandiranirankari/food-ordering-frontend
- **Pull Published Images**:

```powershell
docker pull mandiranirankari/food-ordering-backend:1.0
docker pull mandiranirankari/food-ordering-frontend:1.0
```

- **Tag & Push Commands Used**:

```powershell
docker login
docker tag food-ordering-backend:1.0 mandiranirankari/food-ordering-backend:1.0
docker tag food-ordering-frontend:1.0 mandiranirankari/food-ordering-frontend:1.0
docker push mandiranirankari/food-ordering-backend:1.0
docker push mandiranirankari/food-ordering-frontend:1.0
```

- **Docker Compose Verification**:
  - Frontend UI: `http://localhost:4200/`
  - Backend Health: `http://localhost:8081/health` (host port configurable via `BACKEND_HOST_PORT`)
  - Menu API via Frontend Proxy: `http://localhost:4200/api/menu`
  - Prometheus: `http://localhost:9090`
  - Grafana: `http://localhost:3001` (host port configurable via `GRAFANA_HOST_PORT`, default login `admin` / value in `.env`)

To stop Docker Compose before switching to Minikube:

```powershell
docker compose down
```

### 2. Kubernetes Deployment (Minikube)

`k8s/05-backend.yaml` and `k8s/06-frontend.yaml` are configured to pull the published Docker Hub images (`mandiranirankari/food-ordering-backend:1.0` and `mandiranirankari/food-ordering-frontend:1.0`) directly with `imagePullPolicy: IfNotPresent`.

*(Optional for offline clusters or if Docker Hub returns `429 Too Many Requests` for unauthenticated pulls)* Load the tagged images into Minikube or configure an `imagePullSecret`:

```powershell
minikube image load mandiranirankari/food-ordering-backend:1.0
minikube image load mandiranirankari/food-ordering-frontend:1.0
```

Apply the application manifests in order:

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
# Optional if Ingress controller is enabled in Minikube:
# minikube addons enable ingress
# kubectl apply -f k8s/07-ingress.yaml
```

Verify resources in `food-ordering`:

```powershell
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

Access the frontend via Minikube NodePort or `kubectl port-forward`:

```powershell
# Option A: Minikube service URL (NodePort 30080)
minikube service frontend -n food-ordering --url

# Option B: Port-forward
kubectl port-forward -n food-ordering svc/frontend 8080:80
# Open http://localhost:8080 in your browser
```

Test Menu Retrieval & Order Placement:

```powershell
curl.exe http://localhost:8080/api/menu
curl.exe -X POST http://localhost:8080/api/orders -H "Content-Type: application/json" -d "{\"items\":[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]}"
curl.exe http://localhost:8080/api/orders
```

---

## Q2 — Prometheus & Grafana Monitoring

### 1. Deploy Monitoring Stack on Minikube

```powershell
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

Access Prometheus and Grafana UIs:

```powershell
# Prometheus (http://localhost:9090)
kubectl port-forward -n monitoring svc/prometheus 9090:9090

# Grafana (http://localhost:3000)
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

- **Prometheus Targets**: `http://localhost:9090/targets` — verify `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) and `kube-state-metrics` are `UP`.

### 2. Required PromQL Queries & Explanations

1. **HTTP Request Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total incoming HTTP requests per second across all endpoints averaged over a 5-minute rate window.

2. **95th Percentile HTTP Response Latency**:
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Calculates the 95th percentile response duration in seconds from Micrometer histogram buckets (`http_server_requests_seconds_bucket`).

3. **HTTP 5xx Response Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks the per-second rate of server-side HTTP 5xx errors over the last 5 minutes.

### 3. Grafana Dashboard & Alert Rule

- **Dashboard**: **Food Ordering Application Performance** (`grafana/dashboards/food-ordering-performance.json`, auto-provisioned into folder `Food Ordering`)
  1. **HTTP Request Rate Over Time** (`timeseries`)
  2. **95th Percentile HTTP Response Latency** (`timeseries`, threshold at `1s`)
  3. **HTTP 5xx Response Rate** (`timeseries`)
  4. **Backend Pod Readiness** (`stat`, using `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`)
- **Alert Rule**: **High P95 HTTP Response Latency (> 1s for 2m)** (`grafana/provisioning/alerting/latency-alert.yaml`)
  - **Condition**: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) and (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)` exceeding `1` second for `for: 2m`, evaluated every `30s`.
  - **Avoiding False Alerts on Zero Traffic**: The query requires a minimum traffic rate (`> 0.05` req/s, i.e., >3 requests/minute) via PromQL `and`, and the rule sets `noDataState: OK` and `execErrState: OK` so idle periods (`NaN` / empty series) never trigger false alarms.
  - **Controlled Latency Test**: Generate slow requests (`delayMs=1500` ms) for ~2.5 minutes to observe the alert transition from `Normal` to `Pending` to `Firing`:
    ```powershell
    1..90 | ForEach-Object { Invoke-WebRequest "http://localhost:8080/api/menu?delayMs=1500" -UseBasicParsing | Out-Null; Start-Sleep -Milliseconds 300 }
    ```
  - **Controlled 5xx Test** (optional, to populate Query 3 / Panel 3):
    ```powershell
    try { Invoke-WebRequest "http://localhost:8080/api/simulate-error" -UseBasicParsing } catch {}
    ```

---

## Examination Screenshot & Evidence Checklist

Capture the following screenshots for Moodle & Pull Request submission:

1. **Docker Build & Images**: Terminal output of `docker images` showing `food-ordering-backend:1.0` and `food-ordering-frontend:1.0` (and Docker Hub repository page after `docker push`).
2. **Kubernetes Pods, Services & PVC**: Terminal output of `kubectl get pods,svc,pvc -n food-ordering` showing `mysql`, `backend`, `frontend` `1/1 Running` and `mysql-pvc` `Bound`.
3. **Frontend Application & Demo Order**: Browser screenshot of Campus Eats (`http://localhost:8080`) showing the menu items, placed demo order confirmation banner (`FOOD-...`), and **Recent Persisted Orders** list.
4. **Spring Boot Metrics Endpoint**: Browser or `curl` output of `/actuator/prometheus` showing `http_server_requests_seconds_bucket` and `http_server_requests_seconds_count`.
5. **Prometheus Targets Page**: `http://localhost:9090/targets` showing `food-ordering-spring` and `kube-state-metrics` with state **UP**.
6. **Three PromQL Queries**: `http://localhost:9090/graph` screenshots executing Query 1 (request rate), Query 2 (p95 latency), and Query 3 (5xx rate).
7. **Grafana Dashboard**: `http://localhost:3000` showing **Food Ordering Application Performance** with all 4 panels populated with data.
8. **Grafana Alert Rule**: `http://localhost:3000/alerting/list` showing **High P95 HTTP Response Latency (> 1s for 2m)** configuration and its **Firing** (or evaluation) state during the controlled latency test.
