# Online Food Ordering System – Deployment and Monitoring (SSED ESE, Set B)

| | |
|---|---|
| **Name** | Pragya |
| **University Roll No** | 202401100400135 |
| **GitHub** | https://github.com/pragyaaa21/SSED-ESE-Set-B |
| **Docker Hub** | https://hub.docker.com/r/pragyaaa21/food-backend · https://hub.docker.com/r/pragyaaa21/food-frontend (tag `1.0`) |
| **Machine** | Windows 11, Docker Desktop (about 3.7 GB memory for Docker) |

## Application URLs (demo run)

| Service | URL |
|---|---|
| Frontend (Angular + Nginx) | http://localhost:8081 |
| Backend (Spring Boot) | http://localhost:8080 (`/api/menu`, `/api/orders`, `/health`, `/actuator/prometheus`) |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 (admin / admin123) |

---

## Repository contents

| Path | Purpose |
|---|---|
| `backend/Dockerfile` | Multi-stage build: `maven:3.9-eclipse-temurin-17-alpine` → `eclipse-temurin:17-jre-alpine`, non-root user |
| `frontend/Dockerfile` | Multi-stage build: `node:20-alpine` (Angular production build) → `nginx:1.27-alpine` |
| `frontend/nginx.conf` | Serves Angular; proxies `/api/` to `backend.food-ordering.svc.cluster.local:8080` |
| `backend/src/main/resources/application.properties` | MySQL URL from env vars `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`; Actuator + Prometheus; histogram buckets for p95 |
| `backend/.../TestTrafficController.java` | `/api/slow` (1.5 s delay) and `/api/fail` (HTTP 500), used only for the monitoring demo |
| `k8s/00-namespace.yaml` | Namespace `food-ordering` |
| `k8s/01-configmap.yaml` | `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT`, `DB_NAME`, `SERVER_PORT` |
| `k8s/02-secret.yaml` | MySQL root password, user, password |
| `k8s/03-database-pvc.yaml` | 1Gi PVC for MySQL data |
| `k8s/04-database.yaml` | MySQL 8.0 Deployment (Recreate strategy, PVC mount) + ClusterIP Service `mysql` |
| `k8s/05-backend.yaml` | Backend Deployment (ConfigMap/Secret env, requests/limits, liveness + readiness on `/health`) + ClusterIP Service `backend` |
| `k8s/06-frontend.yaml` | Frontend Deployment (requests/limits) + NodePort Service (30080) |
| `k8s/07-ingress.yaml` | Ingress `food.local` → frontend |
| `prometheus/prometheus.yml` | Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` |
| `monitoring/prometheus-deployment.yaml`, `monitoring/grafana.yaml` | Prometheus and Grafana for Kubernetes |
| `monitoring/grafana-datasource.yaml` | Grafana Prometheus data source (uid `prometheus`) |
| `monitoring/grafana-dashboard-export.json` | Exported dashboard "Food Ordering Application Performance" |

---

## Environment notes (please read)

The lab PC had three problems during the exam:

1. **Disk full.** Drive C: dropped to 0.06 GB free during the first image build, and Docker Desktop crashed (`containerd ... bus error`, screenshot 19). Space was freed by moving old files to D:.
2. **Slow, unstable network.** Image pulls kept failing with `unexpected EOF`. Minikube could not download its 507 MB base image, so the work moved to a mobile hotspot.
3. **Kubernetes would not start in time.** Docker Desktop Kubernetes in kind mode had damaged image storage after the crash. After switching to kubeadm mode, the cluster stayed on "Starting – pulling images" until the end of the exam.

So the **Kubernetes manifests in `k8s/` and `monitoring/` are complete but could not be applied on this machine in time**. The same images were run as **plain Docker containers** on a user-defined network `food-net`. The containers use network aliases that match the Kubernetes Service DNS names (`backend.food-ordering.svc.cluster.local`, `prometheus.monitoring.svc.cluster.local`), so the Nginx config, Prometheus config and Grafana data source are the same files used for Kubernetes.

---

## Q1 – Containerization and Kubernetes deployment

### Build and push images
```powershell
docker login
docker build -t pragyaaa21/food-frontend:1.0 .\frontend
docker build -t pragyaaa21/food-backend:1.0  .\backend
docker push pragyaaa21/food-frontend:1.0
docker push pragyaaa21/food-backend:1.0
```

### Deploy on Kubernetes (manifests)
```powershell
kubectl apply -f k8s\
kubectl get pods,svc,pvc -n food-ordering
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

### Demo run used in the exam (same images, plain Docker)
```powershell
docker network create food-net
docker run -d --name backend  --network food-net --network-alias backend --network-alias backend.food-ordering.svc.cluster.local -p 8080:8080 pragyaaa21/food-backend:1.0
docker run -d --name frontend --network food-net -p 8081:80 pragyaaa21/food-frontend:1.0
```

### Verification
```powershell
Invoke-RestMethod http://localhost:8081/api/menu
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

**Images built**

![docker images](screenshots/01-docker-images.png)
![docker images all](screenshots/02-docker-images-all.png)

**Images pushed to Docker Hub**

![Docker Hub backend](screenshots/03-dockerhub-backend.png)
![Docker Hub frontend](screenshots/04-dockerhub-frontend.png)

**Multi-stage Dockerfiles**

![backend Dockerfile](screenshots/05-backend-dockerfile.png)
![frontend Dockerfile](screenshots/06-frontend-dockerfile.png)

**All containers running**

![docker ps](screenshots/07-docker-ps.png)

**Menu retrieval, demo order and metrics endpoint**

![API tests and metrics](screenshots/08-api-tests-and-metrics.png)

**Frontend: menu loaded and demo order placed through the backend**

![Frontend UI](screenshots/09-frontend-ui-order.png)

---

## Q2 – Monitoring, dashboard and alerting

### Part A – Metrics and Prometheus
The backend has `spring-boot-starter-actuator` and `micrometer-registry-prometheus`, plus:
```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
```

Scrape config (`prometheus/prometheus.yml`):
```yaml
- job_name: food-ordering-spring
  metrics_path: /actuator/prometheus
  static_configs:
    - targets: ['backend.food-ordering.svc.cluster.local:8080']
      labels: { namespace: food-ordering, service: backend }
```

```powershell
docker run -d --name prometheus --network food-net --network-alias prometheus.monitoring.svc.cluster.local -p 9090:9090 -v "${PWD}\prometheus\prometheus.yml:/etc/prometheus/prometheus.yml" prom/prometheus:v2.54.1
```

**Backend target UP.** The `kube-state-metrics` target is DOWN because no Kubernetes cluster was running.

![Prometheus targets](screenshots/10-prometheus-targets.png)

#### PromQL queries

**Query 1 – HTTP request rate**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
`http_server_requests_seconds_count` counts every request the backend handles, with one series per uri/method/status. `rate(...[5m])` turns it into a per-second rate averaged over 5 minutes, and `sum` adds all series together, giving the **total requests per second**.

![Query 1](screenshots/11-query1-request-rate.png)

**Query 2 – 95th percentile latency**
```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```
Each `_bucket` series counts requests that finished within its upper bound `le`. `sum by (le)` merges all endpoints while keeping the buckets, and `histogram_quantile(0.95, ...)` estimates the time in **seconds** within which 95% of requests complete. The 3.8 s value in the screenshot comes from the deliberate `/api/slow` test traffic.

![Query 2](screenshots/12-query2-p95-latency.png)

**Query 3 – HTTP 5xx rate**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
This is the same as Query 1, but the regex keeps only status codes 500–599, giving **server errors per second**. It is shown in the "HTTP 5xx Server Error Rate" dashboard panel (screenshot 15). `/api/fail` produces the 500 responses, which are visible in the "Request Rate by Endpoint" panel.

### Part B – Grafana dashboard
```powershell
docker run -d --name grafana --network food-net -p 3000:3000 -e GF_SECURITY_ADMIN_PASSWORD=admin123 -v "${PWD}\monitoring\grafana-datasource.yaml:/etc/grafana/provisioning/datasources/ds.yaml" grafana/grafana:11.3.0
```
The dashboard **Food Ordering Application Performance** was imported from `monitoring/grafana-dashboard-import.json`, and the export is saved in `monitoring/grafana-dashboard-export.json`.

| Panel | Visualization | Query |
|---|---|---|
| HTTP Request Rate (req/s) | Time series | Query 1 |
| 95th Percentile HTTP Response Latency | Time series, red threshold at 1 s | Query 2 |
| HTTP 5xx Server Error Rate | Time series | Query 3 `or vector(0)` |
| Request Rate by Endpoint | Time series | `sum by (uri,status)(rate(http_server_requests_seconds_count[5m]))` |
| Backend Pods Ready | Stat | `kube_pod_status_ready{...}` – needs kube-state-metrics, so it shows "No data" here |
| Backend Scrape Target Availability | Stat | `up{job="food-ordering-spring"}` = 1 |

![Grafana data source](screenshots/13-grafana-datasource.png)
![Dashboard 1](screenshots/14-grafana-dashboard-1.png)
![Dashboard 2](screenshots/15-grafana-dashboard-2.png)

### Part C – Alert rule

| Setting | Value |
|---|---|
| Rule name | `FoodOrdering - Backend p95 latency above 1s` |
| Query A (instant) | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*\|/health"}[5m])))` |
| Query D (instant) | `sum(rate(http_server_requests_seconds_count{uri!~"/actuator.*\|/health"}[5m]))` |
| Condition (Math, B) | `$A > 1 && $D > 0.1` |
| Folder / group | `Food Ordering` / `food-ordering-eval`, evaluation interval **1m** |
| Pending period | **2m** (must hold for 2 consecutive minutes) |
| No data | Normal |

**Avoiding false alerts:** the rule fires only when there is real API traffic (`$D > 0.1` req/s), because a p95 value with no requests is meaningless. Prometheus scrapes and health probes are excluded with `uri!~"/actuator.*|/health"`. "No data" is treated as Normal, and the 2-minute pending period ignores short spikes.

**Controlled test:** `/api/slow` sleeps 1.5 s.
```powershell
while ($true) { try { Invoke-RestMethod http://localhost:8080/api/slow | Out-Null } catch {} }
```

![Alert rule configuration](screenshots/16-alert-rule-config.png)
![Alert normal before test](screenshots/17-alert-normal.png)
![Alert firing](screenshots/18-alert-firing.png)

---

## Environment evidence

![Docker Desktop crash when disk was full](screenshots/19-env-docker-crash-disk-full.png)
