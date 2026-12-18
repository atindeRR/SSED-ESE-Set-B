# SSED (AI316B) — Set B Submission: Online Food Ordering System

| Field | Details |
|---|---|
| **Name** | Anand Kumar Gupta |
| **Roll Number** | `202401100400033` |
| **Forked Repository** | https://github.com/anandkgupta-dev/SSED-ESE-Set-B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Backend Docker Image** | [`anand2devops/food-ordering-backend:1.0.0`](https://hub.docker.com/r/anand2devops/food-ordering-backend) |
| **Frontend Docker Image** | [`anand2devops/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/anand2devops/food-ordering-frontend) |
| **Kubernetes Cluster** | Kind (`kind-ssed-cluster`, Kubernetes `v1.37.0`) |
| **Application URL (Port-Forward / NodePort)** | `http://127.0.0.1:18080` (via `kubectl port-forward -n food-ordering svc/frontend 18080:80`) / NodePort `30180` |
| **Prometheus URL** | `http://127.0.0.1:19090` (via `kubectl port-forward -n monitoring svc/prometheus 19090:9090`) / NodePort `30090` |
| **Grafana URL** | `http://127.0.0.1:13000` (via `kubectl port-forward -n monitoring svc/grafana 13000:3000`) / NodePort `30300` (`admin` / `admin`) |

---

## Solution Overview & Deliverables

### Repository Structure

- `backend/Dockerfile` — Multi-stage Maven (`maven:3.9.9-eclipse-temurin-17-alpine`) + JRE (`eclipse-temurin:17-jre-alpine`) build for the Spring Boot 3.3.5 API.
- `backend/src/main/java/edu/lab/food/MenuController.java` — Initializes MySQL `menu_items` and `orders` tables on startup, serves `/api/menu` (with optional `delayMs` parameter for controlled latency testing), persists orders at `POST /api/orders`, exposes `/health` and `/api/simulate-error`.
- `backend/src/main/resources/application.properties` — Configures `APP_PORT`, MySQL `SPRING_DATASOURCE_*` environment variables, `/health` & `/actuator/prometheus` endpoints, and Micrometer HTTP histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).
- `frontend/Dockerfile` — Multi-stage Node 22 (`node:22-alpine`) Angular 18 production build + Nginx (`nginx:1.27-alpine`) runtime.
- `frontend/nginx.conf` — Serves Angular SPA and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
- `docker-compose.yml` — Local multi-container stack (`mysql`, `backend`, `frontend`).
- `k8s/` — Kubernetes manifests for `food-ordering` namespace:
  - `00-namespace.yaml`: Namespace `food-ordering`
  - `01-configmap.yaml`: ConfigMap `food-config` (`DB_HOST`, `DB_PORT`, `DB_NAME`, `APP_PORT`, `SPRING_DATASOURCE_URL` using Kubernetes DNS `mysql.food-ordering.svc.cluster.local`)
  - `02-secret.yaml`: Secret `mysql-secret` for MySQL and Spring datasource credentials
  - `03-database-pvc.yaml`: `PersistentVolumeClaim` `mysql-pvc` (`1Gi`, `ReadWriteOnce`, `storageClassName: standard`)
  - `04-database.yaml`: MySQL 8.0 Deployment (with volume mount `/var/lib/mysql` and `mysqladmin ping` probes) + ClusterIP Service `mysql`
  - `05-backend.yaml`: Backend Deployment (CPU/memory requests & limits, `/health` liveness & readiness probes, Prometheus scrape annotations) + ClusterIP Service `backend`
  - `06-frontend.yaml`: Frontend Deployment (CPU/memory requests & limits, `/` probes) + NodePort Service `frontend` (`80:30180`)
  - `07-ingress.yaml`: Standard `networking.k8s.io/v1` Ingress routing `/api`, `/actuator`, `/health` to `backend:8080` and `/` to `frontend:80`
- `prometheus/prometheus.yml` — Prometheus configuration scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`food-ordering-spring`) and `kube-state-metrics.monitoring.svc.cluster.local:8080`.
- `k8s/monitoring/` — Kubernetes manifests for `monitoring` namespace (`00-monitoring-namespace.yaml`, `01-kube-state-metrics.yaml`, `02-prometheus.yaml`, `03-grafana.yaml`, `04-grafana-dashboards-cm.yaml`, `05-grafana-alerting-cm.yaml`).
- `grafana/food-ordering-dashboard.json` — Exported Grafana dashboard JSON (**Food Ordering Application Performance**).
- `grafana/alerting-rules.yaml` — Provisioned Grafana Unified Alerting rule (**High Backend P95 Latency (> 1s)**).
- `screenshots/` — Verification screenshots for Q1 and Q2.

---

## Q1 — Build, Push, Deploy & Verify

### 1. Build and Push Multi-Stage Docker Images

```bash
docker build -t anand2devops/food-ordering-backend:1.0.0 -t anand2devops/food-ordering-backend:latest ./backend
docker build -t anand2devops/food-ordering-frontend:1.0.0 -t anand2devops/food-ordering-frontend:latest ./frontend

docker push anand2devops/food-ordering-backend:1.0.0
docker push anand2devops/food-ordering-backend:latest
docker push anand2devops/food-ordering-frontend:1.0.0
docker push anand2devops/food-ordering-frontend:latest
```

### 2. Deploy to Kubernetes (`food-ordering` Namespace)

```bash
kubectl apply -f k8s/
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
kubectl get pods,svc,pvc,ingress -n food-ordering
```

**Observed Output:**
```text
NAME                            READY   STATUS    RESTARTS      AGE
pod/backend-5f7df4f5d7-s44fx    1/1     Running   6 (12m ago)   21m
pod/frontend-655b47656d-csn9v   1/1     Running   0             21m
pod/mysql-95564657c-b26nx       1/1     Running   0             21m

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.1.242     <none>        8080/TCP       21m
service/frontend   NodePort    10.96.171.110   <none>        80:30180/TCP   21m
service/mysql      ClusterIP   10.96.34.107    <none>        3306/TCP       21m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-2c80d99e-1c54-4464-8448-d12b1259e707   1Gi        RWO            standard       <unset>                 21m

NAME                                     CLASS    HOSTS   ADDRESS   PORTS   AGE
ingress.networking.k8s.io/food-ingress   <none>   *                 80      21m
```

### 3. Access Application & Verify Menu / Order Endpoints

```bash
kubectl port-forward -n food-ordering svc/frontend 18080:80
```

```bash
curl http://127.0.0.1:18080/api/menu
# [{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]

curl -X POST http://127.0.0.1:18080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
# {"orderId":"FOOD-1797583373106","items":[{"id":1,"name":"Margherita Pizza","price":249}],"message":"Demo order received"}

curl http://127.0.0.1:18080/health
# {"status":"ok"}
```

![Campus Eats Frontend and Demo Order Confirmation](screenshots/01-frontend-order.png)

---

## Q2 — Prometheus Monitoring, Grafana Dashboard & Latency Alerting

### 1. Deploy Monitoring Stack (`monitoring` Namespace)

```bash
kubectl apply -f k8s/monitoring/
kubectl get pods,svc -n monitoring
```

**Observed Output:**
```text
NAME                                      READY   STATUS    RESTARTS   AGE
pod/grafana-59cc6f797f-4glkl              1/1     Running   0          6m59s
pod/kube-state-metrics-5dbbbbf649-tpk2s   1/1     Running   0          17m
pod/prometheus-859f5d79b5-kccz4           1/1     Running   0          7m

NAME                         TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
service/grafana              NodePort    10.96.74.111    <none>        3000:30300/TCP   17m
service/kube-state-metrics   ClusterIP   10.96.242.167   <none>        8080/TCP         17m
service/prometheus           NodePort    10.96.157.58    <none>        9090:30090/TCP   17m
```

### 2. Prometheus Scrape Target & Actuator Metrics

Port-forward Prometheus and Grafana:
```bash
kubectl port-forward -n monitoring svc/prometheus 19090:9090
kubectl port-forward -n monitoring svc/grafana 13000:3000
```

Prometheus scrapes `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`food-ordering-spring`) and `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`, both reporting `UP`.

![Prometheus Targets UP](screenshots/02-prometheus-targets.png)

### 3. PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Calculates total requests per second handled by the Spring Boot backend across all endpoints and status codes over a 5-minute rate window (observed: `0.635 req/s` during load test).
   ![PromQL Request Rate](screenshots/03-promql-request-rate.png)

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates Micrometer HTTP latency histogram buckets across labels and computes the 95th percentile response duration in seconds (observed: `1.758 s` during controlled latency test).
   ![PromQL P95 Latency](screenshots/04-promql-p95-latency.png)

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures server error responses per second (`500`–`599`), returning `0` normally and spiking when `/api/simulate-error` is invoked.
   ![PromQL 5xx Rate](screenshots/05-promql-5xx-rate.png)

### 4. Grafana Dashboard (**Food Ordering Application Performance**)

Provisioned via `grafana/food-ordering-dashboard.json` with 4 panels:
1. **HTTP Request Rate Over Time** (`sum(rate(http_server_requests_seconds_count[5m]))`)
2. **95th Percentile HTTP Response Latency** (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`)
3. **HTTP 5xx Response Rate** (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`)
4. **Backend Pod Readiness** (`sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})`)

![Grafana Dashboard](screenshots/06-grafana-dashboard.png)

### 5. Grafana Alert Rule (**High Backend P95 Latency (> 1s)**)

Configured in `grafana/alerting-rules.yaml`:
- **Evaluation interval:** `1m`, **Pending duration (`for`):** `2m`
- **Threshold & minimum-traffic condition:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - `E` (Math condition): `$C > 1 && $D > 0.05`
  - Requiring request rate `> 0.05 req/s` (`> 15` requests per 5 minutes) prevents false alerts when there is no traffic or only a single stray request.
- **Controlled Demonstration:** Sending sustained requests to `/api/menu?delayMs=1600` for >2 minutes pushed P95 latency to `~1.76 s` and transitioned the alert rule from `Normal` -> `Pending` (`08:49:30Z`) -> `Firing` (`08:51:30Z`).

![Grafana Alert Firing](screenshots/07-grafana-alert-firing.png)

---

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
