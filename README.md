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


---

# Project Implementation and Deployment Guide

## Student Details

- Name: Rohit Parashar
- Roll Number: 202401100400158
- Branch: CSE (AI & ML)
- Section: C
- GitHub: https://github.com/pie250/SSED-ESE-Set-B
- Docker Hub: pie250

## Technology Stack

- Frontend: Angular and Nginx
- Backend: Java Spring Boot
- Database: MySQL
- Containerization: Docker
- Orchestration: Kubernetes
- Monitoring: Prometheus and Grafana
- Kubernetes Metrics: kube-state-metrics

## Docker Images

- Backend: pie250/food-backend:v2
- Frontend: pie250/food-frontend:v1

Registry links:

- https://hub.docker.com/r/pie250/food-backend
- https://hub.docker.com/r/pie250/food-frontend

## Kubernetes Deployment

Run from the repository root:

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
```

Verify deployment:

```powershell
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

## Application Access

```powershell
kubectl port-forward service/frontend 8081:80 -n food-ordering
```

Application URL: http://localhost:8081

Menu API: http://localhost:8081/api/menu

Order API: http://localhost:8081/api/orders

Metrics: http://localhost:8081/actuator/prometheus

The application supports menu retrieval and demo order submission.
MySQL uses a persistent volume. Demo orders are not stored in MySQL.

## Prometheus Setup

```powershell
kubectl apply -f monitoring/kube-state-metrics.yaml

kubectl create configmap prometheus-config --from-file=prometheus.yml=monitoring/prometheus.yml -n food-ordering --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f monitoring/prometheus-deployment.yaml

kubectl port-forward service/prometheus 9091:9090 -n food-ordering
```

Prometheus URL: http://localhost:9091

Target verification: http://localhost:9091/targets

## Grafana Setup

Create a Grafana secret with your chosen password before deployment.

```powershell
kubectl create secret generic grafana-secret --from-literal=admin-user=admin --from-literal=admin-password=YOUR_PASSWORD -n food-ordering

kubectl apply -f monitoring/grafana-deployment.yaml

kubectl port-forward service/grafana 3000:3000 -n food-ordering
```

Grafana URL: http://localhost:3000

Prometheus data source URL: http://prometheus:9090

Data source UID: cg7nmkxibf9c0d

Create the Prometheus data source using the exported
grafana-datasource.json configuration and preserve its UID.
Import grafana-dashboard.json into Grafana.

The grafana-alerts.yaml file contains the exported alert rule
for Grafana file provisioning or manual recreation.

## PromQL Queries

### HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Measures average HTTP requests per second.

### P95 HTTP Response Latency

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Estimates the response time below which 95 percent of requests complete.

### HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Measures server error responses per second.

The dashboard includes a zero-value fallback when the backend
scrape target is UP and no 5xx series is present.

### Backend Pod Readiness

```promql
kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"}
```

A value of 1 indicates Ready and 0 indicates Not Ready.

## Alert Configuration

- Rule: High P95 HTTP Request Latency
- Threshold: Greater than 1 second
- Evaluation interval: 1 minute
- Pending period: 2 minutes
- Minimum traffic: Greater than 0.1 requests per second
- No data state: NoData
- Execution error state: Error

The minimum traffic condition prevents latency threshold alerts
from being evaluated on insufficient traffic.

The alert was demonstrated using the simulated PromQL query
vector(2). Grafana successfully entered the Firing state.
The actual latency query was restored after the demonstration.

External email delivery was not configured.

## Verification

- Application pods Running and Ready
- MySQL persistent volume Bound
- Menu retrieval and demo order submission verified
- 50 consecutive menu API requests completed successfully
- Prometheus backend scrape target UP
- P95 histogram metrics verified
- Kubernetes pod readiness metrics verified
- Four Grafana monitoring panels configured
- Controlled Grafana alert firing demonstrated

## Monitoring Configuration Files

- monitoring/prometheus.yml
- monitoring/prometheus-deployment.yaml
- monitoring/kube-state-metrics.yaml
- monitoring/grafana-deployment.yaml
- monitoring/grafana-dashboard.json
- monitoring/grafana-datasource.json
- monitoring/grafana-alerts.yaml

Grafana and Prometheus use ephemeral storage in this lab.
Exported configurations are retained for restoration.

