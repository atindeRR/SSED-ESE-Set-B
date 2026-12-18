# SSED-ESE-Set-B: Online Food Ordering System

Deployment and monitoring implementation for **SET B — ESE Question Paper SSED (AI316B)**. This project addresses both 50-mark questions: Docker/Kubernetes deployment (Q1) and Prometheus/Grafana monitoring and alerting (Q2).

## Table of contents

- [Project overview](#project-overview)
- [Assignment context and marking scheme](#assignment-context-and-marking-scheme)
- [Question 1: Docker and Kubernetes](#question-1-docker-and-kubernetes)
- [Question 2: Prometheus and Grafana](#question-2-prometheus-and-grafana)
- [Verified results and pending items](#verified-results-and-pending-items)
- [Evidence](#evidence)
- [Repository structure](#repository-structure)
- [Submission](#submission)

## Project overview

The supplied Angular application displays a sample menu and submits demo orders. Nginx serves the Angular production build and proxies application and health requests to Spring Boot. Spring Boot exposes the REST API and Micrometer metrics. It is configured to connect to MySQL using environment variables. Prometheus scrapes the backend metrics endpoint, and Grafana provides the performance dashboard and latency alert.

**Application limitation:** the supplied order endpoint returns an in-memory demo response; it does not persist orders to MySQL. MySQL is deployed with a persistent volume, and the separate persistence check below verifies that volume by writing and removing a temporary test row.

| Component | Technology and role |
|---|---|
| Frontend | Angular 18, built as static production files and served by Nginx |
| Reverse proxy | Nginx routes `/api/`, `/health`, and `/actuator/` to the backend service |
| Backend | Java 17, Spring Boot 3.3.5 REST API, Actuator, Micrometer Prometheus registry |
| Database | MySQL 8.4; credentials and JDBC URL are supplied through environment/configuration |
| Containers | Multi-stage Dockerfiles; Docker Compose for local development |
| Orchestration | Kubernetes resources in namespace `food-ordering`, deployed to Kind |
| Monitoring | Prometheus scrape configuration and Grafana dashboard/alert provisioning |

```mermaid
flowchart LR
  Browser --> Nginx[Angular static site / Nginx]
  Nginx -->|/api, /health| Backend[Spring Boot API]
  Backend -. configured JDBC connection .-> MySQL[(MySQL with PVC)]
  Prometheus -->|/actuator/prometheus| Backend
  Grafana --> Prometheus
```

## Assignment context and marking scheme

The original paper is a three-hour, 100-mark deployment and monitoring assignment. Both questions use the same Online Food Ordering application. The assignment requires standard Kubernetes resources, Docker image publishing, an Angular/Spring Boot/MySQL stack, monitoring evidence, documentation, and submission through a fork and pull request.

| Question section | Assignment marks |
|---|---:|
| Q1 Part A — Docker containerization | 10 |
| Q1 Part B — Kubernetes deployment | 30 |
| Q1 verification and deliverables | Included in the 50-mark Q1 rubric below |
| Q2 Part A — Application metrics and Prometheus | 20 |
| Q2 Part B — Grafana dashboard | 15 |
| Q2 Part C — Alerting | 10 |
| Q2 Part D — Verification and documentation | 5 |

### Q1 — Containerization and Kubernetes deployment (50 marks)

| Assessment item | Marks |
|---|---:|
| Frontend and backend Dockerfiles/builds | 6 |
| Image tagging and registry push | 4 |
| Namespace, Deployments, and Services | 10 |
| ConfigMap and Secret | 4 |
| MySQL PVC and persistence | 4 |
| Frontend exposure and connectivity | 4 |
| Resource requests/limits and health probes | 4 |
| Deployment and application evidence | 4 |
| Documentation and submission quality | 4 |
| **Total** | **50** |

The original Q1 row values above sum to 44, although the paper labels Q1 as 50 marks. The row values and stated total are preserved as printed; no missing marks have been inferred.

The Q1 brief requires multi-stage frontend/backend builds, configurable MySQL credentials, a `food-ordering` namespace, ConfigMap, Secret, MySQL PVC, backend/MySQL ClusterIP Services, frontend Ingress or NodePort, resource requests/limits, backend `/health` probes, Kubernetes DNS, and menu/order verification. Its expected outcome is a containerized, persistent, health-checked application deployed to Kubernetes with working frontend-to-backend connectivity.

Q1 deliverables are the two Dockerfiles and image references, Kubernetes manifests, and evidence of running resources and successful menu/order requests. The application remains the same Angular/Spring Boot/MySQL starter; no cloud-provider-specific Kubernetes resource is used.

### Q2 — Performance monitoring, dashboarding, and alerting (50 marks)

| Assessment item | Marks |
|---|---:|
| Spring Boot metrics and Prometheus registry | 6 |
| Prometheus scrape setup and target verification | 6 |
| Required PromQL queries and interpretation | 8 |
| Grafana datasource and dashboard panels | 15 |
| Latency alert and demonstration | 10 |
| Documentation and evidence | 5 |
| **Total** | **50** |

The Q2 brief requires Actuator/Micrometer metrics at `/actuator/prometheus`, a Prometheus target scraping the backend Service, all three PromQL queries above, a dashboard with request rate/p95/5xx/backend availability, and a p95 > 1 second alert held for 2 minutes with a minimum-traffic safeguard. Its expected outcome is a Prometheus-monitored application with a Grafana performance dashboard and latency alert. The paper permits either a monitoring stack or manually deployed Prometheus/Grafana; kube-state-metrics is optional for Pod-readiness panels, and HPA is not required.

Q2 deliverables are the metrics endpoint and scrape configuration, the three explained PromQL queries, the exported dashboard JSON, alert configuration, and genuine screenshots/command output showing monitoring and alert evaluation.

## Question 1: Docker and Kubernetes

### Dockerfiles and images

- [`frontend/Dockerfile`](frontend/Dockerfile) uses Node.js 20 Alpine to build Angular production files, then serves them with Nginx 1.27 Alpine. The runtime image has an HTTP health check.
- [`backend/Dockerfile`](backend/Dockerfile) packages the Spring Boot JAR with Maven and Java 17, then copies it to a Java 17 Alpine runtime. The runtime runs as the non-root `spring` user and has a `/health` health check.
- [`frontend/nginx.conf`](frontend/nginx.conf) supports Angular history routing and proxies `/api/`, `/actuator/`, and `/health` to the backend service.
- Docker Hub images used by the Kubernetes manifests:
  - [Backend: `ayush257raj/food-ordering-backend:latest`](https://hub.docker.com/r/ayush257raj/food-ordering-backend)
  - [Frontend: `ayush257raj/food-ordering-frontend:latest`](https://hub.docker.com/r/ayush257raj/food-ordering-frontend)

The published manifests were verified with `docker manifest inspect`. Digests observed during push:

| Image | Digest |
|---|---|
| Backend | `sha256:412fe15229e2a0338f000243d6e75e9d53953a49592c188c06036db7f0ee479c` |
| Frontend | `sha256:02fb53353bcd69feb9dfda74a536baaeb12a31446be5bfbe7e9313ad8cd4b555` |

Build local Docker Compose images:

```bash
docker compose build backend frontend
docker image ls
```

The standalone helper builds local Kubernetes-friendly tags (`food-ordering-backend:latest` and `food-ordering-frontend:latest`):

```bash
bash scripts/build-images.sh
```

The Docker Hub tags in this repository were created from the existing Compose-built images. The following commands show the verified tag and push workflow; use `docker login` interactively and never put a password or token in a command or file:

```bash
docker login
docker tag ssed-ese-set-b-backend:latest ayush257raj/food-ordering-backend:latest
docker tag ssed-ese-set-b-frontend:latest ayush257raj/food-ordering-frontend:latest
docker push ayush257raj/food-ordering-backend:latest
docker push ayush257raj/food-ordering-frontend:latest
```

`scripts/push-images.sh` is also present. Its `docker info` authentication check may not recognize Docker Desktop login state in this environment; the direct `docker push` commands above were used and succeeded.

### Docker Compose

[`docker-compose.yml`](docker-compose.yml) defines five services on a private Compose network and stores MySQL and Grafana data in named volumes.

| Service | Host URL/port | Notes |
|---|---|---|
| Frontend | `http://localhost:8088` | Nginx and Angular; proxy target is Compose service `backend:8080` |
| Backend | Internal `backend:8080` | Not published directly to the host |
| MySQL | Internal `mysql:3306` | Not published to the host; volume `mysql-data` |
| Prometheus | `http://localhost:9090` | Uses `prometheus/prometheus-compose.yml` |
| Grafana | `http://localhost:3001` | Container port 3000; persistent `grafana-data` volume |

Start/check the local stack:

```bash
docker compose up --build -d
docker compose ps
```

Compose defaults are development placeholders from `.env.example`. Set local overrides in an untracked `.env`; do not commit real credentials. The current Grafana password is set locally and is intentionally not repeated in this README.

### Kind and Kubernetes deployment

The verified cluster is `kind-dev-cluster`, with node `dev-cluster-control-plane` on Kubernetes v1.34.0. It has a default `standard` StorageClass backed by the local-path provisioner. Check the current context before applying anything:

```bash
kind get clusters
kubectl config current-context
kubectl get nodes
kubectl cluster-info
```

The repository does not include a Kind cluster creation config. A new plain Kind cluster can be created with `kind create cluster --name dev-cluster`, but that command was not used for this verified deployment; confirm a default StorageClass/provisioner exists before applying the MySQL PVC.

Before deployment, replace the development placeholders in `k8s/02-secret.yaml` with local values. The Secret uses `stringData`; Kubernetes Secret objects are not encrypted merely because values are represented as Secrets. Do not commit real credentials, enable encryption at rest for a real cluster, and restrict RBAC access.

Deploy from the repository root in the Ubuntu/WSL environment whose current context is `kind-dev-cluster`:

```bash
bash k8s/deploy.sh
kubectl get pods,services,deployments,pvc -n food-ordering
kubectl get events -n food-ordering --sort-by=.lastTimestamp
```

The script applies the namespace, ConfigMap and Secret, PVC, MySQL, backend, frontend, and Prometheus in dependency order, waiting for each Deployment rollout. It does not apply the optional Ingress file; the frontend Service is NodePort 30080. In this WSL Kind setup the verified access method is port-forwarding:

```bash
kubectl port-forward -n food-ordering service/frontend 18088:80
```

Open `http://localhost:18088`. Keep the port-forward process running. In a separate WSL terminal, forward Prometheus:

```bash
kubectl port-forward -n food-ordering service/prometheus 19090:9090
```

### Kubernetes resources and configuration

| Resource | Manifest | Configuration |
|---|---|---|
| Namespace | `k8s/00-namespace.yaml` | `food-ordering` |
| ConfigMap | `k8s/01-configmap.yaml` | MySQL service host/database, backend port, JDBC URL |
| Secret | `k8s/02-secret.yaml` | MySQL root/app credentials and Spring datasource credentials; replace placeholders locally |
| MySQL PVC | `k8s/03-database-pvc.yaml` | 2Gi, ReadWriteOnce, default StorageClass |
| MySQL Deployment and Service | `k8s/04-database.yaml` | MySQL 8.4, ClusterIP, PVC mount, startup/readiness/liveness checks |
| Backend Deployment and Service | `k8s/05-backend.yaml` | Published backend image, MySQL wait init container, ClusterIP |
| Frontend Deployment and Service | `k8s/06-frontend.yaml` | Two replicas, published frontend image, NodePort 30080 |
| Optional Ingress | `k8s/07-ingress.yaml` | Requires an ingress controller; not applied by `k8s/deploy.sh` |
| Prometheus ConfigMap, Deployment, Service | `k8s/08-prometheus.yaml` | In-cluster scrape of backend Service DNS |

| Workload | Requests | Limits | Probes |
|---|---|---|---|
| MySQL | 100m CPU, 256Mi memory | 1 CPU, 1Gi memory | MySQL startup, readiness, liveness |
| Backend | 100m CPU, 128Mi memory | 500m CPU, 512Mi memory | `/health` startup, readiness, liveness |
| Frontend | 50m CPU, 64Mi memory | 250m CPU, 128Mi memory | HTTP `/` readiness and liveness |
| Prometheus | 100m CPU, 128Mi memory | 500m CPU, 512Mi memory | `/-/ready`, `/-/healthy` |

Check the deployed resources and the bound MySQL claim:

```bash
kubectl get pods -n food-ordering
kubectl get services -n food-ordering
kubectl get deployments -n food-ordering
kubectl get pvc -n food-ordering
```

### Application routes

For the deployed Kind app, use the frontend port-forward URL `http://localhost:18088`. The same-origin Nginx proxy sends these requests to the backend:

| Request | Purpose |
|---|---|
| `GET /api/menu` | Returns the three sample menu items |
| `POST /api/orders` | Accepts a demo order with an `items` array and returns a demo order ID |
| `GET /health` | Backend liveness/readiness endpoint; returns `{"status":"ok"}` |
| `GET /actuator/health` | Spring Boot Actuator health; observed status `UP` |
| `GET /actuator/prometheus` | Micrometer Prometheus metrics |

Example API verification:

```bash
curl --fail http://localhost:18088/health
curl --fail http://localhost:18088/api/menu
curl --fail -X POST http://localhost:18088/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl --fail http://localhost:18088/actuator/health
curl --fail http://localhost:18088/actuator/prometheus
```

Or use `BASE_URL=http://localhost:18088 bash scripts/test-api.sh`. For Compose, that script defaults to `http://localhost:8088`.

### MySQL persistence verification

The current app's demo orders are in-memory. To verify the database volume independently, `scripts/test-mysql-persistence.sh` creates a temporary table/row, deletes only the MySQL Pod, waits for its replacement, verifies the row remains, and drops the temporary table:

```bash
bash scripts/test-mysql-persistence.sh
```

This persistence test passed against the deployed Kind cluster. The PVC was Bound at 2Gi before and after the MySQL Pod restart.

## Question 2: Prometheus and Grafana

### Prometheus configuration and target

The backend includes Spring Boot Actuator and `micrometer-registry-prometheus`. `application.properties` exposes `/actuator/prometheus` and enables HTTP server request histograms. The Kubernetes Prometheus configuration in `k8s/08-prometheus.yaml` scrapes:

```text
backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
```

[`prometheus/prometheus.yml`](prometheus/prometheus.yml) documents the same Kubernetes target. Compose uses [`prometheus/prometheus-compose.yml`](prometheus/prometheus-compose.yml), which scrapes `backend:8080` on the Compose network.

The Kubernetes target was runtime-verified as `UP` with job `food-ordering-spring`. The live response included `http_server_requests_seconds_count` and `http_server_requests_seconds_bucket` metric series.

### Required PromQL queries

Run these in Prometheus at `http://localhost:19090` or Grafana Explore after the port-forwards are active.

**1. HTTP request rate**

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Measures the average number of instrumented HTTP requests per second over the last five minutes. This includes health and metrics requests; the alert below filters to `/api/*` so probes do not satisfy its traffic safeguard.

**2. 95th percentile response latency**

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

Estimates the 95th percentile HTTP server response time, in seconds, from Micrometer histogram buckets.

**3. HTTP 5xx response rate**

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Measures 5xx responses per second. When no 5xx series exist, this exact assignment query returns an empty vector; the dashboard panel adds `or vector(0)` so the visual panel displays zero instead of an empty plot.

Observed live sample results during verification were approximately 0.217 requests/second, 0.013 seconds p95, 0 5xx responses/second (dashboard fallback), and `up=1`. These values vary with traffic and time range.

### Grafana datasource and dashboard

Grafana runs in the Compose stack at `http://localhost:3001`. Its datasource is provisioned by `monitoring/grafana/provisioning/datasources/prometheus.yml` and reads `GRAFANA_PROMETHEUS_URL`. The Compose default is `http://prometheus:9090`. For this Kind/WSL deployment, point it at the Prometheus port-forward and recreate only Grafana:

```bash
GRAFANA_PROMETHEUS_URL=http://host.docker.internal:19090 \
  docker compose up -d --no-deps --force-recreate grafana
```

The datasource health API returned `OK`, and the Grafana datasource proxy returned Kubernetes `up=1` and HTTP request-rate data. Use the password configured in your local environment; it is deliberately not stored in this README.

Provisioned dashboard: **Food Ordering Application Performance** (`monitoring/grafana/dashboards/food-ordering-performance.json`). Panels:

1. HTTP request rate over time.
2. 95th percentile HTTP response latency.
3. HTTP 5xx response rate (zero fallback when no 5xx series exist).
4. Backend scrape availability using Prometheus `up`. This is endpoint availability, not Kubernetes Pod readiness. No kube-state-metrics exporter is deployed in this setup.

The dashboard UID is `food-ordering-performance`. Dashboard provisioning is loaded by `monitoring/grafana/provisioning/dashboards/dashboards.yml`.

### High-latency alert

The provisioned rule **Food Ordering API high latency** is in `monitoring/grafana/provisioning/alerting/food-ordering-alerts.yml`.

| Setting | Value |
|---|---|
| Evaluation interval | 1 minute |
| Pending duration | 2 minutes |
| Threshold | 5-minute p95 latency > 1 second |
| Minimum traffic | `/api/*` request rate > 0.1 requests/second |
| No data / evaluation errors | `NoData` / `Error` |
| Labels | `severity=warning`, `service=food-ordering` |

The rule scopes both latency and the traffic floor to `/api/*`; health probes and Prometheus scrapes do not satisfy the minimum-traffic condition. The rule was found through Grafana's provisioning API. The datasource and Prometheus query are live. **A controlled high-latency firing test and browser inspection of the rule's evaluation state have not been completed.** `scripts/generate-load.sh` can generate normal API traffic but does not inject latency. Demonstrate firing only in a disposable environment with a temporary delay proxy/test injector; do not add permanent delay behavior to the application. External email delivery is not configured or required by the assignment.

## Verified results and pending items

The following table distinguishes checks actually observed from items still requiring evidence or manual review.

| Requirement/check | Status | Observed result |
|---|---|---|
| Compose services | **PASS** | Backend, frontend, MySQL, Prometheus, Grafana ran; frontend/MySQL/backend reported healthy |
| Backend `/health` fix | **PASS** | Added the missing Spring route; rebuilt and recreated only backend; HTTP 200 |
| Compose menu/order/metrics | **PASS** | Menu, demo order, health, and metrics endpoints responded successfully |
| Docker images | **PASS** | Both requested tags pushed and registry manifests verified |
| Kind cluster | **PASS** | Context `kind-dev-cluster`; node `dev-cluster-control-plane` Ready, Kubernetes v1.34.0 |
| Kubernetes workloads | **PASS** | MySQL, backend, Prometheus 1/1; frontend 2/2; all Running/Ready at last check |
| MySQL PVC | **PASS** | `mysql-data` Bound, 2Gi, StorageClass `standard`; temporary row survived Pod restart |
| Kubernetes API through frontend | **PASS** | Health, menu, order, Actuator health, and Prometheus metrics returned responses |
| Prometheus scrape and queries | **PASS** | Backend target UP; required counters/buckets and query results observed |
| Grafana datasource/dashboard/rule provisioning | **PASS** | Datasource health API `OK`; dashboard and alert rule found; proxy returned Kubernetes metrics |
| Kubernetes frontend browser check | **PENDING** | API path verified, but user browser confirmation for this Kind deployment has not been recorded |
| Grafana panel/browser and alert evaluation review | **PENDING** | API/config checked; visual panel and evaluation state need browser review |
| Controlled alert firing | **PENDING** | No temporary high-latency test has been run |
| Screenshot evidence | **MISSING** | No image screenshots are present under `evidence/` |
| Automated unit tests | **NOT RUN** | No backend/frontend test source files were present in the repository listing; backend Docker packaging used `-DskipTests` |
| Progress/final report files | **MISSING** | `IMPLEMENTATION_PROGRESS.md` and `FINAL_VERIFICATION_REPORT.md` were not present in this checkout during this README audit |

## Evidence

The only file currently present in `evidence/` is `evidence/README.md`; **there are no screenshots to embed yet**. The following evidence items are therefore missing and must be captured from the real environment before submission:

| Evidence requested by the assignment | Status |
|---|---|
| Docker images built and Docker Hub pushes | Missing screenshot/command capture |
| Kubernetes Pods and Services | Missing screenshot/command capture |
| MySQL PVC Bound and persistence test | Missing screenshot/command capture |
| Frontend showing menu and successful order | Missing screenshot |
| Menu API, order API, health, and Prometheus metrics | Missing command output capture |
| Prometheus scrape target UP | Missing screenshot |
| All three PromQL results | Missing screenshots |
| Grafana dashboard with all four panels | Missing screenshot |
| Grafana alert rule and evaluation state | Missing screenshot |
| Controlled alert firing | Missing screenshot/evidence; test not run |

Capture genuine screenshots/outputs and place them in `evidence/`; do not create illustrative images and label them as runtime evidence. The existing `evidence/README.md` is a checklist, not proof of deployment. Its last paragraph predates the live deployment and Docker Hub push documented here; no screenshot files have been added yet.

## Cleanup

`docker compose down` stops/removes Compose containers while keeping named volumes. **Do not add `-v` unless you intend to permanently delete the local MySQL and Grafana data.**

```bash
docker compose down
```

**Warning: deleting the namespace removes its resources and MySQL PVC; the local-path provisioner may delete the database data.** Only run this when you intend to discard the Kubernetes deployment and its database contents:

```bash
kubectl delete namespace food-ordering
```

**Warning: deleting the Kind cluster deletes all workloads and cluster storage.** Only run this when the entire local cluster can be discarded:

```bash
kind delete cluster --name dev-cluster
```

## Repository structure

```text
.
├── backend/                 Spring Boot application, Maven build, Dockerfile
├── frontend/                Angular application, Nginx config, Dockerfile
├── k8s/                     Namespace, configuration, database, app, and Prometheus manifests
├── monitoring/grafana/      Datasource, dashboard, and alert provisioning
├── prometheus/              Kubernetes and Compose scrape configurations
├── scripts/                 Image, API, persistence, load, and deployment helpers
├── evidence/                Evidence checklist; screenshots are currently absent
├── docker-compose.yml       Five-service local environment
├── .env.example             Safe development placeholders
└── README.md                Setup, verification, and submission guide
```

`IMPLEMENTATION_PROGRESS.md` was not present in the working tree during this documentation update. The verification statuses above were checked against the live Kind/Grafana endpoints and recorded command outputs available during this session. `FINAL_VERIFICATION_REPORT.md` is also not present.

## Submission

The repository identified for this submission is [itsRajbro/SSED-ESE-Set-B](https://github.com/itsRajbro/SSED-ESE-Set-B). The assignment names [atindeRR/SSED-ESE-Set-B](https://github.com/atindeRR/SSED-ESE-Set-B) as the instructor repository and requires a fork and pull request to it. Confirm the current course submission target before opening the PR.

Before submission:

- [ ] Capture and add the missing evidence listed above.
- [ ] Review all Secret placeholders and ensure no credentials or tokens are committed.
- [ ] Confirm the Kubernetes frontend in a browser and inspect Grafana panels and the alert evaluation state.
- [ ] Optionally run a controlled latency demonstration in a disposable environment and capture it.
- [ ] Create a final verification report with the actual results and remaining limitations.
- [ ] Commit and push the reviewed changes to your fork, then open the required instructor pull request.
- [ ] Include your name, university roll number, deployment URLs, and completion summary in the PR description; do not add credentials.
- [ ] Submit the repository, PR, source/configuration, evidence, and README to Moodle as required by the paper.

Example Git workflow after reviewing the changes (replace `<branch>` with the intended branch):

```bash
git status
git add README.md
git commit -m "Document verified Kubernetes and monitoring deployment"
git push origin <branch>
```