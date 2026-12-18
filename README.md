# SET B ΓÇö ESE Question Paper SSED (AI316B)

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

### Part A ΓÇö Docker Containerization (10 Marks)

1. Review the supplied Angular and Spring Boot source code.
2. Create or optimize Dockerfiles for the Angular frontend and Spring Boot backend.
3. Use multi-stage builds to separate build-time and runtime environments.
4. Build and tag both images.
5. Push both images to Docker Hub or another accessible registry.
6. Configure the backend's MySQL connection using environment variables.

### Part B ΓÇö Kubernetes Deployment (30 Marks)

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

### Part A ΓÇö Application Metrics and Prometheus (20 Marks)

1. Verify that the Spring Boot application exposes Prometheus-compatible metrics at `/actuator/prometheus`.
2. Ensure Spring Boot Actuator and the Micrometer Prometheus registry are enabled.
3. Configure Prometheus to scrape the backend Service in the `food-ordering` Namespace.
4. Verify that the backend scrape target is `UP`.
5. Execute and explain these PromQL queries. The metric names below are standard Micrometer HTTP server metric names; adapt them only if the deployed instrumentation differs.

**Query 1 ΓÇö HTTP request rate**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**Query 2 ΓÇö 95th percentile HTTP response latency**
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

**Query 3 ΓÇö HTTP 5xx response rate**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

### Part B ΓÇö Grafana Dashboard (15 Marks)

Connect Grafana to Prometheus and create a dashboard named **Food Ordering Application Performance**.

Include the following panels:

1. HTTP request rate over time.
2. 95th percentile HTTP response latency.
3. HTTP 5xx response rate.
4. Backend Pod availability or readiness, if kube-state-metrics is available.

For each panel, provide a meaningful title, correct query, and suitable visualization.

### Part C ΓÇö Alerting (10 Marks)

Create one Grafana alert rule:

- Alert condition: 95th percentile HTTP response latency exceeds 1 second for 2 consecutive minutes.
- Use a minimum-traffic condition or explain how you avoid false alerts when there are no requests.
- Configure an alert evaluation interval and a meaningful rule name.
- Demonstrate the alert rule using a controlled test condition or simulated metric if necessary. External email delivery is not required.

### Part D ΓÇö Verification and Documentation (5 Marks)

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

# Implementation Report - Deepak Joshi

## Architecture
Angular frontend, Nginx, Spring Boot backend, MySQL, Kubernetes, Prometheus and Grafana.

## Docker Images

- deepakjoshi9612/food-ordering-frontend:1.0.0
- deepakjoshi9612/food-ordering-backend:1.0.0

Both images were built using multi-stage Dockerfiles and pushed to Docker Hub.

Build commands:

    docker build -t deepakjoshi9612/food-ordering-frontend:1.0.0 ./frontend
    docker build -t deepakjoshi9612/food-ordering-backend:1.0.0 ./backend
    docker push deepakjoshi9612/food-ordering-frontend:1.0.0
    docker push deepakjoshi9612/food-ordering-backend:1.0.0

## Kubernetes Deployment

    minikube start -p food-ordering --driver=docker --cpus=2 --memory=3072
    kubectl config use-context food-ordering
    kubectl apply -f k8s/00-namespace.yaml
    kubectl apply -f k8s/01-configmap.yaml

Render the Secret template securely before applying it:

    $User = "food"
    $Password = [guid]::NewGuid().ToString("N")
    $RootPassword = [guid]::NewGuid().ToString("N")
    $Secret = Get-Content k8s/02-secret.yaml -Raw
    $Secret = $Secret.Replace('${MYSQL_USER}', $User)
    $Secret = $Secret.Replace('${MYSQL_PASSWORD}', $Password)
    $Secret = $Secret.Replace('${MYSQL_ROOT_PASSWORD}', $RootPassword)
    $Secret | kubectl apply -f -

Reuse the original credentials when using an existing database PVC.
Never commit actual credentials.

    kubectl apply -f k8s/03-database-pvc.yaml
    kubectl apply -f k8s/04-database.yaml
    kubectl rollout status deployment/mysql -n food-ordering
    kubectl apply -f k8s/05-backend.yaml
    kubectl rollout status deployment/backend -n food-ordering
    kubectl apply -f k8s/06-frontend.yaml
    kubectl apply -f k8s/07-ingress.yaml
    kubectl rollout status deployment/frontend -n food-ordering

Namespace: food-ordering

Configured ConfigMap, Secret, persistent storage, ClusterIP services,
NodePort frontend service, CPU/memory limits and health probes.

## Prometheus and Grafana Deployment

    docker pull prom/prometheus:v3.5.0
    minikube image load prom/prometheus:v3.5.0 -p food-ordering
    kubectl apply -f prometheus/configmap.yaml
    kubectl apply -f prometheus/deployment.yaml
    docker pull grafana/grafana:12.1.0
    minikube image load grafana/grafana:12.1.0 -p food-ordering
    kubectl apply -f grafana/deployment.yaml

Prometheus scrape target: backend:8080/actuator/prometheus
Scrape interval: 15 seconds.
Grafana Prometheus data source: http://prometheus:9090

## Application Access

Run each port-forward command in a separate terminal:

    kubectl port-forward svc/frontend 8081:80 -n food-ordering --address=127.0.0.1
    kubectl port-forward svc/prometheus 9090:9090 -n food-ordering --address=127.0.0.1
    kubectl port-forward svc/grafana 3000:3000 -n food-ordering --address=127.0.0.1

- Application: http://127.0.0.1:8081
- Backend health: http://127.0.0.1:8081/api/health
- Metrics: http://127.0.0.1:8081/actuator/prometheus
- Prometheus: http://127.0.0.1:9090
- Grafana: http://127.0.0.1:3000

## PromQL Queries

HTTP Request Rate:

    sum(rate(http_server_requests_seconds_count[5m]))

Average HTTP requests per second over five minutes.

P95 Response Latency:

    histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))

Estimated 95th percentile response duration in seconds.

HTTP 5xx Error Rate:

    sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))

HTTP server errors per second.

The dashboard uses or vector(0) as a fallback for absent error series.

## Grafana Dashboard

Title: Food Ordering Application Performance

Panels:
- HTTP Request Rate
- P95 Response Latency
- HTTP 5xx Error Rate

Exported dashboard: grafana/dashboard.json

Import the JSON into Grafana and match its data source UID to the
configured Prometheus data source.

## Alert Configuration

Name: Food Ordering - High P95 Latency
Threshold: Above 1 second
Pending period: 2 minutes
Evaluation interval: 30 seconds
Minimum traffic: Above 0.1 requests per second

    histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
    and
    (sum(rate(http_server_requests_seconds_count[5m])) > 0.1)

Exported alert configuration: grafana/alert-rule.json

## Final Verification

    kubectl get deployments,pods,svc,pvc -n food-ordering

- All five deployments ready.
- All five pods running without restarts.
- Both persistent volume claims bound.
- Application health OK.
- Menu retrieval and demo order verified.
- Database connectivity verified independently.
- Prometheus target UP.
- Grafana health OK.
- All three mandatory PromQL queries successful.
- 120 successful HTTP requests generated.
- Observed request rate: 0.653 requests/second.
- Observed P95 latency: approximately 6.35 milliseconds.
- No matching HTTP 5xx error series during testing.

## Limitations

Kube-state-metrics was unavailable, so the conditional backend readiness
panel was omitted. Backend readiness was verified through kubectl.

Controlled alert firing simulation was not performed due to examination
time constraints. The actual alert firing state was not demonstrated.

Prometheus metric storage is temporary.
Demo orders follow the starter application's demo response behavior.
Localhost access requires active port-forwarding.
Default Grafana credentials must be changed before external exposure.

## Repository

https://github.com/Deepak-Joshii/SSED-ESE-Set-B
