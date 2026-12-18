# SSED ESE Set B (AI316B) — Online Food Ordering System

**Deployment and Monitoring of an Online Food Ordering System using Docker, Kubernetes, Prometheus, and Grafana**

| Particular | Details |
|---|---|
| **Student Name** | Vanshika Aggarwal |
| **University Roll Number** | 202401100400207 |
| **Programme / Branch** | B.Tech CSE (AI & ML) |
| **Section** | C |
| **Academic Year / Semester** | 3rd Year, 5th Semester |
| **Subject & Course Code** | Software Engineering and DevOps (AI316B) |
| **Exam** | End Semester Examination (ESE) — SET B |
| **Fork Repository** | https://github.com/vanshika-a34/SSED-ESE-Set-B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |

---

## 1. Architecture Overview

- **Frontend (`frontend/`):** Angular 18 standalone SPA (`food-ordering-ui`) built with Node 20 and served by Nginx 1.27 (`nginx.conf`), which handles SPA routing and reverse-proxies `/api/` and `/actuator/` to `http://backend:8080`.
- **Backend (`backend/`):** Java 17 Spring Boot 3.3.5 REST API (`food-api`) exposing `/api/menu`, `/api/orders`, `/health`, `/api/health`, and `/actuator/prometheus` (with Micrometer Prometheus histogram buckets enabled).
- **Database (`k8s/04-database.yaml`):** MySQL 8.0 backed by a `2Gi` `ReadWriteOnce` PersistentVolumeClaim (`mysql-pvc` on `standard` StorageClass).
- **Monitoring (`k8s/monitoring/`):** Prometheus (`v2.53.3`), `kube-state-metrics` (`v2.13.0`), and Grafana (`11.3.0`) deployed in the `monitoring` namespace with provisioned datasource, 4-panel performance dashboard, and latency alert rule.

---

## 2. Repository Structure

```text
SSED-ESE-Set-B/
├── frontend/                   # Angular 18 SPA + multi-stage Dockerfile + nginx.conf
├── backend/                    # Spring Boot 3.3.5 API + multi-stage Dockerfile + pom.xml
├── k8s/                        # Kubernetes manifests (food-ordering & monitoring namespaces)
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.example.yaml  # Safe Secret template (real 02-secret.yaml is gitignored)
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   ├── 07-ingress.yaml
│   └── monitoring/
│       ├── 00-monitoring-namespace.yaml
│       ├── 01-prometheus.yaml
│       ├── 02-kube-state-metrics.yaml
│       └── 03-grafana.yaml
├── prometheus/prometheus.yml   # Prometheus scrape configuration
├── grafana/
│   ├── dashboards/food-ordering-performance.json
│   └── provisioning/           # Datasource, dashboard, and alert rule provisioning
├── tests/verify-api.ps1        # End-to-end API verification & traffic script
├── docs/                       # Architecture, PromQL explanations, traceability matrix
├── evidence/                   # Command outputs & screenshots
└── submission/                 # Formal Word report (.docx), PR description, checklist
```

---

## 3. Question 1 — Docker & Kubernetes Deployment

### 3.1 Build, Tag, and Push Docker Images
```powershell
docker build -t food-ordering-frontend:v1 ./frontend
docker build -t food-ordering-backend:v1 ./backend

docker tag food-ordering-frontend:v1 vanshikaa34/food-ordering-frontend:v1
docker tag food-ordering-backend:v1 vanshikaa34/food-ordering-backend:v1

docker push vanshikaa34/food-ordering-frontend:v1
docker push vanshikaa34/food-ordering-backend:v1
```

**Published Registry Images:**
- Frontend: `vanshikaa34/food-ordering-frontend:v1` — https://hub.docker.com/r/vanshikaa34/food-ordering-frontend
- Backend: `vanshikaa34/food-ordering-backend:v1` — https://hub.docker.com/r/vanshikaa34/food-ordering-backend

### 3.2 Create Secret & Deploy Application to Kubernetes
```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml

# Create Secret without committing credentials to Git:
kubectl create secret generic mysql-secret -n food-ordering `
  --from-literal=MYSQL_DATABASE=food `
  --from-literal=MYSQL_USER=food `
  --from-literal=MYSQL_PASSWORD='<secure-password>' `
  --from-literal=MYSQL_ROOT_PASSWORD='<secure-root-password>'

kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
```

### 3.3 Verify Kubernetes Resources & MySQL Persistence
```powershell
kubectl get all -n food-ordering
kubectl get pvc -n food-ordering
kubectl describe pod -l app=backend -n food-ordering
```

**MySQL PVC Persistence Test:**
```powershell
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -p'<password>' food -e "CREATE TABLE IF NOT EXISTS persistence_test (id INT AUTO_INCREMENT PRIMARY KEY, note VARCHAR(100), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP); INSERT INTO persistence_test (note) VALUES ('PVC persistence verified before pod restart');"
kubectl delete pod -l app=mysql -n food-ordering
kubectl wait --for=condition=ready pod -l app=mysql -n food-ordering --timeout=120s
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -p'<password>' food -e "SELECT * FROM persistence_test;"
```

### 3.4 Access Application & Test APIs
Start port-forwards (keep running in separate terminals):
```powershell
kubectl port-forward -n food-ordering svc/frontend 8081:80
kubectl port-forward -n food-ordering svc/backend 18080:8080
```

- **Frontend URL:** http://localhost:8081
- **Menu API:** `GET http://localhost:8081/api/menu`
- **Orders API:** `POST http://localhost:8081/api/orders`
- **Backend Health:** `GET http://localhost:18080/health`
- **Automated Test Script:**
  ```powershell
  powershell -ExecutionPolicy Bypass -File tests/verify-api.ps1 -FrontendUrl http://localhost:8081 -TrafficRequests 40
  ```

---

## 4. Question 2 — Prometheus & Grafana Monitoring

### 4.1 Deploy Monitoring Stack
```powershell
kubectl apply -f k8s/monitoring/00-monitoring-namespace.yaml
kubectl create configmap grafana-datasources -n monitoring --from-file=grafana/provisioning/datasources/prometheus.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards-provisioning -n monitoring --from-file=grafana/provisioning/dashboards/dashboards.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alerting-provisioning -n monitoring --from-file=grafana/provisioning/alerting/high-latency-alert.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards -n monitoring --from-file=grafana/dashboards/food-ordering-performance.json --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f k8s/monitoring/01-prometheus.yaml
kubectl apply -f k8s/monitoring/02-kube-state-metrics.yaml
kubectl apply -f k8s/monitoring/03-grafana.yaml
```

### 4.2 Access Prometheus & Grafana
```powershell
kubectl port-forward -n monitoring svc/prometheus 19090:9090
kubectl port-forward -n monitoring svc/grafana 13000:3000
```
- **Prometheus UI:** http://localhost:19090 (`/targets` shows `food-ordering-spring` and `kube-state-metrics` as `UP`)
- **Grafana UI:** http://localhost:13000 (credentials: `admin` / `admin`)

### 4.3 Required PromQL Queries
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```

See [docs/promql-explanations.md](docs/promql-explanations.md) for detailed interpretations.

### 4.4 Grafana Dashboard & Alert Rule
- **Dashboard:** `Food Ordering Application Performance` ([grafana/dashboards/food-ordering-performance.json](grafana/dashboards/food-ordering-performance.json)) with panels for HTTP Request Rate, 95th Percentile Latency, HTTP 5xx Rate, and Backend Pod Availability.
- **Alert Rule:** `Food Ordering - High API Response Latency` ([grafana/provisioning/alerting/high-latency-alert.yaml](grafana/provisioning/alerting/high-latency-alert.yaml)) — triggers when p95 latency `> 1s` for `2m` AND request rate `> 0.01 req/s` (preventing false alerts on zero traffic; `noDataState: OK`).
