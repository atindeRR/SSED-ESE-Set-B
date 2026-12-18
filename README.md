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

## Completed deployment and monitoring guide

### Local run (Docker Compose)

Requirements: Docker Desktop with Compose. Copy `.env.example` to `.env` and replace the sample values before sharing/deploying.

```bash
docker compose up --build -d
```

- Frontend: http://localhost:8081
- Backend health: http://localhost:8082/health
- API menu: http://localhost:8082/api/menu
- Prometheus metrics: http://localhost:8082/actuator/prometheus
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin / value of `GRAFANA_PASSWORD`)

Place a demo order from the frontend. Check `docker compose ps` and `docker compose logs backend` for runtime evidence.

### Kubernetes deployment

Build images from the repository root. For Minikube, either use `eval $(minikube docker-env)` before building, or push images to your own registry and replace the image names in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml`.

```bash
docker build --build-arg MAVEN_MIRROR=https://maven.aliyun.com/repository/public -t food-ordering-backend:1.0.1 ./backend
docker build -t food-ordering-frontend:1.0.0 ./frontend
kubectl apply -f k8s/
kubectl rollout status deploy/mysql -n food-ordering
kubectl rollout status deploy/backend -n food-ordering
kubectl rollout status deploy/frontend -n food-ordering
kubectl get pods,svc,pvc -n food-ordering
kubectl port-forward -n food-ordering svc/frontend 8090:80
```

Published images: [`dakshsingh01/food-ordering-frontend:latest`](https://hub.docker.com/r/dakshsingh01/food-ordering-frontend) and [`dakshsingh01/food-ordering-backend:1.0.1`](https://hub.docker.com/r/dakshsingh01/food-ordering-backend). The cluster manifests use the local Minikube image tags above; for a fresh cluster, replace those image references with the published Docker Hub names. To publish a rebuild, tag and push with:

```bash
docker tag food-ordering-frontend:1.0.0 dakshsingh01/food-ordering-frontend:latest
docker tag food-ordering-backend:1.0.1 dakshsingh01/food-ordering-backend:1.0.1
docker push dakshsingh01/food-ordering-frontend:latest
docker push dakshsingh01/food-ordering-backend:1.0.1
```

Open http://localhost:8090 after starting the port-forward. Without an ingress controller, the frontend NodePort is 30080. Prometheus is deployed in the namespace by `k8s/08-prometheus.yaml`; open its UI with `kubectl port-forward -n food-ordering svc/prometheus 9091:9090`, then visit http://localhost:9091/targets. Grafana's provisioned Prometheus data source uses this forwarded Kubernetes Prometheus endpoint; keep that port-forward running while viewing Grafana. Run `docker login` before pushing; never store registry credentials in the repository.

### Monitoring

Prometheus config is in `prometheus/prometheus.yml`; the in-cluster targets use the backend and kube-state-metrics Service DNS names. `k8s/09-kube-state-metrics.yaml` deploys a namespace-scoped pod metrics exporter with read-only RBAC. The dashboard's backend readiness panel counts ready backend pods. The Compose config is also included for a local run. Import/provision `grafana/dashboards/food-ordering.json` for all four panels. Grafana alert provisioning is in `grafana/provisioning/alerting/food-ordering.yaml`: p95 exceeds 1s for 2m, with request rate >0.1 req/s to suppress idle-traffic false alerts.

PromQL:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

The first query is requests per second, the second estimates p95 latency in seconds, and the third is 5xx responses per second. Validate the metrics endpoint, Prometheus **Status → Targets**, panels, and alert evaluation after generating traffic. Screenshots and actual successful deployment evidence must be captured from the target cluster at submission time.

To demonstrate the latency alert, call the menu endpoint with `?delayMs=1500` while generating more than 0.1 requests/second for at least 2 minutes. The delay is capped at 10 seconds and defaults to zero, so ordinary menu requests keep their normal behavior. After the rule's 2-minute pending period, confirm it fires, then stop the slow calls and confirm recovery to Normal.
