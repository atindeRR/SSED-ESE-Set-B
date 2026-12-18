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

# SSED ESE Set B
# Online Food Ordering System - Campus Eats

## Student Details

- Name: Vedant Kapoor
- SAP ID: 590016286
- Enrollment Number: 24010114911
- Project: SSED End Semester Examination - Set B

## Project Overview

Campus Eats is an online food ordering application developed using Angular, Spring Boot, and MySQL.

The application allows users to view menu items and place demo orders.

This project demonstrates containerization using Docker, deployment using Kubernetes, and application monitoring using Prometheus and Grafana.

## Technologies Used

- Frontend: Angular 18
- Backend: Java 17, Spring Boot 3.3.5
- Database: MySQL 8.0
- Containerization: Docker
- Orchestration: Kubernetes (Minikube)
- Monitoring: Prometheus
- Visualization: Grafana
- Package Management: Helm
- Version Control: Git and GitHub

---

# Q1 - Docker and Kubernetes Deployment

## Objective

Containerize the frontend and backend applications and deploy the complete food ordering system on Kubernetes.

## Q1 Implementation

### 1. Docker Containerization

Multi-stage Dockerfiles are created for both applications.

Backend:
- Maven builds the Spring Boot application.
- Java 17 JRE runs the executable JAR.
- Application runs on port 8080.

Frontend:
- Node.js builds the Angular application.
- Nginx serves the production build.
- Application runs on port 80.

### 2. Docker Image Build

Replace YOUR_DOCKERHUB_USERNAME with your actual Docker Hub username.

Backend:

```powershell
docker build -t YOUR_DOCKERHUB_USERNAME/food-backend:v2 ./backend
```

Frontend:

```powershell
docker build -t YOUR_DOCKERHUB_USERNAME/food-frontend:v1 ./frontend
```

### 3. Push Images to Docker Hub

```powershell
docker login

docker push YOUR_DOCKERHUB_USERNAME/food-backend:v2

docker push YOUR_DOCKERHUB_USERNAME/food-frontend:v1
```

### 4. Start Kubernetes

Start Docker Desktop before running Minikube.

```powershell
minikube start --driver=docker --cpus=4 --memory=6144

kubectl config use-context minikube

kubectl get nodes
```

### 5. Kubernetes Resources

The following Kubernetes resources are configured:

- Namespace: food-ordering
- ConfigMap: food-config
- Secret: food-secret
- PersistentVolumeClaim: mysql-pvc
- MySQL Deployment and ClusterIP Service
- Spring Boot Deployment and ClusterIP Service
- Angular Deployment and NodePort Service

### 6. Deploy Kubernetes Resources

Before deployment, configure local MySQL credentials in k8s/02-secret.yaml.

Do not commit real credentials to GitHub.

```powershell
kubectl apply -f k8s/00-namespace.yaml

kubectl apply -f k8s/01-configmap.yaml

kubectl apply -f k8s/02-secret.yaml

kubectl apply -f k8s/03-database-pvc.yaml

kubectl apply -f k8s/04-database.yaml

kubectl apply -f k8s/05-backend.yaml

kubectl apply -f k8s/06-frontend.yaml
```

The frontend uses NodePort, so Ingress is optional.

### 7. Kubernetes Deployment Verification

```powershell
kubectl get pods -n food-ordering

kubectl get svc -n food-ordering

kubectl get pvc -n food-ordering

kubectl get deployments -n food-ordering
```

All application Pods should be Running and Ready.

The MySQL PVC should show Bound.

### 8. Application Access

Start frontend port-forwarding:

```powershell
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

Frontend URL:

http://localhost:8081

Alternatively:

```powershell
minikube service frontend -n food-ordering --url
```

### 9. Backend API Verification

Start backend port-forwarding:

```powershell
kubectl port-forward -n food-ordering svc/backend 8080:8080
```

API endpoints:

- GET /api/menu
- POST /api/orders
- GET /health
- GET /actuator/prometheus

Menu:

http://localhost:8080/api/menu

Health:

http://localhost:8080/health

Expected health response:

```json
{
  "status": "ok"
}
```

### 10. Kubernetes Features Implemented

- Namespace isolation
- ConfigMap-based configuration
- Secret-based database credentials
- MySQL persistent storage
- ClusterIP internal networking
- NodePort frontend exposure
- CPU and memory requests and limits
- Backend startup, readiness, and liveness probes

### Q1 Verification

The deployment should be considered successful after:

1. All three application Pods are Ready.
2. MySQL persistent storage is Bound.
3. Backend health and menu endpoints respond.
4. Frontend loads the menu.
5. Demo order submission succeeds.

The starter application uses demo order processing and does not persist orders to MySQL.

---

# Q2 - Prometheus and Grafana Monitoring

## Objective

Monitor the food ordering application using Prometheus and Grafana.

The monitoring system tracks HTTP request rate, response latency, HTTP server errors, and Kubernetes Pod readiness.

## 1. Spring Boot Metrics

Spring Boot Actuator and Micrometer Prometheus Registry expose application metrics.

Metrics endpoint:

http://localhost:8080/actuator/prometheus

The following properties enable monitoring:

```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
management.metrics.distribution.slo.http.server.requests=100ms,250ms,500ms,1s,2s,5s
```

## 2. Prometheus Configuration

Prometheus collects metrics from:

backend.food-ordering.svc.cluster.local:8080

Metrics path:

/actuator/prometheus

Scrape interval:

15 seconds

The standalone Prometheus configuration is located at:

prometheus/prometheus.yml

For the Helm-based deployment, scraping is configured through:

monitoring/servicemonitor.yaml

## 3. Install Monitoring Stack

Install Helm.

Add the Prometheus repository:

```powershell
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts

helm repo update
```

Create the monitoring Namespace:

```powershell
kubectl create namespace monitoring
```

Install Prometheus and Grafana:

```powershell
helm install monitoring prometheus-community/kube-prometheus-stack -n monitoring -f monitoring/values.yaml --wait --timeout 10m
```

Apply ServiceMonitor:

```powershell
kubectl apply -f monitoring/servicemonitor.yaml
```

## 4. Verify Monitoring Pods

```powershell
kubectl get pods -n monitoring

kubectl get svc -n monitoring

kubectl get servicemonitor -n monitoring
```

## 5. Access Prometheus

```powershell
kubectl port-forward -n monitoring svc/monitoring-kube-prometheus-prometheus 9090:9090
```

URL:

http://localhost:9090

Verify that the Spring Boot backend target is UP.

## 6. Required PromQL Queries

### Query 1 - HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count{namespace="food-ordering"}[5m]))
```

This measures the average number of HTTP requests processed per second during the last five minutes.

### Query 2 - P95 HTTP Response Latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket{namespace="food-ordering"}[5m])
  )
)
```

This estimates the response time below which 95% of requests fall.

### Query 3 - HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{namespace="food-ordering",status=~"5.."}[5m]))
```

This measures HTTP server-error responses per second.

## 7. Access Grafana

```powershell
kubectl port-forward -n monitoring svc/monitoring-grafana 3000:80
```

URL:

http://localhost:3000

Username:

admin

Retrieve the password from the Kubernetes Secret:

```powershell
$encoded = kubectl get secret monitoring-grafana -n monitoring -o jsonpath="{.data.admin-password}"

[System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($encoded))
```

## 8. Grafana Dashboard

Dashboard name:

Food Ordering Application Performance

The dashboard contains four panels:

1. HTTP Request Rate
2. HTTP P95 Response Latency
3. HTTP 5xx Error Rate
4. Backend Pod Readiness

Dashboard configuration:

grafana/food-ordering-dashboard.json

Import this JSON into Grafana and select the Prometheus data source.

## 9. Grafana Alerting

Alert name:

Food Ordering - High P95 Latency

Alert condition:

- P95 HTTP response latency exceeds 1 second.
- Request rate exceeds 0.1 requests/second.
- Condition remains true for 2 minutes.

Evaluation interval:

30 seconds

The minimum-traffic condition reduces false alerts when no requests are being received.

Alert configuration:

grafana/food-ordering-alert.yaml

The YAML uses Grafana's alert provisioning format.

## 10. Alert Demonstration

A temporary demonstration alert can be used to verify the Grafana alert evaluation process.

The actual alert remains configured with a 1-second latency threshold and a 2-minute pending period.

A temporary test alert firing does not prove that the production latency threshold was exceeded.

## 11. Monitoring Verification

```powershell
kubectl get pods -n food-ordering

kubectl get pods -n monitoring

kubectl get servicemonitor -n monitoring
```

Verify:

- Spring Boot metrics endpoint responds.
- Prometheus backend target is UP.
- PromQL queries return data.
- Grafana dashboard displays four panels.
- Latency alert is configured.
- Alert demonstration evidence is captured.

---

# Project Structure

```text
SSED-ESE-Set-B/
├── backend/
├── frontend/
├── k8s/
├── monitoring/
│   ├── values.yaml
│   └── servicemonitor.yaml
├── prometheus/
│   └── prometheus.yml
├── grafana/
│   ├── food-ordering-dashboard.json
│   └── food-ordering-alert.yaml
├── screenshots/
├── docker-compose.yml
└── README.md
```

# Evidence and Screenshots

Screenshots are stored in the screenshots directory.

Q1 evidence:
- Docker images
- Kubernetes Pods and Services
- MySQL PVC
- Backend health endpoint
- Menu API
- Demo order confirmation
- Angular frontend

Q2 evidence:
- Spring Boot metrics
- Prometheus target UP
- Three PromQL queries
- Grafana dashboard
- Grafana alert configuration
- Alert demonstration
- Monitoring Pods

# GitHub Submission

All source code, Dockerfiles, Kubernetes manifests, monitoring configuration, dashboard configuration, and screenshots are included in the GitHub repository.

A Pull Request is created from the student's fork to the instructor's original repository after completing both questions.

# Conclusion

This project demonstrates Docker-based containerization, Kubernetes deployment, persistent database storage, application monitoring using Prometheus, and performance visualization and alerting using Grafana.

The deployment and monitoring configurations provide a foundation for managing and observing a containerized food ordering application.
