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

# Solution Documentation — Setup, URLs, PromQL & Verification

## 1. Architecture & Implemented Files

- **Backend (`backend/`)**:
  - `backend/Dockerfile`: Multi-stage build (`maven:3.9.9-eclipse-temurin-17-alpine` -> `eclipse-temurin:17-jre-alpine`, non-root `appuser`).
  - `backend/src/main/resources/application.properties`: Configured `SERVER_PORT`, `SPRING_DATASOURCE_*` environment variables, `/health` probes, `/actuator/prometheus` exposure, and `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (so `http_server_requests_seconds_bucket` is exported for p95 latency).
  - `backend/src/main/java/edu/lab/food/MenuController.java`: Added optional `delayMs` query parameter on `GET /api/menu` for controlled latency testing of the Grafana alert rule.
- **Frontend (`frontend/`)**:
  - `frontend/Dockerfile`: Multi-stage build (`node:20-alpine` -> `nginx:1.27-alpine`), serving `/app/dist/food-ui/browser` and proxying `/api/` and `/actuator/` to `http://backend:8080`.
- **Kubernetes Manifests (`k8s/`)**:
  - `k8s/00-namespace.yaml`: `food-ordering` Namespace.
  - `k8s/01-configmap.yaml`: `food-config` ConfigMap (`SERVER_PORT`, `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `SPRING_DATASOURCE_URL` using Kubernetes Service DNS `mysql.food-ordering.svc.cluster.local`).
  - `k8s/02-secret.yaml`: `food-secret` Secret for MySQL and Spring Datasource credentials.
  - `k8s/03-database-pvc.yaml`: `mysql-pvc` PersistentVolumeClaim (`1Gi`, `ReadWriteOnce`).
  - `k8s/04-database.yaml`: MySQL 8.0 Deployment (with `mysqladmin ping` probes & PVC mount) and `mysql` ClusterIP Service.
  - `k8s/05-backend.yaml`: Spring Boot Deployment (resource requests/limits, `/health` liveness & readiness probes, Prometheus scrape annotations) and `backend` ClusterIP Service.
  - `k8s/06-frontend.yaml`: Angular/Nginx Deployment (resource requests/limits, `/` probes) and `frontend` NodePort Service (`30080`).
  - `k8s/07-ingress.yaml`: Ingress (`food-ingress`) routing `/api` and `/actuator` to `backend:8080` and `/` to `frontend:80`.
- **Monitoring (`prometheus/`, `monitoring/`, `k8s/monitoring/`)**:
  - `prometheus/prometheus.yml`: Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`.
  - `k8s/monitoring/00-namespace.yaml`: `monitoring` Namespace.
  - `k8s/monitoring/01-prometheus.yaml`: Prometheus Deployment + NodePort Service (`30090`).
  - `k8s/monitoring/02-grafana.yaml`: Grafana Deployment + NodePort Service (`30030`) with provisioned Prometheus datasource, **Food Ordering Application Performance** dashboard, and **High 95th Percentile HTTP Latency** alert rule.
  - `monitoring/grafana-dashboard.json`: Exported Grafana dashboard JSON.

---

## 2. Build, Push & Deploy Commands

### A. Build & Push Docker Images
```bash
# Build images locally
docker build -t food-ordering-backend:1.0.0 ./backend
docker build -t food-ordering-frontend:1.0.0 ./frontend

# Tag and push to Docker Hub
docker login
docker tag food-ordering-backend:1.0.0 divyanshiverma312/food-ordering-backend:1.0.0
docker tag food-ordering-frontend:1.0.0 divyanshiverma312/food-ordering-frontend:1.0.0
docker push divyanshiverma312/food-ordering-backend:1.0.0
docker push divyanshiverma312/food-ordering-frontend:1.0.0
```

### B. Deploy on Kubernetes (Kind)
```bash
# Create Kind cluster with NodePort mappings (30080, 30090, 30030)
kind create cluster --config kind-config.yaml

# Load local images into Kind (if not pulling from Docker Hub)
kind load docker-image food-ordering-backend:1.0.0 --name food-ordering
kind load docker-image food-ordering-frontend:1.0.0 --name food-ordering

# Apply application and monitoring manifests
kubectl apply -f k8s/
kubectl apply -f k8s/monitoring/
```

---

## 3. Application & Monitoring URLs

| Service | URL (Kind NodePort) | Credentials |
|---|---|---|
| Online Food Ordering Frontend | `http://localhost:30080` | — |
| Backend Menu API (via Frontend proxy) | `http://localhost:30080/api/menu` | — |
| Backend Orders API (via Frontend proxy) | `http://localhost:30080/api/orders` | — |
| Backend Prometheus Metrics | `http://localhost:30080/actuator/prometheus` | — |
| Prometheus UI & Targets | `http://localhost:30090/targets` | — |
| Grafana Dashboard & Alerting | `http://localhost:30030` | `admin` / `admin` |

---

## 4. Verification Commands

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get pods -n monitoring

# Test menu & demo order endpoints
curl http://localhost:30080/api/menu
curl -X POST http://localhost:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

---

## 5. PromQL Queries & Explanation

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates the total per-second rate of HTTP requests handled by the Spring Boot backend across all endpoints and status codes over a 5-minute rolling window.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Aggregates the Micrometer histogram buckets (`le`) over 5 minutes and computes the 95th percentile response time in seconds (95% of requests complete faster than this value).

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Filters for server error responses (`status` matching `5xx`) and calculates their per-second rate over 5 minutes.

4. **Backend Pod Availability (Panel 4)**
   ```promql
   up{job="food-ordering-spring"}
   ```
   Reports `1` when Prometheus successfully scrapes the backend target (`UP`) and `0` when unreachable (`DOWN`). *(Note: If `kube-state-metrics` is deployed in the cluster, `kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*"}` can also be used.)*

---

## 6. Grafana Alert Rule & Testing

- **Rule Name**: `High 95th Percentile HTTP Latency`
- **Condition**: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) > 1` **AND** `sum(rate(http_server_requests_seconds_count[5m])) > 0.01` for `2m` (evaluation interval `30s`).
- **False-Alert Prevention**: The minimum-traffic condition (`rate > 0.01 req/s`) combined with `noDataState: OK` ensures no false alerts fire when there is no traffic or `NaN` histogram output.
- **Controlled Latency Test (sustained >2 minutes to reach `Firing`)**:
  ```bash
  # Generate sustained >1s latency requests for ~160s to breach the 2m alert threshold
  end=$((SECONDS+160))
  while [ $SECONDS -lt $end ]; do
    curl -s "http://localhost:30080/api/menu?delayMs=1500" > /dev/null
  done
  ```
