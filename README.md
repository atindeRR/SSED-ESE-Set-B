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

# Solution, Setup & Verification (Q1 & Q2)

## Repository & Container Images

- **Forked Repository:** `https://github.com/Shristi2609/SSED-ESE-Set-B`
- **Backend Image (Docker Hub):** `shristi26/food-ordering-backend:1.0.0` (`latest`), `https://hub.docker.com/r/shristi26/food-ordering-backend`
- **Frontend Image (Docker Hub):** `shristi26/food-ordering-frontend:1.0.0` (`latest`), `https://hub.docker.com/r/shristi26/food-ordering-frontend`

### Multi-Stage Dockerfiles

- [backend/Dockerfile](backend/Dockerfile): Uses `maven:3.9.9-eclipse-temurin-17-alpine` to build the Spring Boot JAR and `eclipse-temurin:17-jre-alpine` (running as non-root `app` user) as the minimal runtime image.
- [frontend/Dockerfile](frontend/Dockerfile): Uses `node:20-alpine` to compile the Angular 18 production bundle (`dist/food-ui/browser`) and `nginx:1.27-alpine` with [frontend/nginx.conf](frontend/nginx.conf) to serve static assets and proxy `/api/` and `/actuator/` to `http://backend:8080`.
- [backend/src/main/resources/application.properties](backend/src/main/resources/application.properties): Configures MySQL connection via `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, enables `/health`, `/actuator/health` (liveness/readiness), `/actuator/prometheus`, and enables HTTP server request histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) required for `histogram_quantile` p95 latency queries.
- [backend/src/main/java/edu/lab/food/MenuController.java](backend/src/main/java/edu/lab/food/MenuController.java): Preserves `/api/menu`, `/api/orders`, `/api/health`, `/health`, and adds a bounded `/api/simulate-latency?ms=1600` endpoint to demonstrate controlled latency alerting.

```powershell
# Build images
docker build -t shristi26/food-ordering-backend:1.0.0 -t shristi26/food-ordering-backend:latest ./backend
docker build -t shristi26/food-ordering-frontend:1.0.0 -t shristi26/food-ordering-frontend:latest ./frontend

# Push images to Docker Hub
docker push shristi26/food-ordering-frontend:1.0.0
docker push shristi26/food-ordering-frontend:latest
docker push shristi26/food-ordering-backend:1.0.0
docker push shristi26/food-ordering-backend:latest
```

---

## Q1 — Kubernetes Deployment (`food-ordering` Namespace)

### Manifests

| File | Resource(s) | Purpose |
|---|---|---|
| [k8s/00-namespace.yaml](k8s/00-namespace.yaml) | `Namespace/food-ordering` | Isolated application namespace |
| [k8s/01-configmap.yaml](k8s/01-configmap.yaml) | `ConfigMap/food-ordering-config` | Non-sensitive DB host (`mysql.food-ordering.svc.cluster.local`), DB port/name, `SERVER_PORT`, JDBC URL |
| [k8s/02-secret.yaml](k8s/02-secret.yaml) | `Secret/food-ordering-secret` | MySQL credentials (`MYSQL_*`, `SPRING_DATASOURCE_*`) |
| [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) | `PersistentVolumeClaim/mysql-pvc` | `2Gi` `ReadWriteOnce` storage on cluster default StorageClass (`standard`) |
| [k8s/04-database.yaml](k8s/04-database.yaml) | `Deployment/mysql`, `Service/mysql` | MySQL 8.0 (`ClusterIP:3306`) with persistent volume & probes |
| [k8s/05-backend.yaml](k8s/05-backend.yaml) | `Deployment/backend`, `Service/backend` | Spring Boot API (`ClusterIP:8080`), resource requests/limits, `/health` liveness & readiness probes |
| [k8s/06-frontend.yaml](k8s/06-frontend.yaml) | `Deployment/frontend`, `Service/frontend` | Angular/Nginx UI (`NodePort 80:30080`), resource requests/limits, probes |
| [k8s/07-ingress.yaml](k8s/07-ingress.yaml) | `Ingress/food-ordering-ingress` | Standard `networking.k8s.io/v1` Ingress for `food-ordering.local` |

### Deploy & Verify Q1

```powershell
# Apply Kubernetes manifests
kubectl apply -f k8s/

# Verify Pods, Services, and PVC
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

Observed output on `kind` cluster (`food-cluster`):

```text
NAME                           READY   STATUS    RESTARTS   AGE
pod/backend-766db89cf4-vnslq   1/1     Running   0          14m
pod/frontend-7866c99-tc9w8     1/1     Running   0          14m
pod/mysql-877f8f6fd-9h4n6      1/1     Running   0          14m

NAME               TYPE        CLUSTER-IP     EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.188.95   <none>        8080/TCP       14m
service/frontend   NodePort    10.96.211.17   <none>        80:30080/TCP   14m
service/mysql      ClusterIP   10.96.164.49   <none>        3306/TCP       14m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-79b611f5-144b-40f1-80c6-4f5dc4551dc1   2Gi        RWO            standard       14m
```

### Application URLs & Endpoint Checks

- **Frontend (NodePort):** `http://localhost:30080` (or `kubectl port-forward -n food-ordering svc/frontend 8081:80`)
- **Backend Health (`/health`, `/actuator/health`):** `{"status":"ok"}` and `{"status":"UP","groups":["liveness","readiness"]}`
- **Menu (`GET /api/menu`):** Returns `Margherita Pizza` (`₹249`), `Veg Burger` (`₹129`), `Pasta Alfredo` (`₹199`)
- **Demo Order (`POST /api/orders`):** Returns `{"message":"Demo order received","items":[{"id":1,"name":"Margherita Pizza","price":249}],"orderId":"FOOD-1797585420070"}`

![Frontend Demo Order](screenshots/01-frontend-order.png)

---

## Q2 — Prometheus, Grafana Dashboard & Latency Alerting

### Monitoring Stack Deployment

See [k8s/monitoring/README.md](k8s/monitoring/README.md) for step-by-step monitoring setup instructions.

- **Prometheus Scrape Config:** [prometheus/prometheus.yml](prometheus/prometheus.yml) (and ConfigMap in [k8s/monitoring/02-prometheus.yaml](k8s/monitoring/02-prometheus.yaml)) scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job="food-ordering-spring"`) and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`.
- **Monitoring URLs:**
  - **Prometheus:** `http://localhost:30090` (NodePort `30090`, Targets at `http://localhost:30090/targets`)
  - **Grafana:** `http://localhost:30030` (NodePort `30030`, credentials `admin` / `admin`)

![Prometheus Targets UP](screenshots/02-prometheus-targets.png)

### PromQL Queries & Interpretation

1. **HTTP Request Rate (`sum(rate(http_server_requests_seconds_count[5m]))`):**
   Computes total HTTP requests per second across all endpoints/status codes over a 5-minute rate window (observed `0.235 req/s` during baseline load).
   ![PromQL Query 1 - Request Rate](screenshots/03-promql-query1-request-rate.png)

2. **95th Percentile HTTP Response Latency (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`):**
   Aggregates Micrometer histogram buckets across all labels by `le` and estimates the 95th percentile latency in seconds (observed `~0.050s` at baseline; rose to `~1.75s` during controlled latency testing).
   ![PromQL Query 2 - P95 Latency](screenshots/04-promql-query2-p95-latency.png)

3. **HTTP 5xx Response Rate (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`):**
   Measures server error (`5xx`) requests per second. Returns empty (`0` series / `0 req/s` in Grafana via `or vector(0)`) when no server errors have occurred.
   ![PromQL Query 3 - 5xx Rate](screenshots/05-promql-query3-5xx-rate.png)

### Grafana Dashboard

- **Dashboard Export:** [grafana/food-ordering-dashboard.json](grafana/food-ordering-dashboard.json)
- **Title:** `Food Ordering Application Performance`
- **Panels:**
  1. **HTTP Request Rate Over Time** (`sum(rate(http_server_requests_seconds_count[5m]))`)
  2. **95th Percentile HTTP Response Latency** (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`)
  3. **HTTP 5xx Response Rate** (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`)
  4. **Backend Pod Readiness (kube-state-metrics)** (`sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`)

![Grafana Dashboard](screenshots/06-grafana-dashboard.png)

### Grafana Latency Alert Rule

- **Alert Rule Export:** [grafana/latency-alert-rule.json](grafana/latency-alert-rule.json)
- **Rule Name:** `High Backend P95 Latency (>1s)` (Folder: `Food Ordering Alerts`, Group: `food-ordering-latency`)
- **Evaluation Interval / Pending Window:** Evaluated every `30s`, `for: 2m` (2 consecutive minutes)
- **Condition & False-Alert Prevention:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - Condition `C` (Math): `$A > 1 && $B > 0.05` with `noDataState: "OK"` and `execErrState: "OK"`.
  - Requiring `$B > 0.05` req/s (plus `noDataState: "OK"`) prevents false alerts when there are no requests (`histogram_quantile` evaluates to `NaN` on empty buckets) or negligible background probe traffic.
- **Controlled Demonstration:** Repeatedly calling `GET http://localhost:30080/api/simulate-latency?ms=1600` raised p95 latency to `~1.76s` at `0.51–0.64 req/s`, transitioning the rule from `Normal` -> `Pending` -> `Firing` after 2 minutes.

![Grafana Alert Firing List](screenshots/07-grafana-alert-firing.png)
![Grafana Alert Rule Detail](screenshots/08-grafana-alert-rule-detail.png)
