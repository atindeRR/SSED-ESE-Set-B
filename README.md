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

# Implementation and Submission Runbook

This runbook documents the implementation in this fork. Commands below are run from the repository root. The deployed cluster used Docker Desktop's `docker-desktop` context. No Ingress controller, Helm chart, or kube-state-metrics installation is required.

## What is included

- Angular 18.2 frontend, built with Node.js 20 and served by Nginx.
- Spring Boot 3.3.5 backend, built with Maven and Java 17.
- Multi-stage Dockerfiles: [`frontend/Dockerfile`](./frontend/Dockerfile) and [`backend/Dockerfile`](./backend/Dockerfile).
- Kubernetes resources in [`k8s/`](./k8s/): `food-ordering` namespace; ConfigMap and Secret template; MySQL Deployment, ClusterIP Service and 1Gi PVC; backend Deployment and ClusterIP Service; frontend Deployment and NodePort Service on `30080`.
- Prometheus configuration in [`prometheus/prometheus.yml`](./prometheus/prometheus.yml), Grafana dashboard JSON in [`grafana/dashboards/food-ordering-dashboard.json`](./grafana/dashboards/food-ordering-dashboard.json), and datasource/dashboard/alert provisioning under [`grafana/provisioning/`](./grafana/provisioning/).
- Current published images:
  - [`prajwalpathak27/food-ordering-backend:1.0.0`](https://hub.docker.com/r/prajwalpathak27/food-ordering-backend/tags)
  - [`prajwalpathak27/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/prajwalpathak27/food-ordering-frontend/tags)

The demo `/api/orders` endpoint returns an order acknowledgement but does not persist orders. MySQL is configured, deployed with persistent storage, and used by the backend datasource; the starter API itself remains a demo implementation.

## Build and publish application images

Docker must be available. These commands rebuild and publish the two application images; they are included for reproducibility and are not needed when using the already-published tags above.

```sh
docker build -t prajwalpathak27/food-ordering-backend:1.0.0 ./backend
docker build -t prajwalpathak27/food-ordering-frontend:1.0.0 ./frontend
docker login
docker push prajwalpathak27/food-ordering-backend:1.0.0
docker push prajwalpathak27/food-ordering-frontend:1.0.0
```

`docker login` prompts for authentication; do not put a password or access token in a command, file, or image.

## Deploy Q1

Prerequisites: a working Kubernetes cluster, `kubectl`, Docker Hub access to the public images, and Python 3 for generating credentials in memory. Select and verify the existing Docker Desktop cluster:

```sh
kubectl config use-context docker-desktop
kubectl cluster-info
kubectl get nodes
```

Create the namespace and non-sensitive configuration, then render the Secret template with fresh random credentials directly into `kubectl`. The generated values are not printed to the terminal or written to the repository:

```sh
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml

python3 - <<'PY' | kubectl apply -f -
from pathlib import Path
import secrets

manifest = Path("k8s/02-secret.yaml").read_text()
manifest = manifest.replace("${MYSQL_PASSWORD}", secrets.token_urlsafe(32))
manifest = manifest.replace("${MYSQL_ROOT_PASSWORD}", secrets.token_urlsafe(32))
print(manifest, end="")
PY
```

These credential-generation steps are for a fresh deployment. On an existing deployment with a populated MySQL PVC, do not replace the Secret with new random values by rerunning this block: MySQL's initialized password would no longer match the Secret used by the backend.

Apply the database, backend, and frontend resources and wait for storage and workloads:

```sh
kubectl apply -f k8s/03-database-pvc.yaml \
  -f k8s/04-database.yaml \
  -f k8s/05-backend.yaml \
  -f k8s/06-frontend.yaml

kubectl wait --for=jsonpath='{.status.phase}'=Bound pvc/mysql-pvc \
  -n food-ordering --timeout=300s
kubectl rollout status deployment/mysql -n food-ordering --timeout=300s
kubectl rollout status deployment/backend -n food-ordering --timeout=300s
kubectl rollout status deployment/frontend -n food-ordering --timeout=300s
kubectl get pods,svc,pvc -n food-ordering
```

The backend receives `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` through environment variables. The database host is the in-namespace Service name `mysql`; the ConfigMap supplies the host, database name, and app port. The backend exposes the required `/health` endpoint and probes it for startup, readiness, and liveness.

### Q1 access and smoke checks

The frontend NodePort URL is `http://localhost:30080`. If Docker Desktop does not make the NodePort reachable from the host, use this port-forward in one terminal:

```sh
kubectl port-forward -n food-ordering service/frontend 30080:80
```

In another terminal, open `http://localhost:30080` and verify the reverse-proxied API:

```sh
curl -fsS http://localhost:30080/api/menu
curl -fsS -X POST http://localhost:30080/api/orders \
  -H 'Content-Type: application/json' \
  --data '{"items":[{"id":1,"name":"Margherita Pizza","quantity":1,"price":249}]}'
```

Verify health and the metrics endpoint directly through the backend Service (use a separate terminal):

```sh
kubectl port-forward -n food-ordering service/backend 18080:8080
curl -fsS http://localhost:18080/health
curl -fsS http://localhost:18080/actuator/prometheus | grep 'http_server_requests_seconds_bucket'
```

Stop each port-forward with Ctrl+C when finished.

## Deploy Q2 monitoring

Prometheus and Grafana use the existing `monitoring` namespace and lightweight manifests. Create the namespace and the ConfigMaps from the checked-in provisioning files:

```sh
kubectl apply -f k8s/08-monitoring-namespace.yaml

kubectl create configmap prometheus-config -n monitoring \
  --from-file=prometheus.yml=prometheus/prometheus.yml \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-provisioning -n monitoring \
  --from-file=prometheus-datasource.yaml=grafana/provisioning/datasources/prometheus.yaml \
  --from-file=dashboard-provider.yaml=grafana/provisioning/dashboards/provider.yaml \
  --from-file=alert-rules.yaml=grafana/provisioning/alerting/alert-rules.yaml \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-dashboard -n monitoring \
  --from-file=food-ordering-dashboard.json=grafana/dashboards/food-ordering-dashboard.json \
  --dry-run=client -o yaml | kubectl apply -f -
```

Generate the Grafana administrator password in memory and create its Secret without displaying the value. Anonymous Grafana access is read-only:

```sh
python3 - <<'PY' | kubectl apply -f -
import secrets

print("""apiVersion: v1
kind: Secret
metadata:
  name: grafana-admin
  namespace: monitoring
type: Opaque
stringData:
  admin-password: """ + secrets.token_urlsafe(36))
PY
```

Generate that Secret only for a fresh monitoring deployment. If rotating the password on an existing Grafana Pod, update the Secret and restart Grafana deliberately so its environment matches.

```sh
kubectl apply -f k8s/09-monitoring.yaml
kubectl rollout status deployment/prometheus -n monitoring --timeout=300s
kubectl rollout status deployment/grafana -n monitoring --timeout=300s
kubectl get pods,svc -n monitoring
```

Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`. The backend Deployment enables Micrometer HTTP request histogram buckets so the p95 query is available. The Q1 manifests and application images do not otherwise need rebuilding for Q2.

### Prometheus access, target, and queries

Forward Prometheus in a terminal:

```sh
kubectl port-forward -n monitoring service/prometheus 19090:9090
```

Open `http://localhost:19090/targets` and confirm the `food-ordering-backend` target is **UP**. The API also returns target and query evidence:

```sh
curl -fsS 'http://localhost:19090/api/v1/targets?state=active'
```

Run these PromQL queries in the Prometheus UI or Grafana Explore:

```promql
sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[5m]))
```

This reports API requests per second.

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket{uri=~"/api/.*"}[5m])
  )
)
```

This reports p95 API response latency in seconds.

```promql
sum(rate(http_server_requests_seconds_count{uri=~"/api/.*",status=~"5.."}[5m]))
```

This reports API 5xx responses per second. The `/api/.*` selector excludes health checks and Prometheus scrapes; an empty 5xx result means no matching 5xx samples were observed in the selected window, not that the query failed.

### Grafana dashboard and alert

Forward Grafana in a separate terminal:

```sh
kubectl port-forward -n monitoring service/grafana 30030:3000
```

Grafana is also a NodePort on `30030`; where host NodePorts are reachable, open `http://localhost:30030`. The port-forward URL is the same. Open `http://localhost:30030/d/food-ordering-performance/food-ordering-application-performance` for the dashboard. The provisioned Prometheus datasource is the in-cluster Service `http://prometheus.monitoring.svc.cluster.local:9090`. The dashboard is named **Food Ordering Application Performance** and has time-series panels for request rate, p95 latency, and 5xx rate.

The rule **Food Ordering API p95 latency above 1 second** evaluates every 30 seconds. It requires the p95 of `/api/*` requests to exceed 1 second for `2m`, and gates evaluation on more than `0.1` API requests/second over the same five-minute rate window. `noDataState: OK` avoids a no-traffic/no-data alert. The current Grafana rule evaluation is normal. The test-only Prometheus rule in `evidence/` mirrors the same query, threshold, traffic gate, and two-minute hold; `promtool` verifies that synthetic high-latency/high-traffic samples fire and low-traffic samples do not. This does not alter the live Grafana rule or create a live incident.

No kube-state-metrics Pod or Service was available, so the optional backend readiness panel is omitted rather than installing another component. The Q1 backend readiness probe remains available through Kubernetes Pod status.

## Evidence and known runtime limits

The [`evidence/`](./evidence/) folder contains current deployment and PVC output, application smoke-test responses, Prometheus target/query results, and sanitized Grafana datasource/dashboard/alert configuration. It contains no Kubernetes Secret values.

The dashboard and alert UI were inspected in the live Grafana session. The browser returned a genuine inline dashboard screenshot, but its screenshot tool could not persist image bytes into the repository workspace; therefore no screenshot file is claimed as included. Capture and save the live dashboard and alert-rule pages locally if your submission portal requires screenshot files.

Prometheus and Grafana use `emptyDir` storage in this lightweight setup. Their local TSDB history and Grafana runtime state are lost if their Pods are recreated; the checked-in configuration re-provisions the datasource, dashboard, and alert. MySQL alone uses the 1Gi PVC.

## Cleanup

Remove monitoring only (this deletes the monitoring namespace and its ephemeral metrics history):

```sh
kubectl delete namespace monitoring
```

Removing the application namespace also deletes its MySQL PVC and may permanently remove database data. Back up or deliberately discard that data before running this command:

```sh
kubectl delete namespace food-ordering
```
