# Solution — SET B: Online Food Ordering System on Kubernetes (SSED AI316B)

| | |
|---|---|
| Student | **Upwan Singh** — University roll number **202401100400200** |
| GitHub fork | https://github.com/UpwanSingh/SSED-ESE-Set-B |
| Backend image | [`upwan/food-ordering-backend:1.0.0`](https://hub.docker.com/r/upwan/food-ordering-backend) (linux/amd64 + linux/arm64) |
| Frontend image | [`upwan/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/upwan/food-ordering-frontend) (linux/amd64 + linux/arm64) |
| Cluster used | Docker Desktop Kubernetes (kind provisioner, v1.36, arm64), default StorageClass `standard` |
| Application URL | http://localhost:8081 (port-forward) — NodePort `30081` — Ingress host `food.local` |
| Prometheus | http://localhost:9091 (port-forward) — NodePort `30091` |
| Grafana | http://localhost:3031 (port-forward) — NodePort `30031` — user `admin` / `admin123` |

The original question paper is kept unchanged in [QUESTION-PAPER.md](QUESTION-PAPER.md). This file documents the solution,
the commands used and the verification evidence (screenshots in [`docs/screenshots`](docs/screenshots),
command output in [`docs/evidence`](docs/evidence)).

**Evidence checklist (PDF):** [docs/Upwan_Singh_202401100400200_SSED_Evening_Set_B.pdf](docs/Upwan_Singh_202401100400200_SSED_Evening_Set_B.pdf)
— all 33 checklist items, with the screenshots organised by item in [`screenshots/`](screenshots)
(`Q1-Docker`, `Q1-Kubernetes`, `Q2-Prometheus`, `Q2-Grafana`, `Q2-Alerting`, `Submission`).

## Repository layout

```
backend/                Spring Boot API (Java 17) + multi-stage Dockerfile
frontend/               Angular 18 UI served by Nginx + multi-stage Dockerfile
k8s/                    Q1 manifests: namespace, configmap, secret, PVC, MySQL, backend, frontend, ingress
monitoring/             Q2 manifests (kustomize): Prometheus, kube-state-metrics, Grafana (+ provisioning)
  prometheus.yml        Prometheus scrape configuration (prometheus/prometheus.yml links to it)
  grafana/              datasource, dashboard JSON export, alert rule
scripts/                port-forward.sh, generate-traffic.sh
docs/                   screenshots and command output used as evidence
docker-compose.yml      optional local run without Kubernetes
```

---

## Q1 — Containerization and Kubernetes deployment

### Part A — Docker images

Both Dockerfiles use **multi-stage builds**:

| Image | Build stage | Runtime stage |
|---|---|---|
| backend | `maven:3.9-eclipse-temurin-17` — `mvn package` (dependencies cached in their own layer) | `eclipse-temurin:17-jre-jammy` — only the jar, runs as non-root user `app` |
| frontend | `node:20-alpine` — `ng build --configuration production` | `nginx:1.27-alpine` — static files + `nginx.conf` that proxies `/api/` to the `backend` Service |

The backend reads its MySQL connection **only from environment variables**
(`backend/src/main/resources/application.properties`):

| Variable | Source in Kubernetes | Example |
|---|---|---|
| `DB_HOST` | ConfigMap `food-config` | `mysql.food-ordering.svc.cluster.local` |
| `DB_PORT` | ConfigMap | `3306` |
| `DB_NAME` | ConfigMap | `food` |
| `DB_USER` | Secret `mysql-secret` (`MYSQL_USER`) | `food` |
| `DB_PASSWORD` | Secret `mysql-secret` (`MYSQL_PASSWORD`) | — |
| `SERVER_PORT` | ConfigMap | `8080` |

Build, tag and push. The images are **multi-architecture** (`linux/amd64` for Intel/AMD and `linux/arm64`
for Apple Silicon/ARM), so they run on any cluster. The build stages use `FROM --platform=$BUILDPLATFORM`
because the jar and the Angular static files are platform independent; only the small runtime stage is
built per platform.

```bash
docker login -u upwan
docker buildx build --platform linux/amd64,linux/arm64 \
  -t upwan/food-ordering-backend:1.0.0  -t upwan/food-ordering-backend:latest  --push backend
docker buildx build --platform linux/amd64,linux/arm64 \
  -t upwan/food-ordering-frontend:1.0.0 -t upwan/food-ordering-frontend:latest --push frontend

# single-platform alternative (current machine only):
# docker build -t upwan/food-ordering-backend:1.0.0 backend && docker push upwan/food-ordering-backend:1.0.0
```

Source-code changes made to the starter (allowed by instruction 7):

* Orders are now **stored in MySQL** (`orders` table created by `schema.sql`), and `GET /api/orders`
  lists them — this proves the backend really talks to MySQL through the Service DNS and that data
  survives pod restarts on the PVC. The UI shows a "Recent orders" table.
* `management.metrics.distribution.percentiles-histogram.http.server.requests=true` so Micrometer exports
  `http_server_requests_seconds_bucket` (needed for the p95 `histogram_quantile` query).
* Two **controlled test endpoints** for the monitoring demo: `GET /api/test/slow?ms=1500` (slow response)
  and `GET /api/test/error` (HTTP 500).

### Part B — Kubernetes manifests (`k8s/`)

| File | Resources |
|---|---|
| `00-namespace.yaml` | Namespace `food-ordering` |
| `01-configmap.yaml` | ConfigMap `food-config` (DB host = Service DNS, DB name, port, app port) |
| `02-secret.yaml` | Secret `mysql-secret` (MySQL user, password, root password) |
| `03-database-pvc.yaml` | PVC `mysql-pvc`, 1Gi, RWO, default StorageClass |
| `04-database.yaml` | MySQL 8.4 Deployment (Recreate strategy, PVC at `/var/lib/mysql`, mysqladmin probes) + ClusterIP Service `mysql` |
| `05-backend.yaml` | Backend Deployment (2 replicas, init container waits for MySQL, requests/limits, startup + liveness + readiness probes on `/health`) + ClusterIP Service `backend` |
| `06-frontend.yaml` | Frontend Deployment (2 replicas, requests/limits, probes) + **NodePort** Service `frontend` (30081) |
| `07-ingress.yaml` | Ingress `food.local` → `frontend:80` (class `nginx`) |

Resource settings:

| Container | Requests | Limits |
|---|---|---|
| backend | 250m CPU, 384Mi | 1 CPU, 768Mi |
| frontend | 50m CPU, 64Mi | 250m CPU, 128Mi |
| mysql | 250m CPU, 512Mi | 1 CPU, 1Gi |

Deploy:

```bash
kubectl apply -f k8s/
kubectl rollout status deployment/mysql    -n food-ordering
kubectl rollout status deployment/backend  -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
```

Access the application (any one of these):

```bash
# 1. port-forward (works everywhere)
kubectl port-forward -n food-ordering svc/frontend 8081:80      # http://localhost:8081
# 2. NodePort: http://<node-ip>:30081   (minikube: minikube service frontend -n food-ordering --url)
# 3. Ingress (needs an NGINX ingress controller, e.g. `minikube addons enable ingress`):
#    add "<ingress-ip> food.local" to /etc/hosts and open http://food.local
```

> Docker Desktop's Kubernetes has no Ingress controller installed, so the Ingress manifest is provided and
> validated, and the application was tested through port-forward (allowed by general instruction 5).

### Q1 verification

```bash
kubectl get pods -n food-ordering -o wide
kubectl get svc  -n food-ordering
kubectl get pvc  -n food-ordering
curl -s http://localhost:8081/api/menu
curl -s -X POST -H 'Content-Type: application/json' \
     -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://localhost:8081/api/orders
curl -s http://localhost:8081/api/orders
```

Results (full output in [`docs/evidence/q1-kubectl.txt`](docs/evidence/q1-kubectl.txt),
[`docs/evidence/q1-api-tests.txt`](docs/evidence/q1-api-tests.txt),
[`docs/evidence/q1-persistence.txt`](docs/evidence/q1-persistence.txt)):

* All 5 pods `Running` and `1/1 Ready` (2 backend, 2 frontend, 1 MySQL); Services `backend` and `mysql` are
  ClusterIP, `frontend` is NodePort `80:30081`; `mysql-pvc` is `Bound` (1Gi, StorageClass `standard`).
* `GET /api/menu` returns the 3 menu items; `POST /api/orders` returns **HTTP 200**
  `{"message":"Demo order received","orderId":"FOOD-…","total":249}`; `GET /api/orders` reads the order back
  from MySQL.
* Backend environment shows `DB_HOST=mysql.food-ordering.svc.cluster.local` (Service DNS) and
  `/actuator/health` reports `db: UP (MySQL)`.
* **Persistence:** after `kubectl delete pod -l app=mysql`, the new MySQL pod still returns the same order.

![Frontend: menu and recent orders read from MySQL](docs/screenshots/q1-frontend-order.png)

---

## Q2 — Monitoring, dashboarding and alerting

Everything is deployed into a separate namespace `food-monitoring` with one command:

```bash
kubectl apply -k monitoring/
./scripts/port-forward.sh          # frontend :8081, Prometheus :9091, Grafana :3031
```

| Component | Details |
|---|---|
| Prometheus `v2.55.1` | config from `monitoring/prometheus.yml` (ConfigMap `prometheus-config`); RBAC Role only in `food-ordering` for service discovery |
| kube-state-metrics `v2.13.0` | limited to namespace `food-ordering`; provides `kube_pod_status_ready`, `kube_deployment_spec_replicas` |
| Grafana `11.3.0` | datasource, dashboard and alert rule are **provisioned from files** (`monitoring/grafana/`) so the setup is reproducible |

### Part A — Application metrics and Prometheus

* `pom.xml` contains `spring-boot-starter-actuator` and `micrometer-registry-prometheus`.
* `application.properties` exposes `health,info,prometheus` and enables the Prometheus export.
* The frontend Nginx does **not** proxy `/actuator/`, so metrics are only reachable inside the cluster.

Scrape configuration (`monitoring/prometheus.yml`): job **`food-ordering-backend`** uses Kubernetes
`endpoints` service discovery restricted to namespace `food-ordering`, keeps only the endpoints of the
**`backend` Service** (port `http`), and scrapes `/actuator/prometheus` on every backend pod. Scraping
the pods behind the Service (rather than the Service's single virtual IP) gives one target per replica,
so counters are never mixed between pods.

```bash
kubectl exec -n food-ordering deploy/backend -c backend -- curl -s localhost:8080/actuator/prometheus | grep http_server_requests | head
```

Target status: Prometheus → Status → Targets shows both backend pods **UP**
([`docs/screenshots/q2-prometheus-targets.png`](docs/screenshots/q2-prometheus-targets.png)).

#### PromQL queries

| # | Query | Meaning |
|---|---|---|
| 1 | `sum(rate(http_server_requests_seconds_count[5m]))` | **Request rate.** `http_server_requests_seconds_count` is a counter of finished HTTP requests per pod/uri/status. `rate(...[5m])` turns it into requests per second averaged over the last 5 minutes (and handles counter resets on restart); `sum` adds all pods, endpoints and status codes into one total req/s for the backend. |
| 2 | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | **p95 latency.** Each `_bucket` series counts requests that finished in ≤ `le` seconds. `rate` gives per-second bucket growth over 5 minutes, `sum by (le)` merges all pods/endpoints while keeping the bucket boundaries, and `histogram_quantile(0.95, …)` estimates the time under which 95 % of requests completed. Result is in seconds. |
| 3 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | **5xx rate.** Same as query 1 but only for series whose `status` label matches the regex `5..` (500–599), i.e. server errors per second. Returns no data when there have been no 5xx responses; the dashboard adds `or vector(0)` to show 0 instead. |

Screenshots of each query result: `docs/screenshots/q2-promql-1-request-rate.png`,
`q2-promql-2-p95-latency.png`, `q2-promql-3-5xx-rate.png`.

### Part B — Grafana dashboard

Dashboard **"Food Ordering Application Performance"** (folder *Food Ordering*, uid `food-ordering-perf`),
exported in [`monitoring/grafana/food-ordering-dashboard.json`](monitoring/grafana/food-ordering-dashboard.json):

| Panel | Visualization | Query |
|---|---|---|
| HTTP Request Rate (requests/sec) | Time series | Query 1 (+ breakdown by `uri` for `/api/*`) |
| 95th Percentile HTTP Response Latency | Time series with 1 s threshold line | Query 2 |
| HTTP 5xx Server Error Rate (errors/sec) | Time series | Query 3 `or vector(0)` |
| Backend Pod Availability (Ready / Desired) | Stat | `sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})` and `kube_deployment_spec_replicas{deployment="backend"}` |
| Backend Scrape Targets UP | Stat | `up{job="food-ordering-backend"}` |
| Backend Pod Readiness Over Time | Time series | `kube_pod_status_ready{…,condition="true"}` per pod |

Data source: Prometheus at `http://prometheus.food-monitoring.svc.cluster.local:9090`
(`monitoring/grafana/datasources.yaml`).

### Part C — Alert rule

Provisioned from [`monitoring/grafana/alert-rules.yaml`](monitoring/grafana/alert-rules.yaml):

| Setting | Value |
|---|---|
| Rule name | **Food Ordering - p95 API latency above 1s** |
| Folder / group | Food Ordering / `food-ordering-latency` |
| Evaluation interval | every **30s** |
| Pending period (`for`) | **2m** — the condition must be true for 2 consecutive minutes |
| A | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-backend", uri=~"/api/.*"}[5m])))` |
| B (minimum traffic) | `sum(rate(http_server_requests_seconds_count{job="food-ordering-backend", uri=~"/api/.*"}[5m]))` |
| Condition C | `$A > 1 && $B > 0.05` |
| No data | `OK` |

**Avoiding false alerts:** the rule only fires while the API receives more than 0.05 req/s (about 3 requests
per minute). With no traffic `rate()` is 0, `histogram_quantile` returns NaN and `B` is 0, so the condition
is false; "No data" is mapped to OK. The queries are limited to `uri=~"/api/.*"` so Kubernetes probe calls
(`/health`) and Prometheus scrapes (`/actuator/prometheus`) neither count as traffic nor dilute latency.

**Controlled test:** `./scripts/generate-traffic.sh slow 480` calls `/api/test/slow?ms=1500` (3 parallel calls in a loop,
~2 req/s, 1.5 s each) for 8 minutes. p95 rises above 1 s within ~1–2 minutes, the rule goes **Pending**, and after
2 more minutes **Firing**. When the script stops, latency drops and the rule returns to **Normal**.
External notification delivery is not configured (not required).

### Part D — Verification and evidence

**Prometheus targets** — `food-ordering-backend (2/2 up)`, one target per backend pod, plus kube-state-metrics:

![Prometheus targets](docs/screenshots/q2-prometheus-targets.png)

**PromQL results** ([`docs/evidence/q2-promql.txt`](docs/evidence/q2-promql.txt)), during normal traffic plus
simulated errors:

| Query | Result | Interpretation |
|---|---|---|
| 1 Request rate | `1.37` req/s | ~0.58 req/s `/api/menu`, ~0.30 req/s `/api/orders`, plus probes/scrapes and test calls |
| 2 p95 latency | `0.020` s (20 ms) | 95 % of requests finished within 20 ms — healthy |
| 3 5xx rate | `0.29` errors/s | all from the controlled `/api/test/error` endpoint (`status="500"`) |

![Query 1](docs/screenshots/q2-promql-1-request-rate.png)
![Query 2 — p95 rises above 1 s during the slow-traffic test](docs/screenshots/q2-promql-2-p95-latency.png)
![Query 3](docs/screenshots/q2-promql-3-5xx-rate.png)

**Grafana dashboard** with data in every panel:

![Grafana dashboard](docs/screenshots/q2-grafana-dashboard.png)

**Alert rule** — configuration and live evaluation (A = p95, B = traffic, C = condition):

![Alert rule configuration](docs/screenshots/q2-alert-rule-config.png)

Times below are IST (UTC+5:30); Prometheus graph axes are in UTC (e.g. 09:26 UTC = 14:56 IST).

Alert state timeline during the controlled test ([`docs/evidence/q2-alert-state.txt`](docs/evidence/q2-alert-state.txt)):

| Time | State | p95 of `/api/*` |
|---|---|---|
| 14:55:13 | slow traffic started (`generate-traffic.sh slow`) | — |
| 14:55:56 | Normal (inactive) | 1.64 s (condition true, waiting for next evaluation) |
| 14:56:12 | **Pending** | 1.68 s |
| 14:58:22 | **Firing** (2 min after Pending = `for: 2m`) | 1.73 s |

| Normal | Pending | Firing |
|---|---|---|
| ![](docs/screenshots/q2-alert-normal.png) | ![](docs/screenshots/q2-alert-pending.png) | ![](docs/screenshots/q2-alert-firing.png) |

**Exports**

| File | Content |
|---|---|
| [`monitoring/grafana/food-ordering-dashboard.json`](monitoring/grafana/food-ordering-dashboard.json) | dashboard JSON (provisioned) |
| [`docs/exports/grafana-dashboard-food-ordering-application-performance.json`](docs/exports/grafana-dashboard-food-ordering-application-performance.json) | dashboard JSON exported from the running Grafana API |
| [`docs/exports/grafana-alert-rule-export.yaml`](docs/exports/grafana-alert-rule-export.yaml) | alert rule exported from the running Grafana |
| [`docs/exports/prometheus-running-config.yaml`](docs/exports/prometheus-running-config.yaml) | configuration loaded by the running Prometheus |
| [`docs/evidence/q2-actuator-prometheus.txt`](docs/evidence/q2-actuator-prometheus.txt) | `/actuator/prometheus` and `/actuator/health` output from a backend pod |

---

## Reproduce from scratch

```bash
git clone https://github.com/UpwanSingh/SSED-ESE-Set-B.git && cd SSED-ESE-Set-B
kubectl apply -f k8s/
kubectl apply -k monitoring/
kubectl get pods -n food-ordering -w            # wait for Running/Ready
./scripts/port-forward.sh                       # in a separate terminal
./scripts/generate-traffic.sh normal 300        # fills the dashboard
./scripts/generate-traffic.sh slow 480          # triggers the latency alert
```

Clean up:

```bash
kubectl delete -k monitoring/
kubectl delete -f k8s/
```
