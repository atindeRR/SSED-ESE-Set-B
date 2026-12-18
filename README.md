# Submission — Online Food Ordering System (SSED ESE Set B)

- **Student:** Yash Varshney (`202401100400217`)
- **GitHub Fork & Branch:** `https://github.com/YashVarshney005/SSED-ESE-Set-B` (`submission/202401100400217`)
- **Cluster:** Docker Desktop Kubernetes (`kind` mode, Kubernetes `v1.36.1`, node `desktop-control-plane`)
- **Reports & Evidence:** [Unified Submission Report (PDF)](docs/SSED-ESE-Set-B-Submission.pdf) | [Unified Submission Report (Markdown)](docs/SSED-ESE-Set-B-Submission.md) | [Screenshots](docs/screenshots/) | [CLI Evidence](docs/evidence/)

### Container Images (Docker Hub)

| Component | Image & Tag | Registry Link | Digest |
|---|---|---|---|
| Frontend (Angular 18 + Nginx) | `yashvarshney005/food-ordering-frontend:v1` | https://hub.docker.com/r/yashvarshney005/food-ordering-frontend | `sha256:14dd8d5862fd4bc426c55f61788b405b87d2322ef37cc3ab8d2b23866fcf107c` |
| Backend v1 (Spring Boot 3.3.5 / Java 17) | `yashvarshney005/food-ordering-backend:v1` | https://hub.docker.com/r/yashvarshney005/food-ordering-backend | `sha256:e539fdca22f82fa8b415c271efda20565fec3bd50dc5107621ed77ef8de8b846` |
| Backend v2 (histogram buckets enabled) | `yashvarshney005/food-ordering-backend:v2` | https://hub.docker.com/r/yashvarshney005/food-ordering-backend | `sha256:3780ee8a2e3e1828ec437fe56f4f394ff07f7d50b33af1c64329bef15b52d586` |

### Prerequisites

- Docker Desktop (with Kubernetes enabled and running) & Docker Hub login
- `kubectl` configured for your cluster (`docker-desktop`, Minikube, or Kind)
- Optional local build tools: Java 17, Maven 3.9+, Node.js 20+, `npm`

### Reproduce Q1 (Application Build & Kubernetes Deployment)

```bash
# 1. Build and push container images (optional; prebuilt images are on Docker Hub)
docker build -t yashvarshney005/food-ordering-backend:v2 ./backend
docker build -t yashvarshney005/food-ordering-frontend:v1 ./frontend
docker push yashvarshney005/food-ordering-backend:v2
docker push yashvarshney005/food-ordering-frontend:v1

# 2. Deploy namespaces, config, secret, PVC, MySQL, backend, frontend, and ingress
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml -f k8s/05-backend.yaml -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml

# 3. Wait for pods and verify
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
kubectl get pods,svc,pvc -n food-ordering
```

### Reproduce Q2 (Prometheus, Grafana Dashboard & Alerting)

```bash
# Deploy lightweight Prometheus + Grafana in the monitoring namespace
kubectl apply -f k8s/08-monitoring-namespace.yaml
kubectl apply -f k8s/09-prometheus.yaml -f k8s/10-grafana.yaml
kubectl rollout status deployment/prometheus -n monitoring
kubectl rollout status deployment/grafana -n monitoring
```

### Service URLs & Ports

Because Docker Desktop runs Kubernetes in `kind` mode without a host-bound Ingress controller, access services via `kubectl port-forward` (NodePorts are also exposed on `30080`, `30090`, and `30300`):

| Service | Namespace | Port-Forward Command | Local URL |
|---|---|---|---|
| Frontend UI & `/api/` proxy | `food-ordering` | `kubectl port-forward -n food-ordering svc/frontend 8085:80` | http://localhost:8085 |
| Prometheus UI | `monitoring` | `kubectl port-forward -n monitoring svc/prometheus 9090:9090` | http://localhost:9090 |
| Grafana UI (`Food Ordering Application Performance`) | `monitoring` | `kubectl port-forward -n monitoring svc/grafana 3000:3000` | http://localhost:3000/d/food-ordering-perf |

### Verification Steps

```bash
# Q1: Health, menu, order creation, and persistence
curl http://localhost:8085/health
curl http://localhost:8085/api/menu
curl -X POST http://localhost:8085/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://localhost:8085/api/orders
kubectl delete pod -n food-ordering -l app=mysql && kubectl rollout status deployment/mysql -n food-ordering
curl http://localhost:8085/api/orders

# Q2: Metrics & Prometheus target
curl http://localhost:8085/actuator/prometheus | grep http_server_requests_seconds_bucket
# Visit http://localhost:9090/targets (food-ordering-spring UP) and http://localhost:3000/alerting/list
```

### Architecture & Known Limitations

- **Lightweight Monitoring Stack (16 GB RAM budget):** Deployed standalone Prometheus (`quay.io/prometheus/prometheus:v2.55.1`) and Grafana (`mirror.gcr.io/grafana/grafana:11.3.0`) manifests in `monitoring` instead of `kube-prometheus-stack` to minimize memory usage.
- **No `kube-state-metrics`:** Because `kube-state-metrics` is not deployed, Grafana Panel 4 monitors `up{job="food-ordering-spring"}` (Prometheus scrape target reachability) rather than Kubernetes pod readiness status.
- **No Ingress Controller:** `kubectl get ingressclass` returned empty on Docker Desktop `kind`, so `frontend` uses `NodePort` (`30080`) + `kubectl port-forward` while `k8s/07-ingress.yaml` remains valid and ready if an Ingress controller is installed.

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

