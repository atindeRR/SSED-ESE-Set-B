# Campus Eats • Set B deployment and monitoring

Angular → Nginx on [localhost:30081](http://localhost:30081) → Spring Boot at `backend:8080` → MySQL at `mysql:3306`. All resources use the **food-ordering** namespace. Nginx serves the production Angular build and forwards only the API path. The browser never needs Kubernetes DNS. Spring initializes the orders table and writes the submitted items before returning the order ID.

## Q1 • Reproduce on Docker Desktop

Use PowerShell 7 from the repository root with Docker Desktop Kubernetes enabled, kubectl, a default StorageClass, and Node 20+ for the optional load test. Confirm the current context before applying resources. The local registry and cluster use the same Docker Desktop machine. Both registry links are local to the machine running the lab.

```powershell
kubectl config current-context
kubectl get storageclass
# Only if a local registry is not already listening on port 5000
# docker run -d --name food-registry -p 127.0.0.1:5000:5000 registry:2
docker build -t localhost:5000/abhaygupta-here/food-ui:1.0.0 frontend
docker build -t localhost:5000/abhaygupta-here/food-api:1.0.0 backend
docker push localhost:5000/abhaygupta-here/food-ui:1.0.0
docker push localhost:5000/abhaygupta-here/food-api:1.0.0
./deploy.ps1
kubectl -n food-ordering get pods,svc,pvc
```

Check [UI tags](http://localhost:5000/v2/abhaygupta-here/food-ui/tags/list), [API tags](http://localhost:5000/v2/abhaygupta-here/food-api/tags/list) and [push digests](evidence/registry.txt). The tested cluster shares Docker's image store with IfNotPresent. For a separate node, load the images there or change the registry prefix to a reachable registry before deployment.

The script renders the [Secret template](k8s/02-secret.yaml) in memory on first use, reuses it on subsequent runs, and waits for MySQL before starting Spring. **Use the script instead of applying the whole directory** to avoid replacing credentials with placeholders. The ConfigMap holds the database host, user, database name and server port. The API receives only the application password. MySQL uses a 1 GiB ReadWriteOnce claim and Recreate strategy. Keep the generated Secret with the PVC. Both app tiers have resource requests and limits. Spring uses /health for startup, readiness and liveness. This endpoint checks process responsiveness. Verify SQL separately by placing an order.

### Verify the order path

Open [Campus Eats](http://localhost:30081), select **Place demo order** under Margherita Pizza and check for a FOOD identifier. The same test is available through PowerShell.

```powershell
$menu = Invoke-RestMethod http://localhost:30081/api/menu
$body = @{items=@($menu[0])} | ConvertTo-Json -Depth 5
Invoke-RestMethod http://localhost:30081/api/orders -Method Post -ContentType application/json -Body $body
kubectl -n food-ordering exec deploy/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" food -e "SELECT * FROM demo_orders"'
# Optional persistence test in the lab only. Expect brief database downtime.
kubectl -n food-ordering rollout restart deploy/mysql
kubectl -n food-ordering rollout status deploy/mysql
# Repeat the SELECT and compare the order ID.
```

[Cluster output](evidence/cluster.txt) · [Menu](evidence/01-menu.png) · [Order confirmation](evidence/02-order.png) · [Browser request and response](evidence/order.json) · [Same row after MySQL replacement](evidence/persistence.txt)

## Q2 • Monitor the same deployment

Run `./monitor.ps1`. It provisions the scrape configuration, dashboard, data source and Grafana-managed rule from this repository. Run each forward in its own terminal and leave it running.

```powershell
kubectl -n food-ordering port-forward svc/prometheus 19090:9090
kubectl -n food-ordering port-forward svc/grafana 13000:3000
kubectl -n food-ordering port-forward svc/backend 18080:8080
```

- [Micrometer endpoint](http://localhost:18080/actuator/prometheus) · [Metrics evidence](evidence/03-metrics.png) · [HTTP buckets](evidence/metrics.txt)
- [Prometheus targets](http://localhost:19090/targets) · [UP evidence](evidence/04-target.png) · [Scrape configuration](prometheus/prometheus.yml)
- [Food Ordering Application Performance](http://localhost:13000/d/food-performance/food-ordering-application-performance) · [Dashboard screenshot](evidence/09-dashboard.png) · [Export from Grafana](evidence/dashboard-export.json)

Grafana permits anonymous viewing for this local demo. Keep the port-forwards on loopback. Monitoring data is ephemeral. Restart the monitoring Deployments after changing provisioned files and reopen the forwards.

### Queries in Prometheus

This dedicated Prometheus scrapes one backend Service every 5 seconds. Counts include instrumented probes and exercise requests. The rates use a five-minute lookback.

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
[Request rate](evidence/05-promql.png) sums per-second counter increases across HTTP labels.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```
[Latency](evidence/06-promql.png) estimates the time in seconds within which 95% of requests completed. Grouping by le preserves cumulative bucket boundaries. Micrometer histogram publishing is enabled in application.properties.

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
[Server errors](evidence/07-promql.png) counts 5xx responses per second, not a percentage. The dashboard uses a zero fallback for absent error series. The fourth panel uses `up{job="food-ordering-spring"}` for scrape availability. kube-state-metrics was absent, so this panel does not measure individual Pod readiness.

### Demonstrate the latency rule

[Grafana rule](http://localhost:13000/alerting/grafana/food-latency/view) · [Definition](grafana/alert.yaml) · [Pending](evidence/08-pending.png) · [Threshold](evidence/10-firing.png) · [Firing](evidence/11-alert-status.png) · [Recovery checks](evidence/recovery.txt) · [Evaluation output](evidence/firing.json)

Grafana evaluates every 10 seconds. The p95 estimate must exceed one second continuously for two minutes. A matching aggregate rate of at least 0.2 requests/s is required and NoData maps to OK. The rate includes probes, so this threshold is a low-volume guard, not a customer traffic count.

```powershell
kubectl -n food-ordering set env deploy/backend SPRING_PROFILES_ACTIVE=exercise
kubectl -n food-ordering rollout status deploy/backend
# Restart the backend port-forward against the new Pod in a separate terminal.
node exercise.cjs
# After observing the alert, disable the temporary routes.
kubectl -n food-ordering set env deploy/backend SPRING_PROFILES_ACTIVE-
kubectl -n food-ordering rollout status deploy/backend
```

The bounded test sends menu requests, simulated 1.45-second responses and occasional deliberate 503s for 185 seconds. The exercise routes are excluded from the frontend proxy and disabled by default. The five-minute window retains older samples after traffic stops. The rule tests latency, not email delivery.

---

# Original assessment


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
