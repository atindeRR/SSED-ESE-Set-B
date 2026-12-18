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

# Implementation, Deployment & Monitoring Guide (Campus Eats)

> **Note on Repository Instructions:** Item 9 above mentions forking the "Set A" repository; this is a typo in the exam paper—this project is **Set B** (`SSED-ESE-Set-B`). Verify your GitHub fork and Pull Request target before final submission.

## Architecture Overview

- **Frontend:** Angular 18 (`frontend/`) served by Nginx (`frontend/nginx.conf`) on port `80`, reverse-proxying `/api/` and `/actuator/` to `http://backend:8080`.
- **Backend:** Java 17 / Spring Boot 3.3.5 (`backend/`) on port `8080` with Spring Boot Actuator & Micrometer Prometheus metrics (`/health`, `/api/menu`, `/api/orders`, `/actuator/health`, `/actuator/prometheus`).
- **Database:** MySQL 8.0 (`mysql:3306`, database `food`) with a `1Gi` `PersistentVolumeClaim` (`mysql-pvc`).
  - *Implementation Note:* In `MenuController.java`, `/api/menu` and `/api/orders` currently return in-memory demo menu items and demo order IDs (`FOOD-<timestamp>`). MySQL 8 is connected via Spring Boot JDBC (`spring-boot-starter-jdbc`) and verified through `/actuator/health`.
- **Monitoring:** Prometheus (`prom/prometheus:latest`, port `9090`) scraping `backend:8080/actuator/prometheus`, connected to Grafana (`grafana/grafana:latest`, port `3000`, `1Gi` `grafana-pvc`).

## Prerequisites

- Java 17, Maven 3.9+, Node.js 20+, npm
- Docker Desktop (with Docker Compose)
- Minikube (or Kind / Kubernetes cluster) and `kubectl`

## 1. Local Development

```powershell
# Start local MySQL container
docker run -d --name food-mysql-local -e MYSQL_DATABASE=food -e MYSQL_USER=food -e MYSQL_PASSWORD=change-me -e MYSQL_ROOT_PASSWORD=change-root-me -p 3306:3306 mysql:8.0

# Run Spring Boot backend
cd backend
$env:SPRING_DATASOURCE_URL="jdbc:mysql://localhost:3306/food"
$env:SPRING_DATASOURCE_USERNAME="food"
$env:SPRING_DATASOURCE_PASSWORD="change-me"
mvn spring-boot:run

# Run Angular frontend (uses frontend/proxy.conf.json -> http://localhost:8080)
cd frontend
npm install
npm start
```

## 2. Docker Compose Deployment

```powershell
# Build backend JAR first (required by backend/Dockerfile)
Push-Location backend; mvn clean package -DskipTests; Pop-Location

# Start MySQL, Backend, Frontend (port 8081), and Prometheus (port 9090)
docker compose up -d --build
docker compose ps
```

- Frontend UI: `http://localhost:8081`
- Backend Health / Metrics: `http://localhost:8080/health`, `http://localhost:8080/actuator/prometheus`
- Prometheus UI: `http://localhost:9090`

## 3. Docker Hub Publishing & Kubernetes (Minikube) Deployment

- **Docker Hub Backend:** https://hub.docker.com/r/ren66612/campus-eats-backend (`ren66612/campus-eats-backend:latest`)
- **Docker Hub Frontend:** https://hub.docker.com/r/ren66612/campus-eats-frontend (`ren66612/campus-eats-frontend:latest`)

```powershell
# Build, tag, and push images to Docker Hub
docker build -t ssed-ese-set-b-backend:latest ./backend
docker build -t ssed-ese-set-b-frontend:latest ./frontend
docker tag ssed-ese-set-b-backend:latest ren66612/campus-eats-backend:latest
docker tag ssed-ese-set-b-frontend:latest ren66612/campus-eats-frontend:latest
docker push ren66612/campus-eats-backend:latest
docker push ren66612/campus-eats-frontend:latest

# Deploy to Kubernetes (pulls published images from Docker Hub)
kubectl apply -f k8s/

# Verify Pods, Services, and PVCs
kubectl get pods,svc,pvc -n food-ordering
```

### Accessing Services
- **Frontend:** `minikube service frontend -n food-ordering` (or `kubectl port-forward -n food-ordering svc/frontend 8081:80`, NodePort `30080`)
- **Prometheus:** `kubectl port-forward -n food-ordering svc/prometheus 9090:9090` → `http://localhost:9090/targets`
- **Grafana:** `kubectl port-forward -n food-ordering svc/grafana 3001:3000` (or NodePort `30030`) → `http://localhost:3001` (demo login: `admin` / `change-me`)

## 4. Monitoring Dashboard & Alerting

- **Dashboard Export:** [`monitoring/grafana/food-ordering-dashboard.json`](monitoring/grafana/food-ordering-dashboard.json) (`Food Ordering Application Performance`, UID `ad4rp6g`, 30m window, 10s refresh).
- **Panels:**
  1. **Request Rate (`reqps`):** `sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[5m]))`
  2. **P95 Response Latency (`s`):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri=~"/api/.*"}[5m])))`
  3. **HTTP 5xx Error Rate (`reqps`):** `sum(rate(http_server_requests_seconds_count{uri=~"/api/.*",status=~"5.."}[5m]))`
  4. **Pod Availability:** `max(up{job="food-ordering-backend"})` (`1` = UP, `0` = DOWN)
- **Alert Rule:** `High P95 API Latency` (Evaluation interval: `1m`, Pending duration `for`: `2m`, `noDataState: OK`)
  - Fires when P95 latency `> 1s` **and** `sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[5m])) > 0` (prevents false alerts when there is no traffic).

## 5. Submission Evidence

See [`docs/evidence/README.md`](docs/evidence/README.md) for the structured evidence checklist.

