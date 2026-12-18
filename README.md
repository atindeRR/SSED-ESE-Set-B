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

# Solution & Deployment Documentation

- **Student Name:** Prateek Dubey
- **Roll Number:** 202401100400143
- **Section / Branch:** Section B — CSE (AI & ML)
- **GitHub Fork:** https://github.com/prateekdubey0777/SSED-ESE-Set-B
- **Solution Branch:** `solution-202401100400143`
- **Docker Hub Images:**
  - Backend: `prateekdubey0777/food-ordering-backend:1.0.0` (https://hub.docker.com/r/prateekdubey0777/food-ordering-backend)
  - Frontend: `prateekdubey0777/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/prateekdubey0777/food-ordering-frontend)

## Repository Implementation Summary

- **Dockerfiles (Multi-stage ARM64/AMD64):**
  - `backend/Dockerfile`: `maven:3.9.9-eclipse-temurin-17` build stage -> `eclipse-temurin:17-jre` runtime stage running as non-root `appuser`, exposing port `8080` with `/health` check.
  - `frontend/Dockerfile`: `node:20-alpine` Angular 18 production build (`dist/food-ui/browser`) -> `nginx:1.27-alpine` runtime serving static assets and proxying `/api/` and `/actuator/` to `http://backend:8080`.
- **Application Metrics Configuration:**
  - `backend/src/main/resources/application.properties`: Enabled `management.metrics.distribution.percentiles-histogram.http.server.requests=true` and SLO buckets so `/actuator/prometheus` exports `http_server_requests_seconds_bucket` required for `histogram_quantile(0.95, ...)`.
  - Configured MySQL JDBC connection using environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
- **Docker Compose (`docker-compose.yml`):**
  - Defines `mysql` (`mysql:8.0`), `backend`, and `frontend` with custom bridge network (`food-net`), named volume (`mysql_data`), health checks, and `.env` support.
- **Kubernetes Manifests (`k8s/`):**
  - `k8s/00-namespace.yaml`: `food-ordering` Namespace
  - `k8s/01-configmap.yaml`: `food-config` (`DB_HOST`, `DB_PORT`, `DB_NAME`, `SERVER_PORT`, `SPRING_DATASOURCE_URL` using `mysql.food-ordering.svc.cluster.local`)
  - `k8s/02-secret.yaml`: `food-secret` (MySQL credentials)
  - `k8s/03-database-pvc.yaml`: `mysql-pvc` (`1Gi`, `ReadWriteOnce`, default `standard` StorageClass)
  - `k8s/04-database.yaml`: `mysql` Deployment (`Recreate` strategy, resource limits, `mysqladmin ping` probes) & ClusterIP Service
  - `k8s/05-backend.yaml`: `backend` Deployment (`wait-for-mysql` initContainer, resource requests/limits, `/health` liveness & readiness probes) & ClusterIP Service (`backend:8080`)
  - `k8s/06-frontend.yaml`: `frontend` Deployment (resource requests/limits, `/` probes) & NodePort Service (`nodePort: 30080`)
  - `k8s/07-ingress.yaml`: `food-ingress` (`ingressClassName: nginx`)
- **Monitoring & Alerting (`prometheus/`, `grafana/`, `k8s/monitoring/`):**
  - `prometheus/prometheus.yml` & `k8s/monitoring/02-prometheus.yaml`: Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`, `kube-state-metrics`, and `prometheus`.
  - `k8s/monitoring/01-kube-state-metrics.yaml`: Deploys `kube-state-metrics` (`v2.13.0`) for backend Pod readiness metrics.
  - `grafana/dashboards/food-ordering-performance.json` & `k8s/monitoring/03-grafana.yaml`: Auto-provisions Prometheus datasource, dashboard **Food Ordering Application Performance**, and alert rule **High Backend P95 Latency (> 1s for 2m)**.
  - `grafana/alert-rule.yaml`: Defines the P95 latency > 1s (`for: 2m`, `interval: 30s`) alert rule with a minimum-traffic guard (`sum(rate(http_server_requests_seconds_count[2m])) > 0.05`) and `replaceNN: 0` reducer to prevent false/NaN alerts when traffic is idle.

## Commands to Run & Verify

### 1. Docker Compose (Local Verification)

```bash
docker compose build
docker compose up -d
# Frontend: http://localhost:4200
# Backend health: http://localhost:18080/health (or port 8080 if free)
```

### 2. Kubernetes Deployment (Minikube)

```bash
minikube start --driver=docker --memory=2200 --cpus=2
minikube addons enable ingress

kubectl apply -f k8s/
kubectl apply -f k8s/monitoring/

kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl get pods,svc -n monitoring
```

### 3. Accessing Applications & Monitoring UIs

```bash
# Terminal 1 - Frontend (http://localhost:4200)
kubectl port-forward -n food-ordering svc/frontend 4200:80

# Terminal 2 - Backend API & Actuator (http://localhost:8080/health, /actuator/prometheus)
kubectl port-forward -n food-ordering svc/backend 8080:8080

# Terminal 3 - Prometheus (http://localhost:9090)
kubectl port-forward -n monitoring svc/prometheus 9090:9090

# Terminal 4 - Grafana (http://localhost:3000, login: admin / admin)
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

Or via Minikube service URLs:

```bash
minikube service frontend -n food-ordering --url
minikube service prometheus -n monitoring --url
minikube service grafana -n monitoring --url
```

### 4. End-to-End Verification & Alert Demonstration Scripts

```bash
# Verify frontend, menu/order APIs, health probes, Prometheus targets, PromQL queries, and Grafana
bash scripts/verify-k8s.sh

# Demonstrate the Grafana latency alert rule transitioning inactive -> pending -> firing (auto-cleans up)
bash scripts/simulate-latency-alert.sh
```

## PromQL Queries & Explanation

1. **HTTP Request Rate (`req/s`):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the aggregate per-second rate of HTTP requests handled across all Spring Boot endpoints over a 5-minute window.

2. **95th Percentile HTTP Response Latency (`seconds`):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates histogram request duration buckets (`le`) across backend instances and estimates the 95th percentile response latency.

3. **HTTP 5xx Response Rate (`req/s`):**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of server-side `5xx` error responses per second (`or vector(0)` is used in Grafana to display `0` cleanly when no 5xx errors occur).

4. **Backend Pod Availability / Readiness (`kube-state-metrics`):**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Reports the count of Ready backend Pods in the `food-ordering` namespace.

