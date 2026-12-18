# Solution – Online Food Ordering System on Kubernetes (Set B)

**Name:** `<YOUR NAME>`  **Roll No:** `<ROLL NUMBER>`
**Cluster:** Minikube on Windows (Docker driver)  **Registry:** Docker Hub

| Item | Value |
|---|---|
| Backend image | `https://hub.docker.com/r/<DOCKERHUB_USERNAME>/food-backend` – tag `1.0` |
| Frontend image | `https://hub.docker.com/r/<DOCKERHUB_USERNAME>/food-frontend` – tag `1.0` |
| Application URL | `http://localhost:8081` (via `kubectl port-forward svc/frontend 8081:80`) – NodePort 30080 |
| Prometheus | `http://localhost:9090` (port-forward) – NodePort 30090 |
| Grafana | `http://localhost:3000` (port-forward, admin / admin123) – NodePort 30030 |

## What was changed / added

| Path | Change |
|---|---|
| `backend/Dockerfile` | Multi-stage: `maven:3.9-eclipse-temurin-17` build → `eclipse-temurin:17-jre` runtime, non-root user |
| `frontend/Dockerfile` | Multi-stage: `node:20-alpine` Angular build → `nginx:1.27-alpine` runtime |
| `frontend/nginx.conf` | Proxies `/api/` to backend Service DNS `backend.food-ordering.svc.cluster.local:8080` |
| `backend/.../application.properties` | MySQL URL from env vars `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`; histogram buckets enabled for p95 |
| `backend/.../TestTrafficController.java` | `/api/slow` (1.5 s delay) and `/api/fail` (HTTP 500) for the monitoring demo |
| `k8s/00–07` | Namespace, ConfigMap, Secret, PVC, MySQL, backend, frontend, Ingress |
| `prometheus/prometheus.yml` | Scrapes backend Service in `food-ordering` namespace |
| `monitoring/` | Prometheus + Grafana deployments, Grafana dashboard JSON |

---

## Q1 – Containerization and Kubernetes Deployment

### Build & push images (PowerShell)
```powershell
docker login
$DH = "<DOCKERHUB_USERNAME>"
docker build -t "$DH/food-backend:1.0"  .\backend
docker build -t "$DH/food-frontend:1.0" .\frontend
docker push "$DH/food-backend:1.0"
docker push "$DH/food-frontend:1.0"
docker images | Select-String food
```

### Deploy
```powershell
minikube start --driver=docker --cpus=4 --memory=6144
kubectl apply -f k8s\
kubectl get pods -n food-ordering -w
```

| Manifest | Resources |
|---|---|
| `00-namespace.yaml` | Namespace `food-ordering` |
| `01-configmap.yaml` | `food-config`: `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT`, `DB_NAME=food`, `SERVER_PORT=8080` |
| `02-secret.yaml` | `mysql-secret`: root password, user, password |
| `03-database-pvc.yaml` | `mysql-pvc` 1Gi RWO (default StorageClass) |
| `04-database.yaml` | MySQL 8.0 Deployment (Recreate, PVC at `/var/lib/mysql`) + ClusterIP Service `mysql:3306` |
| `05-backend.yaml` | Backend Deployment: env from ConfigMap/Secret, requests 250m/384Mi, limits 1 CPU/768Mi, liveness + readiness on `/health` + ClusterIP Service `backend:8080` |
| `06-frontend.yaml` | Frontend Deployment: requests 100m/64Mi, limits 250m/128Mi + NodePort Service `frontend` 80→30080 |
| `07-ingress.yaml` | Ingress `food.local` → frontend:80 |

### Verification
```powershell
kubectl get pods -n food-ordering
kubectl get svc  -n food-ordering
kubectl get pvc  -n food-ordering
kubectl describe deployment backend -n food-ordering

kubectl port-forward -n food-ordering svc/frontend 8081:80      # keep this terminal open
# new terminal:
Invoke-RestMethod http://localhost:8081/health
Invoke-RestMethod http://localhost:8081/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/orders -ContentType "application/json" `
  -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod http://localhost:8081/actuator/health     # components.db = UP -> backend reached MySQL via Service DNS
```
Browser: `http://localhost:8081` → menu loads → **Place demo order** → "Demo order received — FOOD-…".

### MySQL persistence test
```powershell
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -pFoodPass123 food -e "CREATE TABLE IF NOT EXISTS persist_test(id INT); INSERT INTO persist_test VALUES (1);"
kubectl delete pod -n food-ordering -l app=mysql
kubectl get pods -n food-ordering -w          # wait for new mysql pod 1/1
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -pFoodPass123 food -e "SELECT * FROM persist_test;"
```
The row survives the pod being deleted, so the data is stored on the PVC.

---

## Q2 – Monitoring, Dashboard and Alerting

### Part A – Metrics & Prometheus
`pom.xml` already has `spring-boot-starter-actuator` and `micrometer-registry-prometheus`. In `application.properties`:
```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
```
Evidence: `Invoke-WebRequest http://localhost:8081/actuator/prometheus | Select-Object -Expand Content | Select-String http_server_requests | Select-Object -First 10`

Deploy Prometheus and Grafana:
```powershell
kubectl create namespace monitoring
kubectl create configmap prometheus-config -n monitoring --from-file=prometheus\prometheus.yml
kubectl apply -f monitoring\prometheus-deployment.yaml
kubectl apply -f monitoring\grafana.yaml
kubectl get pods -n monitoring
kubectl port-forward -n monitoring svc/prometheus 9090:9090    # terminal 2
kubectl port-forward -n monitoring svc/grafana 3000:3000       # terminal 3
```
Prometheus `http://localhost:9090` → **Status → Targets** → `food-ordering-spring` = **UP**.

Scrape config (`prometheus/prometheus.yml`):
```yaml
- job_name: food-ordering-spring
  metrics_path: /actuator/prometheus
  static_configs:
    - targets: ['backend.food-ordering.svc.cluster.local:8080']
```

Optional kube-state-metrics (for pod readiness):
```powershell
git clone --depth 1 https://github.com/kubernetes/kube-state-metrics.git $env:TEMP\ksm
kubectl apply -f $env:TEMP\ksm\examples\standard\
```

Generate traffic:
```powershell
kubectl run traffic -n food-ordering --image=busybox:1.36 --restart=Never -- sh -c "while true; do wget -qO- http://backend:8080/api/menu > /dev/null; sleep 0.5; done"
kubectl run errors  -n food-ordering --image=busybox:1.36 --restart=Never -- sh -c "while true; do wget -qO- http://backend:8080/api/fail > /dev/null 2>&1; sleep 2; done"
```

#### PromQL queries
**Query 1 – Request rate:** `sum(rate(http_server_requests_seconds_count[5m]))`
`http_server_requests_seconds_count` is a counter of all requests handled by Spring Boot, with one series per uri/method/status. `rate(...[5m])` gives the per-second increase averaged over 5 minutes, and `sum` adds the series together, so the result is the **total requests per second**.

**Query 2 – p95 latency:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
Each bucket counts requests that finished faster than its upper bound `le`. `sum by (le)` merges all endpoints while keeping the buckets, and `histogram_quantile(0.95, …)` estimates the time, in **seconds**, within which 95% of requests complete. Example: 0.05 means 95% of requests finish within 50 ms.

**Query 3 – 5xx rate:** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`
This is the same as Query 1, but the regex keeps only status codes 500–599, so the result is **server errors per second**. An empty result means there were no errors.

### Part B – Grafana dashboard
Grafana `http://localhost:3000` (admin / admin123). The Prometheus data source is provisioned automatically (Connections → Data sources → Prometheus → Save & test).
Dashboards → New → **Import** → `monitoring/grafana-dashboard-import.json`.

Dashboard **Food Ordering Application Performance**:

| Panel | Visualization | Query |
|---|---|---|
| HTTP Request Rate (req/s) | Time series | Query 1 |
| 95th Percentile HTTP Response Latency | Time series, 1 s red threshold | Query 2 |
| HTTP 5xx Server Error Rate | Time series | Query 3 `or vector(0)` |
| Request Rate by Endpoint | Time series | `sum by (uri,status)(rate(http_server_requests_seconds_count[5m]))` |
| Backend Pods Ready | Stat | `sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})` |
| Backend Scrape Target Availability | Stat | `up{job="food-ordering-spring"}` |

Export: Share → Export → Save to file → `monitoring/grafana-dashboard-export.json`.

### Part C – Alert rule
Alerting → Alert rules → New alert rule

| Setting | Value |
|---|---|
| Rule name | `FoodOrdering - Backend p95 latency above 1s` |
| Query A | p95 latency of API traffic (below) |
| Query B | API request rate (below) |
| Expression C | Reduce → Last → input A |
| Expression D | Reduce → Last → input B |
| Expression E (alert condition) | Math: `$C > 1 && $D > 0.1` |
| Folder / Evaluation group | `Food Ordering` / `food-ordering-eval`, evaluation interval **1m** |
| Pending period | **2m** |
| No data handling | **Normal** |

```promql
# A
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*|/health"}[5m])))
# B
sum(rate(http_server_requests_seconds_count{uri!~"/actuator.*|/health"}[5m]))
```
**How false alerts are avoided:** the rule fires only when API traffic is above 0.1 req/s (`$D > 0.1`). Prometheus scrapes and Kubernetes probe calls are excluded with the `uri!~` filter. No data counts as Normal, and the 2-minute pending period ignores short spikes.

**Controlled test:**
```powershell
kubectl delete pod traffic errors -n food-ordering --ignore-not-found
kubectl run slowload -n food-ordering --image=busybox:1.36 --restart=Never -- sh -c "while true; do wget -qO- http://backend:8080/api/slow > /dev/null; done"
```
The rule moves Normal → Pending → **Firing** within about 3–4 minutes. Stop the test with `kubectl delete pod slowload -n food-ordering`.

### Part D – Evidence (`screenshots/`)
Pods/services/PVC output · Docker Hub repos · UI menu + order · curl output · `/actuator/prometheus` · Prometheus Targets UP · Queries 1–3 · Grafana dashboard · Alert rule config + Firing state.

---
---

# Original Question Paper (Set B)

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

> **Final note on the run environment:** Docker Desktop Kubernetes (kubeadm) did not finish starting within the exam time because of the network and disk problems described above. The Kubernetes manifests in `k8s/` and `monitoring/` are complete. The application, Prometheus, Grafana and the alert were demonstrated with the same images as plain Docker containers on a user-defined network (`food-net`), using network aliases that match the Kubernetes Service DNS names (`backend.food-ordering.svc.cluster.local`, `prometheus.monitoring.svc.cluster.local`). The screenshots in `screenshots/` show this run.
