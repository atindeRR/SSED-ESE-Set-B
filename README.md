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

## Implementation and reproduction guide

**Student:** Aditya Raj Patel · **Roll number:** `[University roll number]`  
**Submission repository:** [DataDynamo-byte/SSED-ESE-Set-B](https://github.com/DataDynamo-byte/SSED-ESE-Set-B) · branch `master`

Run the commands from the repository root in PowerShell. Use Docker, `kubectl`, and the existing Minikube profile. For a fresh profile, start it with `minikube start --cpus=2 --memory=3072`.

| Interface | Local URL |
| --- | --- |
| Food Ordering | <http://localhost:8085> |
| Prometheus | <http://localhost:9090> |
| Grafana | <http://localhost:3000> |

### Q1 · Build, push, and deploy

The frontend Dockerfile builds Angular on Node 22 and copies the browser bundle into Nginx. Nginx forwards same-origin `/api/` requests to `backend:8080`. The backend Dockerfile packages the Spring Boot JAR with Maven and runs it on Java 17.

```powershell
docker login
docker build -t adityarajpatel14/food-ordering-frontend:v1 ./frontend
docker build -t adityarajpatel14/food-ordering-backend:v1 ./backend
docker push adityarajpatel14/food-ordering-frontend:v1
docker push adityarajpatel14/food-ordering-backend:v1
```

- Frontend image `adityarajpatel14/food-ordering-frontend:v1`. [Docker Hub tag page](https://hub.docker.com/r/adityarajpatel14/food-ordering-frontend/tags?name=v1)
- Backend image `adityarajpatel14/food-ordering-backend:v1`. [Docker Hub tag page](https://hub.docker.com/r/adityarajpatel14/food-ordering-backend/tags?name=v1)

Apply only the Q1 manifests first. The monitoring Deployments depend on separate ConfigMaps created below.

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml -f k8s/05-backend.yaml -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml
kubectl -n food-ordering rollout status deployment/mysql --timeout=5m
kubectl -n food-ordering rollout status deployment/backend --timeout=5m
kubectl -n food-ordering rollout status deployment/frontend --timeout=5m
kubectl -n food-ordering get pods,svc,pvc
kubectl -n food-ordering get configmap food-ordering-config
kubectl -n food-ordering get secret mysql-credentials
```

All three Deployments have one replica. The `food-ordering-config` ConfigMap sets MySQL host `mysql`, database `food`, and backend port `8080`. The `mysql-credentials` Secret holds demo values for the application user, application password, and root password. MySQL initializes the database and application user on an empty volume. The backend reads the same application credentials and connects to `jdbc:mysql://mysql:3306/food` through the `mysql` ClusterIP Service. Menu data and demo order responses remain in memory.

The `mysql-data` PVC requests `1Gi` of `ReadWriteOnce` storage from the default StorageClass and mounts at `/var/lib/mysql`. MySQL uses `Recreate` to avoid overlapping instances during a rollout. If the claim stays `Pending`, inspect `kubectl get storageclass` and `kubectl -n food-ordering describe pvc mysql-data` for provisioning events.

| Container | CPU / memory request | CPU / memory limit | Probes |
| --- | --- | --- | --- |
| MySQL | `150m` / `384Mi` | `500m` / `768Mi` | TCP startup on `3306`, authenticated `SELECT 1` readiness |
| Backend | `100m` / `256Mi` | `500m` / `512Mi` | HTTP startup, liveness, and readiness on `/health` at `8080` |
| Frontend | `25m` / `32Mi` | `100m` / `64Mi` | |

The frontend Service uses NodePort `30080`. For the documented local URL, keep this port-forward running in a separate terminal.

```powershell
kubectl -n food-ordering port-forward svc/frontend 8085:80
```

Open <http://localhost:8085>, load the menu, and place a demo order. To check the same API route through Nginx in PowerShell, run the following and look for a returned `orderId`. Capture the Pods, Services, bound PVC, menu, and order response as Q1 evidence.

```powershell
$foodMenu = Invoke-RestMethod http://localhost:8085/api/menu
$foodMenu
$foodOrder = @{ items = @($foodMenu[0]) } | ConvertTo-Json -Depth 5
Invoke-RestMethod http://localhost:8085/api/orders -Method Post -ContentType 'application/json' -Body $foodOrder
```

### Q2 · Deploy Prometheus and Grafana

Spring Boot Actuator and Micrometer expose `/actuator/prometheus` on backend port `8080`. The HTTP request latency histogram is enabled so Prometheus can calculate p95 from bucket counters. Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080` every `15s` under the `food-ordering-backend` job.

If Docker Hub returns HTTP 429, load the exact tagged monitoring images from the local Docker cache into the active Minikube profile. Both monitoring manifests use `IfNotPresent` so the loaded images can be reused. The images must already be available locally for this workaround.

```powershell
minikube image load prom/prometheus:latest
minikube image load grafana/grafana:latest
```

Create the four ConfigMaps from these files. Their basenames match the keys mounted by the Deployments. The commands can be rerun to update the ConfigMaps.

```powershell
kubectl -n food-ordering create configmap prometheus-config --from-file=prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-datasource --from-file=grafana/datasource.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-dashboard-provider --from-file=grafana/dashboard-provider.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n food-ordering create configmap grafana-dashboard --from-file=grafana/food-ordering-application-performance.json --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/08-prometheus.yaml -f k8s/09-grafana.yaml
kubectl -n food-ordering rollout status deployment/prometheus --timeout=5m
kubectl -n food-ordering rollout status deployment/grafana --timeout=6m
kubectl -n food-ordering get pods,svc
```

Keep the following port-forwards running in separate terminals. The metrics endpoint can also be reached through the existing frontend proxy.

```powershell
kubectl -n food-ordering port-forward svc/prometheus 9090:9090
kubectl -n food-ordering port-forward svc/grafana 3000:3000
```

```powershell
curl.exe -fsS http://localhost:8085/actuator/prometheus | Select-String '^http_server_requests_seconds_(count|bucket)'
```

Send menu and order requests first so the relevant series exist. Open [Prometheus Targets](http://localhost:9090/targets), check that `food-ordering-backend` is `UP`, and capture the target and metrics output for the submission. Prometheus requests `50m` CPU and `128Mi` memory with limits of `250m` and `256Mi`. Grafana requests `250m` and `256Mi` with limits of `1000m` and `768Mi`. Grafana uses `Recreate` and checks `/api/health` for startup and readiness, with up to five minutes for startup.

#### Required PromQL queries

**HTTP request rate** measures requests per second across all HTTP server series, averaged over five minutes.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**p95 HTTP response latency** estimates the response duration in seconds below which 95% of requests completed. Summing by `le` retains the cumulative bucket boundaries required by `histogram_quantile`.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

**HTTP 5xx response rate** measures server-error responses per second over five minutes. The query can return no series before a 5xx has been recorded. The dashboard uses `or vector(0)` to show zero in that case. Use the scrape availability panel to check whether the backend is being scraped.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

#### Dashboard and alert rule

Open <http://localhost:3000> and use the local Grafana administrator account. Provisioning loads the default Prometheus data source with UID `prometheus` and the [Food Ordering Application Performance dashboard JSON](grafana/food-ordering-application-performance.json). The dashboard shows the last 15 minutes and refreshes every 10 seconds. Export the live dashboard as JSON from Grafana for submission, and capture its panels after generating traffic. Backend Scrape Availability shows `up{job="food-ordering-backend"}`. Actual Kubernetes Pod readiness requires kube-state-metrics, which this setup does not deploy or scrape.

In Grafana Alerting, create a Grafana-managed rule named **Food Ordering API p95 latency above 1s**. In advanced query mode use an **Instant** Prometheus query `A` with the following expression. It considers only `/api/` traffic, and returns a p95 value only if Prometheus estimates at least five API requests in the last five minutes.

```promql
histogram_quantile(
  0.95,
  sum by (le) (rate(http_server_requests_seconds_bucket{uri=~"/api/.*"}[5m]))
)
and on ()
(sum(increase(http_server_requests_seconds_count{uri=~"/api/.*"}[5m])) >= 5)
```

Add a Threshold expression on `A` with **Is above 1** and set it as the alert condition. Use a **30-second** evaluation group and a **2-minute** pending period. Set the **No Data** state to **Normal** so low or absent API traffic does not trigger the rule. External email delivery is optional for the exam. Export the alert rule configuration or record the settings with its evaluation screenshot. Grafana stores rules created through the UI in its local database, so export the rule before replacing the Pod.

For a controlled test, record the real query and temporarily set `A` to `vector(1.5)`. Keep the threshold, evaluation interval, and pending period unchanged. This intentionally bypasses the traffic condition for the simulation. Observe and capture **Pending** and then **Firing/Alerting** if the rule reaches those states. Restore the full API latency query with its traffic guard, save, and capture the restored rule and its evaluation state. Treat the simulation as pending until those observations are available.

### Submission evidence

Use [practical-report.html](practical-report.html) as the printable report. Include the Q1 rollout and storage output, frontend and demo order evidence, Spring metrics and target status, outputs for all three PromQL queries, the dashboard screenshot and JSON export, and the configured alert and simulation evidence. Review captures for credentials before sharing. Include name, roll number, deployment details, application URL, and a task summary in the required PR. Submit the fork URL, actual PR URL once created, source and configuration, evidence, and this README on Moodle.
