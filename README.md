# Online Food Ordering System — Docker, Kubernetes, Prometheus & Grafana (SSED AI316B Set B)

**Student Name:** Ananya Bharti  
**University Roll Number:** 202401100400035  
**Fork Repository:** https://github.com/Ananya2428cse/SSED-ESE-Set-B  
**Docker Hub Images:**
- Backend: [`ananya2428cse/food-ordering-backend:1.0.0`](https://hub.docker.com/r/ananya2428cse/food-ordering-backend)
- Frontend: [`ananya2428cse/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/ananya2428cse/food-ordering-frontend)

---

## 1. Project Overview

This project containerizes, deploys, and monitors a three-tier **Online Food Ordering System ("Campus Eats")** on a local Kubernetes cluster (Minikube on macOS Apple Silicon M4). Customers can browse menu items and place demo orders backed by MySQL persistence, while Prometheus, `kube-state-metrics`, and Grafana monitor request throughput, 95th-percentile latency, HTTP 5xx error rates, and pod readiness with automated latency alerting.

---

## 2. Architecture

```text
Browser / Client
   │
   ▼  (HTTP :80 / NodePort :30080 / Ingress)
┌──────────────────────────────────────────────────────────┐
│  Namespace: food-ordering                                │
│                                                          │
│  [Frontend: Angular 18 + Nginx] (frontend-service:80)    │
│     ├── /        ──▶ Static Angular SPA                  │
│     └── /api/*   ──▶ http://backend-service...:8080      │
│                         │                                │
│                         ▼                                │
│  [Backend: Spring Boot 3.3.5] (backend-service:8080)     │
│     ├── /api/menu, /api/orders ──▶ mysql...:3306         │
│     ├── /health                ──▶ Liveness/Readiness    │
│     └── /actuator/prometheus   ──▶ Micrometer Metrics    │
│                         │                                │
│                         ▼                                │
│  [Database: MySQL 8.0] (mysql:3306) ──▶ PVC (mysql-pvc)  │
└──────────────────────────────────────────────────────────┘
                          ▲
                          │ Scrapes every 15s
┌─────────────────────────┴────────────────────────────────┐
│  Namespace: monitoring                                   │
│                                                          │
│  [Prometheus] (prometheus-service:9090, NodePort 30090)  │
│     ▲ scrapes kube-state-metrics:8080 & backend:8080     │
│     │                                                    │
│  [Grafana] (grafana-service:3000, NodePort 30030)        │
│     ├── Dashboard: Food Ordering Application Performance │
│     └── Alert Rule: High API Response Latency (>1s / 2m) │
└──────────────────────────────────────────────────────────┘
```

For full architectural details, see [docs/architecture.md](docs/architecture.md).

---

## 3. Technology Stack

| Layer | Technology / Version |
|---|---|
| Frontend | Angular `18.2.0`, TypeScript `5.5`, Nginx `1.27-alpine` |
| Backend | Java `17`, Spring Boot `3.3.5`, Spring JDBC, Spring Boot Actuator, Micrometer Prometheus Registry |
| Database | MySQL `8.0` with Kubernetes PersistentVolumeClaim (`1Gi`) |
| Containerization | Docker multi-stage builds (`node:20-alpine` + `nginx:1.27-alpine`, `maven:3.9-eclipse-temurin-17` + `eclipse-temurin:17-jre`) |
| Orchestration | Minikube `v1.39.0`, Kubernetes `v1.37.0`, NGINX Ingress Controller |
| Monitoring & Alerting | Prometheus `v2.55.1`, `kube-state-metrics v2.13.0`, Grafana `11.3.1` |

---

## 4. Project Directory Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/edu/lab/food/
│       │   ├── FoodApiApplication.java
│       │   └── MenuController.java
│       └── resources/application.properties
├── frontend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── angular.json
│   ├── nginx.conf
│   ├── nginx.conf.template
│   ├── package.json
│   └── src/
├── k8s/
│   ├── namespace.yaml
│   ├── configmap.yaml
│   ├── secret.yaml
│   ├── mysql-pvc.yaml
│   ├── mysql-deployment.yaml
│   ├── mysql-service.yaml
│   ├── backend-deployment.yaml
│   ├── backend-service.yaml
│   ├── frontend-deployment.yaml
│   ├── frontend-service.yaml
│   └── ingress.yaml
├── monitoring/
│   ├── prometheus/prometheus.yml
│   ├── grafana/
│   │   ├── food-ordering-dashboard.json
│   │   └── provisioning/
│   │       ├── alerting/alert-rules.yaml
│   │       ├── dashboards/dashboards.yaml
│   │       └── datasources/datasource.yaml
│   └── k8s/
│       ├── grafana.yaml
│       ├── kube-state-metrics.yaml
│       └── prometheus.yaml
├── scripts/
│   └── trigger_latency_alert.py
├── docs/
│   ├── architecture.md
│   ├── monitoring-and-alerting.md
│   ├── question-paper.md
│   └── test-report.md
├── docker-compose.yml
└── README.md
```

---

## 5. Prerequisites

- macOS (Apple Silicon `arm64` / M4) or Linux
- Docker Desktop (`>= 24.x`) running and authenticated with Docker Hub (`docker login`)
- Minikube (`>= 1.32`)
- `kubectl` (`>= 1.29`)
- Python 3 (optional, for running `scripts/trigger_latency_alert.py`)

---

## 6. Docker Build Commands

```bash
# Build Spring Boot backend multi-stage image
docker build -t ananya2428cse/food-ordering-backend:1.0.0 -t ananya2428cse/food-ordering-backend:latest ./backend

# Build Angular + Nginx frontend multi-stage image
docker build -t ananya2428cse/food-ordering-frontend:1.0.0 -t ananya2428cse/food-ordering-frontend:latest ./frontend

# Optional: test full stack locally using Docker Compose
docker compose up -d
```

---

## 7. Docker Hub Push Commands

```bash
docker login
docker push ananya2428cse/food-ordering-backend:1.0.0
docker push ananya2428cse/food-ordering-backend:latest
docker push ananya2428cse/food-ordering-frontend:1.0.0
docker push ananya2428cse/food-ordering-frontend:latest
```

---

## 8. Minikube Setup

```bash
minikube start --driver=docker --cpus=4 --memory=4096 --addons=ingress
minikube status
```

---

## 9. Kubernetes Deployment Commands

### Deploy Application (`food-ordering` Namespace)
```bash
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml -f k8s/secret.yaml -f k8s/mysql-pvc.yaml
kubectl apply -f k8s/mysql-deployment.yaml -f k8s/mysql-service.yaml
kubectl apply -f k8s/backend-deployment.yaml -f k8s/backend-service.yaml
kubectl apply -f k8s/frontend-deployment.yaml -f k8s/frontend-service.yaml
kubectl apply -f k8s/ingress.yaml

kubectl rollout status deployment/mysql -n food-ordering --timeout=180s
kubectl rollout status deployment/backend -n food-ordering --timeout=180s
kubectl rollout status deployment/frontend -n food-ordering --timeout=180s
```

### Deploy Monitoring Stack (`monitoring` Namespace)
```bash
kubectl apply -f monitoring/k8s/kube-state-metrics.yaml
kubectl create configmap prometheus-config \
  --from-file=prometheus.yml=monitoring/prometheus/prometheus.yml \
  -n monitoring --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f monitoring/k8s/prometheus.yaml
kubectl apply -f monitoring/k8s/grafana.yaml

kubectl rollout status deployment/kube-state-metrics -n monitoring --timeout=180s
kubectl rollout status deployment/prometheus -n monitoring --timeout=180s
kubectl rollout status deployment/grafana -n monitoring --timeout=180s
```

---

## 10. Application Access URL

Start port-forward (or use `minikube service frontend-service -n food-ordering --url`):

```bash
kubectl port-forward -n food-ordering svc/frontend-service 8081:80 --address 127.0.0.1
```

- **Frontend Web App:** http://127.0.0.1:8081
- **NodePort (via Minikube IP):** `minikube service frontend-service -n food-ordering --url` (port `30080`)
- **Ingress (with `minikube tunnel`):** http://127.0.0.1/

---

## 11. API Endpoint Examples

```bash
# Health check
curl -s http://127.0.0.1:8081/api/health

# Fetch menu from MySQL
curl -s http://127.0.0.1:8081/api/menu

# Submit a demo order (persisted to MySQL)
curl -s -X POST http://127.0.0.1:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# List persisted orders from MySQL
curl -s http://127.0.0.1:8081/api/orders

# Actuator health (including MySQL check) & Prometheus metrics
curl -s http://127.0.0.1:8081/actuator/health
curl -s http://127.0.0.1:8081/actuator/prometheus | head -n 30
```

---

## 12. Prometheus Access URL

```bash
kubectl port-forward -n monitoring svc/prometheus-service 9090:9090 --address 127.0.0.1
```

- **Prometheus UI:** http://127.0.0.1:9090
- **Targets Page:** http://127.0.0.1:9090/targets (`food-ordering-spring` and `kube-state-metrics` show `UP`)

---

## 13. Grafana Access URL

```bash
kubectl port-forward -n monitoring svc/grafana-service 3000:3000 --address 127.0.0.1
```

- **Grafana UI:** http://127.0.0.1:3000
- **Credentials:** `admin` / `admin`
- **Dashboard URL:** http://127.0.0.1:3000/d/food-ordering-perf/food-ordering-application-performance

---

## 14. PromQL Queries and Explanations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total HTTP requests per second handled by the Spring Boot backend across all endpoints over a 5-minute window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Computes the 95th percentile HTTP response latency in seconds using Micrometer histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the rate of HTTP `5xx` server errors per second.

4. **Backend Pod Readiness:**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Tracks how many backend pods are currently `Ready` via `kube-state-metrics`.

---

## 15. Dashboard Details

- **Dashboard Name:** `Food Ordering Application Performance`
- **Exported JSON:** [monitoring/grafana/food-ordering-dashboard.json](monitoring/grafana/food-ordering-dashboard.json)
- **Panels:**
  1. `HTTP Request Rate` (Time series, `reqps`)
  2. `95th Percentile HTTP Response Latency` (Time series, `s`, red threshold at `1s`)
  3. `HTTP 5xx Response Rate` (Time series, `reqps`)
  4. `Backend Pod Availability / Readiness` (Stat, green `>= 1`, red `< 1`)

To import the dashboard via API:
```bash
python3 -c 'import json; d=json.load(open("monitoring/grafana/food-ordering-dashboard.json")); print(json.dumps({"dashboard": d, "overwrite": True}))' | \
  curl -s -u admin:admin -H "Content-Type: application/json" -X POST http://127.0.0.1:3000/api/dashboards/db -d @-
```

---

## 16. Alert Configuration

- **Rule Name:** `High API Response Latency`
- **Provisioning File:** [monitoring/grafana/provisioning/alerting/alert-rules.yaml](monitoring/grafana/provisioning/alerting/alert-rules.yaml)
- **Evaluation Interval:** `30s`
- **Pending Duration (`for`):** `2m` (2 consecutive minutes)
- **Condition:**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - `B` (Minimum-traffic guard): `sum(rate(http_server_requests_seconds_count{uri!="/actuator/prometheus"}[2m]))`
  - `C`: `($A > 1) && ($B > 0.05)`
- **Demonstration Script:**
  ```bash
  python3 scripts/trigger_latency_alert.py 200
  ```
  Generates controlled `1500ms` latency on `/api/menu?delayMs=1500` and logs the `inactive -> pending -> firing` transition. See [docs/monitoring-and-alerting.md](docs/monitoring-and-alerting.md) for details.

---

## 17. Testing and Verification Commands

```bash
kubectl get namespaces
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get deployments -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
kubectl get pods,svc -n monitoring
```

Test MySQL persistence across pod restart:
```bash
kubectl delete pod -l app=mysql -n food-ordering
kubectl wait --for=condition=ready pod -l app=mysql -n food-ordering --timeout=120s
curl -s http://127.0.0.1:8081/api/orders
```

Full verified results are documented in [docs/test-report.md](docs/test-report.md).

---

## 18. Cleanup Commands

```bash
kubectl delete namespace food-ordering
kubectl delete namespace monitoring
minikube stop
```

---

## 19. Troubleshooting

- **Docker Hub `429 Too Many Requests` inside Minikube:** Pull the image locally after `docker login` and load it into Minikube (`docker pull <image> && minikube image load <image>`), or use non-rate-limited registries such as `quay.io/prometheus/prometheus:v2.55.1`.
- **Missing `http_server_requests_seconds_bucket`:** Verify `management.metrics.distribution.percentiles-histogram.http.server.requests=true` is set in `backend/src/main/resources/application.properties`.
- **Frontend cannot reach backend:** Ensure `backend-service` is running in `food-ordering` and `BACKEND_HOST=backend-service.food-ordering.svc.cluster.local` is configured in `k8s/configmap.yaml`.

---

## 20. Screenshot Evidence Checklist

1. GitHub fork repository page (`https://github.com/Ananya2428cse/SSED-ESE-Set-B`) showing `forked from atindeRR/SSED-ESE-Set-B`.
2. Terminal output of `docker build` and `docker push` plus Docker Hub repository pages for both images.
3. Terminal output of `kubectl get pods,svc,deployments,pvc,ingress -n food-ordering` and `kubectl get pods,svc -n monitoring`.
4. Browser screenshot of the **Campus Eats** frontend (`http://127.0.0.1:8081`) displaying the menu and a submitted demo order confirmation (`FOOD-...`).
5. Terminal output showing MySQL order persistence before and after deleting the `mysql` pod.
6. Browser/curl output of `/actuator/prometheus` showing `http_server_requests_seconds_bucket`.
7. Prometheus UI **Targets** (`http://127.0.0.1:9090/targets`) showing `food-ordering-spring` and `kube-state-metrics` as `UP`.
8. Prometheus UI **Graph** showing results for all three PromQL queries (Request Rate, p95 Latency, 5xx Rate).
9. Grafana **Food Ordering Application Performance** dashboard (`http://127.0.0.1:3000/d/food-ordering-perf/food-ordering-application-performance`) displaying live data across all 4 panels.
10. Grafana **Alert Rules** page (`http://127.0.0.1:3000/alerting/list`) showing `High API Response Latency` in **Firing** state (and rule configuration).
11. GitHub Pull Request page (`Ananya2428cse/SSED-ESE-Set-B` -> `atindeRR/SSED-ESE-Set-B`).
