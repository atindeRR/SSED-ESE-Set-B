# SET B — ESE Question Paper SSED (AI316B)

## Task: Deployment of Fullstack Applications in Kubernetes

> **Submitted by: ANUSHKA GAUR** — Roll No. **202401100400043** — Branch **AIML A** — Year **3rd Year**
>
> GitHub: [ANUSHKA23112368](https://github.com/ANUSHKA23112368) · Fork: [SSED-ESE-Set-B](https://github.com/ANUSHKA23112368/SSED-ESE-Set-B) · Pull Request: [#5](https://github.com/atindeRR/SSED-ESE-Set-B/pull/5) · Docker Hub: [anushka2311](https://hub.docker.com/u/anushka2311) · Screenshots: [submission-evidence](https://github.com/ANUSHKA23112368/SSED-ESE-Set-B/tree/ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR/submission-evidence)

| Particular | Details |
|---|---|
| Task | Deployment and Monitoring of an Online Food Ordering System |
| Questions | 2 |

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
- `kubectl get pvc -n food-ordering` shows the database PVC Bound.
- The frontend is accessible through the configured URL or port-forward.
- The menu loads and a demo order request returns a successful response.

### Q1 Deliverables

- Angular and Spring Boot Dockerfiles.
- Docker image names and registry links.
- Namespace, Deployment, Service, ConfigMap, Secret, PVC, and Ingress/NodePort manifests.
- Screenshots or command output showing successful deployment.
- Application URL and test evidence for menu retrieval and demo order submission.

**Expected Outcome:** The Online Food Ordering frontend, backend, and MySQL database are containerized and deployed on Kubernetes, with working service connectivity, configuration, health probes, and persistent database storage.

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
5. Execute and explain these PromQL queries. The metric names below are standard Micrometer HTTP server metric names.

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
4. Backend Pod availability or readiness.

For each panel, provide a meaningful title, correct query, and suitable visualization.

### Part C — Alerting (10 Marks)

Create one Grafana alert rule:

- Alert condition: 95th percentile HTTP response latency exceeds 1 second for 2 consecutive minutes.
- Use a minimum-traffic condition or explain how you avoid false alerts when there are no requests.
- Configure an alert evaluation interval and a meaningful rule name.
- Demonstrate the alert rule using a controlled test condition.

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

---

# Solution Submission

| Particular | Details |
|---|---|
| Student Name | ANUSHKA GAUR |
| Program / Section | AIML A |
| Year | 3rd Year |
| University Roll Number | 202401100400043 |
| Subject | SSED (AI316B) — ESE Set B |
| Repository owned by | ANUSHKA23112368 (ANUSHKA GAUR) |
| GitHub Profile | https://github.com/ANUSHKA23112368 |
| Forked Repository | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B |
| Working Branch | `ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR` |
| Pull Request | https://github.com/atindeRR/SSED-ESE-Set-B/pull/5 |
| PR Title | ANUSHKA GAUR-AIML A -202401100400043-ESE-PR |
| Docker Hub Profile | https://hub.docker.com/u/anushka2311 |
| Backend Image (Docker Hub) | https://hub.docker.com/r/anushka2311/food-api |
| Frontend Image (Docker Hub) | https://hub.docker.com/r/anushka2311/food-ui |
| Submission Document (Word) | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B/blob/ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR/ANUSHKA-GAUR-202401100400043-SSED-ESE-Set-B-Submission.docx |
| Screenshots Folder | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B/tree/ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR/submission-evidence |

### All Links

| Item | Link |
|---|---|
| GitHub Profile | https://github.com/ANUSHKA23112368 |
| Forked Repository | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B |
| Working Branch | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B/tree/ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR |
| Pull Request | https://github.com/atindeRR/SSED-ESE-Set-B/pull/5 |
| Docker Hub Profile | https://hub.docker.com/u/anushka2311 |
| Backend Image | https://hub.docker.com/r/anushka2311/food-api |
| Frontend Image | https://hub.docker.com/r/anushka2311/food-ui |
| Submission Document (Word) | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B/blob/ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR/ANUSHKA-GAUR-202401100400043-SSED-ESE-Set-B-Submission.docx |
| Screenshots Folder | https://github.com/ANUSHKA23112368/SSED-ESE-Set-B/tree/ANUSHKA-GAUR-AIML-A-202401100400043-ESE-PR/submission-evidence |
| Application URLs | http://localhost:30080 (frontend), http://localhost:8081/api/menu (backend via port-forward), http://localhost:30090 (Prometheus), http://localhost:30030 (Grafana) |

## Architecture

```
User -> Frontend Service (NodePort 30080 / Ingress food-ordering.local)
          -> Frontend Pod (Nginx + Angular build)
               -> /api/* proxy -> Backend Service (ClusterIP backend:8080)
                                   -> Backend Pod (Spring Boot)
                                        -> MySQL Service (ClusterIP mysql:3306)
                                             -> MySQL Pod + PVC mysql-data (1Gi)
Prometheus (30090) scrapes backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
Grafana (30030) uses Prometheus as data source for dashboard and alert rule
```

All resources are in Namespace `food-ordering`.

## Q1 — Containerization and Kubernetes Deployment

### Docker images (multi-stage)

| Image | Dockerfile | Build stage | Runtime stage |
|---|---|---|---|
| `anushka2311/food-api:1.0.1` | `backend/Dockerfile` | `maven:3.9-eclipse-temurin-17` | `eclipse-temurin:17-jre` |
| `anushka2311/food-ui:1.0.0` | `frontend/Dockerfile` | `node:20-alpine` | `nginx:1.27-alpine` |

Registry link: https://hub.docker.com/u/anushka2311

Both images are pushed to Docker Hub:

- `anushka2311/food-api:1.0.1` — digest `sha256:8c58f90689289a392c73486d18d50211889892558a96d29f25ddaa6b5587ff96`
- `anushka2311/food-ui:1.0.0` — digest `sha256:5d8c26be9eb664609505e5db99e12f4c3a1d4377c5dbdbcc3ed1f9b64e65588d`

> Note: run `docker login` with your Docker Hub account before `docker push`. The images were also loaded into a local Kind cluster and tested there.

### Build and push commands

```bash
cd backend
docker build -t anushka2311/food-api:1.0.1 .
cd ../frontend
docker build -t anushka2311/food-ui:1.0.0 .

docker login
docker push anushka2311/food-api:1.0.1
docker push anushka2311/food-ui:1.0.0
```

MySQL connection is configured with environment variables: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`. The URL uses the Kubernetes Service DNS name `mysql.food-ordering.svc.cluster.local`.

### Deploy to Kubernetes

Manifests are in `k8s/`:

| File | Contents |
|---|---|
| `00-namespace.yaml` | Namespace `food-ordering` |
| `01-configmap.yaml` | ConfigMap `food-config` (DB_HOST, DB_PORT, DB_NAME, APP_PORT) |
| `02-secret.yaml` | Secret `mysql-secret` (MySQL credentials) |
| `03-database-pvc.yaml` | PVC `mysql-data` (1Gi, default StorageClass) |
| `04-database.yaml` | MySQL Deployment + ClusterIP Service `mysql` |
| `05-backend.yaml` | Backend Deployment (2 replicas, CPU/memory requests+limits, `/health` liveness+readiness probes) + ClusterIP Service `backend` |
| `06-frontend.yaml` | Frontend Deployment (2 replicas, resources, probes) + NodePort Service `frontend` (30080) |
| `07-ingress.yaml` | Ingress `food-ordering.local` -> `frontend:80` |
| `08-prometheus.yaml` | Prometheus ConfigMap, Deployment and NodePort Service (30090) |
| `09-grafana.yaml` | Grafana provisioning ConfigMaps (datasource, dashboard, alert rule), Deployment and NodePort Service (30030) |

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml -f k8s/05-backend.yaml -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
kubectl apply -f k8s/08-prometheus.yaml -f k8s/09-grafana.yaml
```

For a local Kind cluster, load the images instead of pulling them:

```bash
kind load docker-image anushka2311/food-api:1.0.1 anushka2311/food-ui:1.0.0 --name food-ordering
```

### Application URLs

- Frontend (NodePort): http://localhost:30080
- Frontend via port-forward: `kubectl port-forward -n food-ordering svc/frontend 8080:80` -> http://localhost:8080
- Backend API (port-forward): `kubectl port-forward -n food-ordering svc/backend 8081:8080` -> http://localhost:8081/api/menu
- Ingress: http://food-ordering.local (map `127.0.0.1 food-ordering.local` in hosts file)
- Prometheus: http://localhost:30090
- Grafana: http://localhost:30030 (admin / admin123)

### Verification

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering

curl http://localhost:30080/api/menu
curl -X POST http://localhost:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://localhost:8081/health
```

## Q2 — Monitoring, Dashboarding and Alerting

### Application metrics

`backend/pom.xml` includes `spring-boot-starter-actuator` and `micrometer-registry-prometheus`. `application.properties` exposes the `health`, `info` and `prometheus` endpoints, and sets `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so the backend publishes `http_server_requests_seconds_bucket` histogram buckets. The buckets are required for `histogram_quantile` (P95 latency dashboard panel and alert rule). Metrics are available at `/actuator/prometheus`.

```bash
curl http://localhost:30080/actuator/prometheus
```

### Prometheus

`prometheus/prometheus.yml` (also embedded in `k8s/08-prometheus.yaml` ConfigMap) contains three scrape jobs:

- `food-ordering-spring`: scrapes the backend Service at `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 10s.
- `food-ordering-spring-pods`: uses DNS service discovery on the `backend-headless` headless Service to scrape each backend pod (`/actuator/prometheus`, port 8080). This gives per-pod `up` metrics for the pod availability panel.
- `prometheus`: scrapes Prometheus itself at `localhost:9090/metrics`.

Check the target status at http://localhost:30090/targets (all targets must be `UP`).

### PromQL queries

1. HTTP request rate:
   ```promql
   sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m]))
   ```
   Shows the total HTTP requests per second handled by the backend over the last 5 minutes.
2. 95th percentile response latency:
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m])))
   ```
   Shows the response time in seconds below which 95% of requests complete.
3. HTTP 5xx response rate:
   ```promql
   sum(rate(http_server_requests_seconds_count{job="food-ordering-spring",status=~"5.."}[5m]))
   ```
   Shows the rate of server errors (5xx) per second.

### Grafana dashboard

The dashboard export is `grafana/dashboard.json` and is provisioned by `k8s/09-grafana.yaml`. Dashboard name: **Food Ordering Application Performance**. Panels:

1. HTTP Request Rate (timeseries) — Query 1.
2. 95th Percentile HTTP Response Latency (timeseries, 1s threshold line) — Query 2 (uses `http_server_requests_seconds_bucket`, enabled by the percentile-histogram setting).
3. HTTP 5xx Response Rate (timeseries) — Query 3 with `or on() vector(0)` so the panel renders 0 when no 5xx errors occurred.
4. Backend Pod Availability (stat) — `sum(up{job="food-ordering-spring-pods"})`: number of backend pod scrape targets that are UP, discovered through the `backend-headless` Service. Pod availability comes from per-pod Prometheus scrape health.
5. Backend Scrape Targets UP (stat) — `sum(up{job="food-ordering-spring"})` (the backend Service scrape target).

Dashboard URL: http://localhost:30030/d/food-ordering-perf

### Alert rule

Provisioned from `grafana/alert-rule-latency.yaml` (folder **Food Ordering Alerts**, evaluation interval 1 minute):

- Rule: **Food Ordering API P95 Latency Above 1s**
- Condition: P95 latency from Query 2 is greater than 1 second for 2 consecutive minutes.
- False-alert protection: the expression only returns a latency value when the request rate is above 0.01 req/sec; otherwise it returns 0. Idle periods do not trigger the alert.
- Evaluate the alert rule in Grafana at http://localhost:30030/alerting/list.

For a controlled test, generate traffic while adding delay, or lower the threshold temporarily; the rule moves to Firing after 2 minutes above 1s.

### Reproduce monitoring

```bash
kubectl apply -f k8s/08-prometheus.yaml
kubectl apply -f k8s/09-grafana.yaml
kubectl get pods -n food-ordering
# open Prometheus targets: http://localhost:30090/targets
# open Grafana dashboard: http://localhost:30030/d/food-ordering-perf
# open Grafana alerts:    http://localhost:30030/alerting/list
```

## Verification Evidence (Local Kind Cluster)

Tested on 18 December 2026 with Kind v0.25.0 (Kubernetes v1.31.2) and Docker Desktop.

- `kubectl get pods -n food-ordering`: backend (2/2), frontend (2/2), mysql (1/1), prometheus (1/1), grafana (1/1) all `Running` and `Ready`.
- `kubectl get pvc -n food-ordering`: `mysql-data` status `Bound`, StorageClass `standard`, 1Gi.
- Services: `backend` ClusterIP 8080, `mysql` ClusterIP 3306, `frontend` NodePort 80:30080, `prometheus` NodePort 9090:30090, `grafana` NodePort 3000:30030.
- Frontend returned HTTP 200 and the menu loaded through the frontend proxy: `[{"price":249,"name":"Margherita Pizza","id":1},{"price":129,"name":"Veg Burger","id":2},{"price":199,"name":"Pasta Alfredo","id":3}]`.
- Demo order through the frontend proxy returned `{"message":"Demo order received","orderId":"FOOD-...","items":[...]}`.
- `/actuator/prometheus` exposes `http_server_requests_seconds` metrics and histogram buckets (`http_server_requests_seconds_bucket`), so the P95 query returns data (for example `0.0688` seconds at low load).
- Prometheus targets: `food-ordering-spring` (`backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) health `up`; `food-ordering-spring-pods` (2/2 backend pods via `backend-headless`) health `up`; `prometheus` health `up`.
- Grafana dashboard `Food Ordering Application Performance` provisioned with 5 panels, all populated (request rate, P95 latency, 5xx rate = 0, backend pods available = 2, backend scrape target UP = 1); alert rule `Food Ordering API P95 Latency Above 1s` provisioned, evaluation value below 1s, state Normal (inactive) with no errors.


