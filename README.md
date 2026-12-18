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

# Solution & Deployment Guide

## 1. Repository & Branching Workflow

1. Fork `https://github.com/atindeRR/SSED-ESE-Set-B` to your GitHub account (`tyagiarpit2024-droid/SSED-ESE-Set-B`).
2. Point `origin` to your fork:
   ```bash
   git remote set-url origin https://github.com/tyagiarpit2024-droid/SSED-ESE-Set-B.git
   git remote add upstream https://github.com/atindeRR/SSED-ESE-Set-B.git
   ```
3. Commit and push all changes to your fork, then open a Pull Request to `atindeRR/SSED-ESE-Set-B`.

---

## 2. Q1 — Docker Containerization & Kubernetes Deployment

### Part A — Multi-Stage Docker Builds & Registry Push

- **Backend Dockerfile:** [backend/Dockerfile](backend/Dockerfile) (`maven:3.9.9-eclipse-temurin-17` build stage -> `eclipse-temurin:17-jre-alpine` non-root runtime stage).
- **Frontend Dockerfile:** [frontend/Dockerfile](frontend/Dockerfile) (`node:20-alpine` Angular production build -> `nginx:1.27-alpine` runtime serving `/usr/share/nginx/html` and proxying `/api/` and `/actuator/` to `http://backend:8080`).

Build, tag, and push (replace `<dockerhub-user>` with your Docker Hub username if different from `tyagiarpit2024`):

```powershell
docker login
docker build -t <dockerhub-user>/food-ordering-backend:1.0.0 ./backend
docker build -t <dockerhub-user>/food-ordering-frontend:1.0.0 ./frontend
docker push <dockerhub-user>/food-ordering-backend:1.0.0
docker push <dockerhub-user>/food-ordering-frontend:1.0.0
```

> If using a local Kind cluster (`kind-ssed-lab`), you can also load the images directly without waiting for a pull:
> ```powershell
> kind load docker-image <dockerhub-user>/food-ordering-backend:1.0.0 --name ssed-lab
> kind load docker-image <dockerhub-user>/food-ordering-frontend:1.0.0 --name ssed-lab
> ```

### Part B — Kubernetes Manifests (`k8s/`)

| File | Resource | Purpose |
|---|---|---|
| `k8s/00-namespace.yaml` | Namespace | Creates `food-ordering` namespace |
| `k8s/01-configmap.yaml` | ConfigMap | Non-sensitive DB host (`mysql.food-ordering.svc.cluster.local`), port (`3306`), DB name (`food`), app port (`8080`), JDBC URL |
| `k8s/02-secret.yaml` | Secret | MySQL root/user credentials and Spring datasource credentials |
| `k8s/03-database-pvc.yaml` | PVC | `mysql-pvc` (1Gi, `ReadWriteOnce`) for MySQL data persistence |
| `k8s/04-database.yaml` | Deployment + ClusterIP Service | MySQL 8.0 (`mysql:3306`) with PVC mounted at `/var/lib/mysql` |
| `k8s/05-backend.yaml` | Deployment + ClusterIP Service | Spring Boot API (`backend:8080`), resource limits, `/health` liveness & readiness probes |
| `k8s/06-frontend.yaml` | Deployment + NodePort Service | Angular + Nginx (`frontend:80`, NodePort `30080`), resource limits |
| `k8s/07-ingress.yaml` | Ingress | Routes `/api` & `/actuator` -> `backend:8080`, `/` -> `frontend:80` |

Apply all manifests:

```powershell
kubectl apply -f k8s/
kubectl get pods,svc,pvc -n food-ordering
```

### Verification (Q1)

```powershell
# Port-forward frontend (or use http://localhost:30080 if NodePort is exposed)
kubectl port-forward -n food-ordering svc/frontend 8081:80

# Verify menu retrieval and demo order submission
curl http://localhost:8081/api/menu
curl -X POST http://localhost:8081/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

---

## 3. Q2 — Monitoring, Dashboarding & Alerting

### Part A — Prometheus & Application Metrics

- `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is enabled in `backend/src/main/resources/application.properties` so `http_server_requests_seconds_bucket` histograms are exported at `/actuator/prometheus`.
- Prometheus scrape config ([prometheus/prometheus.yml](prometheus/prometheus.yml)) targets `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080`.

Deploy monitoring stack (`monitoring` namespace):

```powershell
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

Access Prometheus & Grafana:
```powershell
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
# Grafana login: admin / admin
```

### PromQL Queries & Explanations

1. **HTTP Request Rate (req/s):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second rate of HTTP requests handled by the Spring Boot backend averaged over a 5-minute sliding window.

2. **95th Percentile HTTP Response Latency (seconds):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates per-second request counts across histogram buckets (`le`) over 5 minutes and calculates the 95th percentile response time (95% of requests complete faster than this value).

3. **HTTP 5xx Response Rate (req/s):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side 5xx HTTP error responses over the last 5 minutes.

### Part B — Grafana Dashboard

- Provisioned automatically via `k8s/monitoring/03-grafana.yaml` and exported in [monitoring/grafana-dashboard.json](monitoring/grafana-dashboard.json).
- Dashboard title: **Food Ordering Application Performance** with 4 panels:
  1. HTTP Request Rate Over Time
  2. 95th Percentile HTTP Response Latency
  3. HTTP 5xx Response Rate
  4. Backend Pod Availability / Readiness (`kube_pod_status_ready`)

### Part C — Grafana Alert Rule

- Provisioned via `k8s/monitoring/03-grafana.yaml` and exported in [monitoring/grafana-alert-rule.yaml](monitoring/grafana-alert-rule.yaml).
- **Rule Name:** `High 95th Percentile HTTP Latency`
- **Evaluation Interval:** `30s`, **For:** `2m` (fires only after 2 consecutive minutes).
- **False-Alert Prevention:** Combines `p95 latency > 1s` (`$C`) with a minimum-traffic guard `sum(rate(http_server_requests_seconds_count[5m])) > 0.05` (`$D`) using `$C && $D`, and sets `noDataState: OK`. When there are no requests, `histogram_quantile` returns `NaN` and the traffic guard prevents false alerts.
- **Controlled Test Condition:** Generate slow requests (>1s) for 2+ minutes using the `/api/slow?delayMs=1500` endpoint:
  ```powershell
  # Run in PowerShell for ~3 minutes while port-forwarding backend or frontend
  1..60 | ForEach-Object { curl.exe -s "http://localhost:8081/api/slow?delayMs=1500" > $null; Start-Sleep -Seconds 3 }
  ```
