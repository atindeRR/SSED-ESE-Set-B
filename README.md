# SSED ESE Set B (AI316B) — Online Food Ordering System on Kubernetes

## Student & Submission Details

| Field | Value |
|---|---|
| **Student Name** | NIKHIL CHANDRA |
| **University Roll Number** | `202401100400126` |
| **GitHub Fork Repository** | https://github.com/NIKHIILCHANDRA27/SSED-ESE-Set-B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Backend Docker Image** | [`nikhhh27/food-ordering-backend:1.0.0`](https://hub.docker.com/r/nikhhh27/food-ordering-backend) |
| **Frontend Docker Image** | [`nikhhh27/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/nikhhh27/food-ordering-frontend) |
| **Kubernetes Cluster** | `kind` (`food-ordering`, Kubernetes v1.37.0) with `ingress-nginx` |

---

## Application & Monitoring URLs

| Service | Access Method | URL |
|---|---|---|
| **Frontend (Campus Eats UI)** | NGINX Ingress | http://localhost/ |
| **Frontend (Campus Eats UI)** | NodePort (`30080`) | http://localhost:30080/ |
| **Backend Menu API** | Via Frontend Proxy / Ingress | http://localhost/api/menu |
| **Backend Orders API** | Via Frontend Proxy / Ingress | http://localhost/api/orders |
| **Backend Health Probe** | Via Frontend Proxy / Ingress | http://localhost/health |
| **Spring Boot Prometheus Metrics** | Via Frontend Proxy / Ingress | http://localhost/actuator/prometheus |
| **Prometheus UI** | NodePort (`30090`) | http://localhost:30090/ |
| **Grafana Dashboard** | NodePort (`30030`) | http://localhost:30030/d/food-ordering-perf (`admin` / `admin`) |
| **Grafana Alerting** | NodePort (`30030`) | http://localhost:30030/alerting/list |

---

## Repository Structure

```text
.
├── backend/
│   ├── Dockerfile                              # Multi-stage Maven + Eclipse Temurin 17 JRE Alpine build
│   ├── .dockerignore
│   ├── pom.xml                                 # Spring Boot 3.3.5, Actuator, Micrometer Prometheus, JDBC, MySQL
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java             # /api/menu, /api/orders (MySQL persisted), /health, /api/simulate-error
│       └── resources/application.properties    # Env-driven MySQL datasource + Prometheus histogram buckets
├── frontend/
│   ├── Dockerfile                              # Multi-stage Node 20 Alpine Angular 18 build + Nginx 1.27 Alpine
│   ├── .dockerignore
│   ├── nginx.conf                              # SPA routing + reverse proxy for /api/, /actuator/, /health -> backend:8080
│   └── src/...
├── k8s/
│   ├── 00-namespace.yaml                       # Namespace: food-ordering
│   ├── 01-configmap.yaml                       # Non-sensitive config: DB_HOST, DB_PORT, MYSQL_DATABASE, SERVER_PORT, SPRING_DATASOURCE_URL
│   ├── 02-secret.yaml                          # Sensitive MySQL credentials
│   ├── 03-database-pvc.yaml                    # PersistentVolumeClaim (1Gi, ReadWriteOnce, default StorageClass)
│   ├── 04-database.yaml                        # MySQL 8.0 Deployment (with startup/readiness/liveness probes + PVC) & ClusterIP Service
│   ├── 05-backend.yaml                         # Spring Boot Deployment (requests/limits, /health probes) & ClusterIP Service
│   ├── 06-frontend.yaml                        # Angular/Nginx Deployment (requests/limits) & NodePort Service (30080)
│   └── 07-ingress.yaml                         # Ingress (ingressClassName: nginx) routing / -> frontend:80
├── prometheus/
│   └── prometheus.yml                          # Scrapes backend.food-ordering.svc.cluster.local:8080 & kube-state-metrics
├── monitoring/
│   ├── 00-monitoring-namespace.yaml            # Namespace: monitoring
│   ├── 01-kube-state-metrics.yaml              # kube-state-metrics v2.13.0 Deployment, RBAC & Service
│   ├── 02-prometheus.yaml                      # Prometheus v2.55.1 ConfigMap, Deployment & NodePort Service (30090)
│   ├── 03-grafana.yaml                         # Grafana 11.3.0 Deployment, datasource/dashboard/alerting provisioning & NodePort (30030)
│   └── 04-grafana-dashboard-configmap.yaml     # Provisioned dashboard ConfigMap
├── grafana/
│   ├── food-ordering-dashboard.json            # Dashboard JSON: "Food Ordering Application Performance"
│   ├── food-ordering-dashboard-exported.json   # Live exported JSON from Grafana API
│   └── latency-alert-rule.yaml                 # Alert rule: "High P95 Latency - Food Ordering Backend"
├── screenshots/                                # Captured UI, Prometheus, Grafana & Alerting screenshots
├── docker-compose.yml                          # Local multi-container compose baseline
└── README.md
```

---

## Q1 — Containerization & Kubernetes Deployment

### Part A: Multi-Stage Docker Builds & Docker Hub Push

1. **Backend (`backend/Dockerfile`)**:
   - Stage 1 (`maven:3.9.9-eclipse-temurin-17`): caches Maven dependencies (`mvn -B dependency:go-offline`) and builds the Spring Boot fat JAR.
   - Stage 2 (`eclipse-temurin:17-jre-alpine`): runs as non-root `appuser`, exposing port `8080`, configured via environment variables (`SERVER_PORT`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).
2. **Frontend (`frontend/Dockerfile`)**:
   - Stage 1 (`node:20-alpine`): installs npm dependencies and compiles the Angular 18 production bundle (`dist/food-ui/browser`).
   - Stage 2 (`nginx:1.27-alpine`): serves static assets and proxies `/api/`, `/actuator/`, and `/health` to `http://backend:8080` via `frontend/nginx.conf`.

```powershell
# Build and tag images
docker build -t nikhhh27/food-ordering-backend:1.0.0 -t nikhhh27/food-ordering-backend:latest ./backend
docker build -t nikhhh27/food-ordering-frontend:1.0.0 -t nikhhh27/food-ordering-frontend:latest ./frontend

# Push images to Docker Hub
docker push nikhhh27/food-ordering-backend:1.0.0
docker push nikhhh27/food-ordering-backend:latest
docker push nikhhh27/food-ordering-frontend:1.0.0
docker push nikhhh27/food-ordering-frontend:latest
```

### Part B: Kubernetes Cluster Setup & Deployment

```powershell
# Create kind cluster with Ingress (80/443) and NodePort (30080/30090/30030) mappings
kind create cluster --name food-ordering --config kind-config.yaml

# Install ingress-nginx controller for kind
kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/main/deploy/static/provider/kind/deploy.yaml

# Load images into kind (optional when pulling from Docker Hub)
kind load docker-image nikhhh27/food-ordering-backend:1.0.0 --name food-ordering
kind load docker-image nikhhh27/food-ordering-frontend:1.0.0 --name food-ordering

# Apply Q1 Kubernetes manifests
kubectl apply -f k8s/
```

### Q1 Verification Commands & Observed Output

```powershell
kubectl get pods,svc,pvc,cm,secret,ingress -n food-ordering
```

```text
NAME                            READY   STATUS    RESTARTS   AGE
pod/backend-7b99fc4bd6-m5qrw    1/1     Running   0          21m
pod/frontend-7b6bcc46cf-m2tkw   1/1     Running   0          14m
pod/mysql-75dc8d9f5c-82fvx      1/1     Running   0          13m

NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.230.109   <none>        8080/TCP       41m
service/frontend   NodePort    10.96.65.154    <none>        80:30080/TCP   41m
service/mysql      ClusterIP   10.96.239.241   <none>        3306/TCP       41m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-98d66b94-b4e8-4d36-bff7-11d1ac5cee4a   1Gi        RWO            standard       13m

NAME                                              CLASS   HOSTS   ADDRESS     PORTS   AGE
ingress.networking.k8s.io/food-ordering-ingress   nginx   *       localhost   80      41m
```

API & Database Persistence Checks:
```powershell
# Health check
(Invoke-WebRequest -UseBasicParsing http://localhost/health).Content
# Output: {"status":"ok"}

# Retrieve menu (Ingress & NodePort)
(Invoke-WebRequest -UseBasicParsing http://localhost/api/menu).Content
# Output: [{"price":249,"id":1,"name":"Margherita Pizza"},{"price":129,"id":2,"name":"Veg Burger"},{"price":199,"id":3,"name":"Pasta Alfredo"}]

# Submit demo order & verify MySQL persistence
(Invoke-WebRequest -UseBasicParsing -Method POST -Uri http://localhost/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}').Content
# Output: {"orderId":"FOOD-1797584819275","items":[{"id":1,"name":"Margherita Pizza","price":249}],"message":"Demo order received"}

(Invoke-WebRequest -UseBasicParsing http://localhost/api/orders).Content
# Output: [{"id":1,"order_code":"FOOD-1797584819275","items_json":"[{id=1, name=Margherita Pizza, price=249}]","created_at":"2026-12-18T09:07:16.000+00:00"}]
```

![Campus Eats Frontend](screenshots/01-frontend-app.png)

---

## Q2 — Performance Monitoring, Dashboarding & Alerting

### Part A: Spring Boot Actuator, Prometheus Scrape Configuration & PromQL Queries

Spring Boot Actuator (`spring-boot-starter-actuator`) and Micrometer Prometheus Registry (`micrometer-registry-prometheus`) are enabled in `backend/pom.xml` and `backend/src/main/resources/application.properties`:
- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.prometheus.metrics.export.enabled=true`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (publishes `http_server_requests_seconds_bucket` required for `histogram_quantile`).

Deploy Prometheus, `kube-state-metrics`, and Grafana:
```powershell
kubectl apply -f monitoring/
kubectl get pods,svc -n monitoring
```

```text
NAME                                      READY   STATUS    RESTARTS   AGE
pod/grafana-66df7bc875-87wr4              1/1     Running   1          40m
pod/kube-state-metrics-55fd96d94f-zclbz   1/1     Running   1          40m
pod/prometheus-79fd5fd8b-kl24z            1/1     Running   1          40m

NAME                         TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
service/grafana              NodePort    10.96.108.240   <none>        3000:30030/TCP   40m
service/kube-state-metrics   ClusterIP   10.96.48.105    <none>        8080/TCP         40m
service/prometheus           NodePort    10.96.224.43    <none>        9090:30090/TCP   40m
```

#### Prometheus Target Verification (`UP`)

Prometheus scrapes `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job="food-ordering-spring"`) and `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (`job="kube-state-metrics"`):

![Prometheus Targets UP](screenshots/02-prometheus-targets.png)

#### PromQL Queries & Explanations

1. **Query 1 — HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   - **Explanation**: Computes the per-second rate of all HTTP requests over a 5-minute sliding window across all URIs, methods, and status codes, then sums them into total cluster-wide requests/sec (`0.483 req/s` observed during load testing).
   - ![PromQL Request Rate](screenshots/03-promql-request-rate.png)

2. **Query 2 — 95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   - **Explanation**: Aggregates cumulative histogram buckets (`le`) over 5 minutes using `rate()` and calculates the 95th percentile response time in seconds (`2.133 s` observed during controlled latency injection).
   - ![PromQL P95 Latency](screenshots/04-promql-p95-latency.png)

3. **Query 3 — HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   - **Explanation**: Filters `http_server_requests_seconds_count` for server-error HTTP status codes (`500`–`599`) and computes the error rate in errors/sec (`0.0174 req/s` observed after triggering `/api/simulate-error`).
   - ![PromQL 5xx Rate](screenshots/05-promql-5xx-rate.png)

---

### Part B: Grafana Dashboard (`Food Ordering Application Performance`)

Grafana is provisioned with the Prometheus datasource (`http://prometheus.monitoring.svc.cluster.local:9090`) and dashboard [`grafana/food-ordering-dashboard.json`](grafana/food-ordering-dashboard.json) containing:
1. **HTTP Request Rate Over Time** (`timeseries`, unit `req/s`)
2. **95th Percentile HTTP Response Latency** (`timeseries`, unit `s`, red threshold line at `1s`)
3. **HTTP 5xx Response Rate** (`timeseries`, unit `req/s`)
4. **Backend Pod Availability / Readiness** (`stat`, `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` via `kube-state-metrics`)

![Grafana Dashboard](screenshots/06-grafana-dashboard.png)

---

### Part C: Alerting Rule (`High P95 Latency - Food Ordering Backend`)

Configured in [`grafana/latency-alert-rule.yaml`](grafana/latency-alert-rule.yaml) and provisioned via `monitoring/03-grafana.yaml`:
- **Rule Name**: `High P95 Latency - Food Ordering Backend`
- **Evaluation Interval**: `30s`
- **Pending Period (`for`)**: `2m` (2 consecutive minutes)
- **Queries & Expression (`C`)**:
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - `C` (Math): `$A > 1 && $B > 0.05`
- **False-Alert Prevention**:
  - Requiring `$B > 0.05` (minimum traffic of at least 3 requests/minute) ensures sparse or zero traffic cannot trigger spurious alerts.
  - Setting `noDataState: OK` and `execErrState: OK` guarantees that `NaN` / empty windows when the system is idle remain `OK` rather than alerting.

#### Controlled Alert Demonstration

Sustained requests to `GET /api/menu?delayMs=1600` were executed for ~3 minutes:
- P95 latency rose above `1.0s` (observed `1.757s`–`2.133s`) with traffic rate `0.474 req/s` (`> 0.05`).
- The alert transitioned from `Normal` → `Pending` → **`Firing`** after 2 consecutive minutes.

![Grafana Alert Rules List](screenshots/07-grafana-alert-rule.png)
![Grafana Alert Rule Detail Firing](screenshots/08-grafana-alert-detail.png)
