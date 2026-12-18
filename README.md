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

## Solution Guide, URLs & Verification Evidence

### 1. Container Images & Registry
- **Backend Image:** `akshat0481/food-ordering-backend:1.0.0` (https://hub.docker.com/r/akshat0481/food-ordering-backend) — built from [backend/Dockerfile](./backend/Dockerfile), multi-stage `maven:3.9.9-eclipse-temurin-17-alpine` → `eclipse-temurin:17-jre-alpine`
- **Frontend Image:** `akshat0481/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/akshat0481/food-ordering-frontend) — built from [frontend/Dockerfile](./frontend/Dockerfile), multi-stage `node:20-alpine` → `nginx:1.27-alpine`

```bash
docker build -t akshat0481/food-ordering-backend:1.0.0 ./backend
docker build -t akshat0481/food-ordering-frontend:1.0.0 ./frontend
docker push akshat0481/food-ordering-backend:1.0.0
docker push akshat0481/food-ordering-frontend:1.0.0
```

### 2. Kubernetes Deployment & Verification (Q1)
Deploy all resources into the `food-ordering` namespace:
```bash
kubectl apply -f ./k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
```

**Observed Cluster Resources:**
- `Namespace`: `food-ordering`
- `ConfigMap`: `food-config` (`SERVER_PORT=8080`, `MYSQL_HOST=mysql`, `MYSQL_DATABASE=food`, `SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/food`)
- `Secret`: `food-secret` (`MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`)
- `PVC`: `mysql-pvc` (`Bound`, `1Gi`, `ReadWriteOnce`, StorageClass `standard`)
- `Deployments` & `Services`: `mysql` (`ClusterIP` `3306`), `backend` (`ClusterIP` `8080`, `/health` startup/liveness/readiness probes, CPU/memory requests & limits), `frontend` (`NodePort` `80:30081`, CPU/memory requests & limits), `food-ordering-ingress`

**Access URLs (via `kubectl port-forward` or NodePort):**
```bash
kubectl port-forward -n food-ordering svc/frontend 8082:80
```
- **Frontend UI:** `http://127.0.0.1:8082/` (NodePort `:30081`)
- **Menu API:** `GET http://127.0.0.1:8082/api/menu` → `[{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]`
- **Demo Order API:** `POST http://127.0.0.1:8082/api/orders` → `{"orderId":"FOOD-1797583476145","items":[...],"message":"Demo order received"}`
- **Actuator Prometheus Metrics:** `GET http://127.0.0.1:8082/actuator/prometheus` (histogram buckets enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`)

### 3. Monitoring, PromQL, Grafana Dashboard & Alerting (Q2)
Deploy Prometheus & Grafana into `food-ordering`:
```bash
kubectl apply -f ./monitoring/k8s-monitoring.yaml
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```
- **Prometheus UI:** `http://127.0.0.1:9090` (NodePort `:30090`) — target `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) verified `up`.
- **Grafana UI:** `http://127.0.0.1:3000` (NodePort `:30030`, default `admin` / `admin`)
  - **Dashboard:** `Food Ordering Application Performance` ([grafana/food-ordering-dashboard.json](./grafana/food-ordering-dashboard.json), 4 panels)
  - **Alert Rule:** `Food Ordering High P95 Latency` ([grafana/latency-alert-rule.yaml](./grafana/latency-alert-rule.yaml), interval `30s`, `for: 2m`)

#### PromQL Queries & Explanations
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second rate of incoming HTTP requests across all backend endpoints over a 5-minute window (observed live: `0.3587 req/s`).
2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Aggregates Micrometer latency histogram buckets (`le`) over 5 minutes and calculates the 95th percentile response duration in seconds (observed live: `0.8159 s`).
3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side `5xx` errors (observed live: `[]` / `0` errors).
4. **Backend Pod Availability / Readiness:**
   Uses `kube_deployment_status_replicas_ready{namespace="food-ordering",deployment="backend"} or up{job="food-ordering-spring"}`. When `kube-state-metrics` is not installed in the local cluster, it automatically falls back to Prometheus target readiness `up{job="food-ordering-spring"}`.

#### Avoiding False Latency Alerts on Low/Zero Traffic
In [grafana/latency-alert-rule.yaml](./grafana/latency-alert-rule.yaml), the math condition combines latency (`$A > 1`) with a minimum request-rate guard (`$B > 0.05`, i.e. `sum(rate(http_server_requests_seconds_count[5m])) > 0.05`) and `noDataState: OK` for `2m` (`for: 2m`), preventing `NaN` or low-sample spikes from triggering false alerts when no requests are arriving.

