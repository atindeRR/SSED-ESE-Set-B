# Online Food Ordering System on Kubernetes (SSED ESE Set B)

Angular frontend + Spring Boot backend + MySQL, containerized, deployed on a **kind** Kubernetes
cluster and monitored with **Prometheus + Grafana** (kube-prometheus-stack).
The original question paper is in [QUESTION_PAPER.md](QUESTION_PAPER.md).

| Item | Value |
|---|---|
| Application URL | http://localhost/ (Ingress, ingress-nginx on kind) |
| Backend image | [`har111/food-ordering-backend:1.0.0`](https://hub.docker.com/r/har111/food-ordering-backend) (linux/amd64 + linux/arm64) |
| Frontend image | [`har111/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/har111/food-ordering-frontend) (linux/amd64 + linux/arm64) |
| Prometheus | http://localhost:9090 (port-forward) |
| Grafana | http://localhost:3000 (port-forward), login `admin` / `admin123` |
| Dashboard | http://localhost:3000/d/food-ordering-perf |

## Repository layout

```
backend/            Spring Boot API + multi-stage Dockerfile
frontend/           Angular UI + nginx.conf + multi-stage Dockerfile
k8s/                00-namespace … 07-ingress (all app manifests)
prometheus/         prometheus.yml (scrape config for the backend Service)
monitoring/         kube-prometheus-stack values, Grafana dashboard JSON, Grafana alert rule
scripts/            load-test.sh (traffic + latency/5xx test condition)
evidence/           command output captured from the running cluster
screenshots/        UI / Prometheus / Grafana screenshots
kind-config.yaml    kind cluster with ports 80/443 mapped for Ingress
docker-compose.yml  optional local run without Kubernetes
```

## Changes made to the starter code

- **Dockerfiles (multi-stage):** backend `maven:3.9-eclipse-temurin-17` → `eclipse-temurin:17-jre` (non-root);
  frontend `node:20-alpine` (`ng build`) → `nginx:1.27-alpine`. Build stages use `$BUILDPLATFORM`
  so one `docker buildx` call produces amd64 + arm64 images quickly.
- **MySQL via env vars:** `SPRING_DATASOURCE_URL/USERNAME/PASSWORD` (filled from ConfigMap + Secret).
- **Orders are stored in MySQL** (`schema.sql`, `JdbcTemplate`), so the PVC holds real data; `GET /api/orders` lists them.
- **Latency histogram enabled:** `management.metrics.distribution.percentiles-histogram.http.server.requests=true`
  (without it `http_server_requests_seconds_bucket` does not exist and Query 2 returns nothing).
- **`GET /api/simulate?delayMs=1500&status=500`**: controlled test condition for the latency alert and 5xx panel.

---

# Q1 — Containerization and Kubernetes deployment

## 1. Build and push images

```bash
docker buildx build --platform linux/amd64,linux/arm64 -t har111/food-ordering-backend:1.0.0 --push backend
docker buildx build --platform linux/amd64,linux/arm64 -t har111/food-ordering-frontend:1.0.0 --push frontend
```

## 2. Create the cluster (kind) with Ingress

```bash
kind create cluster --config kind-config.yaml
kubectl apply -f https://kind.sigs.k8s.io/examples/ingress/deploy-ingress-nginx.yaml
kubectl wait -n ingress-nginx --for=condition=Ready pod -l app.kubernetes.io/component=controller --timeout=180s
```

## 3. Deploy the application

```bash
kubectl apply -f k8s/
kubectl wait -n food-ordering --for=condition=Ready pod --all --timeout=300s
```

| Manifest | What it creates |
|---|---|
| `00-namespace.yaml` | Namespace `food-ordering` |
| `01-configmap.yaml` | `food-config`: `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT`, `DB_NAME`, `SERVER_PORT` |
| `02-secret.yaml` | `mysql-secret`: MySQL user / password / root password (demo values) |
| `03-database-pvc.yaml` | `mysql-pvc` 1Gi RWO on the default StorageClass |
| `04-database.yaml` | MySQL 8 Deployment (Recreate strategy, PVC at `/var/lib/mysql`, mysqladmin probes) + ClusterIP Service `mysql` |
| `05-backend.yaml` | Backend Deployment (2 replicas, requests/limits, liveness + readiness on `/health`, init container waits for MySQL DNS) + ClusterIP Service `backend` |
| `06-frontend.yaml` | Frontend Deployment (requests/limits, probes) + ClusterIP Service `frontend` |
| `07-ingress.yaml` | Ingress (class `nginx`) `/` → `frontend:80`; nginx in the frontend proxies `/api/*` to `backend:8080` |

The backend reaches MySQL through Service DNS: `jdbc:mysql://$(DB_HOST):$(DB_PORT)/$(DB_NAME)` →
`jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food`.

If Ingress is unavailable: `kubectl port-forward -n food-ordering svc/frontend 8080:80` → http://localhost:8080.

## 4. Verify

```bash
kubectl get pods,svc,pvc,ingress -n food-ordering
curl http://localhost/api/menu
curl -X POST -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' http://localhost/api/orders
curl http://localhost/api/orders
```

Captured output: [evidence/q1-kubectl-get.txt](evidence/q1-kubectl-get.txt) (all pods 1/1 Running, 3 ClusterIP Services,
PVC **Bound**), [evidence/q1-api-test.txt](evidence/q1-api-test.txt) (menu + successful demo order).

**Persistence test** ([evidence/q1-persistence-test.txt](evidence/q1-persistence-test.txt)): the MySQL pod was deleted;
the recreated pod mounted the same PVC and the earlier order was still returned by `/api/orders`.

---

# Q2 — Monitoring, dashboard and alerting

## 1. Install Prometheus + Grafana + kube-state-metrics

```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts && helm repo update
kubectl create namespace monitoring
helm install monitoring prometheus-community/kube-prometheus-stack -n monitoring \
  -f monitoring/kube-prometheus-stack-values.yaml

# Grafana dashboard + alert rule are loaded by the Grafana sidecars from labelled ConfigMaps
kubectl create configmap food-dashboard -n monitoring --from-file=monitoring/grafana-dashboard.json
kubectl label configmap food-dashboard -n monitoring grafana_dashboard=1
kubectl create configmap food-alert-rule -n monitoring --from-file=monitoring/grafana-alert-rule.yaml
kubectl label configmap food-alert-rule -n monitoring grafana_alert=1

kubectl port-forward -n monitoring svc/monitoring-kube-prometheus-prometheus 9090:9090 &
kubectl port-forward -n monitoring svc/monitoring-grafana 3000:80 &
```

## 2. Metrics endpoint

`spring-boot-starter-actuator` + `micrometer-registry-prometheus` are in `pom.xml`;
`management.endpoints.web.exposure.include=health,info,prometheus`. Evidence:
[evidence/q2-metrics-endpoint.txt](evidence/q2-metrics-endpoint.txt).

## 3. Scrape configuration

[prometheus/prometheus.yml](prometheus/prometheus.yml) (same job is passed to the operator as
`additionalScrapeConfigs` in [monitoring/kube-prometheus-stack-values.yaml](monitoring/kube-prometheus-stack-values.yaml)).
It uses `kubernetes_sd_configs` (role `endpoints`) in namespace `food-ordering` and keeps only the endpoints of
Service `backend`, port `http`, path `/actuator/prometheus`. Each backend replica is scraped on its own
(a static `backend:8080` target would hit a random pod on every scrape and break `rate()`).

Target status: Prometheus → Status → Targets → `food-ordering-backend` shows both backend pods **UP**
([screenshot](screenshots/prometheus-targets.jpg), [evidence/q2-prometheus-targets.txt](evidence/q2-prometheus-targets.txt)).

## 4. PromQL queries

| # | Query | Meaning |
|---|---|---|
| 1 | `sum(rate(http_server_requests_seconds_count[5m]))` | Requests per second handled by all backend pods, averaged over the last 5 minutes. `_count` is a counter of finished requests; `rate()` turns it into per-second speed, `sum` adds the pods together. |
| 2 | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | 95th percentile response time in seconds: 95% of requests in the last 5 minutes finished faster than this. Buckets of all pods are summed per upper bound `le`, then the quantile is estimated from the histogram. |
| 3 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | Server-error (HTTP 5xx) responses per second. Empty result = no 5xx in the window (dashboard adds `or vector(0)` to draw 0). |

Results: [evidence/q2-promql-results.txt](evidence/q2-promql-results.txt) and screenshots
[promql-1](screenshots/promql-1-request-rate.jpg), [promql-2](screenshots/promql-2-p95-latency.jpg), [promql-3](screenshots/promql-3-5xx-rate.jpg).

## 5. Grafana dashboard — "Food Ordering Application Performance"

Export: [monitoring/grafana-dashboard.json](monitoring/grafana-dashboard.json) (exported from the running Grafana:
[monitoring/grafana-dashboard-export.json](monitoring/grafana-dashboard-export.json)).

| Panel | Visualization | Query |
|---|---|---|
| HTTP Request Rate (req/s) | Time series | Query 1 (+ per-URI breakdown of `/api/*`) |
| p95 HTTP Response Latency (s) | Time series, red threshold line at 1s | Query 2 |
| HTTP 5xx Error Rate (req/s) | Time series | Query 3 `or vector(0)` |
| Backend Pods Ready / Desired | Stat | `sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})` vs `kube_deployment_spec_replicas` (kube-state-metrics) |

## 6. Alert rule

File: [monitoring/grafana-alert-rule.yaml](monitoring/grafana-alert-rule.yaml) (Grafana unified alerting, folder *Food Ordering*).

- **Name:** `FoodOrdering API p95 latency above 1s`
- **Evaluation interval:** every **30s** (group `food-ordering-latency`), **pending period `for: 2m`**
  → fires only when p95 stays above 1s for 2 consecutive minutes.
- **Query:**
  ```promql
  histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{namespace="food-ordering", uri=~"/api/.*"}[1m])))
  and on()
  sum(rate(http_server_requests_seconds_count{namespace="food-ordering", uri=~"/api/.*"}[1m])) > 0.05
  ```
  → Reduce (last) → Threshold `> 1`.
- **Avoiding false alerts with no traffic:** the `and on() … > 0.05` part drops the result unless there are at least
  0.05 req/s (3 requests/min) of customer API traffic, and **No data → OK**. Kubelet probes (`/health`) and
  Prometheus scrapes (`/actuator/prometheus`) are excluded by `uri=~"/api/.*"`, so they cannot hide or fake latency.
  A 1m window is used so the alert reacts within a few minutes.
- **Demonstration:** `scripts/load-test.sh` first sends normal traffic (alert stays Normal), then ~1.5s calls to
  `/api/simulate?delayMs=1500` → p95 ≈ 1.5s → state **Pending** → after 2 minutes **Firing**
  ([screenshots/alert-firing.jpg](screenshots/alert-firing.jpg), [evidence/q2-alert-state.txt](evidence/q2-alert-state.txt)).
  No email contact point is needed.

```bash
scripts/load-test.sh http://localhost
```

## Screenshots

| File | Shows |
|---|---|
| `screenshots/app-ui.jpg` | Frontend with menu and a placed demo order |
| `screenshots/docker-images.png` | `docker images` and `imagetools inspect`: both images multi-arch (amd64 + arm64) |
| `screenshots/dockerhub-backend.jpg`, `dockerhub-frontend.jpg` | Docker Hub repositories with tags `1.0.0` and `latest` |
| `screenshots/kubectl-get-all.png` | `kubectl get nodes` / `kubectl get all -n food-ordering`: Pods Running/Ready, Services, Deployments |
| `screenshots/kubectl-pvc-ingress-config.png` | PVC Bound, Ingress, ConfigMap, Secret, monitoring Pods |
| `screenshots/kubectl-backend-resources-probes.png` | Backend requests/limits, `/health` probes, MySQL Service DNS |
| `screenshots/prometheus-targets.jpg` | Backend scrape targets UP |
| `screenshots/promql-*.jpg` | The three PromQL queries with results |
| `screenshots/grafana-dashboard.jpg` | All four dashboard panels with data |
| `screenshots/prometheus-targets.jpg` | (also) kube-controller-manager shows DOWN: normal on kind, not part of this task |
| `screenshots/alert-rule.jpg` | Alert rule: query, 30s evaluation interval, 2m pending period, state **Firing** |
| `screenshots/alert-firing.jpg` | Alert history: Normal (NoData) → Pending → Alerting (Firing) |

## Cleanup

```bash
kind delete cluster --name food
```
