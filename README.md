# Online Food Ordering System — Kubernetes Deployment, Monitoring & Alerting

**Course:** AI316B — Software System Engineering and DevOps (End Semester Evaluation — Set B)  
**Fork Repository:** [https://github.com/vanshika-arora1/SSED-ESE-Set-B](https://github.com/vanshika-arora1/SSED-ESE-Set-B)  
**Upstream Repository:** [https://github.com/atindeRR/SSED-ESE-Set-B](https://github.com/atindeRR/SSED-ESE-Set-B)  
**Working Branch:** `feature/kubernetes-monitoring-deployment`

---

## 1. Project Overview

This project containerizes and deploys the **Online Food Ordering System (Campus Eats)** onto Kubernetes and implements full-stack observability using **Spring Boot Actuator**, **Micrometer**, **Prometheus**, **kube-state-metrics**, and **Grafana** with automated latency alerting.

Users can browse the food menu, submit demo orders persisted in MySQL, and inspect real-time API traffic rate, 95th-percentile latency, HTTP 5xx error rates, and backend Pod readiness.

---

## 2. Application Architecture

```text
Browser / Client
       │
       ▼ (NodePort 30180 / Ingress / port-forward 8088 -> 80)
[Angular 18 + Unprivileged Nginx Frontend]  (namespace: food-ordering, 2 replicas, port 8080)
       │  /api/* , /health , /actuator/*
       ▼ (ClusterIP Service: backend.food-ordering.svc.cluster.local:8080)
[Java 17 Spring Boot 3.3.5 REST API]        (namespace: food-ordering, 2 replicas, port 8080)
       │  JDBC via Kubernetes DNS
       ▼ (ClusterIP Service: mysql.food-ordering.svc.cluster.local:3306)
[MySQL 8.0 Database + 1Gi PVC (standard)]   (namespace: food-ordering, 1 replica)

Monitoring Stack (namespace: monitoring):
  Prometheus (v2.55.1) ──scrapes──▶ backend.food-ordering.svc.cluster.local:8080/actuator/prometheus
                       ──scrapes──▶ kube-state-metrics.monitoring.svc.cluster.local:8080/metrics
  Grafana (v11.3.0)    ──queries──▶ http://prometheus.monitoring.svc.cluster.local:9090
```

---

## 3. Prerequisites

- **Docker Desktop** (Engine v29.x+) with Docker Hub account (`vanshikaarora1`)
- **Kubernetes** (`kind` v0.33.0, Minikube, or Docker Desktop Kubernetes)
- **kubectl** (v1.36.1+)
- **Git** & **GitHub CLI (`gh`)**

---

## 4. Repository Structure

```text
SSED-ESE-Set-B/
├── .env.example
├── .gitignore
├── docker-compose.yml
├── README.md
├── backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java
│       └── resources/application.properties
├── frontend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf
│   ├── angular.json
│   ├── package.json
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
│   └── prometheus.yml
├── monitoring/
│   ├── k8s/
│   │   ├── 00-namespace.yaml
│   │   ├── 01-kube-state-metrics.yaml
│   │   ├── 02-prometheus.yaml
│   │   └── 03-grafana.yaml
│   └── grafana/
│       ├── provisioning/datasources/prometheus.yaml
│       ├── dashboards/food-ordering-dashboard.json
│       └── alerting/latency-alert-rule.json
├── evidence/
│   ├── Q1-Docker/
│   ├── Q1-Kubernetes/
│   ├── Q1-Application/
│   ├── Q2-Prometheus/
│   ├── Q2-Grafana/
│   └── Q2-Alerting/
└── submission/
    └── SSED_ESE_Set_B_Moodle_Submission.pdf
```

---

## 5. Docker Image Names & Registry Links

| Component | Image Tag | Docker Hub URL | Base / Runtime | Non-Root User |
|---|---|---|---|---|
| **Frontend** | `vanshikaarora1/food-ordering-frontend:latest` | [hub.docker.com/r/vanshikaarora1/food-ordering-frontend](https://hub.docker.com/r/vanshikaarora1/food-ordering-frontend) | `node:20-alpine` → `nginxinc/nginx-unprivileged:1.27-alpine` | UID `101` (`nginx`) |
| **Backend** | `vanshikaarora1/food-ordering-backend:latest` | [hub.docker.com/r/vanshikaarora1/food-ordering-backend](https://hub.docker.com/r/vanshikaarora1/food-ordering-backend) | `maven:3.9.9-eclipse-temurin-17-alpine` → `eclipse-temurin:17-jre-alpine` | UID `100` (`appuser`) |

---

## 6. Docker Build Commands

Both Dockerfiles use **multi-stage builds** to separate build toolchains (Node/Angular CLI and Maven/JDK) from minimal non-root production runtimes:

```bash
# Build Angular + Nginx frontend image
docker build -t vanshikaarora1/food-ordering-frontend:latest ./frontend

# Build Spring Boot backend image
docker build -t vanshikaarora1/food-ordering-backend:latest ./backend

# Verify local image sizes and tags
docker images --filter reference="vanshikaarora1/food-ordering-*"
```

---

## 7. Docker Push Commands

```bash
docker login
docker push vanshikaarora1/food-ordering-frontend:latest
docker push vanshikaarora1/food-ordering-backend:latest

# Verify published registry manifests
docker manifest inspect vanshikaarora1/food-ordering-frontend:latest
docker manifest inspect vanshikaarora1/food-ordering-backend:latest
```

---

## 8. Kubernetes Setup Instructions

Verify the cluster (`kind-ssed-k8s`):

```bash
kubectl config current-context
kubectl get nodes -o wide
kubectl get storageclass
```

If using Kind and you want to preload local images onto the cluster node:

```bash
kind load docker-image vanshikaarora1/food-ordering-frontend:latest vanshikaarora1/food-ordering-backend:latest --name ssed-k8s
```

---

## 9. Namespace and Resource Details

All core application workloads run in the **`food-ordering`** namespace (`k8s/00-namespace.yaml`):

| Resource | Name | Kind | Details |
|---|---|---|---|
| Namespace | `food-ordering` | Namespace | Dedicated application namespace |
| Database | `mysql` | Deployment + ClusterIP Service (`3306`) | `mysql:8.0`, 1 replica, mounted on `mysql-pvc` |
| Backend | `backend` | Deployment + ClusterIP Service (`8080`) | 2 replicas, requests `200m/384Mi`, limits `500m/768Mi`, `/health` probes |
| Frontend | `frontend` | Deployment + NodePort Service (`80 -> 8080`, NodePort `30180`) | 2 replicas, requests `50m/64Mi`, limits `200m/192Mi` |
| Ingress | `food-ordering-ingress` | Ingress (`nginx`) | Routes `food-ordering.local/` and `/api` |

---

## 10. ConfigMap and Secret Setup

- **ConfigMap (`k8s/01-configmap.yaml` — `food-ordering-config`)** stores non-sensitive values:
  - `DB_HOST`: `mysql.food-ordering.svc.cluster.local`
  - `DB_PORT`: `3306`
  - `DB_NAME` / `MYSQL_DATABASE`: `food`
  - `SERVER_PORT`: `8080`
  - `SPRING_DATASOURCE_URL`: `jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?allowPublicKeyRetrieval=true&useSSL=false`
- **Secret (`k8s/02-secret.yaml` — `food-ordering-secret`)** provides `MYSQL_USER`, `MYSQL_PASSWORD`, and `MYSQL_ROOT_PASSWORD` via `secretKeyRef` without hardcoding credentials in source code. The repository stores only safe template placeholders matching `.env.example`. To override credentials securely in your cluster without editing tracked files:

```bash
kubectl create secret generic food-ordering-secret -n food-ordering \
  --from-literal=MYSQL_USER=food \
  --from-literal=MYSQL_PASSWORD='<secure-password>' \
  --from-literal=MYSQL_ROOT_PASSWORD='<secure-root-password>' \
  --dry-run=client -o yaml | kubectl apply -f -
```

---

## 11. PVC Configuration

`k8s/03-database-pvc.yaml` provisions a `1Gi` `ReadWriteOnce` `PersistentVolumeClaim` named `mysql-pvc` using the cluster's default `standard` (`rancher.io/local-path`) StorageClass, mounted at `/var/lib/mysql` in the `mysql` Deployment.

---

## 12. Deployment Commands

```bash
kubectl apply -f k8s/
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
```

---

## 13. Application Access URL

- **NodePort:** Port `30180` on the cluster node (`frontend` Service)
- **Ingress Host:** `http://food-ordering.local` (defined in `k8s/07-ingress.yaml`)
- **Local Port-Forward URL (Kind on Windows):**
  ```bash
  kubectl port-forward -n food-ordering svc/frontend 8088:80
  ```
  Access the application at **`http://127.0.0.1:8088`**

---

## 14. API Endpoint Details

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/menu` | Retrieves menu items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`) from MySQL `menu_items` table |
| `POST` | `/api/orders` | Persists a demo order in MySQL `orders` table and returns confirmation + `orderId` |
| `GET` | `/api/orders` | Lists persisted demo orders from MySQL |
| `GET` | `/health` | Application & MySQL readiness/liveness probe (`SELECT 1` -> `{"status":"ok","database":"connected"}`) |
| `GET` | `/api/health` | Same database-backed health check under `/api` |
| `GET` | `/api/latency-test?delayMs=1400` | Bounded controlled latency endpoint used to demonstrate the `>1s` p95 latency Grafana alert |
| `GET` | `/actuator/prometheus` | Spring Boot Actuator + Micrometer Prometheus metrics endpoint |

---

## 15. Functional Verification Commands

```bash
# Inspect all Kubernetes resources
kubectl get namespaces
kubectl get pods -n food-ordering -o wide
kubectl get deployments,svc,pvc,configmap,secrets,ingress -n food-ordering

# Verify health, menu, and order submission
curl http://127.0.0.1:8088/health
curl http://127.0.0.1:8088/api/menu
curl -X POST http://127.0.0.1:8088/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://127.0.0.1:8088/api/orders

# Verify MySQL data persistence directly inside the database pod
echo "SHOW TABLES; SELECT * FROM menu_items; SELECT id, order_id, created_at FROM orders;" | \
  kubectl exec -i -n food-ordering deploy/mysql -- sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u$MYSQL_USER $MYSQL_DATABASE'
```

---

## 16. Prometheus Installation and Configuration

Prometheus (`prom/prometheus:v2.55.1`), Grafana (`grafana/grafana:11.3.0`), and `kube-state-metrics` (`v2.13.0`) are deployed in the `monitoring` namespace:

```bash
kubectl apply -f monitoring/k8s/
kubectl rollout status deployment/kube-state-metrics -n monitoring
kubectl rollout status deployment/prometheus -n monitoring
kubectl rollout status deployment/grafana -n monitoring

# Access Prometheus UI
kubectl port-forward -n monitoring svc/prometheus 9091:9090
```

- **Prometheus URL:** `http://127.0.0.1:9091`
- **Targets URL:** `http://127.0.0.1:9091/targets`
- `prometheus/prometheus.yml` and `monitoring/k8s/02-prometheus.yaml` scrape `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job="food-ordering-spring"`), `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`, and `localhost:9090/metrics` every `15s`.

---

## 17. Metrics Endpoint

Spring Boot Actuator and `micrometer-registry-prometheus` are configured in `backend/pom.xml` and `backend/src/main/resources/application.properties`:

- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (publishes `http_server_requests_seconds_bucket` histograms)

Verify directly via:
```bash
kubectl port-forward -n food-ordering svc/backend 8089:8080
curl http://127.0.0.1:8089/actuator/prometheus | grep http_server_requests_seconds
```

---

## 18. PromQL Queries & Explanations

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures the total HTTP requests per second handled by the Spring Boot backend across all endpoints over a 5-minute rate window.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Computes the 95th percentile (p95) response time in seconds across all backend HTTP requests using the Micrometer histogram buckets.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of HTTP 5xx server errors. When zero 5xx responses have occurred, Prometheus returns an empty vector (`Empty query result`); in Grafana panels we append `or vector(0)` so the chart cleanly plots `0 req/s`.

---

## 19. Grafana Setup

```bash
kubectl port-forward -n monitoring svc/grafana 3001:3000
```

- **Grafana URL:** `http://127.0.0.1:3001`
- **Provisioned Prometheus Data Source (`monitoring/grafana/provisioning/datasources/prometheus.yaml`):**
  - Name: `Prometheus`, UID: `prometheus`, URL: `http://prometheus.monitoring.svc.cluster.local:9090` (`isDefault: true`)

---

## 20. Dashboard Details

- **Dashboard Name:** `Food Ordering Application Performance`
- **Exported JSON:** [`monitoring/grafana/dashboards/food-ordering-dashboard.json`](monitoring/grafana/dashboards/food-ordering-dashboard.json)
- **Panels:**
  1. **HTTP Request Rate Over Time** — Time series (`req/s`)
  2. **95th Percentile HTTP Response Latency** — Time series (`s`, red threshold at `1s`)
  3. **HTTP 5xx Response Rate** — Time series (`req/s`, `or vector(0)`)
  4. **Backend Pod Availability / Readiness** — Stat panel querying `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` (via `kube-state-metrics`)

---

## 21. Grafana Alert Rule Configuration

- **Rule Name:** `High 95th Percentile HTTP Latency (>1s)`
- **Folder / Group:** `Food Ordering Alerts` / `food-ordering-latency-alerts`
- **Exported Definition:** [`monitoring/grafana/alerting/latency-alert-rule.json`](monitoring/grafana/alerting/latency-alert-rule.json)
- **Expressions & Minimum Traffic Guard:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B` (minimum traffic guard): `sum(rate(http_server_requests_seconds_count[5m]))`
  - Condition `C` (Math): `$A > 1 && $B > 0.05`
  - `NoDataState`: `OK`, `ExecErrState`: `OK` — prevents false alerts during zero-traffic or sparse-traffic periods.
- **Evaluation Interval:** `10s`
- **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **Controlled Demonstration:** Invoked `/api/latency-test?delayMs=1400` in concurrent batches for ~2.5 minutes, raising p95 latency to ~1.4s while keeping request rate ~0.64 req/s (`> 0.05`). The rule transitioned `Normal` -> `Pending` -> `Firing` (`Alerting`), and returned to `Normal` once test traffic stopped.

---

## 22. Verification Steps Summary

1. Verified Docker multi-stage builds and Docker Hub manifests for both images.
2. Verified all 5 Pods in `food-ordering` (`frontend` x2, `backend` x2, `mysql` x1) and 3 Pods in `monitoring` (`prometheus`, `grafana`, `kube-state-metrics`) in `Running` (`1/1`) state, plus `mysql-pvc` `Bound`.
3. Verified menu loading and demo order submission (`FOOD-1797583794848`) in browser UI and confirmed persistence inside MySQL.
4. Verified `/actuator/prometheus`, Prometheus targets `UP`, and all 3 PromQL queries returning live data.
5. Verified Grafana datasource connectivity, all 4 dashboard panels, and live `Normal -> Pending -> Firing` alert rule evaluation.

---

## 23. Evidence Index

| Category | Evidence File | Description |
|---|---|---|
| **Q1 — Docker** | [`evidence/Q1-Docker/01_frontend_build_and_images.png`](evidence/Q1-Docker/01_frontend_build_and_images.png) | Frontend Docker multi-stage build & image list |
| | [`evidence/Q1-Docker/02_backend_build_and_manifest_verify.png`](evidence/Q1-Docker/02_backend_build_and_manifest_verify.png) | Backend Docker multi-stage build & registry manifest verify |
| | [`evidence/Q1-Docker/04_dockerhub_frontend_tag.png`](evidence/Q1-Docker/04_dockerhub_frontend_tag.png) | Docker Hub frontend repository & `latest` tag |
| | [`evidence/Q1-Docker/05_dockerhub_backend_tag.png`](evidence/Q1-Docker/05_dockerhub_backend_tag.png) | Docker Hub backend repository & `latest` tag |
| **Q1 — Kubernetes** | [`evidence/Q1-Kubernetes/01_namespaces_and_running_pods.png`](evidence/Q1-Kubernetes/01_namespaces_and_running_pods.png) | Namespaces & running Pods in `food-ordering` and `monitoring` |
| | [`evidence/Q1-Kubernetes/02_deployments_services_pvc_ingress.png`](evidence/Q1-Kubernetes/02_deployments_services_pvc_ingress.png) | Deployments, Services, `mysql-pvc` Bound, ConfigMap, Secret, Ingress |
| | [`evidence/Q1-Kubernetes/03_configmap_and_secret_metadata.png`](evidence/Q1-Kubernetes/03_configmap_and_secret_metadata.png) | ConfigMap keys and Secret metadata (values redacted) |
| | [`evidence/Q1-Kubernetes/04_resource_limits_and_health_probes.png`](evidence/Q1-Kubernetes/04_resource_limits_and_health_probes.png) | CPU/Memory requests/limits & `/health` probes |
| **Q1 — Application** | [`evidence/Q1-Application/01_frontend_menu_loaded.png`](evidence/Q1-Application/01_frontend_menu_loaded.png) | Angular Campus Eats UI showing menu loaded from backend |
| | [`evidence/Q1-Application/02_demo_order_submitted.png`](evidence/Q1-Application/02_demo_order_submitted.png) | Demo order confirmation (`FOOD-1797583794848`) in UI |
| | [`evidence/Q1-Application/03_health_endpoint.png`](evidence/Q1-Application/03_health_endpoint.png) | `/health` endpoint returning `{"database":"connected","status":"ok"}` |
| | [`evidence/Q1-Application/04_api_menu_response.png`](evidence/Q1-Application/04_api_menu_response.png) | `/api/menu` JSON response |
| | [`evidence/Q1-Application/05_api_orders_response.png`](evidence/Q1-Application/05_api_orders_response.png) | `/api/orders` JSON response showing persisted orders |
| | [`evidence/Q1-Application/06_mysql_connectivity_and_backend_logs.png`](evidence/Q1-Application/06_mysql_connectivity_and_backend_logs.png) | Backend startup logs & MySQL table query results |
| **Q2 — Prometheus** | [`evidence/Q2-Prometheus/01_actuator_prometheus_metrics.png`](evidence/Q2-Prometheus/01_actuator_prometheus_metrics.png) | `/actuator/prometheus` live metrics endpoint |
| | [`evidence/Q2-Prometheus/02_prometheus_targets_up.png`](evidence/Q2-Prometheus/02_prometheus_targets_up.png) | Prometheus Targets page showing all scrape pools `UP` |
| | [`evidence/Q2-Prometheus/03_promql_request_rate_graph.png`](evidence/Q2-Prometheus/03_promql_request_rate_graph.png) | Query 1: HTTP request rate graph |
| | [`evidence/Q2-Prometheus/03b_promql_request_rate_table.png`](evidence/Q2-Prometheus/03b_promql_request_rate_table.png) | Query 1: HTTP request rate table value |
| | [`evidence/Q2-Prometheus/04_promql_p95_latency_graph.png`](evidence/Q2-Prometheus/04_promql_p95_latency_graph.png) | Query 2: 95th percentile HTTP latency graph |
| | [`evidence/Q2-Prometheus/04b_promql_p95_latency_table.png`](evidence/Q2-Prometheus/04b_promql_p95_latency_table.png) | Query 2: 95th percentile HTTP latency table value |
| | [`evidence/Q2-Prometheus/05_promql_5xx_rate_exact.png`](evidence/Q2-Prometheus/05_promql_5xx_rate_exact.png) | Query 3: HTTP 5xx rate exact expression |
| | [`evidence/Q2-Prometheus/05b_promql_5xx_rate_graph.png`](evidence/Q2-Prometheus/05b_promql_5xx_rate_graph.png) | Query 3: HTTP 5xx rate plotted with `or vector(0)` |
| **Q2 — Grafana** | [`evidence/Q2-Grafana/01_prometheus_datasource_connected.png`](evidence/Q2-Grafana/01_prometheus_datasource_connected.png) | Grafana Prometheus datasource connected & tested |
| | [`evidence/Q2-Grafana/02_food_ordering_dashboard_complete.png`](evidence/Q2-Grafana/02_food_ordering_dashboard_complete.png) | Complete `Food Ordering Application Performance` dashboard |
| | [`evidence/Q2-Grafana/03_panel_http_request_rate.png`](evidence/Q2-Grafana/03_panel_http_request_rate.png) | Panel 1: HTTP Request Rate Over Time |
| | [`evidence/Q2-Grafana/04_panel_p95_latency.png`](evidence/Q2-Grafana/04_panel_p95_latency.png) | Panel 2: 95th Percentile HTTP Response Latency |
| | [`evidence/Q2-Grafana/05_panel_http_5xx_rate.png`](evidence/Q2-Grafana/05_panel_http_5xx_rate.png) | Panel 3: HTTP 5xx Response Rate |
| | [`evidence/Q2-Grafana/06_panel_pod_readiness.png`](evidence/Q2-Grafana/06_panel_pod_readiness.png) | Panel 4: Backend Pod Availability / Readiness |
| **Q2 — Alerting** | [`evidence/Q2-Alerting/01_alert_rule_configuration.png`](evidence/Q2-Alerting/01_alert_rule_configuration.png) | Alert rule expression, minimum traffic guard, `2m` pending |
| | [`evidence/Q2-Alerting/02_alert_evaluation_normal.png`](evidence/Q2-Alerting/02_alert_evaluation_normal.png) | Alert rule evaluating `Normal` under baseline traffic |
| | [`evidence/Q2-Alerting/03_alert_query_and_conditions.png`](evidence/Q2-Alerting/03_alert_query_and_conditions.png) | Alert rule Query & Conditions preview |
| | [`evidence/Q2-Alerting/04_alert_pending_during_test.png`](evidence/Q2-Alerting/04_alert_pending_during_test.png) | Alert rule in `Pending` state during 2-minute window |
| | [`evidence/Q2-Alerting/05_alert_firing_demonstration.png`](evidence/Q2-Alerting/05_alert_firing_demonstration.png) | Alert rule in `Firing` state after 2 consecutive minutes >1s |
| | [`evidence/Q2-Alerting/06_dashboard_latency_spike_during_alert.png`](evidence/Q2-Alerting/06_dashboard_latency_spike_during_alert.png) | Dashboard showing ~1.4s p95 spike during alert test |

---

## 24. Cleanup Commands

```bash
kubectl delete -f monitoring/k8s/
kubectl delete -f k8s/
```
