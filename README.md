# Online Food Ordering System — AI316B SSED Practical Exam (Set B)

- **Name:** Adarsh Dixit
- **Roll Number:** 202401100400011
- **Forked Repository:** https://github.com/Adarshdixit80/SSED-ESE-Set-B

---

## Architecture Overview

A 3-tier containerized **Online Food Ordering System** deployed on Kubernetes (Minikube) with full Prometheus & Grafana observability:

1. **Frontend (`frontend/`):** Angular 18 SPA built in a multi-stage `node:20-alpine` → `nginx:alpine` image. Nginx serves the static bundle and reverse-proxies `/api/`, `/health`, and `/actuator/` to `backend-service:8080`.
2. **Backend (`backend/`):** Java 17 Spring Boot 3.3.5 REST API exposing `/api/menu`, `/api/orders`, `/health`, and `/actuator/prometheus` (with Micrometer HTTP histogram buckets enabled).
3. **Database (`k8s/04-mysql-deployment.yaml`):** MySQL 8.0 backed by a 1Gi `PersistentVolumeClaim` (`mysql-pvc`) and exposed internally via `mysql-service:3306`.
4. **Monitoring (`monitoring/`):** Prometheus scraping `backend-service.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 15s, plus Grafana provisioned with a Prometheus datasource, the **Food Ordering Application Performance** dashboard, and the **High HTTP 95th Percentile Latency** alert rule.

---

## Docker Images

- **Frontend:** [`bsdgdydg/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/bsdgdydg/food-ordering-frontend)
- **Backend:** [`bsdgdydg/food-ordering-backend:1.0.0`](https://hub.docker.com/r/bsdgdydg/food-ordering-backend)

### Build, Push & Load into Minikube

```bash
docker build -t bsdgdydg/food-ordering-backend:1.0.0 ./backend
docker build -t bsdgdydg/food-ordering-frontend:1.0.0 ./frontend

docker push bsdgdydg/food-ordering-backend:1.0.0
docker push bsdgdydg/food-ordering-frontend:1.0.0

minikube image load bsdgdydg/food-ordering-backend:1.0.0
minikube image load bsdgdydg/food-ordering-frontend:1.0.0
```

---

## Kubernetes Deployment (`food-ordering`)

```bash
minikube start --driver=docker
kubectl apply -f k8s/
kubectl get pods,svc,pvc -n food-ordering
```

### Credentials (`k8s/02-secret.yaml`)
Non-production lab credentials encoded in base64:
- `MYSQL_ROOT_PASSWORD`: `rootpass123` (`cm9vdHBhc3MxMjM=`)
- `MYSQL_USER` / `DB_USER`: `food` (`Zm9vZA==`)
- `MYSQL_PASSWORD` / `DB_PASSWORD`: `foodpass123` (`Zm9vZHBhc3MxMjM=`)

### Accessing the Application
- **Via Minikube NodePort:**
  ```bash
  minikube service frontend-service -n food-ordering --url
  ```
- **Via `kubectl port-forward`:**
  ```bash
  kubectl port-forward -n food-ordering svc/frontend-service 18080:80
  # Open http://localhost:18080
  ```

---

## Monitoring Deployment (`monitoring`)

```bash
kubectl apply -f monitoring/00-monitoring-namespace.yaml \
  -f monitoring/prometheus-config.yaml \
  -f monitoring/prometheus-deployment.yaml \
  -f monitoring/grafana-provisioning.yaml \
  -f monitoring/grafana-dashboard-cm.yaml \
  -f monitoring/grafana-alerting-cm.yaml \
  -f monitoring/grafana-deployment.yaml

kubectl get pods,svc -n monitoring
```

### Prometheus & Grafana URLs
- **Prometheus:**
  - NodePort: `minikube service prometheus-service -n monitoring --url` (port `30090`)
  - Port-forward: `kubectl port-forward -n monitoring svc/prometheus-service 19090:9090` → `http://localhost:19090`
- **Grafana:**
  - NodePort: `minikube service grafana-service -n monitoring --url` (port `30300`)
  - Port-forward: `kubectl port-forward -n monitoring svc/grafana-service 13000:3000` → `http://localhost:13000`
  - Default credentials: `admin` / `admin123`

---

## PromQL Queries & Interpretations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total incoming HTTP requests per second across all backend endpoints over a 5-minute sliding window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
   Estimates the 95th percentile response time (in seconds) across all requests using Micrometer histogram buckets (`le`).

3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side 5xx error requests per second to detect backend failures.

*(Note: `kube-state-metrics` is not deployed to keep memory usage comfortable on 5.8Gi WSL2 RAM; backend availability is monitored via `up{job="food-ordering-backend"}`.)*

---

## Grafana Alert Rule (`monitoring/grafana-alert-rule.yaml`)

- **Rule Name:** `High HTTP 95th Percentile Latency`
- **Evaluation Interval:** `30s`
- **Pending Duration (`for`):** `2m` (2 consecutive minutes)
- **Condition (`$A > 1 && $B > 0`):**
  - `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
- **Avoiding Zero-Traffic False Alerts:** Pairing latency (`$A > 1`) with an active traffic check (`$B > 0`) and setting `noDataState: OK` ensures that `NaN`/empty histogram buckets during idle periods never trigger false alerts.

---

## Verification Evidence

Full command outputs and the screenshot checklist are documented in [docs/verification-evidence.md](docs/verification-evidence.md).
