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

# Project Setup and Verification

The repository includes Dockerfiles, Kubernetes manifests, a Docker Compose setup, Prometheus configuration, and provisioned Grafana dashboards and alert rules. Run commands below from the repository root in PowerShell.

## Local run with Docker Compose

1. Start Docker Desktop and wait until its Linux container engine is running.
2. Copy the example environment file and replace the demo passwords before sharing the machine or exposing ports:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

3. Build and start the application and monitoring stack:

   ```powershell
   docker compose up --build -d
   docker compose ps
   ```

4. Open:

   | Service | URL | Demo login |
   |---|---|---|
   | Food Ordering UI | http://localhost:8088 | — |
   | Backend API | http://localhost:8080/api/menu | — |
   | Prometheus | http://localhost:9090/targets | — |
   | Grafana | http://localhost:3000 | Values from `.env` |

   The example Grafana login is `admin` / `change-this-grafana-password`. Change it in `.env` before use.

Test menu and order endpoints:

```powershell
Invoke-RestMethod http://localhost:8080/api/menu

$order = @{ items = @(@{ id = 1; name = "Margherita Pizza"; price = 249 }) } |
  ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/orders `
  -ContentType "application/json" -Body $order

Invoke-RestMethod http://localhost:8080/health
Invoke-WebRequest http://localhost:8080/actuator/prometheus
```

The order endpoint is a demo endpoint and keeps no order history. The datasource is configured for MySQL, and MySQL data is persisted in the `mysql-data` volume.

## Minikube deployment

Start Docker Desktop first, then open a new PowerShell window. Allocate enough memory for the application and monitoring components:

```powershell
minikube start --driver=docker --cpus=4 --memory=6144
kubectl config current-context
```

Build the images and load them into Minikube:

```powershell
$backendImage = "reddited/food-ordering-backend:1.0.1"
$frontendImage = "reddited/food-ordering-frontend:1.0.0"
docker build -t $backendImage -f backend/Dockerfile backend
docker build -t $frontendImage -f frontend/Dockerfile frontend
minikube image load $backendImage
minikube image load $frontendImage
```

Apply the namespace, application, database, monitoring configuration, Grafana dashboard, and alert rule:

```powershell
kubectl apply -k .
kubectl get pods,services,pvc -n food-ordering
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
kubectl rollout status deployment/prometheus -n food-ordering
kubectl rollout status deployment/grafana -n food-ordering
```

The checked-in Secret contains **demo-only credentials** so the local example can start. Replace them before use outside a private local cluster. For example, edit `k8s/02-secret.yaml`, then re-apply with `kubectl apply -k .`. Do not commit real passwords.

Access the frontend through NodePort `30080` or use port forwarding:

```powershell
minikube service frontend -n food-ordering --url
# Or, in a separate PowerShell window:
kubectl port-forward -n food-ordering service/frontend 8088:80
```

For browser access without port forwarding, the optional Ingress manifest expects an NGINX Ingress controller and the hostname `food-ordering.local`.

### Publish images to Docker Hub

The manifests use the Docker Hub username `reddited`. Log in interactively (do not put a password in shell history), then push the images built above:

| Component | Image | Docker Hub repository |
|---|---|---|
| Backend | `reddited/food-ordering-backend:1.0.1` | https://hub.docker.com/r/reddited/food-ordering-backend |
| Frontend | `reddited/food-ordering-frontend:1.0.0` | https://hub.docker.com/r/reddited/food-ordering-frontend |

```powershell
docker login --username reddited
docker push reddited/food-ordering-backend:1.0.1
docker push reddited/food-ordering-frontend:1.0.0
```

Create both Docker Hub repositories as public for unauthenticated Kubernetes pulls, or add an `imagePullSecret` if you keep them private. The manifest image names already match the tags above.

### Prometheus and Grafana

Use separate PowerShell windows for the port-forward commands:

```powershell
kubectl port-forward -n food-ordering service/prometheus 9090:9090
kubectl port-forward -n food-ordering service/grafana 3000:3000
```

Prometheus target status is available at http://localhost:9090/targets. The target `food-ordering-backend` should be `UP`; its scrape endpoint is `backend:8080/actuator/prometheus` inside the `food-ordering` namespace. Grafana is at http://localhost:3000. The provisioned dashboard is **Food Ordering Application Performance** and the provisioned alert is **Food Ordering - High P95 API Latency**.

The dashboard includes HTTP request rate, 95th-percentile latency, 5xx rate, and backend scrape availability. The availability panel uses Prometheus `up`, so it works without kube-state-metrics; it indicates scrape reachability rather than Kubernetes Pod readiness.

PromQL queries used by the dashboard:

```promql
sum(rate(http_server_requests_seconds_count{job="food-ordering-backend"}[5m]))
```

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket{job="food-ordering-backend"}[5m])
  )
)
```

```promql
sum(rate(http_server_requests_seconds_count{job="food-ordering-backend",status=~"5.."}[5m]))
```

The alert evaluates every minute and fires when API p95 latency is above one second continuously for two minutes. It excludes health and actuator probes, and requires at least 20 `/api/*` requests in the preceding five minutes; when traffic is absent or too low, the expression returns no data and the rule treats no data as OK.
No SMTP/contact-point delivery is configured; verify the firing state and state history in Grafana. Email notification attempts will log that SMTP is not configured, which does not prevent local rule evaluation.

Generate normal sample traffic, then allow Prometheus a few scrape intervals to collect data:

```powershell
1..30 | ForEach-Object {
  Invoke-RestMethod http://localhost:8080/api/menu | Out-Null
  Start-Sleep -Seconds 1
}
```

For a controlled alert demonstration, enable the disabled-by-default test endpoint, generate at least 20 slow requests, and wait for the two-minute evaluation period:

```powershell
kubectl set env deployment/backend APP_TEST_ENDPOINTS_ENABLED=true -n food-ordering
kubectl rollout status deployment/backend -n food-ordering

1..25 | ForEach-Object {
  Invoke-RestMethod http://localhost:8080/api/test/slow | Out-Null
}
```

Port-forward the backend as shown below if it is not already available at `localhost:8080`. Confirm the rule enters Alerting in Grafana. After capturing evidence, disable the test endpoint and clear the simulated latency history:

```powershell
kubectl set env deployment/backend APP_TEST_ENDPOINTS_ENABLED=false -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout restart deployment/prometheus -n food-ordering
kubectl rollout status deployment/prometheus -n food-ordering
```

## Kubernetes verification

```powershell
kubectl get pods -n food-ordering
kubectl get services -n food-ordering
kubectl get pvc -n food-ordering
kubectl logs deployment/backend -n food-ordering
kubectl port-forward -n food-ordering service/backend 8080:8080
```

With the backend port-forward running, repeat the menu, order, `/health`, and `/actuator/prometheus` requests from the Compose section. Capture screenshots of the running Pods and bound PVC, the Prometheus target, the four Grafana panels, and the alert rule for submission.

`kubectl apply -k .` uses the root Kustomize file to generate ConfigMaps from the Prometheus and Grafana provisioning files. If Minikube has no default StorageClass, the MySQL PVC remains Pending until storage is configured; check `kubectl get storageclass`.
