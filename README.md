# SSED (AI316B) ESE Set B — Online Food Ordering System (Kubernetes + Prometheus + Grafana)

Full-stack **Online Food Ordering System (Campus Eats)** containerized with Docker, deployed on Kubernetes (`food-ordering` namespace), and monitored end-to-end with Prometheus, `kube-state-metrics`, and Grafana (`monitoring` namespace).

> Original exam question paper is preserved in [docs/QUESTION_PAPER.md](docs/QUESTION_PAPER.md).

---

## Architecture & Tech Stack

| Layer | Technology | Details |
|---|---|---|
| Frontend | Angular 18 + Nginx 1.27 | Multi-stage build, serves SPA & proxies `/api/`, `/actuator/`, `/health` |
| Backend | Java 17 + Spring Boot 3.3.5 | REST API (`/api/menu`, `/api/orders`, `/health`), Actuator + Micrometer Prometheus |
| Database | MySQL 8.0 | `food` database with `menu_items` and `orders` tables, backed by 1Gi PVC |
| Orchestration | Kubernetes (K3s) | Namespaces `food-ordering` & `monitoring`, ConfigMap, Secret, Probes, Ingress/NodePort |
| Monitoring | Prometheus + kube-state-metrics + Grafana | Scrapes `/actuator/prometheus` & pod readiness every 15s; dashboard + p95 latency alert |

---

## Live Application & Monitoring URLs

| Service | Access URL | Notes |
|---|---|---|
| **Campus Eats Frontend (NodePort)** | `http://localhost:30080` | Angular UI + Nginx proxy to backend |
| **Backend Health Endpoint** | `http://localhost:30080/health` | `{"database":"connected","status":"ok"}` |
| **Backend Menu API** | `http://localhost:30080/api/menu` | Reads `menu_items` from MySQL |
| **Backend Orders API** | `http://localhost:30080/api/orders` | `POST` places & persists order; `GET` lists recent orders |
| **Spring Boot Prometheus Metrics** | `http://localhost:30080/actuator/prometheus` | Micrometer & JVM metrics |
| **Prometheus UI** | `http://localhost:30090` | Targets, PromQL Graph |
| **Grafana UI** | `http://localhost:30300` | Login: `admin` / `admin` |

---

## Q1. Docker Containerization & Kubernetes Deployment

### 1. Docker Hub Images

Multi-stage builds are defined in [backend/Dockerfile](backend/Dockerfile) and [frontend/Dockerfile](frontend/Dockerfile):

- **Backend:** `shaurya2428/food-backend:1.0.0` (`shaurya2428/food-backend:latest`)
- **Frontend:** `shaurya2428/food-frontend:1.0.0` (`shaurya2428/food-frontend:latest`)

Build, tag, and push commands:
```bash
docker build -t shaurya2428/food-backend:1.0.0 -t shaurya2428/food-backend:latest ./backend
docker build -t shaurya2428/food-frontend:1.0.0 -t shaurya2428/food-frontend:latest ./frontend

docker push shaurya2428/food-backend:1.0.0
docker push shaurya2428/food-backend:latest
docker push shaurya2428/food-frontend:1.0.0
docker push shaurya2428/food-frontend:latest
```

Optional local Docker Compose stack:
```bash
cp .env.example .env
docker compose up --build -d
```

### 2. Kubernetes Manifests (`k8s/`)

| Manifest | Resource(s) | Purpose |
|---|---|---|
| [k8s/00-namespace.yaml](k8s/00-namespace.yaml) | `Namespace/food-ordering` | Isolates application resources |
| [k8s/01-configmap.yaml](k8s/01-configmap.yaml) | `ConfigMap/food-config` | `MYSQL_HOST`, `MYSQL_DATABASE`, `SERVER_PORT`, `SPRING_DATASOURCE_URL` |
| [k8s/02-secret.yaml](k8s/02-secret.yaml) | `Secret/food-secret` | `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` |
| [k8s/03-database-pvc.yaml](k8s/03-database-pvc.yaml) | `PersistentVolumeClaim/mysql-pvc` | 1Gi `ReadWriteOnce` storage for MySQL |
| [k8s/04-database.yaml](k8s/04-database.yaml) | `Deployment/mysql`, `Service/mysql` | MySQL 8.0 + ClusterIP on port `3306` |
| [k8s/05-backend.yaml](k8s/05-backend.yaml) | `Deployment/backend`, `Service/backend` | Spring Boot + initContainer wait + `/health` probes + limits + ClusterIP `8080` |
| [k8s/06-frontend.yaml](k8s/06-frontend.yaml) | `Deployment/frontend`, `Service/frontend` | Angular/Nginx + resource limits + NodePort `30080` |
| [k8s/07-ingress.yaml](k8s/07-ingress.yaml) | `Ingress/food-ingress` | Routes `/api`, `/actuator`, `/health`, and `/` |

Deploy Q1 resources:
```bash
kubectl apply -f k8s/00-namespace.yaml \
  -f k8s/01-configmap.yaml \
  -f k8s/02-secret.yaml \
  -f k8s/03-database-pvc.yaml \
  -f k8s/04-database.yaml \
  -f k8s/05-backend.yaml \
  -f k8s/06-frontend.yaml \
  -f k8s/07-ingress.yaml
```

Verify Q1 deployment:
```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
```

Test Menu & Order flow:
```bash
curl -s http://localhost:30080/health
curl -s http://localhost:30080/api/menu
curl -s -X POST -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' \
  http://localhost:30080/api/orders
curl -s http://localhost:30080/api/orders
```

---

## Q2. Monitoring, Dashboarding & Alerting

### 1. Deploy Monitoring Stack (`k8s/monitoring/`)

```bash
kubectl apply -f k8s/monitoring/
kubectl get pods -n monitoring
kubectl get svc -n monitoring
```

Prometheus ([prometheus/prometheus.yml](prometheus/prometheus.yml)) scrapes:
- `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`job="food-ordering-spring"`)
- `kube-state-metrics.monitoring.svc.cluster.local:8080` (`job="kube-state-metrics"`)

### 2. PromQL Queries

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the aggregate per-second rate of incoming HTTP requests across the Spring Boot backend.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Calculates the 95th percentile HTTP response latency (seconds) from Micrometer histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side HTTP `5xx` responses per second.

### 3. Grafana Dashboard & Alert Rule

- **Dashboard JSON Export:** [monitoring/grafana/food-ordering-dashboard.json](monitoring/grafana/food-ordering-dashboard.json) (**Food Ordering Application Performance**)
  - Panel 1: HTTP Request Rate Over Time
  - Panel 2: 95th Percentile HTTP Response Latency (with 1s threshold line)
  - Panel 3: HTTP 5xx Response Rate
  - Panel 4: Backend Pod Readiness (`kube_pod_status_ready`)
- **Alert Rule ([k8s/monitoring/05-grafana-alerting-cm.yaml](k8s/monitoring/05-grafana-alerting-cm.yaml)):**
  - **Rule Name:** `High 95th Percentile HTTP Response Latency (> 1s)`
  - **Evaluation Interval:** `30s`, **For:** `2m`
  - **Condition:** `$A > 1 && $B > 0.05` (p95 latency > 1s AND request rate > 0.05 req/s) with `noDataState: OK` to avoid false alerts during idle traffic.

Controlled latency test to demonstrate alert firing:
```powershell
1..160 | ForEach-Object { curl.exe -s "http://localhost:30080/api/menu?delayMs=1350" | Out-Null; Start-Sleep -Milliseconds 400 }
```

---

## Deliverables & Evidence

- **Final PDF Report:** [docs/SSED_ESE_SetB_Report.pdf](docs/SSED_ESE_SetB_Report.pdf)
- **Screenshots:** [docs/screenshots/](docs/screenshots/)
- **Monitoring Guide & Dashboard JSON:** [monitoring/README.md](monitoring/README.md), [monitoring/grafana/food-ordering-dashboard.json](monitoring/grafana/food-ordering-dashboard.json)
- **PR Description Template:** [docs/PR_DESCRIPTION.md](docs/PR_DESCRIPTION.md)
