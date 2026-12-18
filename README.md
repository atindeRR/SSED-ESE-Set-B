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

## Submission Details, Setup Instructions & Verification

- **Student Name:** Naitik Kukreja
- **University Roll Number:** 202401100400120
- **Course / Branch / Section:** B.Tech CSE (AI & ML) — Section B
- **Forked Repository:** https://github.com/Naitik4141/SSED-ESE-Set-B
- **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/42
- **Docker Hub Images (Multi-Arch `linux/amd64`, `linux/arm64`):**
  - `naitik4141/food-backend:1.0` — https://hub.docker.com/r/naitik4141/food-backend
  - `naitik4141/food-frontend:1.0` — https://hub.docker.com/r/naitik4141/food-frontend

### Q1 — Containerization, Docker Hub & Kubernetes Deployment (`food-ordering`)
```bash
# 1. Build and push multi-stage, multi-arch images (or standard docker build/push)
docker buildx build --platform linux/amd64,linux/arm64 -t naitik4141/food-backend:1.0 --push ./backend
docker buildx build --platform linux/amd64,linux/arm64 -t naitik4141/food-frontend:1.0 --push ./frontend

# 2. Deploy Kubernetes resources into the food-ordering namespace
kubectl apply -f ./k8s/
kubectl get deployments,pods,svc,pvc,cm,secret,ingress -n food-ordering

# 3. Verify frontend, MySQL DB health, menu retrieval, and demo order submission
curl -s http://localhost:30080/health
curl -s http://localhost:30080/actuator/health
curl -s http://localhost:30080/api/menu
curl -s -X POST -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' \
  http://localhost:30080/api/orders
```

- **Deployed URLs (Kind `food-cluster`):**
  - **Frontend UI & API Proxy (`NodePort 30080` / Ingress `food.local`):** `http://localhost:30080`
  - **Prometheus UI & Targets (`NodePort 30090`):** `http://localhost:30090` (`/targets`)
  - **Grafana UI (`NodePort 30030`, login `admin` / `admin`):** `http://localhost:30030`

### Q2 — Prometheus Monitoring, PromQL Queries, Dashboard & Alerting (`monitoring`)
```bash
# 1. Verify Spring Boot Prometheus metrics endpoint
curl -s http://localhost:30080/actuator/prometheus | grep -E "^http_server_requests_seconds" | head -n 20

# 2. Deploy Prometheus, kube-state-metrics, and Grafana (with auto-provisioned datasource & dashboard)
kubectl apply -f ./prometheus/monitoring-k8s.yaml
kubectl get pods,svc -n monitoring

# 3. Generate controlled slow (>1s) & 5xx test traffic for PromQL / Alert verification
curl -s "http://localhost:30080/api/menu?delayMs=1350" >/dev/null
curl -s -X POST -H 'Content-Type: application/json' -d '{"simulateError":true}' http://localhost:30080/api/orders
```

#### Verified PromQL Queries
1. **HTTP Request Rate (`0.3554 req/sec` during mixed load):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates total per-second HTTP throughput across all Spring Boot endpoints and status codes over a 5-minute window.
2. **95th Percentile HTTP Response Latency (`1.3454 s` under controlled delay):**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Aggregates cumulative Micrometer histogram buckets (`le`) enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true` and interpolates the 95th percentile latency.
3. **HTTP 5xx Response Rate (`0.0748 req/sec` during controlled 500 injection):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side `5xx` error responses per second (`0` under normal traffic; `or vector(0)` in Grafana to display baseline zero).

#### Grafana Dashboard & Latency Alert Rule
- **Dashboard (`Food Ordering Application Performance`):** Exported at `prometheus/food-ordering-dashboard.json` (4 panels: HTTP Request Rate Over Time, 95th Percentile HTTP Response Latency, HTTP 5xx Response Rate, Backend Pod Availability / Readiness via `kube-state-metrics`).
- **Alert Rule (`High HTTP 95th Percentile Latency (> 1s)`):** Exported at `prometheus/latency-alert-rule.json` (`for: 2m`, 30s evaluation interval, minimum-traffic guard `and on() (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)` to prevent false alerts when idle; observed live transitioning to `Firing` at `1.33157 s`).

### Evidence Screenshots (`screenshots/`)
- **Q1:** `Q1_Docker_Images_Hub.png`, `Q1_Kubernetes_Pods.png`, `Q1_Kubernetes_Probes.png`, `Q1_App_Browser.png`, `Q1_API_Orders_Success.png`
- **Q2:** `Q2_Metrics_Endpoint.png`, `Q2_Prometheus_Targets_UP.png`, `Q2_PromQL_Query_1.png`, `Q2_PromQL_Query_2.png`, `Q2_PromQL_Query_3.png`, `Q2_Grafana_Datasources.png`, `Q2_Grafana_Dashboard.png`, `Q2_Grafana_Alert.png`
