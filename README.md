# Campus Eats • Set B rehearsal

**Verified 18 December 2026** — All five Deployments were ready. An order survived MySQL pod replacement. The Prometheus target was UP and Grafana reached Firing. See [the scorecard](REPORT.md), [Word report](REPORT.docx), [live export](evidence/export.json) and [post-migration checks](evidence/dockerhub-results.json). Open [the map](roadmap/index.html) locally in Chrome. Checkboxes are for the current practice session.

## Quick start on this laptop

Start Docker Desktop with Ubuntu WSL2 integration. Open PowerShell in the repo and enter `wsl`. Use Bash in the repo root from here on. For an existing running cluster, only start forwards if the URLs below are offline.

```bash
source lab/env.sh
k get pods,svc,pvc
bash lab/forward.sh
```

Open [Campus Eats](http://127.0.0.1:18080/), [health](http://127.0.0.1:18081/health), [metrics](http://127.0.0.1:18081/actuator/prometheus), [targets](http://127.0.0.1:19090/targets), [PromQL](http://127.0.0.1:19090/graph), [Grafana](http://127.0.0.1:13000/d/food/food-ordering-application-performance) and [alert](http://127.0.0.1:13000/alerting/grafana/foodslow/view). Grafana uses admin. Read the generated password privately in another WSL shell and exclude it from captures.

```bash
source lab/env.sh
k get secret grafana-admin -o jsonpath='{.data.password}' | base64 -d
echo
```

## Rebuild from the fork

The instructor URL is Set B. The single Set A reference in the paper conflicts with the title and supplied project. Clone your own fork before making changes. Keep Linux line endings. This run used Docker 29.8.0, Kind 0.33.0, kubectl 1.36.1, Kubernetes 1.37.0, Bash, OpenSSL, curl and Python 3. The installed Kind binary lives in ~/setb316/bin. Nginx is in the image. Helm and Ingress are optional here.

```bash
git -c core.autocrlf=false clone https://github.com/deepak409665/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
source lab/env.sh
docker info
kind version
kubectl version --client
docker ps
# Optional anonymous pull check. Kubernetes also pulls these images.
docker pull deepak409665/setb-ui:v1
docker pull deepak409665/setb-api:v1
bash lab/cluster.sh
bash lab/deploy.sh
bash lab/monitor.sh
bash lab/forward.sh
```

## Public Docker Hub images

- [Frontend](https://hub.docker.com/r/deepak409665/setb-ui/tags) — `deepak409665/setb-ui:v1`
- [Backend](https://hub.docker.com/r/deepak409665/setb-api/tags) — `deepak409665/setb-api:v1`

Both tags match the original image digests. The [Docker Hub rollout record](evidence/dockerhub.txt) supersedes the local registry steps in the original rehearsal reports and screenshots. Kind pulls directly from Docker Hub with imagePullPolicy Always. NodePort 30080 is on the Kind node. Use port forwarding for Windows.

To publish a rebuild, run `docker login`, then `DOCKERHUB_USER=yourname VERSION=v2 bash lab/build.sh`. Change both image references in k8s/05-backend.yaml and k8s/06-frontend.yaml to match before deploying. Reviewers can use the published images without rebuilding or signing in.

The deployment script renders the Secret template in memory once. Do not apply the entire k8s directory or commit the rendered Secret. The ignored .lab/kubeconfig selects kind-setb. Keep that file private. MySQL 8.4 uses a 1 GiB standard PVC. Database TLS is disabled for this isolated exercise. The /health endpoint checks the process. A successful insert and SQL read verify database access separately.

## Verify from a second Ubuntu terminal

Place a demo order in the browser first. The persistence test briefly restarts only the lab MySQL deployment. Stop and restart forwarding if a forwarded pod is replaced. The alert test temporarily slows the menu. Let it finish.

```bash
source lab/env.sh
k get pods,svc,pvc
curl -f localhost:18080/api/menu
bash lab/persistence.sh
# Wait for two or more successful scrapes
python3 lab/check.py
bash lab/alert-test.sh
python3 lab/check.py
```

Prometheus scrapes every 15 seconds. Grafana reads the in-cluster Prometheus Service. If you edit mounted files, rerun monitor.sh and restart only the affected monitoring Deployment to reload subPath mounts. Grafana and Prometheus use ephemeral data. Provisioning recreates the dashboard and rule. The live dashboard export is separate from provisioning.

- `sum(rate(http_server_requests_seconds_count[5m]))` — rate converts each cumulative count to requests per second over five minutes. sum combines all labels, including probes.
- `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` — The p95 estimates the time in seconds within which 95% of requests finished. Sum bucket rates by le before taking the quantile.
- `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` — This is errors per second, not a percentage. An empty vector means no matching series. The dashboard returns zero only when the total request series exists.

The dashboard uses `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or (0 * sum(rate(http_server_requests_seconds_count[5m])))`. The rule evaluates every 10 s and holds p95 > 1 s for 2 minutes with total traffic ≥ 0.1 requests/s. This includes health probes. The 1.5 s delay affects only menu calls. If the test is interrupted, check for /tmp/setb-delay inside the backend and run `k exec deploy/backend -- unlink /tmp/setb-delay` if present. Allow the five-minute window to clear. There was no kube-state-metrics Service, so the fourth panel shows scrape availability. No email delivery or HPA was required.

**Submission remains with the student.** Include name, roll number, deployment details, local URLs and completed tasks in the instructor PR. Submit the fork URL, PR URL, files and evidence on Moodle. After the delay was removed, [Grafana recovered](evidence/rules-recovered.json) and p95 fell to about 15 ms. The original question follows.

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
