# SSED (AI316B) Set B — Online Food Ordering System: Kubernetes Deployment & Monitoring

Complete containerization, Kubernetes deployment, and Prometheus/Grafana observability solution for the **Online Food Ordering System** (Angular 18 + Spring Boot 3.3.5 + MySQL 8.0).

---

## Architecture Overview

```text
Browser / Client
   │
   ├──► NodePort :30080 (or Ingress /) ──► frontend-service (ClusterIP :80) ──► Nginx + Angular SPA
   │                                           │
   │                                           └── /api/* proxy_pass http://backend-service:8080/api/
   │                                           │
   │                                           ▼
   └──► (Ingress /api) ────────────────► backend-service (ClusterIP :8080) ──► Spring Boot REST API
                                               │                                    │
                                               │ JDBC (:3306)                       │ /actuator/prometheus
                                               ▼                                    ▼
                                         mysql-service (:3306)              prometheus-service (:9090 / NodePort :30090)
                                               │                                    │
                                               ▼                                    ▼
                                         mysql-pvc (/var/lib/mysql)         grafana-service (:3000 / NodePort :30300)
```

### Namespaces, Services, and Exact Ports

| Component | Namespace | Service Name | Service Type | Internal Port | NodePort / Host Port |
|---|---|---|---|---:|---:|
| Frontend (Angular + Nginx) | `food-ordering` | `frontend-service` | `NodePort` | `80` | `30080` (Compose: `8081`) |
| Backend (Spring Boot) | `food-ordering` | `backend-service` | `ClusterIP` | `8080` | — (Compose: `8080`) |
| Database (MySQL 8.0) | `food-ordering` | `mysql-service` | `ClusterIP` | `3306` | — (Compose: `3306`) |
| Prometheus | `monitoring` | `prometheus-service` | `NodePort` | `9090` | `30090` |
| Grafana | `monitoring` | `grafana-service` | `NodePort` | `3000` | `30300` |

### Docker Hub Images

- **Backend:** `anushika1234567/food-ordering-backend:latest`
- **Frontend:** `anushika1234567/food-ordering-frontend:latest`

---

## 1. Build, Tag, and Push Docker Images

```bash
docker login
docker build -t anushika1234567/food-ordering-backend:latest ./backend
docker push anushika1234567/food-ordering-backend:latest

docker build -t anushika1234567/food-ordering-frontend:latest ./frontend
docker push anushika1234567/food-ordering-frontend:latest
```

---

## 2. Deploy Application to Kubernetes (`food-ordering` Namespace)

```bash
kubectl apply -f k8s/
```

Verify deployment:

```bash
kubectl get all,pvc,cm,secret -n food-ordering
```

### Application Access URLs & Verification

- **Frontend UI (NodePort):** `http://localhost:30080` (or `minikube service frontend-service -n food-ordering --url`)
- **Port-Forward (universal):** `kubectl port-forward -n food-ordering svc/frontend-service 8081:80` → `http://localhost:8081`
- **API & Health Checks:**
  ```bash
  curl -s http://localhost:30080/api/menu
  curl -s -X POST http://localhost:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
  curl -s http://localhost:30080/health
  curl -s http://localhost:30080/actuator/prometheus | grep http_server_requests_seconds
  ```

---

## 3. Deploy Prometheus & Grafana (`monitoring` Namespace)

```bash
kubectl apply -f prometheus/00-monitoring-namespace.yaml
kubectl apply -f prometheus/01-prometheus-configmap.yaml
kubectl apply -f prometheus/02-prometheus.yaml
kubectl apply -f prometheus/03-grafana-provisioning.yaml
kubectl apply -f prometheus/04-grafana.yaml
```

Verify monitoring pods and services:

```bash
kubectl get pods,svc -n monitoring
```

### Monitoring URLs & Credentials

- **Prometheus UI:** `http://localhost:30090` (Targets: `http://localhost:30090/targets` → verify `food-ordering-spring` is `UP`)
- **Grafana UI:** `http://localhost:30300` (Default login: `admin` / `admin`)
  - Dashboard: **Food Ordering → Food Ordering Application Performance** (`prometheus/grafana-dashboard-food-ordering.json`)
  - Alert Rule: **Food Ordering → High HTTP p95 Latency (> 1s with Min Traffic Guard)** (`prometheus/grafana-alert-rule.json`)

---

## 4. PromQL Queries & Explanations

### Query 1 — HTTP Request Rate
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
Computes total requests/sec averaged over the last 5 minutes across all backend endpoints and pods.

### Query 2 — 95th Percentile HTTP Response Latency
```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```
Uses the Micrometer histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) to calculate the 95th percentile response time in seconds.

### Query 3 — HTTP 5xx Response Rate
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
Computes the per-second rate of HTTP 5xx server errors returned by the Spring Boot backend.

### Query 4 — Backend Pod Availability / Readiness
```promql
sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend.*", condition="true"})
```
Counts Ready backend pods when `kube-state-metrics` is deployed; `up{job="food-ordering-spring"}` is included as a fallback indicator.

---

## 5. Grafana Alert Rule & Zero-Traffic Guard

- **Condition:** `$A > 1 && $B > 0.05` evaluated every `1m` for `2m`, where `$A` is p95 latency (`s`) and `$B` is request rate (`req/s`), with `noDataState: OK`.
- **Zero-traffic protection:** On zero traffic, `histogram_quantile` returns `NaN` (`NoData` → `OK`), and on near-zero traffic, `$B > 0.05` prevents single cold-start requests from firing false latency alerts.
