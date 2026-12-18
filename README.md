# SET B — Online Food Ordering System on Kubernetes (SSED — AI316B)

**Student:** Satyam Kumar (**GitHub:** [Satyam-1o](https://github.com/Satyam-1o))  
**Repository (fork):** https://github.com/Satyam-1o/SSED-ESE-Set-B  
**Application:** Campus Eats — Angular frontend + Spring Boot REST API + MySQL  
**Cluster:** kind (`kindest/node:v1.37.0`) running on Docker Desktop (Linux)

This repository contains the complete solution for **Q1 (containerization and
Kubernetes deployment)** and **Q2 (Prometheus metrics, Grafana dashboard and
latency alerting)** of the Online Food Ordering System.

---

## 1. Architecture

```
                         ┌──────────────────────────────┐
  Browser / curl  ──────▶│  frontend Service (NodePort) │  :30080 (host)
  http://localhost:30080 │  nginx:1.27-alpine (2 pods)  │
  or Ingress             └──────────────┬───────────────┘
  http://food-ordering.local            │ /api/*, /actuator/* proxied
                                        ▼
                         ┌──────────────────────────────┐
                         │  backend Service (ClusterIP) │  backend:8080
                         │  Spring Boot 3.3 / Java 17   │
                         └──────────────┬───────────────┘
                                        │ JDBC (Service DNS)
                                        ▼
                         ┌──────────────────────────────┐
                         │  mysql Service (ClusterIP)   │  mysql:3306
                         │  MySQL 8.4 + PVC mysql-data  │
                         └──────────────────────────────┘

  monitoring namespace:
    Prometheus (NodePort :30090) ── scrapes backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
    Grafana    (NodePort :30300) ── Prometheus datasource, dashboard + provisioned alert rule
    kube-state-metrics           ── pod/deployment readiness metrics
```

| Component | Image | Registry link |
|---|---|---|
| Backend | `satyam3120/food-backend:v1` | https://hub.docker.com/r/satyam3120/food-backend |
| Frontend | `satyam3120/food-frontend:v1` | https://hub.docker.com/r/satyam3120/food-frontend |
| Database | `mysql:8.4` | Docker Hub official image |
| Monitoring | `prom/prometheus:v2.55.1`, `grafana/grafana:11.3.1`, `registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.14.0` | Official images |
| Ingress | `registry.k8s.io/ingress-nginx/controller:v1.12.1` (optional) | ingress-nginx; `k8s/07-ingress.yaml` is provided, while the deployed access path is the NodePort Service |

### Application URLs

| Endpoint | URL |
|---|---|
| Frontend (NodePort) | http://localhost:30080 |
| Ingress (optional, host `food-ordering.local`; needs an ingress controller + `/etc/hosts` entry) | http://food-ordering.local |
| Backend via frontend proxy — menu | http://localhost:30080/api/menu |
| Backend via frontend proxy — orders | `POST` http://localhost:30080/api/orders |
| Backend health (via proxy) | http://localhost:30080/actuator/health |
| Prometheus metrics (via proxy) | http://localhost:30080/actuator/prometheus |
| Prometheus UI | http://localhost:30090 |
| Grafana UI | http://localhost:30300 (`admin` / `admin`) |

---

## 2. Prerequisites

- Docker Desktop (with `docker` CLI logged in to Docker Hub for pushing)
- `kubectl`, `kind`, `curl`, `python3`
- `kind` host ports 80, 443, 30080, 30090 and 30300 free

---

## 3. Q1 — Containerization and Kubernetes Deployment

### 3.1 Multi-stage Dockerfiles

**`backend/Dockerfile`**
- Stage 1 `maven:3.9.9-eclipse-temurin-17` — caches Maven dependencies (`dependency:go-offline`),
  copies `src/` and builds the executable jar with `mvn package -DskipTests`.
- Stage 2 `eclipse-temurin:17-jre-alpine` — copies only the jar, runs as non-root user
  `spring`, exposes 8080, has a `HEALTHCHECK` on `/health`, and limits JVM heap with
  `-XX:MaxRAMPercentage=75.0` to respect the container memory limit.

**`frontend/Dockerfile`**
- Stage 1 `node:20-alpine` — installs npm dependencies and builds the Angular 18
  production bundle (`npm run build -- --configuration production`).
- Stage 2 `nginx:1.27-alpine` — serves `dist/food-ui/browser` with the custom
  `frontend/nginx.conf` that falls back to `index.html` and reverse-proxies `/api/`
  and `/actuator/` to `backend.food-ordering.svc.cluster.local:8080`.

**Backend configuration through environment variables** (`application.properties`):
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
and `SERVER_PORT` are all overridable via environment variables and are supplied in
Kubernetes from the `food-config` ConfigMap and `mysql-secret` Secret.

### 3.2 Build, push and load images

```bash
# From the repository root
docker login

docker build -t satyam3120/food-backend:v1  ./backend
docker build -t satyam3120/food-frontend:v1 ./frontend

docker push satyam3120/food-backend:v1
docker push satyam3120/food-frontend:v1

# Load the images into the local kind node's containerd store
# (`kind load docker-image` can fail on Docker Desktop's containerd image store
# because `docker save` writes a multi-platform index with only the amd64 manifest;
# this helper imports with --platform linux/amd64.)
scripts/load-image-into-kind.sh satyam3120/food-backend:v1 satyam3120/food-frontend:v1
```

Helper scripts: `scripts/build-and-push.sh` and `scripts/load-image-into-kind.sh`.

### 3.3 Create the kind cluster

```bash
kind create cluster --config kind-config.yaml
```

`kind-config.yaml` maps host ports 80/443 (optional Ingress), 30080 (frontend),
30090 (Prometheus) and 30300 (Grafana) to the control-plane node and labels it
`ingress-ready=true` for ingress-nginx.

### 3.4 Kubernetes manifests (`k8s/`)

| File | Resources | Purpose |
|---|---|---|
| `00-namespace.yaml` | Namespace `food-ordering` | Isolates all application resources |
| `01-configmap.yaml` | ConfigMap `food-config` | Non-sensitive config: `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `DB_NAME=food`, `APP_PORT=8080`, `SERVER_PORT=8080`, `MYSQL_DATABASE=food`, `SPRING_DATASOURCE_URL` |
| `02-secret.yaml` | Secret `mysql-secret` | `MYSQL_ROOT_PASSWORD`, `MYSQL_USER`, `MYSQL_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` |
| `03-database-pvc.yaml` | PVC `mysql-data` (1Gi, RWO, default StorageClass) | Persistent MySQL data |
| `04-database.yaml` | Deployment + ClusterIP Service `mysql` | MySQL 8.4 with `Recreate` strategy, PVC mount at `/var/lib/mysql`, credentials from Secret, mysqladmin probes, requests 250m/256Mi, limits 500m/512Mi |
| `05-backend.yaml` | Deployment + ClusterIP Service `backend` | 1 replica, initContainer waits for MySQL, env from ConfigMap+Secret, startup/readiness/liveness probes on `/health`, requests 100m/256Mi, limits 500m/512Mi |
| `06-frontend.yaml` | Deployment (2 replicas) + NodePort Service `frontend` (nodePort `30080`) | Angular UI served by nginx, probes on `/`, requests 50m/64Mi, limits 200m/128Mi |
| `07-ingress.yaml` | Ingress `food-ordering-ingress` | Routes `food-ordering.local/` to `frontend:80` via ingress-nginx |

The backend connects to MySQL using the Kubernetes Service DNS name
`mysql.food-ordering.svc.cluster.local:3306` (see `SPRING_DATASOURCE_URL` in the
ConfigMap). The frontend nginx upstream uses the backend Service DNS name
`backend.food-ordering.svc.cluster.local:8080`.

### 3.5 Deploy

```bash
# Application manifests (frontend is exposed through NodePort 30080)
kubectl apply -f k8s/

# Optional: Ingress controller, only if you want to test k8s/07-ingress.yaml
# kubectl apply -f monitoring/ingress/ingress-nginx-kind.yaml

# Monitoring stack (Q2)
kubectl apply -f monitoring/namespace.yaml
kubectl apply -f monitoring/prometheus-configmap.yaml
kubectl apply -f monitoring/prometheus.yaml
kubectl apply -f monitoring/kube-state-metrics.yaml
kubectl apply -f monitoring/grafana.yaml
```

Or simply run `scripts/deploy.sh`, which applies everything and waits for rollouts.
To also install ingress-nginx with `scripts/deploy.sh`, run `INSTALL_INGRESS=1 scripts/deploy.sh`
(requires the ingress-nginx images to be pullable into the cluster).

The frontend is exposed through the NodePort Service (`http://localhost:30080`)
and also through Ingress (`http://food-ordering.local`, ingress-nginx
`v1.12.1`). `scripts/deploy.sh` installs the ingress-nginx controller when run
with `INSTALL_INGRESS=1`; the NodePort path works even without an ingress
controller. For name-based Ingress access in a browser add
`echo "127.0.0.1 food-ordering.local" | sudo tee -a /etc/hosts`.

### 3.6 Verification

```bash
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl get pvc -n food-ordering                # mysql-data  Bound
kubectl get pods,svc -n monitoring
kubectl get pods -n ingress-nginx

# Menu retrieval, demo order and health through the frontend
curl http://localhost:30080/api/menu
curl -X POST http://localhost:30080/api/orders \
     -H 'Content-Type: application/json' \
     -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://localhost:30080/actuator/health

# Ingress check (Host header for food-ordering.local, avoids editing /etc/hosts)
curl -H 'Host: food-ordering.local' http://localhost/api/menu
curl -o /dev/null -w '%{http_code}\n' -H 'Host: food-ordering.local' http://localhost/

# Or run scripts/smoke-test.sh
```

**Recorded verification output** (also saved in `docs/evidence/`):

```text
$ kubectl get pods,svc,pvc -n food-ordering
NAME                            READY   STATUS    RESTARTS   AGE
pod/backend-7df8b74f77-fkhv2    1/1     Running   0          8m44s
pod/frontend-57bc989bdf-h52d8   1/1     Running   0          8m44s
pod/frontend-57bc989bdf-q9vc5   1/1     Running   0          8m44s
pod/mysql-59545c6cc5-p2k5r      1/1     Running   0          8m44s

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.136.226   <none>        8080/TCP       8m44s
service/frontend   NodePort    10.96.213.135   <none>        80:30080/TCP   8m44s
service/mysql      ClusterIP   10.96.233.144   <none>        3306/TCP       8m44s

NAME         STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
mysql-data   Bound    pvc-d0554ed2-eb09-4b2c-9381-4f97c15def5a   1Gi        RWO            standard

$ curl -s http://localhost:30080/api/menu
[{"price":249,"name":"Margherita Pizza","id":1},{"price":129,"name":"Veg Burger","id":2},{"price":199,"name":"Pasta Alfredo","id":3}]

$ curl -s -X POST http://localhost:30080/api/orders -H 'Content-Type: application/json' -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
{"message":"Demo order received","items":[{"id":1,"name":"Margherita Pizza","price":249}],"orderId":"FOOD-1797584668578"}

$ curl -s http://localhost:30080/actuator/health
{"status":"UP", ... "db":{"status":"UP","details":{"database":"MySQL","validationQuery":"isValid()"}}, ...}

$ curl -s -H 'Host: food-ordering.local' http://localhost/api/menu
[{"price":249,"name":"Margherita Pizza","id":1},{"price":129,"name":"Veg Burger","id":2},{"price":199,"name":"Pasta Alfredo","id":3}]

$ curl -s -o /dev/null -w '%{http_code}\n' -H 'Host: food-ordering.local' http://localhost/
200
```

Full captured output: `docs/evidence/kubectl-food-ordering.txt`,
`docs/evidence/application-smoke-test.txt`, `docs/evidence/ingress-check.txt`,
`docs/screenshots/frontend.png`, `docs/screenshots/kubectl-food-ordering.png`.

---

## 4. Q2 — Monitoring, Dashboarding and Alerting

### 4.1 Spring Boot Actuator and Prometheus metrics

The backend already includes `spring-boot-starter-actuator` and
`micrometer-registry-prometheus`. `application.properties` exposes
`health,info,prometheus` and enables HTTP histogram buckets with:

```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
```

Verify:

```bash
curl -s http://localhost:30080/actuator/prometheus | grep '^http_server_requests_seconds'
```

Evidence: `docs/evidence/application-smoke-test.txt`,
`docs/screenshots/prometheus-metrics.png`.

### 4.2 Prometheus configuration and scrape target

`prometheus/prometheus.yml` (mirrored into ConfigMap `prometheus-config` in
`monitoring/prometheus-configmap.yaml`) scrapes the backend **Service** through
Kubernetes DNS from the `monitoring` namespace:

```yaml
scrape_configs:
  - job_name: food-ordering-spring
    metrics_path: /actuator/prometheus
    static_configs:
      - targets: ['backend.food-ordering.svc.cluster.local:8080']
        labels:
          namespace: food-ordering
          app: backend
  - job_name: kube-state-metrics
    static_configs:
      - targets: ['kube-state-metrics.monitoring.svc.cluster.local:8080']
  - job_name: prometheus
    static_configs:
      - targets: ['localhost:9090']
```

Verify the target is `UP`:

```bash
curl -s http://localhost:30090/api/v1/targets | python3 -m json.tool | grep -A3 '"job": "food-ordering-spring"'
# or open http://localhost:30090/targets
```

Evidence: `docs/evidence/prometheus-targets.json`, `docs/screenshots/prometheus-targets.png`.

### 4.3 PromQL queries and explanation

Detailed explanations are in `monitoring/promql-queries.md`.

| # | Query | Meaning |
|---|---|---|
| 1 | `sum(rate(http_server_requests_seconds_count[5m]))` | Overall HTTP request throughput (requests/second) averaged over 5 minutes |
| 2 | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | 95th percentile HTTP response latency (seconds), aggregated across endpoints |
| 3 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Rate of HTTP 5xx server-error responses per second |

Query output captured at runtime: `docs/evidence/promql-results.txt`,
screenshots in `docs/screenshots/prometheus-query-*.png`.

### 4.4 Grafana dashboard

Grafana is provisioned with the Prometheus datasource
(`monitoring/grafana/datasources.yaml`) and the dashboard **Food Ordering
Application Performance** (`monitoring/grafana/dashboard.json`, uid
`food-ordering-performance`).

Panels:

1. **HTTP Request Rate** — `sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m]))` (time series, req/s)
2. **95th Percentile HTTP Response Latency** — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m])))` (time series, seconds, red threshold line at 1s)
3. **HTTP 5xx Response Rate** — `sum(rate(http_server_requests_seconds_count{job="food-ordering-spring",status=~"5.."}[5m])) or vector(0)` (time series, req/s)
4. **Backend Pod Availability / Readiness** — `kube_deployment_status_replicas_ready{namespace="food-ordering",deployment="backend"}` and `kube_deployment_spec_replicas{namespace="food-ordering",deployment="backend"}` from kube-state-metrics

Dashboard URL:
http://localhost:30300/d/food-ordering-performance/food-ordering-application-performance

Export in repository: `monitoring/grafana/dashboard.json` and
`docs/evidence/grafana-dashboard-export.json`. Screenshots:
`docs/screenshots/grafana-dashboard-normal.png` (normal traffic) and
`docs/screenshots/grafana-dashboard-alert.png` (during the latency test).

### 4.5 Grafana alert rule

Provisioned in `monitoring/grafana/alerting.yaml`:

- **Rule name:** `Food Ordering API P95 Latency Above 1s`
- **Folder/group:** `Food Ordering Alerts` / `food-ordering-latency-alerts`
- **Evaluation interval:** every `30s`
- **Condition:** P95 latency (Query 2 with the `food-ordering-spring` job filter) **> 1 second** for **2 minutes** (`for: 2m`). `noDataState: OK`.
- **Minimum-traffic condition:** the PromQL adds
  `and on() (sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m])) >= 0.05)`,
  so the query returns no series when traffic is below 0.05 req/s (~15 requests
  per 5-minute window). This prevents false alerts from background or zero traffic.
- **Notification contact point:** `food-ordering-contact` (email receiver;
  external delivery is not required for the demonstration).

**Controlled alert demonstration:** the backend's `GET /api/menu` accepts an
optional `X-Delay-Ms` request header (default 0, maximum 5000 ms) used only to
inject controlled latency for testing. Running
`DURATION=210 scripts/load-test.sh` sends ~1.5 s slow requests through the public
frontend URL. Slow requests exceed 5% of total traffic, so P95 latency rises above
1 s for more than 2 consecutive minutes and the alert transitions `Pending` →
`Firing`.

Evidence:
- `docs/evidence/grafana-alert-rules.json` — provisioned rule definition
- `docs/evidence/grafana-alert-state.json` — evaluation/health state
- `docs/evidence/grafana-alert-pending.json` — captured state `Pending` (P95 ≈ 1.0 s at threshold, `for: 2m` timer running)
- `docs/evidence/grafana-alert-firing.json` — captured state `firing` / `Alerting` after the 2-minute `for` duration
- `docs/screenshots/grafana-alert-normal.png` — rule page with normal evaluation (P95 ≈ 76 ms)
- `docs/screenshots/grafana-alert-pending.png` — rule page while pending
- `docs/screenshots/grafana-alert-firing.png` — rule page showing `Firing` (P95 ≈ 1.75 s)
- `docs/screenshots/grafana-dashboard-normal.png` — dashboard with normal traffic
- `docs/screenshots/grafana-dashboard-alert.png` — dashboard during the latency test (P95 spikes above the 1 s threshold line)

**Observed controlled test result (18 Dec 2026):**

| Phase | P95 latency | Rule state |
|---|---|---|
| No traffic (startup) | no series / NoData | `Normal (NoData)` — minimum-traffic guard prevents false alert |
| Normal traffic | ≈ 76 ms | `Normal` |
| `X-Delay-Ms: 1500` load test (137 slow requests over 210 s) | ≈ 1.76 s (query), 1.75 s (alert evaluation) | `Pending` for 2 min, then `Firing`/`Alerting` (activeAt `09:09:40Z`) |

### 4.6 Monitoring reproduction summary

```bash
# From repository root, after deploying the application and monitoring stack
kubectl apply -f monitoring/namespace.yaml
kubectl apply -f monitoring/prometheus-configmap.yaml
kubectl apply -f monitoring/prometheus.yaml
kubectl apply -f monitoring/kube-state-metrics.yaml
kubectl apply -f monitoring/grafana.yaml

# Wait for rollout
kubectl rollout status deployment/monitoring -n monitoring

# Open UIs
# Prometheus: http://localhost:30090  (Status → Targets)
# Grafana:    http://localhost:30300  (admin/admin)
#   Dashboard → Food Ordering folder → Food Ordering Application Performance
#   Alerting → Alert rules → Food Ordering Alerts → Food Ordering API P95 Latency Above 1s

# Generate normal traffic (for panels)
for i in $(seq 1 30); do curl -s http://localhost:30080/api/menu >/dev/null; sleep 1; done

# Collect evidence
scripts/capture-evidence.sh

# Trigger latency alert (3+ minutes), then check state in Grafana Alerting
DURATION=210 scripts/load-test.sh
```

---

## 5. Repository structure

```text
backend/          Spring Boot source, Dockerfile, application.properties
frontend/         Angular source, nginx.conf, Dockerfile
k8s/              Namespace, ConfigMap, Secret, PVC, MySQL, backend, frontend, Ingress
prometheus/       prometheus.yml scrape configuration
monitoring/       Namespace, Prometheus, kube-state-metrics, Grafana provisioning/deployment/ingress
scripts/          build-and-push, load-image-into-kind, deploy, smoke-test, load-test, capture-evidence
docs/evidence/    Captured command outputs, Prometheus/PromQL/Grafana API responses
docs/screenshots/ Screenshots of deployment, UI, Prometheus, Grafana dashboard and alert
kind-config.yaml  kind cluster with mapped host ports
```

## 6. Notes and troubleshooting

- **Images in kind:** `scripts/load-image-into-kind.sh` imports the saved amd64
  image into the node's containerd store; manifests use `imagePullPolicy: IfNotPresent`
  so the loaded images are used. `kind load docker-image` fails with Docker Desktop's
  containerd image store because `docker save` writes a multi-platform index whose
  non-amd64 manifests are absent.
- **Ingress:** ingress-nginx `v1.12.1` is installed in the cluster (images loaded
  with `scripts/load-image-into-kind.sh`) and `http://food-ordering.local` routes
  to the frontend Service (`Host: food-ordering.local` verified with curl).
  The NodePort Service (`http://localhost:30080`) is available as the simpler
  access path and works without any ingress controller. `scripts/deploy.sh`
  supports installing ingress-nginx via `INSTALL_INGRESS=1`.
- **PVC pending:** the PVC stays `Pending` until the MySQL pod schedules
  (`WaitForFirstConsumer` on kind's `standard` local-path StorageClass); it becomes
  `Bound` once MySQL starts.
- **Database credentials:** `k8s/02-secret.yaml` is a demo/exam Secret using
  `stringData`; in production use a sealed secret/external secret manager.
- **Grafana login:** `admin` / `admin` (demo credentials, change in production).
