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


# Implementation & Deployment Guide

## 1. Project Architecture

```text
Browser (Port 80 / NodePort 30080 / Ingress)
   │
   ▼
[Frontend: Angular 18 + Nginx]  (frontend/)
   ├── Serves static SPA from /usr/share/nginx/html
   ├── /api/*       ──► http://backend:8080/api/*
   └── /actuator/*  ──► http://backend:8080/actuator/*
                           │
                           ▼
[Backend: Java 17 + Spring Boot 3.3.5]  (backend/)
   ├── GET  /api/menu
   ├── POST /api/orders
   ├── GET  /api/health & /health
   ├── GET  /actuator/health
   ├── GET  /actuator/prometheus
   └── JDBC ──► [MySQL 8.0] (mysql.food-ordering.svc.cluster.local:3306/food)
                           ▲
[Monitoring]               │ scrapes /actuator/prometheus (15s)
[Prometheus] ◄─────────────┘
   ├── Evaluates alert rule: HighBackendP95Latency (prometheus/alert-rules.yml)
   └── Data source for [Grafana Dashboard: Food Ordering Application Performance]
```

## 2. Prerequisites

* **Docker Desktop** (with Docker Compose v2) or Docker Engine
* **Kubernetes cluster**: Minikube, Kind, or Docker Desktop Kubernetes, plus `kubectl`
* **Container Registry**: Docker Hub account (for pushing images)
* **Monitoring Stack** (for Q2): Prometheus, Grafana, and optionally `kube-state-metrics` (e.g., via `kube-prometheus-stack` Helm chart)

## 3. Docker Build and Deployment Instructions

> **Note on Maven Central Rate Limits (HTTP 429):** [backend/settings.xml](backend/settings.xml) configures Google's Maven Central mirror (`https://maven-central.storage-download.googleapis.com/maven2`), and [backend/Dockerfile](backend/Dockerfile) passes `-s settings.xml` during the build stage to avoid HTTP `429 Too Many Requests` errors.

### Build Images

```bash
# Build via Docker Compose
docker compose build

# Or build standalone images
docker build -t food-backend:1.0.0 ./backend
docker build -t food-frontend:1.0.0 ./frontend
```

### Tag and Push to Docker Hub

```bash
docker tag food-backend:1.0.0 <your-dockerhub-username>/food-backend:1.0.0
docker tag food-frontend:1.0.0 <your-dockerhub-username>/food-frontend:1.0.0

docker login
docker push <your-dockerhub-username>/food-backend:1.0.0
docker push <your-dockerhub-username>/food-frontend:1.0.0
```

### Run Locally with Docker Compose

```bash
cp .env.example .env
docker compose up -d --build
docker compose ps
```

* Frontend UI: `http://localhost`
* Backend `/health`: `http://localhost:8080/health`
* Prometheus metrics: `http://localhost/actuator/prometheus`

To stop the Compose stack:

```bash
docker compose down -v
```

## 4. Kubernetes Deployment Instructions

All Kubernetes manifests are in [k8s/](k8s/):

| File | Resource(s) |
|---|---|
| `k8s/00-namespace.yaml` | `Namespace` (`food-ordering`) |
| `k8s/01-configmap.yaml` | `ConfigMap` (`food-config` with MySQL Service DNS URL) |
| `k8s/02-secret.yaml` | `Secret` (`food-secret` with MySQL credentials) |
| `k8s/03-mysql-pvc.yaml` | `PersistentVolumeClaim` (`mysql-pvc`, `1Gi`) |
| `k8s/04-mysql-deployment.yaml` | `Deployment` + `ClusterIP` `Service` (`mysql:3306`) |
| `k8s/05-backend-deployment.yaml` | `Deployment` (probes on `/health`, resource limits) + `ClusterIP` `Service` (`backend:8080`) |
| `k8s/06-frontend-deployment.yaml` | `Deployment` (resource limits) + `NodePort` `Service` (`frontend:80`, NodePort `30080`) |
| `k8s/07-ingress.yaml` | `Ingress` (`food-ingress` routing `/` to `frontend:80`) |

### Enable Local Kubernetes (Docker Desktop)

1. Open **Docker Desktop**.
2. Go to **Settings → Kubernetes**.
3. Check **Enable Kubernetes** and click **Apply & Restart**.
4. Verify the cluster is active:
   ```powershell
   kubectl config get-contexts
   kubectl cluster-info
   ```

### Deploy Application to Cluster

1. Build the local images (`food-backend:1.0.0` and `food-frontend:1.0.0`) via `docker compose build` (Docker Desktop Kubernetes automatically uses these local images with `imagePullPolicy: IfNotPresent`).
   * *If pulling from Docker Hub instead:* update `image:` in `k8s/05-backend-deployment.yaml` and `k8s/06-frontend-deployment.yaml` to `<your-dockerhub-username>/food-backend:1.0.0` and `<your-dockerhub-username>/food-frontend:1.0.0`.
   * *For Minikube:* `minikube image load food-backend:1.0.0` and `minikube image load food-frontend:1.0.0`.
   * *For Kind:* `kind load docker-image food-backend:1.0.0 food-frontend:1.0.0`.
2. Apply the application manifests:

```powershell
kubectl apply -f k8s/
```

3. Verify deployment status:

```powershell
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
```

4. Access the application:
   * **Port-forward (recommended for Docker Desktop Kubernetes):**
     ```powershell
     kubectl port-forward -n food-ordering svc/frontend 8081:80
     ```
     Then open `http://localhost:8081`.
   * **NodePort (when node IP is directly reachable):** `http://localhost:30080`
   * **Minikube NodePort:** `minikube service frontend -n food-ordering`

## 5. Prometheus & Monitoring Deployment (No Helm Required)

Spring Boot Actuator and Micrometer Prometheus metrics (including HTTP latency histogram buckets via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`) are enabled in [backend/src/main/resources/application.properties](backend/src/main/resources/application.properties) and exposed at `/actuator/prometheus`.

[prometheus/prometheus.yml](prometheus/prometheus.yml) scrapes the backend Kubernetes Service DNS target `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` every `15s` and loads [prometheus/alert-rules.yml](prometheus/alert-rules.yml).

### Deploy Prometheus, kube-state-metrics, and Grafana to Kubernetes

All monitoring manifests are ready in `monitoring/k8s/` (no Helm needed):

```powershell
kubectl apply -f monitoring/k8s/
kubectl get pods,svc -n monitoring
```

* **Prometheus UI:**
  ```powershell
  kubectl port-forward -n monitoring svc/prometheus 9090:9090
  ```
  Open `http://localhost:9090` (or `http://localhost:30090` if NodePort is exposed), check **Status → Targets** (`food-ordering-spring` and `kube-state-metrics` must show `UP`), and check **Alerts** (`HighBackendP95Latency`).

## 6. Grafana Dashboard Setup

`monitoring/k8s/04-grafana-provisioning.yaml` automatically provisions the **Prometheus** data source (`http://prometheus.monitoring.svc.cluster.local:9090`) and the **Food Ordering Application Performance** dashboard. Credentials are stored in the Kubernetes `Secret` `grafana-secret` ([monitoring/k8s/05-grafana-deployment.yaml](monitoring/k8s/05-grafana-deployment.yaml)).

* **Grafana UI:**
  ```powershell
  kubectl port-forward -n monitoring svc/grafana 3000:3000
  ```
  Open `http://localhost:3000` (or `http://localhost:30300` if NodePort is exposed).
* **Default Secret Credentials:** `admin` / `change-me` *(update `grafana-secret` before production use)*

If you prefer manual dashboard import:
1. Open **Connections → Data sources → Add data source → Prometheus** (`http://prometheus.monitoring.svc.cluster.local:9090`).
2. Go to **Dashboards → New → Import → Upload dashboard JSON file**.
3. Select [monitoring/food-ordering-dashboard.json](monitoring/food-ordering-dashboard.json), select your Prometheus data source, and click **Import**.

The **Food Ordering Application Performance** dashboard contains:
1. **HTTP Request Rate** (`reqps`)
2. **95th Percentile Response Latency** (`s`)
3. **HTTP 5xx Error Rate** (`reqps`)
4. **Backend Pod Readiness** (count of ready backend Pods via `kube-state-metrics`)

## 7. PromQL Queries

* **HTTP Request Rate** (requests/sec over 5m window):
  ```promql
  sum(rate(http_server_requests_seconds_count[5m]))
  ```
* **95th Percentile HTTP Response Latency** (seconds):
  ```promql
  histogram_quantile(
    0.95,
    sum by (le) (
      rate(http_server_requests_seconds_bucket[5m])
    )
  )
  ```
* **HTTP 5xx Error Rate** (5xx responses/sec; dashboard uses `or vector(0)` so zero-error periods display `0`):
  ```promql
  sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
  ```
* **Backend Pod Readiness** (requires `kube-state-metrics`):
  ```promql
  sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend.*", condition="true"})
  ```

## 8. Alert Configuration

The Prometheus alert rule `HighBackendP95Latency` is defined in [prometheus/alert-rules.yml](prometheus/alert-rules.yml):

* **Condition:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m]))) > 1`
* **Minimum traffic guard:** `and sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m])) > 0.05` (prevents `NaN`/false alerts when no traffic is arriving)
* **Duration:** `for: 2m`
* **Severity:** `warning`

For Grafana-managed alerting, configure an alert rule with `1m` evaluation interval, `2m` pending period, the same P95 latency query above threshold `1` (`Reduce: Last`), a minimum-traffic expression (`> 0.05`), and `No Data` handling set to `OK`.

## 9. Application Testing & MySQL Persistence Commands

[`MenuController`](backend/src/main/java/edu/lab/food/MenuController.java) initializes `menu_items` and `orders` tables in MySQL (`food` database) via `JdbcTemplate`, seeds the 3 menu items on startup, persists placed orders, and validates invalid payloads (`400 Bad Request`).

```bash
# 1. Fetch menu from MySQL (through Nginx / frontend)
curl -i http://localhost:8081/api/menu

# 2. Place an order persisted to MySQL
curl -i -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# 3. Verify persisted orders (survives backend Pod restarts)
curl -i http://localhost:8081/api/orders

# 4. Verify invalid payload returns HTTP 400
curl -i -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{}'

# 5. Check backend health and Prometheus metrics
curl -i http://localhost:8081/api/health
curl -i http://localhost:8081/actuator/prometheus | grep http_server_requests_seconds
```

## 10. Troubleshooting

* **Maven build fails with HTTP `429 Too Many Requests`:** Ensure `backend/settings.xml` is present and `-s settings.xml` is passed to `mvn` (already configured in `backend/Dockerfile`).
* **Backend Pod fails to connect to MySQL (`Public Key Retrieval is not allowed`):** Ensure `SPRING_DATASOURCE_URL` includes `allowPublicKeyRetrieval=true&useSSL=false` (already configured in `k8s/01-configmap.yaml` and `docker-compose.yml`).
* **MySQL PVC remains `Pending`:** Check your cluster's default StorageClass (`kubectl get sc`). On Minikube, ensure `storage-provisioner` addon is enabled (`minikube addons enable storage-provisioner`).
* **`http_server_requests_seconds_*` metrics missing in `/actuator/prometheus`:** Micrometer registers HTTP server request metrics after at least one HTTP request hits `/api/menu` or `/api/orders`.
* **`Backend Pod Readiness` panel shows `No data`:** Install `kube-state-metrics` (included automatically in `monitoring/k8s/`).

## 11. Automation Scripts

* **Deploy (`scripts/deploy.ps1`):** Builds backend (`1.0.2`) and frontend (`1.0.0`) Docker images, optionally tags/pushes to Docker Hub (`-RegistryUser <user> -Push`), applies `k8s/` manifests (and `monitoring/k8s/` with `-IncludeMonitoring`), waits for rollouts, and prints cluster status/troubleshooting events.
  ```powershell
  .\scripts\deploy.ps1 -IncludeMonitoring
  # Or build, push to Docker Hub, and deploy:
  .\scripts\deploy.ps1 -RegistryUser <your-dockerhub-username> -Push -IncludeMonitoring
  ```
* **Verify (`scripts/verify.ps1`):** Validates tool availability, `docker compose config`, YAML syntax across `k8s/`, `monitoring/k8s/`, `prometheus/`, and `docker-compose.yml`, Grafana dashboard JSON syntax, Kubernetes cluster state, MySQL order persistence, invalid payload `400` handling, Prometheus targets/rules, and Grafana health.
  ```powershell
  .\scripts\verify.ps1
  ```

## 12. Screenshots Checklist

Before final Moodle & PR submission, capture and save screenshots for:
1. `docker compose ps` and `GET /api/menu` + `POST /api/orders` working in browser/curl.
2. `kubectl get pods,svc,pvc,ingress -n food-ordering` showing all Pods `Running`/`Ready` and `mysql-pvc` `Bound`.
3. Application UI accessible via `kubectl port-forward` / NodePort (`30080`) with menu loaded and demo order placed.
4. `GET /actuator/prometheus` output showing `http_server_requests_seconds_*` metrics.
5. Prometheus **Status → Targets** showing `food-ordering-spring` and `kube-state-metrics` as `UP`.
6. PromQL query outputs in Prometheus UI (request rate, P95 latency, 5xx error rate).
7. Grafana **Food Ordering Application Performance** dashboard showing all 4 panels with data.
8. Alert rule (`HighBackendP95Latency`) configuration and evaluation status.

## 13. GitHub Repository & Pull Request

* **Forked Repository (`origin`):** `https://github.com/PrakharTiwari488/SSED-ESE-Set-B` (branch: `master`)
* **Instructor Upstream Repository (`upstream`):** `https://github.com/atindeRR/SSED-ESE-Set-B` (branch: `master`)
* **Create Pull Request:** `https://github.com/atindeRR/SSED-ESE-Set-B/compare/master...PrakharTiwari488:SSED-ESE-Set-B:master`

Include in the Pull Request description:
* Name & University Roll Number
* Deployment method & application URL
* Summary of Q1 and Q2 tasks completed and verification evidence
