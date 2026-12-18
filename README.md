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

# Solution Guide — How to Reproduce This Submission

This repository contains the completed solution for both questions:

| Area | Files |
|---|---|
| Frontend Dockerfile (multi-stage) | `frontend/Dockerfile` |
| Backend Dockerfile (multi-stage) | `backend/Dockerfile` |
| Local full-stack + monitoring run | `docker-compose.yml`, `prometheus/prometheus.yml` |
| Kubernetes manifests | `k8s/00-namespace.yaml` … `k8s/08-monitoring.yaml` |
| MySQL schema (menu + orders tables) | `backend/src/main/resources/schema.sql` |
| Backend API (DB-backed menu/orders, `/health`) | `backend/src/main/java/edu/lab/food/` |
| Prometheus scrape config (Kubernetes) | `prometheus/prometheus-k8s.yml`, embedded in `k8s/08-monitoring.yaml` |
| Grafana provisioning (datasource, dashboard, alert) | `grafana/provisioning/`, `grafana/dashboards/` |
| Grafana dashboard export | `grafana/dashboards/food-ordering-performance.json` |

## 0. Prerequisites

- Docker Desktop (running) and a Docker Hub account.
- A Kubernetes cluster: Minikube (`minikube start`) or Kind.
- `kubectl`, Maven/JDK 17 and Node 20 are only needed for local builds outside Docker (optional).

Set your Docker Hub username once (images in this repo use `radhey777`):

```bash
# PowerShell
$env:DOCKER_USER = "radhey777"
```

## 1. Q1 Part A — Build and push the images

Images have been built and pushed to Docker Hub:
- `radhey777/food-backend:1.0.0` (digest: sha256:15c795bd173c03ebaff4f40abde51187974cf7e1a3cf8c7630a0ecff57ea0940)
- `radhey777/food-frontend:1.0.0` (digest: sha256:f43e61477148fe8d17eec34d0f087906cb033083f05884a9cadc5d568659694e)

To rebuild from source:

```bash
docker login

docker build -t radhey777/food-backend:1.0.0 ./backend
docker build -t radhey777/food-frontend:1.0.0 ./frontend

docker push radhey777/food-backend:1.0.0
docker push radhey777/food-frontend:1.0.0
```

Both Dockerfiles are multi-stage: the backend builds a Maven fat jar and copies only the JRE
runtime image; the frontend builds the Angular production bundle with Node and copies only
nginx with `dist/food-ui/browser`. MySQL connection settings reach the backend only through
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`
environment variables (see `application.properties` defaults).

For Minikube, load the images directly instead of pushing (optional):

```bash
minikube image load $DOCKER_USER/food-backend:1.0.0
minikube image load $DOCKER_USER/food-frontend:1.0.0
```

## 2. Q1 Part B — Deploy on Kubernetes

Apply the manifests in order:

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

Or apply everything at once: `kubectl apply -f k8s/ -l app.kubernetes.io/part-of=food-ordering`.

What each manifest provides:

| Manifest | Provides |
|---|---|
| `00-namespace.yaml` | Namespace `food-ordering` |
| `01-configmap.yaml` | Non-sensitive config: DB host/port/name, app port, JDBC URL using Service DNS `mysql.food-ordering.svc.cluster.local` |
| `02-secret.yaml` | MySQL credentials (`stringData`, change before real use) |
| `03-database-pvc.yaml` | `mysql-data` PVC (2Gi, ReadWriteOnce, default StorageClass) |
| `04-database.yaml` | MySQL Deployment + ClusterIP Service `mysql` on 3306, data persisted on the PVC |
| `05-backend.yaml` | Backend Deployment + ClusterIP Service `backend` on 8080, env from ConfigMap/Secret, requests/limits, startup/liveness/readiness probes on `/health` |
| `06-frontend.yaml` | Frontend Deployment + Service (NodePort 30080) |
| `07-ingress.yaml` | Ingress host `food-ordering.local` routing `/`, `/api`, `/actuator`, `/health` |
| `08-monitoring.yaml` | Q2 stack: Prometheus (NodePort 30900) + Grafana (NodePort 30300) with provisioned datasource, dashboard and alert rule |

### Verify the deployment

```bash
kubectl get pods -n food-ordering
kubectl get svc  -n food-ordering
kubectl get pvc  -n food-ordering
kubectl get ingress -n food-ordering
kubectl logs deploy/backend -n food-ordering
```

Expected: all Pods `Running` and `1/1 Ready`, PVC `mysql-data` `Bound`, Services `frontend`,
`backend`, `mysql` present.

### Access the application

NodePort (works on any cluster):

```bash
kubectl get nodes -o wide          # note the node IP
# Minikube shortcut:
minikube service frontend -n food-ordering --url
# http://<node-ip>:30080
```

Ingress (requires an ingress controller):

```bash
minikube addons enable ingress
kubectl apply -f k8s/07-ingress.yaml
echo "$(minikube ip) food-ordering.local" | sudo tee -a /etc/hosts
# Windows: add "<minikube-ip> food-ordering.local" to C:\Windows\System32\drivers\etc\hosts
# http://food-ordering.local
```

Port-forward fallback:

```bash
kubectl port-forward svc/frontend -n food-ordering 8081:80
# http://localhost:8081
```

### Functional tests (menu retrieval and demo order)

```bash
# Through the frontend proxy / ingress
curl http://food-ordering.local/api/menu
curl -X POST http://food-ordering.local/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Directly against the backend
kubectl run curl-test --rm -it --image=curlimages/curl:8.10.1 --restart=Never -- \
  curl -s http://backend.food-ordering.svc.cluster.local:8080/api/menu
kubectl port-forward svc/backend -n food-ordering 8080:8080
curl http://localhost:18080/health
```

> Note: in the local compose stack the backend host port is `18080` (remapped to avoid
> conflict with other running containers). In Kubernetes use port `8080` directly.

Expected menu response: three items (Margherita Pizza, Veg Burger, Pasta Alfredo) served from
MySQL (`schema.sql` seeds the `menu` table and creates the `orders` table; every POST
`/api/orders` inserts a row, so restarting the MySQL Pod proves PVC persistence).

## 3. Q2 Part A — Metrics and Prometheus

1. Actuator + Micrometer Prometheus registry are enabled in `backend/pom.xml`;
   `application.properties` exposes `health,info,prometheus` endpoints and enables
   health probes and metric export.
2. Verify the metrics endpoint:

```bash
kubectl port-forward svc/backend -n food-ordering 8080:8080
curl http://localhost:18080/actuator/prometheus | Select-String http_server_requests
```

3. Deploy Prometheus:

```bash
kubectl apply -f k8s/08-monitoring.yaml
```

Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080` at
`/actuator/prometheus` every 15s (job name `food-ordering-spring`, config in
`prometheus/prometheus-k8s.yml` and embedded in the manifest).

4. Confirm the target is `UP`: open `http://<node-ip>:30900/targets` (or
`kubectl port-forward svc/prometheus -n monitoring 9090:9090`), the job
`food-ordering-spring` must show state `UP`.

### PromQL queries and interpretation

Run these in the Prometheus UI (`/graph`) or Grafana Explore.

**Query 1 — HTTP request rate (overall traffic)**

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

`rate()` computes the per-second increase of the request counter over 5 minutes; `sum()`
aggregates all URI/status/method label combinations into a single requests/second series.
A flat series at zero means no traffic; values above zero mean live traffic.

**Query 2 — 95th percentile HTTP response latency**

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

`http_server_requests_seconds_bucket` is the Micrometer histogram; bucket rates are summed
per `le` (latency bound) so the quantile is computed over all endpoints together, and
`histogram_quantile(0.95, ...)` interpolates the latency under which 95% of requests finish.
This is the customer-experience latency panel and the alert input.

**Query 3 — HTTP 5xx response rate (server errors)**

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Filters the request counter to `status` labels matching `5..` (500–599) and reports failures
per second. Sustained non-zero values indicate backend errors.

Generate traffic for screenshots:

```bash
while ($true) { curl.exe -s http://food-ordering.local/api/menu > $null; Start-Sleep -m 200 }
```

## 4. Q2 Part B — Grafana dashboard

Grafana is deployed by `k8s/08-monitoring.yaml` (NodePort 30300; compose uses port 3000).
Everything is provisioned automatically on first start:

- Datasource: `Prometheus` pointing at `http://prometheus:9090`
  (`grafana/provisioning/datasources/prometheus.yml`).
- Dashboard provider: `grafana/provisioning/dashboards/dashboards.yml`.
- Dashboard export: `grafana/dashboards/food-ordering-performance.json`.

Open Grafana (`http://<node-ip>:30300`, admin/admin) and open the dashboard
**Food Ordering Application Performance**. Panels:

1. **HTTP request rate over time** — `sum(rate(http_server_requests_seconds_count[5m]))`
2. **95th percentile HTTP response latency** — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
3. **HTTP 5xx response rate** — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`
4. **Backend Pod availability / readiness** — `sum(kube_pod_status_ready{namespace="food-ordering", condition="true"})` when kube-state-metrics is installed, with `up{job="food-ordering-spring"}` as an always-available fallback panel.
5. Bonus: **HTTP requests by response status** split by `status`.

The same JSON is exported in `grafana/dashboards/food-ordering-performance.json` and can be
imported into any Grafana via Dashboards → New → Import.

If kube-state-metrics is missing in the cluster, deploy it optionally:

```bash
kubectl apply -f https://github.com/kubernetes/kube-state-metrics/raw/manifests/kube-state-metrics.yaml
```

Otherwise the panel falls back to the Prometheus `up` metric for the backend scrape target,
and the missing exporter is documented here as accepted by the examiner notes.

## 5. Q2 Part C — Alert rule

The alert rule is provisioned from
`grafana/provisioning/alerting/food-latency-alert.yml` (also embedded in
`k8s/08-monitoring.yaml`), so no manual click-through is required. In the Grafana UI it
appears under Alerting → Alert rules as:

- **Rule name:** `Food Ordering p95 HTTP latency above 1s`
- **Folder:** `Food Ordering`
- **Evaluation interval:** group evaluates every 30s
- **Pending period (`for`):** 2 minutes, so it fires only when p95 latency exceeds 1s for
  2 consecutive minutes (i.e. 2 consecutive evaluations above the threshold, then firing).
- **Condition:** query A (p95 latency) → reduce `last` (B) → threshold `> 1` (C).

False-alert avoidance under no traffic: the alert expression is gated with a
minimum-traffic condition — it only evaluates the latency when overall request rate exceeds
0.01 req/s:

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
and on() sum(rate(http_server_requests_seconds_count[5m])) > 0.01
```

Additionally `noDataState: OK`, so an idle application with no samples resolves to OK
instead of alerting.

Controlled demonstration without real latency: stop the load loop and confirm the rule
stays `Normal`; then (simulated) edit the rule threshold from `1` to a small value such as
`0.0001` in the Grafana UI — the rule moves `Pending` and after 2 minutes `Firing`, which is
the screenshot evidence. Restore the threshold afterwards. External email delivery is not
configured, per the question.

## 6. Local verification without Kubernetes (optional)

```bash
cp .env.example .env    # edit credentials
docker compose up -d --build
# Frontend: http://localhost:8081   Backend: http://localhost:18080
# Prometheus: http://localhost:19090 (target backend:8080)
# Grafana:    http://localhost:13000  (provisioned dashboard + alert rule)
docker compose exec mysql mysql -ufood -pchange-me food -e "SELECT * FROM orders;"
```

## 7. Evidence checklist (screenshots to capture for submission)

1. `docker build` / `docker push` output for both images with tags.
2. `kubectl get pods,svc,pvc,ingress -n food-ordering` output.
3. Browser screenshot of the frontend with the loaded menu.
4. `curl` output of `/api/menu`, `POST /api/orders` and `/health`.
5. MySQL `orders` table content before and after deleting the backend Pod (PVC persistence).
6. `/actuator/prometheus` output containing `http_server_requests_seconds_bucket`.
7. Prometheus `/targets` with `food-ordering-spring` `UP`.
8. Prometheus graph screenshots of the three PromQL queries.
9. Grafana dashboard screenshot with all panels populated.
10. Grafana alert rule page showing evaluation status (Normal/Pending/Firing demo).

## 8. Notes

- Image placeholders: Docker Hub user `radhey777` (images already pushed).
- PVC uses the cluster default StorageClass; on clusters without dynamic provisioning the
  PVC manifest is still supplied, matching the examiner note.
- The Ingress uses class `nginx`; on clusters without an ingress controller use the
  NodePort (30080) or port-forward access documented above.

