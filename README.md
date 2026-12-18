# Online Food Ordering System — Kubernetes Deployment & Monitoring

**Student:** Saksham Singh  
**University Roll Number:** 202401100400161  
**Forked Repository:** https://github.com/Saksham-2428/SSED-ESE-Set-B

---

## Architecture & Deliverables

- **Dockerfiles (Multi-stage):**
  - [backend/Dockerfile](backend/Dockerfile) — Maven 3.9.9 + Temurin 17 build stage, `eclipse-temurin:17-jre-alpine` non-root runtime stage.
  - [frontend/Dockerfile](frontend/Dockerfile) — Node 20 Alpine Angular 18 build stage, `nginx:1.27-alpine` runtime stage proxying `/api/` and `/actuator/` to `backend:8080`.
  - [docker-compose.yml](docker-compose.yml) — Local multi-container stack (`mysql`, `backend`, `frontend`).
- **Container Images:**
  - `2428cseaiml1843/food-ordering-backend:v2` (https://hub.docker.com/r/2428cseaiml1843/food-ordering-backend)
  - `2428cseaiml1843/food-ordering-frontend:latest` (https://hub.docker.com/r/2428cseaiml1843/food-ordering-frontend)
- **Kubernetes Manifests (`food-ordering` Namespace):**
  - [k8s/00-namespace.yaml](k8s/00-namespace.yaml) — `food-ordering` Namespace
  - [k8s/01-configmap.yaml](k8s/01-configmap.yaml) — `food-ordering-config` ConfigMap (`MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `SERVER_PORT`, `SPRING_DATASOURCE_URL`)
  - [k8s/02-secret.yaml](k8s/02-secret.yaml) — `food-ordering-secret` Secret (MySQL & Spring datasource credentials)
  - [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) — `mysql-pvc` PersistentVolumeClaim (`1Gi`, `ReadWriteOnce`)
  - [k8s/04-database.yaml](k8s/04-database.yaml) — `mysql` Deployment + ClusterIP Service (`3306`)
  - [k8s/05-backend.yaml](k8s/05-backend.yaml) — `backend` Deployment (CPU/memory requests & limits, `/health` liveness & readiness probes) + ClusterIP Service (`8080`)
  - [k8s/06-frontend.yaml](k8s/06-frontend.yaml) — `frontend` Deployment (CPU/memory requests & limits) + NodePort Service (`80:30080`)
  - [k8s/07-ingress.yaml](k8s/07-ingress.yaml) — `food-ordering-ingress` Ingress (`food-ordering.local`)
- **Monitoring Manifests (`monitoring` Namespace):**
  - [prometheus/prometheus.yml](prometheus/prometheus.yml) — Prometheus scrape config targeting `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`
  - [monitoring/grafana-dashboard.json](monitoring/grafana-dashboard.json) — Grafana dashboard export (**Food Ordering Application Performance**)
  - [k8s/monitoring/00-namespace.yaml](k8s/monitoring/00-namespace.yaml) — `monitoring` Namespace
  - [k8s/monitoring/01-prometheus.yaml](k8s/monitoring/01-prometheus.yaml) — Prometheus ConfigMap, Deployment & NodePort Service (`9090:30090`)
  - [k8s/monitoring/02-grafana.yaml](k8s/monitoring/02-grafana.yaml) — Grafana datasource, dashboard provider, and alerting rule provisioning + NodePort Service (`3000:30300`)
  - [k8s/monitoring/03-grafana-dashboard.yaml](k8s/monitoring/03-grafana-dashboard.yaml) — Provisioned dashboard ConfigMap

---

## Setup & Deployment Commands

### 1. Build Images
```bash
docker build -t 2428cseaiml1843/food-ordering-backend:v2 ./backend
docker build -t 2428cseaiml1843/food-ordering-frontend:latest ./frontend
docker push 2428cseaiml1843/food-ordering-backend:v2
docker push 2428cseaiml1843/food-ordering-frontend:latest
```

### 2. Deploy Application & Monitoring to Kubernetes
```bash
kubectl apply -f k8s/
kubectl apply -f k8s/monitoring/
```

### 3. Port-Forward URLs (Local Access on Docker Desktop)
```bash
kubectl port-forward svc/frontend 8081:80 -n food-ordering
kubectl port-forward svc/prometheus 9090:9090 -n monitoring
kubectl port-forward svc/grafana 3001:3000 -n monitoring
```
- **Frontend Application URL:** http://localhost:8081 (or NodePort `30080`)
- **Prometheus UI:** http://localhost:9090 (or NodePort `30090`)
- **Grafana UI:** http://localhost:3001 (`admin` / `admin`, or NodePort `30300`)

---

## Verification Evidence

### Q1 — Kubernetes Resources & API Connectivity
- `kubectl get pods,svc,pvc -n food-ordering`:
  - `backend`, `frontend`, and `mysql` Pods all `1/1 Running`
  - `mysql-pvc` `Bound` (`1Gi`, `standard` StorageClass)
  - `backend` (`ClusterIP:8080`), `mysql` (`ClusterIP:3306`), `frontend` (`NodePort 80:30080`)
- `GET http://localhost:8081/api/menu` returned the 3 menu items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`).
- `POST http://localhost:8081/api/orders` returned `{"message": "Demo order received", "orderId": "FOOD-...", "items": [...]}`.

### Q2 — Prometheus, PromQL & Grafana Alerting
- **Prometheus Target:** `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`food-ordering-spring`) verified **UP**.
- **PromQL Queries Verified:**
  1. **HTTP Request Rate:** `sum(rate(http_server_requests_seconds_count[5m]))` → Measures total requests per second across all endpoints over a 5-minute window (observed `~0.40 req/s` during load test).
  2. **95th Percentile Latency:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` → Estimates the 95th percentile HTTP response duration in seconds from Micrometer histogram buckets (observed `1.715s` during controlled latency test).
  3. **HTTP 5xx Response Rate:** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` → Measures server error rate per second for 5xx responses (observed empty / `0` errors).
- **Grafana Dashboard & Alert Rule:**
  - Dashboard **Food Ordering Application Performance** (`uid: food-ordering-perf`) provisioned with 4 panels (Request Rate, p95 Latency, 5xx Rate, Backend Target Availability).
  - Alert rule **High 95th Percentile HTTP Latency** triggers when p95 latency `> 1s` AND request rate `> 0.01 req/s` (minimum-traffic guard to prevent false alerts on idle traffic) for `2m` (`1m` evaluation interval). Verified transitioning to **`firing`** under controlled `/api/menu?delayMs=1500` load.

---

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

