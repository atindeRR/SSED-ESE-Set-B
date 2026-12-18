# Deployment and Monitoring of an Online Food Ordering System (SSED ESE Set B)

## Student Details

| Particular | Details |
|---|---|
| **Name** | Shiksha Agarwal |
| **Registration / University Roll Number** | `202401100400175` |
| **Class and Section** | CSE AIML-C |
| **Subject** | SSED (`AI316B`) |
| **Examination** | ESE |
| **Question Paper** | Set B |
| **Project Title** | Deployment and Monitoring of an Online Food Ordering System |
| **GitHub Fork** | https://github.com/ShikshaAgrawal/SSED-ESE-Set-B |
| **Working Branch** | `ese-set-b-202401100400175` |
| **Pull Request** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/28 |
| **Original Question Paper** | [docs/QUESTION_PAPER.md](docs/QUESTION_PAPER.md) |
| **Project Report (PDF)** | [docs/Shiksha_Agarwal_202401100400175_SSED_ESE_Set_B_Report.pdf](docs/Shiksha_Agarwal_202401100400175_SSED_ESE_Set_B_Report.pdf) |

---

## Project Overview

This repository contains the complete containerization, Kubernetes deployment, performance monitoring, dashboarding, and latency alerting implementation for the **Campus Eats — Online Food Ordering System** (`SSED ESE Set B`).

Customers can browse a live MySQL-backed food menu (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`, `Paneer Tikka Wrap`, `Cold Coffee`), add items to an interactive cart or place single-click demo orders, and view persisted order confirmations. The Spring Boot backend exposes `/health` probes and `/actuator/prometheus` Micrometer HTTP histogram metrics, which are scraped by Prometheus and visualized in Grafana alongside a P95 response latency alert rule.

---

## System Architecture

![Online Food Ordering System Architecture](docs/architecture-diagram.png)

---

## Technology Stack

| Layer | Technology / Version | Purpose |
|---|---|---|
| **Frontend** | Angular 18 + Nginx `1.27-alpine` | Single-page UI and reverse proxy (`/api/`, `/health`, `/actuator/`) |
| **Backend** | Java 17 + Spring Boot `3.3.5` (Web, JDBC, Actuator) | REST API (`/api/menu`, `/api/orders`, `/health`) and Micrometer metrics |
| **Database** | MySQL `8.4` (`mysql-connector-j`) | Persistent menu items and order records |
| **Containerization** | Docker Multi-Stage Builds (`node:20-alpine`, `maven:3.9-eclipse-temurin-17`, `eclipse-temurin:17-jre`) | Reproducible `linux/arm64` runtime images |
| **Orchestration** | Kubernetes (`Minikube v1.37.0`, `linux/arm64`) | Namespace `food-ordering`, Deployments, Services, ConfigMap, Secret, PVC, Ingress |
| **Metrics & Monitoring** | Prometheus `v2.55.1` + `kube-state-metrics v2.13.0` | Scraping `/actuator/prometheus` and Pod readiness metrics |
| **Visualization & Alerting** | Grafana `11.3.0` | `Food Ordering Application Performance` dashboard + P95 latency alert rule |

---

## Repository Structure

```text
SSED-ESE-Set-B/
├── .env.example
├── .gitignore
├── README.md
├── docker-compose.yml
├── backend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java
│       └── resources/
│           ├── application.properties
│           ├── schema.sql
│           └── data.sql
├── frontend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── angular.json
│   ├── nginx.conf
│   ├── package.json
│   ├── package-lock.json
│   └── src/
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── prometheus/
│   ├── prometheus.yml
│   └── k8s-prometheus.yaml
├── grafana/
│   ├── README.md
│   ├── k8s-grafana.yaml
│   ├── food-ordering-dashboard.json
│   └── alert-rule.json
└── docs/
    ├── QUESTION_PAPER.md
    ├── architecture-diagram.png
    ├── Shiksha_Agarwal_202401100400175_SSED_ESE_Set_B_Report.pdf
    ├── Shiksha_Agarwal_202401100400175_SSED_ESE_Set_B_Report.docx
    ├── evidence/
    └── screenshots/
```

---

## Prerequisites

- Docker Desktop / Docker Engine (authenticated to Docker Hub)
- `kubectl` (`v1.37+`) and a running Kubernetes cluster (`Minikube v1.37.0` verified)
- `curl` for endpoint verification
- `ingress-nginx` addon enabled on Minikube (optional; NodePort `30081` and `kubectl port-forward` also provided)

---

## Q1 Part A — Docker Containerization & Registry Publication

### Build Images

```bash
# Build Angular + Nginx frontend multi-stage image
docker build -t shikshaagrawal/food-ordering-frontend:v1 ./frontend

# Build Spring Boot multi-stage image
docker build -t shikshaagrawal/food-ordering-backend:v1 ./backend

# Verify local images
docker images | grep food-ordering
```

### Push Images to Docker Hub

```bash
docker push shikshaagrawal/food-ordering-frontend:v1
docker push shikshaagrawal/food-ordering-backend:v1
```

### Published Container Images

| Component | Image & Tag | Docker Hub Registry URL | Digest / Verified Status |
|---|---|---|---|
| **Frontend** | `shikshaagrawal/food-ordering-frontend:v1` | https://hub.docker.com/r/shikshaagrawal/food-ordering-frontend | Active (`21.9 MB` compressed) |
| **Backend** | `shikshaagrawal/food-ordering-backend:v1` | https://hub.docker.com/r/shikshaagrawal/food-ordering-backend | Active (`159 MB` compressed) |

---

## Q1 Part B — Kubernetes Deployment

### 1. Cluster Verification

```bash
kubectl config current-context
kubectl get nodes -o wide
kubectl get storageclass
```

### 2. Secret Configuration (Safe Setup)

`k8s/02-secret.yaml` provides template placeholders (`change-me` / `change-root-me`). Before production deployment, override credentials imperatively without committing private secrets:

```bash
kubectl create secret generic mysql-secret -n food-ordering \
  --from-literal=MYSQL_USER=food \
  --from-literal=MYSQL_PASSWORD='<your-strong-password>' \
  --from-literal=MYSQL_ROOT_PASSWORD='<your-strong-root-password>' \
  --dry-run=client -o yaml | kubectl apply -f -
```

### 3. Apply Manifests in Dependency Order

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

### 4. Verify Rollouts & Resources

```bash
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
kubectl get all,pvc,cm,secret,ingress -n food-ordering
```

### 5. MySQL Persistence Configuration & Verification

- `k8s/03-database-pvc.yaml` provisions a `1Gi` `ReadWriteOnce` claim (`mysql-pvc`) using the cluster's default `standard` StorageClass (`k8s.io/minikube-hostpath`), mounted at `/var/lib/mysql`.
- Persistence across Pod restart was verified by deleting the `mysql` Pod (`kubectl delete pod -n food-ordering -l app=mysql`) and confirming previously submitted order `FOOD-1797583755159` remained retrievable via `GET /api/orders` after MySQL restarted (`docs/evidence/mysql-persistence-test.txt`).

---

## Application Access & API Verification

### Port-Forward Commands (Examiner Reproduction on macOS Minikube)

Because Minikube with Docker Desktop on macOS runs inside an isolated VM bridge network (`192.168.49.2`), use `kubectl port-forward` to access all services cleanly on `localhost`:

```bash
kubectl port-forward -n food-ordering svc/frontend 8090:80
kubectl port-forward -n food-ordering svc/backend 8091:8080
```

| Service | Local URL | In-Cluster Service DNS / NodePort |
|---|---|---|
| **Web Application (UI)** | http://localhost:8090 | `frontend.food-ordering.svc.cluster.local:80` (NodePort `30081` / Ingress `/`) |
| **Backend Health** | http://localhost:8090/health | `backend.food-ordering.svc.cluster.local:8080/health` |
| **Menu API** | http://localhost:8090/api/menu | `backend.food-ordering.svc.cluster.local:8080/api/menu` |
| **Orders API** | http://localhost:8090/api/orders | `backend.food-ordering.svc.cluster.local:8080/api/orders` |
| **Prometheus Metrics** | http://localhost:8091/actuator/prometheus | `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` |

### Functional & API Tests

```bash
# 1. Health check (verifies backend + MySQL SELECT 1)
curl -i http://localhost:8090/health
# Expected: HTTP/1.1 200  {"status":"ok","database":"up"}

# 2. Menu retrieval
curl -i http://localhost:8090/api/menu
# Expected: HTTP/1.1 200  [{"id":1,"name":"Margherita Pizza",...}, ...]

# 3. Demo order submission
curl -i -X POST http://localhost:8090/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Shiksha Agarwal","items":[{"id":1,"name":"Margherita Pizza","price":249,"quantity":1},{"id":5,"name":"Cold Coffee","price":99,"quantity":1}]}'
# Expected: HTTP/1.1 201  {"message":"Demo order received","orderId":"FOOD-...","totalAmount":348,"status":"CONFIRMED",...}

# 4. Verify persisted orders in MySQL
curl -i http://localhost:8090/api/orders
```

---

## Q2 Part A — Spring Boot Metrics & Prometheus

### 1. Actuator & Micrometer Instrumentation

Enabled in `backend/src/main/resources/application.properties`:
- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.endpoint.health.probes.enabled=true`
- `management.prometheus.metrics.export.enabled=true`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true`
- `management.metrics.distribution.slo.http.server.requests=50ms,100ms,250ms,500ms,1s,2s,5s`

### 2. Deploy & Access Prometheus

```bash
kubectl apply -f prometheus/k8s-prometheus.yaml
kubectl rollout status deployment/prometheus -n food-ordering
kubectl port-forward -n food-ordering svc/prometheus 9091:9090
```

- **Prometheus UI:** http://localhost:9091
- **Prometheus Targets:** http://localhost:9091/targets — `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`), `kube-state-metrics`, and `prometheus` are all `UP`.

### 3. Mandatory PromQL Queries & Interpretations

| Query | PromQL Expression | Verified Output | Interpretation |
|---|---|---|---|
| **1. HTTP Request Rate** | `sum(rate(http_server_requests_seconds_count[5m]))` | `0.308 req/s` | Total HTTP requests per second handled by the backend, averaged over a 5-minute rate window. |
| **2. P95 HTTP Response Latency** | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `0.028 s` (`27.9 ms` normal) | Estimates the response latency (in seconds) below which 95% of HTTP requests complete, computed by aggregating Micrometer histogram buckets (`le`). |
| **3. HTTP 5xx Response Rate** | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Empty (`0` errors) | Measures server-side 5xx errors per second. When no 5xx responses occur, Prometheus returns an empty series; the Grafana panel appends `or vector(0)` so zero errors display cleanly at `0 req/s`. |

---

## Q2 Part B — Grafana Dashboard

### Deploy & Access Grafana

```bash
kubectl apply -f grafana/k8s-grafana.yaml
kubectl rollout status deployment/grafana -n food-ordering
kubectl port-forward -n food-ordering svc/grafana 3002:3000
```

- **Grafana UI:** http://localhost:3002
- **Datasource:** `Prometheus` (`uid: prometheus-ds`, URL: `http://prometheus.food-ordering.svc.cluster.local:9090`) — verified `OK` via `Save & test`.
- **Dashboard Title:** `Food Ordering Application Performance` ([grafana/food-ordering-dashboard.json](grafana/food-ordering-dashboard.json))

### Dashboard Panels

1. **HTTP Request Rate (req/s):** `sum(rate(http_server_requests_seconds_count[5m]))`
2. **P95 HTTP Response Latency (s):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` (with `1 s` red SLA threshold line)
3. **HTTP 5xx Response Rate (req/s):** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`
4. **Backend Pod Readiness & Availability:** `kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}` (`kube-state-metrics`) + `up{job="food-ordering-spring"}` (scrape availability)

### Reproducing Dashboard Import

1. Open http://localhost:3002 -> **Dashboards -> New -> Import**.
2. Upload [`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json).
3. Select the `Prometheus` data source and click **Import**.

---

## Q2 Part C — Grafana Alerting

- **Rule Name:** `Food Ordering - High P95 Response Latency` ([grafana/alert-rule.json](grafana/alert-rule.json))
- **Evaluation Group / Interval:** `food-ordering-latency-alerts` / `30s`
- **Pending Duration (`for`):** `2m` (2 consecutive minutes)
- **Condition:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - `C`: `$A > 1 && $B > 0.1`
- **False-Positive Protection:** Requires minimum traffic `$B > 0.1` req/s and sets `noDataState: OK`, preventing false alerts during zero-traffic intervals.
- **Controlled Demonstration (`Normal -> Pending -> Firing -> Normal`):** Verified using `/api/menu?delayMs=1550` (`docs/evidence/alert-demonstration.txt`):
  - Normal: `P95 = 0.0599s`, state `inactive`
  - Pending (`t=30s`): `P95 = 1.728s`, state `pending`
  - Firing (`t=156s`, >2m): `P95 = 1.767s`, state `firing`
  - Recovery (`t=217s` after restoring fast `/api/menu` requests): `P95 = 0.0672s`, state `inactive`

---

## Screenshots & Verification Evidence

| Evidence | File |
|---|---|
| GitHub Fork | [docs/screenshots/01-github-fork.png](docs/screenshots/01-github-fork.png) |
| Docker Hub Repositories | [docs/screenshots/07-container-registry.png](docs/screenshots/07-container-registry.png) |
| Frontend Application | [docs/screenshots/16-frontend-application.png](docs/screenshots/16-frontend-application.png) |
| Menu Loaded from MySQL | [docs/screenshots/17-menu-loaded.png](docs/screenshots/17-menu-loaded.png) |
| Demo Order Confirmation | [docs/screenshots/18-successful-demo-order.png](docs/screenshots/18-successful-demo-order.png) |
| `/actuator/prometheus` Metrics | [docs/screenshots/22-prometheus-metrics-endpoint.png](docs/screenshots/22-prometheus-metrics-endpoint.png) |
| Prometheus Targets (`UP`) | [docs/screenshots/23-prometheus-target-up.png](docs/screenshots/23-prometheus-target-up.png) |
| PromQL Query 1 (Request Rate) | [docs/screenshots/24-promql-request-rate.png](docs/screenshots/24-promql-request-rate.png) |
| PromQL Query 2 (P95 Latency) | [docs/screenshots/25-promql-p95-latency.png](docs/screenshots/25-promql-p95-latency.png) |
| PromQL Query 3 (5xx Rate) | [docs/screenshots/26-promql-5xx-rate.png](docs/screenshots/26-promql-5xx-rate.png) |
| Grafana Data Source (`OK`) | [docs/screenshots/27-grafana-data-source.png](docs/screenshots/27-grafana-data-source.png) |
| Grafana Dashboard | [docs/screenshots/28-grafana-complete-dashboard.png](docs/screenshots/28-grafana-complete-dashboard.png) |
| Grafana Alert Config | [docs/screenshots/29-grafana-alert-configuration.png](docs/screenshots/29-grafana-alert-configuration.png) |
| Grafana Alert Pending | [docs/screenshots/30-grafana-alert-pending.png](docs/screenshots/30-grafana-alert-pending.png) |
| Grafana Alert Evaluation (Normal) | [docs/screenshots/30-grafana-alert-evaluation.png](docs/screenshots/30-grafana-alert-evaluation.png) |
| Grafana Alert Firing | [docs/screenshots/31-grafana-alert-demonstration.png](docs/screenshots/31-grafana-alert-demonstration.png) |
| GitHub Commits | [docs/screenshots/33-github-commits.png](docs/screenshots/33-github-commits.png) |
| GitHub Pull Request (#28) | [docs/screenshots/34-github-pull-request.png](docs/screenshots/34-github-pull-request.png) |
| Raw CLI & API Evidence Logs | [docs/evidence/](docs/evidence/) |

---

## Final Marking Scheme Audit

### Q1 — 50 Marks

| Requirement | Marks | Implementation File | Verification Evidence | Status |
|---|---:|---|---|---|
| Frontend and backend Dockerfiles and builds | 6 | `frontend/Dockerfile`, `backend/Dockerfile`, `frontend/nginx.conf` | `docs/evidence/docker-frontend-build.log`, `docs/evidence/docker-backend-build.log` | VERIFIED |
| Image tagging and registry publication | 4 | `shikshaagrawal/food-ordering-frontend:v1`, `shikshaagrawal/food-ordering-backend:v1` | `docs/evidence/docker-images.txt`, `docs/evidence/docker-frontend-push.log`, `docs/evidence/docker-backend-push.log`, `docs/screenshots/07-container-registry.png` | VERIFIED |
| Namespace, Deployments and Services | 10 | `k8s/00-namespace.yaml`, `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` | `docs/evidence/k8s-all.txt`, `docs/evidence/k8s-deployments.txt`, `docs/evidence/k8s-services.txt` | VERIFIED |
| ConfigMap and Secret | 4 | `k8s/01-configmap.yaml`, `k8s/02-secret.yaml` | `docs/evidence/k8s-config-secret.txt` (metadata only, no secrets exposed) | VERIFIED |
| MySQL PVC and persistence | 4 | `k8s/03-database-pvc.yaml`, `backend/src/main/resources/schema.sql`, `data.sql` | `docs/evidence/k8s-pvc.txt`, `docs/evidence/mysql-persistence-test.txt` | VERIFIED |
| Application exposure and connectivity | 4 | `k8s/06-frontend.yaml` (`NodePort 30081`), `k8s/07-ingress.yaml`, `frontend/nginx.conf` | `docs/evidence/k8s-ingress.txt`, `docs/evidence/api-verification.txt`, `docs/screenshots/16-frontend-application.png` | VERIFIED |
| Resource requests, limits and probes | 4 | `k8s/04-database.yaml`, `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` | `docs/evidence/k8s-backend-describe.txt` | VERIFIED |
| Demonstration and deployment evidence | 4 | `backend/src/main/java/edu/lab/food/MenuController.java`, `frontend/src/main.ts` | `docs/screenshots/17-menu-loaded.png`, `docs/screenshots/18-successful-demo-order.png`, `docs/evidence/api-verification.txt` | VERIFIED |
| Documentation and submission quality | 4 | `README.md`, `docs/QUESTION_PAPER.md`, `docs/Shiksha_Agarwal_202401100400175_SSED_ESE_Set_B_Report.pdf` | `docs/screenshots/01-github-fork.png`, `33-github-commits.png`, `34-github-pull-request.png` | VERIFIED |

### Q2 — 50 Marks

| Requirement | Marks | Implementation File | Verification Evidence | Status |
|---|---:|---|---|---|
| Actuator and Prometheus metrics | 6 | `backend/pom.xml`, `backend/src/main/resources/application.properties` | `docs/evidence/prometheus-metrics-sample.txt`, `docs/screenshots/22-prometheus-metrics-endpoint.png` | VERIFIED |
| Prometheus scraping and target verification | 6 | `prometheus/prometheus.yml`, `prometheus/k8s-prometheus.yaml` | `docs/evidence/prometheus-targets.txt`, `docs/screenshots/23-prometheus-target-up.png` | VERIFIED |
| Three PromQL queries and explanations | 8 | `README.md`, `prometheus/prometheus.yml` | `docs/evidence/promql-results.txt`, `docs/screenshots/24-promql-request-rate.png`, `25-promql-p95-latency.png`, `26-promql-5xx-rate.png` | VERIFIED |
| Grafana data source and dashboard | 15 | `grafana/k8s-grafana.yaml`, `grafana/food-ordering-dashboard.json` | `docs/screenshots/27-grafana-data-source.png`, `docs/screenshots/28-grafana-complete-dashboard.png` | VERIFIED |
| Alert configuration and demonstration | 10 | `grafana/alert-rule.json`, `grafana/README.md` | `docs/evidence/alert-demonstration.txt`, `docs/screenshots/29-grafana-alert-configuration.png`, `30-grafana-alert-pending.png`, `31-grafana-alert-demonstration.png`, `30-grafana-alert-evaluation.png` | VERIFIED |
| Documentation and evidence | 5 | `README.md`, `grafana/README.md`, `docs/` | `docs/Shiksha_Agarwal_202401100400175_SSED_ESE_Set_B_Report.pdf`, `docs/evidence/`, `docs/screenshots/` | VERIFIED |

---

## Known Limitations

- **macOS Minikube Docker Driver Networking:** Because Minikube runs inside Docker Desktop's Linux VM (`192.168.49.2`), NodePorts (`30081`, `30091`, `30301`) and Ingress routes are accessed from the host browser using `kubectl port-forward` (or `minikube service` / `minikube tunnel`).
- **Docker Hub Pull Rate Limiting:** Anonymous pulls from inside Minikube triggered HTTP `429 Too Many Requests` for `mysql:8.4`. Resolved by pulling `mysql:8.4` via authenticated Docker Desktop, loading images into Minikube, and configuring `imagePullPolicy: IfNotPresent`.
- **CLI Screenshot Capture:** Terminal build and `kubectl` outputs are preserved verbatim in `docs/evidence/` raw log files rather than artificially generated terminal PNGs; all web UI, Prometheus, Grafana, Docker Hub, and GitHub screenshots are genuine headless Google Chrome captures.

---

## Troubleshooting

- **Backend `StartupProbe` / MySQL connection failure:** Verify `mysql` Pod is `1/1 Running` (`kubectl logs -n food-ordering -l app=mysql`) and `SPRING_DATASOURCE_URL` includes `allowPublicKeyRetrieval=true&useSSL=false`.
- **No P95 data in Grafana:** Ensure `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is set in `application.properties` and generate API requests to `/api/menu`.
- **Port already in use during port-forward:** Change the local port (e.g., `8090:80`) without changing the target Service port.

---

## Cleanup Commands (For Post-Evaluation Only)

```bash
kubectl delete -f grafana/k8s-grafana.yaml --ignore-not-found
kubectl delete -f prometheus/k8s-prometheus.yaml --ignore-not-found
kubectl delete -f k8s/ --ignore-not-found
```
