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

# Completed implementation and reproduction guide

Student: **Nirmal Singh**
University roll number: **202401100400130**

The examination specification above is preserved. Its General Instruction 9 says
"Set A" although this is the Set B paper. This submission uses the Set B fork and
instructor repository supplied for this examination.

- Fork: https://github.com/itsapexdanav/SSED-ESE-Set-B
- Instructor repository: https://github.com/atindeRR/SSED-ESE-Set-B
- Verified examiner pull request: https://github.com/atindeRR/SSED-ESE-Set-B/pull/15
- Full requirement mapping and final audit: [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md)
- PromQL explanation: [docs/PROMQL.md](docs/PROMQL.md)
- Actual test records and screenshots: [evidence/README.md](evidence/README.md)
- Final submission checklist: [docs/SUBMISSION.md](docs/SUBMISSION.md)

## Architecture and technology

The supplied Angular 18 application is built with Node 22 and served by Nginx.
The browser calls relative /api URLs; Nginx proxies them to the Spring Boot 3.3.5
backend Service on port 8080. Maven builds Java 17. MySQL 8.4 runs with a 2Gi PVC;
Spring datasource configuration uses Kubernetes Service DNS and a generated
Secret. The supplied demo orders remain demo responses, as in the starter.

Prometheus scrapes /actuator/prometheus through
backend.food-ordering.svc.cluster.local:8080 every 15 seconds. Micrometer
publishes request counters and latency histogram buckets. Grafana connects to
Prometheus and provisions the exported dashboard and one latency alert.
kube-state-metrics provides the fourth panel, scoped to Pods in food-ordering.
All resources are standard Kubernetes resources.

## Prerequisites and repository structure

Use Docker Desktop with Linux containers running, kubectl, PowerShell, Git and
Kind (or an existing cluster). Allocate sufficient Docker memory for Kubernetes,
MySQL, Java and monitoring (6GiB or more is a practical starting point).
Node 22 is used inside the Docker build; Java/Maven installations on the host
are optional. Node 22 or newer runs the included verification scripts.

~~~
frontend/                 supplied Angular app, Nginx, multi-stage Dockerfile
backend/                  supplied Spring Boot app, metrics, Dockerfile
k8s/                      namespace, configuration, PVC, Deployments, Services
k8s/monitoring/           Prometheus, Grafana, kube-state-metrics resources
registry/                 published application image overlay
prometheus/               canonical scrape configuration
grafana/dashboards/        actual Grafana dashboard JSON export
grafana/provisioning/      data source, dashboard provider, Grafana alert
kustomization.yaml        monitoring resources and generated ConfigMaps
scripts/                  deployment, image publishing, traffic, verification
docs/                     examination audit, PromQL, PR and submission details
evidence/                 genuine execution output and browser screenshots
.runtime/                 ignored local tools, kubeconfig, credentials, logs
~~~

## Build and publish images

Run from the repository root in PowerShell:

~~~powershell
docker build -t food-ordering-frontend:exam frontend
docker build -t food-ordering-backend:exam backend
docker login -u itsapexdanav
powershell -ExecutionPolicy Bypass -File scripts/Publish-Images.ps1 -RegistryUser itsapexdanav -Tag exam
~~~

The frontend Dockerfile runs npm ci against the committed package lock and
copies dist/food-ui/browser into Nginx. The backend Dockerfile compiles and
packages the executable jar in Maven before copying it into a Java 17 runtime.

Published image names and registry pages:

- itsapexdanav/food-ordering-frontend:exam — https://hub.docker.com/r/itsapexdanav/food-ordering-frontend
- itsapexdanav/food-ordering-backend:exam — https://hub.docker.com/r/itsapexdanav/food-ordering-backend

The actual push digests and remote manifest inspections are under evidence/.
To publish under another account, pass its username to Publish-Images.ps1;
that script rewrites registry/kustomization.yaml only after both pushes pass.
Sign in interactively; never paste a registry password/token into Git files.

## Create the local cluster and deploy Q1

The following local workflow uses Kind v0.31.0. Download the Windows AMD64
binary using the official Kind release URL:

~~~powershell
New-Item -ItemType Directory -Force .runtime | Out-Null
Invoke-WebRequest https://kind.sigs.k8s.io/dl/v0.31.0/kind-windows-amd64 -OutFile .runtime/kind.exe
.runtime/kind.exe create cluster --name food-exam --config k8s/kind.yaml --kubeconfig .runtime/kubeconfig --wait 120s
kubectl --kubeconfig .runtime/kubeconfig get nodes
kubectl --kubeconfig .runtime/kubeconfig get storageclass
kubectl --kubeconfig .runtime/kubeconfig get ingressclass
kubectl --kubeconfig .runtime/kubeconfig apply -f k8s/00-namespace.yaml
powershell -ExecutionPolicy Bypass -File scripts/New-Secrets.ps1
kubectl --kubeconfig .runtime/kubeconfig apply -k registry
~~~

New-Secrets.ps1 generates private random MySQL and Grafana credentials and
creates food-secrets. It preserves existing credentials when rerun. The empty
k8s/02-secret.yaml is a documented template, excluded from Kustomize, so applying
the project cannot overwrite credentials. Do not apply that template separately.
Actual credentials and kubeconfig are ignored under .runtime/.

If testing local builds before registry publication, load both images and use
the local image manifests instead:

~~~powershell
.runtime/kind.exe load docker-image food-ordering-frontend:exam food-ordering-backend:exam --name food-exam
kubectl --kubeconfig .runtime/kubeconfig apply -k k8s
~~~

This cluster has no Ingress controller; NodePort 30080 is mapped by Kind to the
host, so the application URL is **http://localhost:30080**. On another cluster,
use its node address or port-forward:

~~~powershell
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering port-forward svc/frontend 18080:80
~~~

That fallback URL is http://localhost:18080. If an nginx Ingress controller is
available, apply k8s/07-ingress.yaml, map food.local to its ingress address,
and use http://food.local. The supplied Kind configuration has no Ingress
controller, so this optional host has not been claimed as a tested URL.

MySQL uses the default StorageClass (no provider-specific storage class).
The Kind cluster provides standard dynamic storage; PVC Bound status and a row
surviving MySQL Pod replacement are recorded in evidence/mysql-persistence.txt.
On a cluster with no default storage provisioner, supply a compatible PV/SC
before waiting for MySQL. The application manifests do not delete any PVC.

## Deploy Q2 monitoring and open local access

~~~powershell
kubectl --kubeconfig .runtime/kubeconfig apply -k .
powershell -ExecutionPolicy Bypass -File scripts/Start-Access.ps1
~~~

Root Kustomize uses canonical Prometheus/Grafana files to generate ConfigMaps,
avoiding independently maintained copies. Wait for deployments to become Ready:

~~~powershell
foreach ($name in @("mysql","backend","frontend","prometheus","grafana","kube-state-metrics")) {
  kubectl --kubeconfig .runtime/kubeconfig -n food-ordering rollout status deployment/$name --timeout=300s
}
~~~

Local access while port forwards run:

| Service | URL |
|---|---|
| Application (Kind NodePort) | http://localhost:30080 |
| Backend health | http://localhost:18081/health |
| Backend database-aware Actuator health | http://localhost:18081/actuator/health |
| Metrics | http://localhost:18081/actuator/prometheus |
| Prometheus targets | http://localhost:19090/targets |
| Prometheus query UI | http://localhost:19090/query |
| Grafana dashboard | http://localhost:13000/d/food-ordering-performance/food-ordering-application-performance |
| Grafana alert rule | http://localhost:13000/alerting/grafana/food-high-http-latency/view |

These are local deployment URLs, not publicly reachable internet URLs. Grafana
username is admin; its generated password is the GRAFANA_ADMIN_PASSWORD value
in your own ignored .runtime/secrets.env. Do not submit that file or screenshot
the password. Restart the relevant port forward after replacing a backend or
Grafana Pod; port forwards attach to individual Pods.

For a manual dashboard import, log into Grafana, choose Dashboards -> New ->
Import, upload grafana/dashboards/food-ordering-dashboard.json, and choose the
Prometheus data source. The default workflow provisions it automatically; the
committed JSON was retrieved from the actual provisioned Grafana dashboard API
after successful import. It includes the four required panels.

## PromQL, dashboard and alert

The three required queries, with their interpretation and actual result files,
are in docs/PROMQL.md and evidence/queries.json:

~~~promql
sum(rate(http_server_requests_seconds_count[5m]))

histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)

sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
~~~

Grafana's **Food Ordering Application Performance** dashboard uses time series
for request rate (req/s), p95 latency (seconds) and 5xx response rate (req/s),
and a stat panel for Ready backend Pod count from kube-state-metrics. The
examination queries are retained, with no fabricated zero series. Before the
first observed 5xx response the third query can return no series; generate the
controlled errors below to demonstrate collected error data.

The one Grafana rule is **High HTTP Response Latency**. It evaluates every
30 seconds and requires p95 > 1 second AND traffic > 0.1 requests/second for
2 consecutive minutes. No data is OK; evaluation errors remain Error. External
email delivery is not configured or required. The alert's PromQL adds the
food-ordering-spring job label to isolate this application.

Reproduce the controlled demonstration (temporarily enables bounded demo routes):

~~~powershell
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering set env deployment/backend DEMO_MONITORING_ENABLED=true
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering rollout status deployment/backend --timeout=120s
node scripts/traffic.mjs 360 --slow
~~~

Four workers request /api/demo/slow?delayMs=1500 and occasionally
/api/demo/error (expected HTTP 500). The slow route is bounded to 3 seconds.
Observe Pending then Firing in Grafana. Stop slow traffic and disable the routes:

~~~powershell
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering set env deployment/backend DEMO_MONITORING_ENABLED=false
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering rollout status deployment/backend --timeout=120s
node scripts/traffic.mjs 60
~~~

The 5-minute rate window means recovery takes time after slow traffic stops.
Demo routes are disabled by default and should remain disabled after evidence
capture. Normal application behavior and the supplied demo-order contract are
preserved.

## Verification and evidence

~~~powershell
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering get pods
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering get deployments
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering get services
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering get pvc
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering describe pods
kubectl --kubeconfig .runtime/kubeconfig -n food-ordering exec deployment/prometheus -- promtool check config /etc/prometheus/prometheus.yml
Invoke-RestMethod http://localhost:30080/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:30080/api/orders -ContentType application/json -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
node scripts/verify.mjs
node scripts/verify-grafana.mjs
~~~

Run the HTTP verification while collected slow/error series still exist in the
5-minute window. It checks actual HTTP endpoints, a successful demo order, DB
health, histogram names, target UP, and finite values from all four panel queries.
The Grafana script checks the live data source, dashboard, alert rule and status
and saves a fresh dashboard export. It intentionally writes current evidence;
preserve examination demonstration evidence before rerunning after recovery.

To capture browser evidence, install Playwright locally and use installed Chrome:

~~~powershell
npm.cmd install --prefix .runtime playwright --no-audit --no-fund
node scripts/capture-evidence.mjs
~~~

Screenshots come from the running application and monitoring pages. No synthetic
images or invented metric values are used. See evidence/README.md for filenames.

Optional local Compose smoke test: copy .env.example to .env and set private
MySQL passwords, then run docker compose up --build -d. It serves the app at
http://localhost:8080 if that port is free. This is an optional convenience,
not the Kubernetes submission path.

## Limitations and final submission

The original starter includes demo order responses rather than database-backed
order storage. MySQL connectivity and PVC persistence are verified independently.
Prometheus history and Grafana's runtime database use emptyDir and are lost on
Pod recreation; configuration/dashboard/rules are reproducibly provisioned from
Git. Only MySQL persistence is required by this paper. Existing Angular 18
dependency audit findings remain; no unrelated framework migration was made.

Final statuses and anything incomplete are recorded in docs/REQUIREMENTS.md and
docs/SUBMISSION.md. A PR is mandatory. The student must submit the fork URL,
valid PR URL, complete source/configuration, actual screenshots/evidence and this
README on Moodle; Moodle upload is not implied by a successful deployment.

Implementation references: [Kind quick start](https://kind.sigs.k8s.io/docs/user/quick-start/)
and [Grafana file provisioning](https://grafana.com/docs/grafana/latest/alerting/set-up/provision-alerting-resources/file-provisioning/).
