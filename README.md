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

# Implementation, Deployment & Monitoring Runbook

## Architecture & Repository Layout

- **Frontend (`frontend/`):** Angular 18 standalone SPA (`Campus Eats`) built with `@angular-devkit/build-angular:application` (output in `dist/food-ui/browser`) and served by Nginx (`frontend/nginx.conf`), proxying `/api/` and `/actuator/` to `http://backend:8080`.
- **Backend (`backend/`):** Java 17 Spring Boot 3.3.5 REST API exposing `/api/menu`, `/api/orders`, `/api/health`, `/health`, and Actuator endpoints `/actuator/health`, `/actuator/info`, and `/actuator/prometheus` with histogram buckets enabled (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).
- **Database:** MySQL 8.0 (`mysql` ClusterIP Service in namespace `food-ordering`, database `food`, persisted via `mysql-pvc`).
- **Kubernetes Manifests (`k8s/`):** Core Q1 manifests (`00-namespace.yaml` through `07-ingress.yaml`) and Q2 monitoring stack (`k8s/monitoring/`).
- **Monitoring (`prometheus/`, `grafana/`):** Prometheus scrape configuration (`prometheus/prometheus.yml`), exported Grafana dashboard (`grafana/food-ordering-dashboard.json`), and provisioned latency alert rule (`grafana/alert-rule-high-p95-latency.yaml`).

## Prerequisites

- **Docker Desktop** (tested with Docker Engine `29.8.2`) with **Kubernetes** enabled (`docker-desktop` context, tested on `v1.36.1`)
- **kubectl** CLI configured for the local cluster
- **Docker Hub account** (`harshit289`) for pushing container images
- *(Optional for local builds outside Docker)* Node.js (`v24.13.0`) and npm (`11.19.1`)

---

## Q1 Part A — Docker Containerization & Local Compose

### Docker Images
- **Backend image:** `harshit289/food-ordering-backend:1.0.0` (multi-stage: `maven:3.9.9-eclipse-temurin-17` build → `eclipse-temurin:17-jre-alpine` non-root runtime)
- **Frontend image:** `harshit289/food-ordering-frontend:1.0.0` (multi-stage: `node:20-alpine` production build → `nginx:1.27-alpine` runtime)

### Build, Tag, and Push Commands
```powershell
# Build images locally
docker build -t harshit289/food-ordering-backend:1.0.0 ./backend
docker build -t harshit289/food-ordering-frontend:1.0.0 ./frontend

# Push to Docker Hub (requires docker login)
docker login
docker push harshit289/food-ordering-backend:1.0.0
docker push harshit289/food-ordering-frontend:1.0.0
```

### Local Verification with Docker Compose
```powershell
# Start MySQL, backend, and frontend locally
docker compose up --build -d
docker compose ps

# Test endpoints
curl http://localhost:8080/health
curl http://localhost:8080/actuator/prometheus
curl http://localhost/api/menu
```

---

## Q1 Part B — Kubernetes Deployment (`food-ordering`)

### Deploy Manifests
```powershell
kubectl apply -f k8s/
```

### Verify Deployment
```powershell
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
```

### Access & Functional Verification
- **Frontend URL (NodePort):** `http://localhost:30080` *(Note: on Docker Desktop's Kind-backed Kubernetes mode where NodePorts are not mapped directly to the Windows host, use `kubectl port-forward` below.)*
- **Recommended `kubectl port-forward` URLs:**
  ```powershell
  kubectl port-forward -n food-ordering svc/frontend 18081:80
  kubectl port-forward -n food-ordering svc/backend 18080:8080
  ```
- **API checks (against `http://localhost:18081` or NodePort `30080`):**
  ```powershell
  # Menu retrieval
  curl http://localhost:18081/api/menu

  # Demo order submission
  curl -X POST http://localhost:18081/api/orders -H "Content-Type: application/json" -d "{\"items\":[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]}"

  # Backend health & Prometheus metrics (via port-forward to backend:18080)
  curl http://localhost:18080/health
  curl http://localhost:18080/actuator/prometheus
  ```

---

## Q2 — Prometheus Monitoring, Grafana Dashboard & Alerting

### Deploy Monitoring Stack (`monitoring` Namespace)
```powershell
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

### Access Monitoring UIs
- **Prometheus URL (NodePort):** `http://localhost:30090` (or `kubectl port-forward -n monitoring svc/prometheus 9090:9090`)
- **Grafana URL (NodePort):** `http://localhost:30300` (or `kubectl port-forward -n monitoring svc/grafana 3000:3000`)
  - Default credentials: `admin` / `admin`
  - Pre-provisioned datasource: `Prometheus` (`http://prometheus.monitoring.svc.cluster.local:9090`)
  - Pre-provisioned dashboard: **Food Ordering Application Performance** (folder: `Food Ordering`, export: `grafana/food-ordering-dashboard.json`)

### PromQL Queries & Explanations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the aggregate per-second rate of all HTTP requests handled by the Spring Boot backend over a 5-minute sliding window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Aggregates cumulative latency histogram buckets (`le`) across all request labels over 5 minutes and estimates the 95th percentile response duration in seconds (95% of requests completed faster than this value). Requires `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side error responses (`500`–`599`) over a 5-minute window.

4. **Backend Pod Availability / Readiness:**
   ```promql
   kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"}
   ```
   Reports `1` when the backend Pod in `food-ordering` has `Ready=True` (via `kube-state-metrics`), alongside `up{job="food-ordering-spring"}` to verify Prometheus scrape reachability.

### Grafana Alert Rule (`High P95 HTTP Response Latency`)
- **Rule file:** `grafana/alert-rule-high-p95-latency.yaml` (provisioned automatically into Grafana via `k8s/monitoring/03-grafana.yaml`)
- **Condition:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - Expression `C`: `$A > 1 && $B > 0.01`
  - Evaluation interval: `30s`, Pending period (`for`): `2m` (2 consecutive minutes), `noDataState: OK`
- **No-traffic false-alert prevention:** Combining `$B > 0.01` (minimum traffic gate) with `noDataState: OK` prevents `NaN` histogram values or idle periods from triggering false alerts when no requests are arriving.

---

## Controlled Testing Endpoints (Disabled by Default)

`TestSimulationController` (`backend/src/main/java/edu/lab/food/TestSimulationController.java`) is guarded by **both** `@Profile({"dev", "testing"})` and `@ConditionalOnProperty(name = "app.testing.enabled", havingValue = "true", matchIfMissing = false)`. In default and `prod` profiles (`SPRING_PROFILES_ACTIVE=prod` in `k8s/01-configmap.yaml`), these endpoints are **never registered**.

### Enable Testing Temporarily (Kubernetes)
```powershell
kubectl set env deployment/backend SPRING_PROFILES_ACTIVE=testing -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
```

### Generate Controlled Latency (>1s) and HTTP 5xx Traffic
```powershell
# Trigger HTTP 500 errors across two scrape intervals for Q2 Query 3 (via port-forward 18081 or NodePort 30080)
1..5 | ForEach-Object { curl.exe -s -o NUL -w "%{http_code}\n" http://localhost:18081/api/test/error }
Start-Sleep -Seconds 20
1..5 | ForEach-Object { curl.exe -s -o NUL -w "%{http_code}\n" http://localhost:18081/api/test/error }

# Trigger >1s latency for 2+ minutes to verify Grafana "High P95 HTTP Response Latency" alert
1..30 | ForEach-Object { curl.exe -s "http://localhost:18081/api/test/slow?delayMs=2000"; Start-Sleep -Seconds 5 }
```

### Disable Testing (Restore Production Mode)
```powershell
kubectl set env deployment/backend SPRING_PROFILES_ACTIVE=prod -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
```

---

## Verification Results & Evidence

- **Docker Compose:** `food-mysql`, `food-backend`, and `food-frontend` started healthy; `/api/menu`, `POST /api/orders`, `/health`, and `/actuator/prometheus` (`http_server_requests_seconds_bucket`) verified; `/api/test/error` confirmed disabled (`HTTP 404`) in `prod` mode.
- **Kubernetes Q1 (`food-ordering`):** Pods `mysql-5d9d8f9dd-b5nsh`, `frontend-77d8dd644d-sf86h`, and `backend-565bb7679c-k6h5x` running `1/1` (`0` restarts); `mysql-pvc` `Bound` (`1Gi`, `standard`).
- **Kubernetes Q2 (`monitoring`):** Pods `prometheus`, `kube-state-metrics`, and `grafana` running `1/1`; Prometheus targets `food-ordering-spring` and `kube-state-metrics` confirmed `UP`.
- **PromQL & Alerting Verification (under temporary `testing` profile):**
  - Query 1 (Request Rate): `0.588` req/s
  - Query 2 (P95 Latency): `2.119` s during controlled latency (`0.0069` s baseline)
  - Query 3 (5xx Rate): `0.0351` req/s across two HTTP `500` bursts
  - Query 4 (Pod Ready): `1` (`kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"}`)
  - Alert `High P95 HTTP Response Latency` transitioned `Normal` → `Pending` → `Firing` (`Alerting`, `totals.firing: 1`) after >1s latency for 2 consecutive minutes, then returned to `Normal` after restoring `SPRING_PROFILES_ACTIVE=prod`.

### Screenshots (`screenshots/`)

| Evidence | Description | File |
|---|---|---|
| Campus Eats UI & Demo Order | Menu loaded and demo order `FOOD-1797587999041` placed via Kubernetes frontend | [01-frontend-demo-order.png](screenshots/01-frontend-demo-order.png) |
| Prometheus Targets UP | `food-ordering-spring` and `kube-state-metrics` scrape targets showing `UP` | [02-prometheus-targets-up.png](screenshots/02-prometheus-targets-up.png) |
| PromQL P95 Latency Query | `histogram_quantile(0.95, ...)` evaluated in Prometheus Graph | [03-prometheus-promql-p95.png](screenshots/03-prometheus-promql-p95.png) |
| Grafana Dashboard (4 Panels) | **Food Ordering Application Performance** showing request rate, P95 latency >1s spike, 5xx rate spike, and Pod Ready cards | [04-grafana-dashboard.png](screenshots/04-grafana-dashboard.png) |
| Grafana Alert Rule | Provisioned **High P95 HTTP Response Latency** rule (`30s` interval, `ok` health) | [05-grafana-alert-rule.png](screenshots/05-grafana-alert-rule.png) |

