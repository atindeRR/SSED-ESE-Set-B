# Food Ordering · Set B deployment

Aditi Verma · 202401100400014

Angular → Nginx → Spring Boot 3 / Java 17 → MySQL 8.0. The starter serves a fixed menu and acknowledges demo orders in memory. The database has a PVC and Actuator checks the connection. A successful order alone does not prove database persistence.

## Verified run on 18 December 2026

[Docker Hub](evidence/q1-public-tags.txt) returned all three pushed digests publicly. [Compose](evidence/q1-compose.txt) and [Kind](evidence/q1-kind.txt) returned three menu items, Demo order received and UP. The [three application pods](evidence/q1-kubernetes.txt) were Ready and the MySQL PVC was Bound.

[Both targets](evidence/q2-targets.png) were UP. During the controlled test, the API measured [0.810 requests/s](evidence/q2-query-1.txt), [1.741 s p95](evidence/q2-query-2.txt), [0.00787 server errors/s](evidence/q2-query-3.txt) and [readiness 1](evidence/q2-query-4.txt). Three malformed orders deliberately returned 500. All 80 delayed requests returned 200. Screenshot samples differ slightly because the five-minute window moves. [Grafana reached Pending](evidence/q2-alert-test.png) and [Firing](evidence/q2-alert-firing.png) two minutes later at the original threshold.

[Application](evidence/q1-app.png) · [Dashboard](evidence/q2-dashboard.png) · [Request rate](evidence/q2-query-1.png) · [Latency](evidence/q2-query-2.png) · [Server errors](evidence/q2-query-3.png)

## Run on the existing Windows lab host

Use PowerShell 7.4+, Python 3, Docker Desktop in Linux mode, kubectl, Kind and the existing ssed-ese cluster. Start in the project directory.

```powershell
Set-Location D:\ese\SSED-ESE-Set-B-master
$env:TEMP='D:\ese\tmp'
$env:TMP=$env:TEMP
$env:VBOX_USER_HOME='D:\ese\vbox-home'
$env:DOCKER_CONFIG='D:\ese\.docker'
$env:KUBECONFIG='D:\ese\.kube\config'
$env:MINIKUBE_HOME='D:\ese\.minikube'
$env:MAVEN_OPTS='-Dmaven.repo.local=D:\ese\.m2'
$env:npm_config_cache='D:\ese\.npm-cache'
docker start ssed-ese-control-plane
kubectl --cache-dir=D:/ese/.kube/cache --context kind-ssed-ese get nodes
python -B scripts/credentials.py
docker build -t aditi9569/food-frontend:1.0.0 frontend
docker build -t aditi9569/food-backend:1.0.1 backend
.\scripts\deploy.ps1 -LoadImages
.\scripts\forward.ps1
```

Use the existing local mysql:8.0 image for Compose. If absent, pull it once. Skip builds for tags already present. The Docker build uses the D-hosted Docker engine. For a warm Maven build add `--build-context mvncache=D:\ese\.m2\repository` to the backend build. Backend 1.0.0 is the baseline without the histogram property. Deploy 1.0.1 for the latency panel. The frontend copies dist/food-ui/browser and proxies /api/ and /actuator/ to backend:8080.

[Frontend tags](https://hub.docker.com/r/aditi9569/food-frontend/tags) · [Backend tags](https://hub.docker.com/r/aditi9569/food-backend/tags)

Publish from the authenticated owner account with both repositories set to Public.

```powershell
docker login -u aditi9569
docker push aditi9569/food-frontend:1.0.0
docker push aditi9569/food-backend:1.0.0
docker push aditi9569/food-backend:1.0.1
```

## Deployment order

1. The deploy script starts Compose on http://127.0.0.1:8088, waits for MySQL, checks the menu, order and Actuator health, then runs `docker compose down` preserving the named volume. Use -SkipCompose for cluster-only deployment.
2. Apply k8s/00 and monitoring/00. Run `python -B scripts/credentials.py --apply` to create both Secrets from the private .env. Keep that file for the lifetime of the database. The 02-secret template only illustrates the fields. Applying the template directly would replace real credentials.
3. Apply k8s/01 and 03, then 04 through 07. MySQL uses mysql-data. Spring expands the ConfigMap fields into the JDBC URL with hostname mysql. Both probes call /health. The NodePort is 30081. Use the loopback forward on Docker Desktop. Omit -LoadImages when Kind can pull the published tags. The flag streams local linux/amd64 images into Kind under their original names.
4. Create prom-config from prometheus/prometheus.yml, grafana-config from datasource.yaml, dashboard-provider.yaml and grafana-alert-rule.yaml, and food-dashboard from grafana-dashboard.json. Apply monitoring/01 through 03. See [all exact commands](scripts/deploy.ps1). If provisioning files change, restart the corresponding deployment to reload. Prometheus stores up to six hours of samples in emptyDir, which resets on pod replacement.

## Verification

[Menu UI](http://127.0.0.1:8081/) · [Scrape targets](http://127.0.0.1:9090/targets) · [Dashboard](http://127.0.0.1:3000/d/food-ordering/food-ordering-application-performance) · [Alert](http://127.0.0.1:3000/alerting/grafana/food-p95/view)

Sign in to Grafana as admin using GRAFANA_PASSWORD from .env. The forward script runs these commands in separate hidden processes and prints their IDs. For manual use, run each in a separate terminal with the Kind context.

```powershell
kubectl --cache-dir=D:/ese/.kube/cache -n food-ordering port-forward svc/frontend 8081:80
kubectl --cache-dir=D:/ese/.kube/cache -n food-ordering port-forward svc/backend 18080:8080
kubectl --cache-dir=D:/ese/.kube/cache -n monitoring port-forward svc/prometheus 9090:9090
kubectl --cache-dir=D:/ese/.kube/cache -n monitoring port-forward svc/grafana 3000:3000
```

```powershell
kubectl --cache-dir=D:/ese/.kube/cache -n food-ordering get pods,svc,pvc
curl.exe -fsS http://127.0.0.1:8081/api/menu
curl.exe -fsS -H 'Content-Type: application/json' -d '{"items":[1,2]}' http://127.0.0.1:8081/api/orders
curl.exe -fsS http://127.0.0.1:18080/health
python -B scripts/check.py kind
python -B scripts/check.py traffic
python -B scripts/check.py queries
python -B scripts/check.py alert
```

## Monitoring interpretation

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Mean HTTP requests per second across endpoints over five minutes. Probes and scrapes also generate traffic.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Estimated response time in seconds below which 95% of requests completed. The histogram setting exposes the cumulative buckets grouped by le.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Server errors per second over five minutes. An absent series before the first 5xx differs from a measured zero.

```promql
max(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})
```

One means at least one backend pod is Ready. Zero means no observed backend pod is Ready. Missing data warrants checking the exporter.

Prometheus scrapes backend.food-ordering.svc:8080/actuator/prometheus every five seconds. The alert evaluates every minute and requires p95 above one second for two minutes while traffic exceeds 0.05 requests/s. No data is treated as OK. Health checks alone can exceed this floor.

For the local test, the traffic script deliberately sends null items to the starter to exercise 5xx counters, then delays completing order bodies by 1.6 seconds directly on the backend to bypass Nginx buffering. Inspect the rule after the next evaluation and again two minutes later. Stop sending slow traffic to let the five-minute window clear. The production threshold stays at one second.

## Evidence and shutdown

See [evidence](evidence/) for q1-compose and q1-kind HTTP results, q1-kubernetes resources, q2-actuator, q2-kubernetes, q2-targets, q2-query-1 through 4, q2-controlled-test, dashboard and alert captures. The original assignment follows below.

To stop the entire shared cluster after the lab use `docker stop ssed-ese-control-plane`. This interrupts all workloads on that node. To resume, run `docker start ssed-ese-control-plane`, wait for pods to become Ready and run `.\scripts\forward.ps1` again.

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

