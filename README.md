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

# Solution Implementation, Deployment & Verification Guide

- **Student Name:** Devendra Kumar Yadav
- **University Roll No.:** 202401100400079
- **Forked Repository:** https://github.com/Devendra4772/SSED-ESE-Set-B
- **Docker Hub Images:**
  - `https://hub.docker.com/r/devendra4772/food-backend` (`devendra4772/food-backend:1.0.0`)
  - `https://hub.docker.com/r/devendra4772/food-frontend` (`devendra4772/food-frontend:1.0.0`)

## 1. Repository & Deliverables Structure

| Component | Path | Purpose |
|---|---|---|
| Backend Dockerfile | `backend/Dockerfile` | Multi-stage Maven (`maven:3.9.9-eclipse-temurin-17`) -> JRE (`eclipse-temurin:17-jre-alpine`) build |
| Frontend Dockerfile | `frontend/Dockerfile` | Multi-stage Node (`node:20-alpine`) Angular 18 build -> Nginx (`nginx:1.27-alpine`) runtime |
| Docker Compose | `docker-compose.yml` | Local multi-container stack (MySQL 8.0 + Spring Boot + Angular/Nginx) |
| Kubernetes Manifests | `k8s/00-namespace.yaml` – `k8s/07-ingress.yaml` | Namespace `food-ordering`, ConfigMap, Secret, PVC, MySQL, Backend, Frontend, Ingress |
| Prometheus Config | `prometheus/prometheus.yml` | Scrape config for `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics` |
| Monitoring Stack | `monitoring/00-namespace.yaml` – `monitoring/03-grafana.yaml` | Prometheus, kube-state-metrics, Grafana datasource, dashboard & alert rule provisioning |
| Grafana Dashboard Export | `monitoring/food-ordering-dashboard.json` | Exported JSON for **Food Ordering Application Performance** |

---

## 2. Q1 Setup & Verification Commands

### Build & Tag Docker Images
```bash
docker build -t food-backend:1.0.0 ./backend
docker build -t food-frontend:1.0.0 ./frontend

# Tag and push to Docker Hub
docker tag food-backend:1.0.0 devendra4772/food-backend:1.0.0
docker tag food-frontend:1.0.0 devendra4772/food-frontend:1.0.0
docker push devendra4772/food-backend:1.0.0
docker push devendra4772/food-frontend:1.0.0
```

### Deploy to Kubernetes (`food-ordering` Namespace)
```bash
# If using Kind locally without pulling from registry:
kind load docker-image food-backend:1.0.0 food-frontend:1.0.0 --name ssed

kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
```

### Access & Functional Verification
```bash
kubectl port-forward -n food-ordering svc/frontend 8080:80
```
- Frontend UI: `http://localhost:8080/`
- Menu API: `curl http://localhost:8080/api/menu`
- Demo Order API:
  ```bash
  curl -X POST http://localhost:8080/api/orders \
    -H "Content-Type: application/json" \
    -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
  ```
- Health Endpoints: `/health` (`{"status":"ok"}`) and `/actuator/health` (`{"status":"UP","groups":["liveness","readiness"]}`)
- Prometheus Metrics Endpoint: `http://localhost:8080/actuator/prometheus` (exposes `http_server_requests_seconds_bucket`, `_count`, `_sum` via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`)

---

## 3. Q2 Monitoring, Dashboarding & Alerting Setup

### Deploy Monitoring Stack (`monitoring` Namespace)
```bash
kubectl apply -f monitoring/00-namespace.yaml
kubectl create configmap grafana-dashboard-food \
  --from-file=food-ordering-dashboard.json=monitoring/food-ordering-dashboard.json \
  -n monitoring --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f monitoring/01-prometheus.yaml -f monitoring/02-kube-state-metrics.yaml -f monitoring/03-grafana.yaml
kubectl get pods,svc -n monitoring
```

### Access Prometheus & Grafana
```bash
# Prometheus UI
kubectl port-forward -n monitoring svc/prometheus 9090:9090
# Open http://localhost:9090/targets  -> food-ordering-spring (UP), kube-state-metrics (UP)

# Grafana UI (credentials: admin / admin)
kubectl port-forward -n monitoring svc/grafana 3000:3000
# Open http://localhost:3000 -> Dashboards -> Food Ordering -> Food Ordering Application Performance
```

### PromQL Queries & Explanations

1. **HTTP Request Rate (`req/s`)**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the per-second rate of all HTTP requests handled by the Spring Boot backend averaged over a 5-minute window and sums across all endpoints/statuses.

2. **95th Percentile HTTP Response Latency (`s`)**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates Prometheus histogram bucket rates across labels by `le` (upper bound) and estimates the latency below which 95% of requests complete.

3. **HTTP 5xx Response Rate (`req/s`)**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of server-side error responses (`500`–`599`). In Grafana, `or vector(0)` is appended so the panel displays `0` when no `5xx` errors have occurred.

4. **Backend Pod Availability / Readiness**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Uses `kube-state-metrics` to track the number of `backend` Pods currently in `Ready=true` condition.

### Latency Alert Rule & No-Traffic False Alert Prevention

- **Rule Name:** `High 95th Percentile HTTP Latency`
- **Evaluation Interval:** `30s` | **Pending Duration (`for`):** `2m`
- **Condition:**
  ```promql
  histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))
  and
  (sum(rate(http_server_requests_seconds_count[2m])) > 0.05)
  ```
  Threshold: `> 1` second, with `noDataState: OK` and `execErrState: OK`.
- **Avoiding False Alerts on Zero Traffic:** When there are no incoming requests, `rate(http_server_requests_seconds_bucket[2m])` is `0` and `histogram_quantile` returns `NaN`. Combining the query with `(sum(rate(http_server_requests_seconds_count[2m])) > 0.05)` ensures the rule only evaluates above threshold when there is active traffic (> 0.05 req/s), otherwise returning empty (`NoData` -> `OK`).
- **Controlled Demonstration:** Generate slow requests via `GET /api/menu?delayMs=1500` every 2 seconds for ~2.5 minutes; the rule transitions `Normal` -> `Pending` -> `Firing` (`state: firing`, `alerting: 1`).
