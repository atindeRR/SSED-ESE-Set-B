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
9. **Fork the Repository:** Before cloning the starter project, students must fork the official Set B repository into their own GitHub account.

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

## Implementation and reproduction

**Student:** Arnav Gupta · **Roll number:** 202401100400048

**Fork:** https://github.com/arnav-gupta-303/SSED-ESE-Set-B

**Upstream:** https://github.com/atindeRR/SSED-ESE-Set-B

**Final Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/31 (open; targets upstream `master`)

The frontend is Angular 18 served by Nginx. Nginx forwards `/api/` to the Spring Boot 3.3 backend. The backend uses Java 17, MySQL JDBC, Actuator, and Micrometer Prometheus. `/api/menu` returns the demo menu, `/api/orders` accepts demo orders, `/health` serves the Kubernetes probes, and `/actuator/prometheus` exports metrics. The demo order handler does not persist orders in MySQL; the database connection and its persistent storage are deployed as the supplied baseline requires.

### Build and run with Docker Compose

```bash
cp .env.example .env
docker compose build backend frontend
docker compose up -d
curl http://localhost:8081/api/menu
curl -X POST http://localhost:8081/api/orders -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
docker compose down
```

The Compose application URL is `http://localhost:8081/`. Change the sample passwords in `.env` for your local run. The images are tagged `arnavgupta303/food-ordering-backend:1.0.0` and `arnavgupta303/food-ordering-frontend:1.0.0`.

### Deploy on the existing Minikube cluster

```bash
docker compose build backend frontend
minikube image load mysql:8.0
minikube image load arnavgupta303/food-ordering-backend:1.0.0
minikube image load arnavgupta303/food-ordering-frontend:1.0.0
minikube image load prom/prometheus:latest
minikube image load grafana/grafana:latest
kubectl apply -k .
kubectl rollout status deployment/mysql -n food-ordering --timeout=300s
kubectl rollout status deployment/backend -n food-ordering --timeout=300s
kubectl rollout status deployment/frontend -n food-ordering --timeout=300s
kubectl get pods,svc,pvc -n food-ordering
```

The frontend Service uses NodePort `30080`. On a local machine where the Minikube node is reachable, run `minikube service frontend -n food-ordering --url`. In WSL with the Docker driver, a port-forward is often simpler:

```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

Open `http://localhost:8081/`. To verify the API through the same route:

```bash
curl http://localhost:8081/api/menu
curl -X POST http://localhost:8081/api/orders -H 'Content-Type: application/json' -d '{"items":[{"id":1}]}'
```

The optional Ingress manifest uses `food-ordering.local` and requires an existing Ingress controller. NodePort and port-forward work without one. The `food-ordering` namespace contains ConfigMap settings, sample Secret values, a MySQL PVC using Minikube's default StorageClass, and resource limits and probes. Set the Secret values appropriately before a deployment outside the local demo cluster.

### Monitor and reproduce the dashboard

```bash
kubectl rollout status deployment/prometheus -n food-ordering --timeout=300s
kubectl rollout status deployment/grafana -n food-ordering --timeout=300s
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```

Open Prometheus at `http://localhost:9090/targets` and Grafana at `http://localhost:3000/`. The sample Grafana login is `admin` / `change-grafana-me`. The Prometheus target should be `UP`. Grafana provisions the Prometheus data source, the **Food Ordering Application Performance** dashboard from `grafana/food-ordering-dashboard.json`, and the latency alert from `grafana/latency-alert.yaml`. Run several menu and order requests, then allow at least five minutes for the rate panels to populate.

PromQL queries:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

The first query shows requests per second, the second p95 response time in seconds, and the third 5xx errors per second. A zero-error interval may return no series; the dashboard uses `or vector(0)` to display zero. The backend scrape availability panel uses `up{job="food-ordering-spring"}` because this setup does not install kube-state-metrics.

The Grafana alert evaluates every minute and fires when p95 latency exceeds one second for two minutes. Its query requires non-health, non-actuator request traffic above 0.01 requests per second, preventing a no-traffic alert. Generate controlled slow requests or use a simulated metric to demonstrate its firing state; ordinary demo requests should leave it Normal.

### Verified local deployment (18 December 2026)

- Docker Hub images were pushed: [backend](https://hub.docker.com/r/arnavgupta303/food-ordering-backend) and [frontend](https://hub.docker.com/r/arnavgupta303/food-ordering-frontend), both tagged `1.0.0`.
- Minikube Kubernetes v1.37.0: all five Pods (`mysql`, `backend`, `frontend`, `prometheus`, `grafana`) were Running and Ready; `mysql-data` was Bound at 2 GiB.
- The frontend returned HTTP 200. `/api/menu` returned three items, and a POST to `/api/orders` returned a successful demo order ID.
- MySQL accepted a query against the `food` database with the configured application credentials.
- `/health` returned `{"status":"ok"}`. `/actuator/prometheus` exposed `http_server_requests_seconds_bucket`.
- The Prometheus `food-ordering-spring` target was UP. The request-rate and p95 queries returned values; the 5xx query returned no series because there were no server errors.
- Grafana loaded the **Food Ordering Application Performance** dashboard and the **Food Ordering p95 latency over 1 second** alert. The alert was inactive and healthy with normal demo traffic.

Submission evidence is in [`evidence/`](evidence/): the application UI, API responses, cluster resources, Prometheus target, the three PromQL query screens, the Grafana dashboard, and the alert rule detail. The 5xx query screenshot correctly shows an empty result because no 5xx request occurred; the dashboard displays this as zero.

The complete raw Spring Boot metrics response is saved as [`evidence/actuator-prometheus.txt`](evidence/actuator-prometheus.txt). Its [direct endpoint screenshot](evidence/actuator-prometheus-direct.png) and [HTTP histogram screenshot](evidence/actuator-prometheus-histogram.png) show the live endpoint and verbatim menu/order bucket metrics. The histogram screenshot records the raw file's SHA-256; its [HTML source](evidence/actuator-prometheus-histogram.html) contains only selected lines from that raw response. [`evidence/mysql-connection-verification.txt`](evidence/mysql-connection-verification.txt) records Spring Boot Hikari opening a MySQL JDBC connection through `jdbc:mysql://mysql:3306/food`, along with ConfigMap/Secret references, without printing credential values.

Final read-only verification output is saved in [`evidence/final-kubernetes-verification.txt`](evidence/final-kubernetes-verification.txt), [`evidence/final-service-verification.txt`](evidence/final-service-verification.txt), and [`evidence/dockerhub-verification.txt`](evidence/dockerhub-verification.txt). These record node and workload readiness, service health, Prometheus/Grafana status, and public Docker Hub tag digests.

To demonstrate the alert evaluation path without changing the application, the Grafana alert query was temporarily replaced **in the running Minikube ConfigMap only** with `vector(2)`, a simulated two-second latency value. After the configured two-minute pending period, Grafana reported **Firing**, captured in [`grafana-alert-simulation.png`](evidence/grafana-alert-simulation.png). The original p95 PromQL query and Grafana's normal authentication were then restored. The committed alert file retains the real p95 query and traffic condition.

The complete illustrated [Set B PDF report](report/Set_B_Final_Report_Arnav_Gupta.pdf) includes the student details, final Pull Request URL, project links, Q1/Q2 explanations, verification results, and all ten genuine screenshots. Its [HTML source](report/Set_B_Final_Report_Arnav_Gupta.html) is included for review and reuse. The final local submission copy is `D:\202401100400048_Arnav_Gupta_SET_B.pdf`.

**Credential review:** `k8s/02-secret.yaml` contains demo passwords that match the current local cluster credentials. The recommended correction, once authorized, is to rotate the live MySQL and Grafana credentials, store replacement values outside Git, and keep only a reusable Secret template in the repository. The existing MySQL PVC preserves database accounts, so changing the Kubernetes Secret alone will not change their passwords; update the MySQL accounts and Secret together, then roll dependent Pods as needed. Because the old values would then be invalid, Git history need not be rewritten. Rotation and history changes have not been performed.

For submission evidence, capture `kubectl get pods,svc,pvc -n food-ordering`, the working menu and order responses, the Prometheus target and three query results, the four Grafana panels, and the alert evaluation state. Include the application URL, image links, and the fork-to-upstream pull request URL in the final submission.
