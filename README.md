# Online Food Ordering System — SSED ESE Practical Examination (Set B / AI316B)

## 1. Project Overview

Deployment, containerization, and observability of the **Campus Eats** Online Food Ordering System on Kubernetes, implementing both **Q1 (Containerization & Kubernetes Deployment — 50 Marks)** and **Q2 (Performance Monitoring, Dashboarding & Alerting — 50 Marks)** for SSED (AI316B) Set B.

## 2. Technology Stack

- **Frontend:** Angular 18.2.0 (`@angular-devkit/build-angular:application`), served by Nginx 1.27 Alpine
- **Backend:** Java 17, Spring Boot 3.3.5, Spring Boot Actuator, Micrometer Prometheus Registry
- **Database:** MySQL 8.0 with PersistentVolumeClaim (`mysql-pvc`)
- **Orchestration:** Kubernetes (Minikube v1.39.0 / Kubernetes v1.37.0)
- **Monitoring & Alerting:** Prometheus v2.54.1, `kube-state-metrics` v2.13.0, Grafana v11.2.0

## 3. Application Architecture

```mermaid
flowchart LR
    User["Browser / Client"] -->|"HTTP :18080 / NodePort :30081"| FE["Frontend Deployment\n(Angular + Nginx :80)"]
    FE -->|"/api/* & /actuator/*"| BESVC["Service: backend\n(ClusterIP :8080)"]
    BESVC --> BE["Backend Deployment\n(Spring Boot :8080)"]
    BE -->|"JDBC :3306"| DBSVC["Service: mysql\n(ClusterIP :3306)"]
    DBSVC --> DB["MySQL Deployment\n(mysql:8.0)"]
    DB --> PVC["PVC: mysql-pvc\n(1Gi RWO)"]
    CM["ConfigMap: food-config"] -.->|"env"| BE
    CM -.->|"env"| DB
    SEC["Secret: food-secret"] -.->|"env"| BE
    SEC -.->|"env"| DB

    subgraph ns_food["Namespace: food-ordering"]
        FE
        BESVC
        BE
        DBSVC
        DB
        PVC
        CM
        SEC
    end

    subgraph ns_mon["Namespace: monitoring"]
        PROM["Prometheus :9090"] -->|"Scrape /actuator/prometheus (15s)"| BESVC
        PROM -->|"Scrape /metrics (15s)"| KSM["kube-state-metrics :8080"]
        GRAF["Grafana :3000"] -->|"PromQL"| PROM
        ALERT["Alert Rule: High p95 Latency (>1s for 2m)"] -.->|"Evaluates"| GRAF
    end
```

## 4. Prerequisites

- Docker (`29.9.3+`) and a Docker Hub account
- Minikube (`1.39.0+`) or any Kubernetes cluster with a default `StorageClass`
- `kubectl` (`1.36.1+`)

## 5. Docker Image Names and Tags

- **Frontend:** `ayushuu/food-ordering-frontend:1.0.0`
- **Backend:** `ayushuu/food-ordering-backend:1.0.0`

## 6. Docker Build and Push Commands

```powershell
# Authenticate to Docker Hub
docker login

# Build multi-stage images
docker build -t ayushuu/food-ordering-frontend:1.0.0 ./frontend
docker build -t ayushuu/food-ordering-backend:1.0.0 ./backend

# Push images to Docker Hub
docker push ayushuu/food-ordering-frontend:1.0.0
docker push ayushuu/food-ordering-backend:1.0.0
```

## 7. Kubernetes Deployment Instructions

```powershell
# Start Minikube
minikube start --driver=docker

# Apply manifests in order (first replace placeholders in k8s/02-secret.yaml or create food-secret via kubectl)
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl create secret generic food-secret -n food-ordering `
  --from-literal=MYSQL_USER=food `
  --from-literal=MYSQL_PASSWORD=<YOUR_DB_PASSWORD> `
  --from-literal=MYSQL_ROOT_PASSWORD=<YOUR_ROOT_PASSWORD>
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml

# Wait for all pods to become Ready
kubectl wait --for=condition=Ready pod --all -n food-ordering --timeout=180s
```

*(Note: `k8s/07-ingress.yaml` is included for clusters with NGINX Ingress Controller enabled. On Minikube without the ingress addon, `frontend` is exposed via NodePort `30081`.)*

## 8. Namespace and Resource Descriptions

- **Namespace (`k8s/00-namespace.yaml`):** `food-ordering`
- **ConfigMap (`k8s/01-configmap.yaml`):** `food-config` — `DB_HOST`, `DB_PORT`, `MYSQL_DATABASE`, `SERVER_PORT`, `SPRING_DATASOURCE_URL`, `MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE`, `SPRING_APPLICATION_JSON` (enables HTTP histogram buckets)
- **Secret (`k8s/02-secret.yaml` / `k8s/secret.example.yaml`):** `food-secret` — `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`
- **PVC (`k8s/03-database-pvc.yaml`):** `mysql-pvc` — `1Gi`, `ReadWriteOnce`, `standard` StorageClass
- **Database (`k8s/04-database.yaml`):** `mysql:8.0` Deployment + `ClusterIP` Service `mysql:3306`
- **Backend (`k8s/05-backend.yaml`):** `ayushuu/food-ordering-backend:1.0.0` Deployment (probes on `/health`, requests `250m`/`256Mi`, limits `500m`/`512Mi`) + `ClusterIP` Service `backend:8080`
- **Frontend (`k8s/06-frontend.yaml`):** `ayushuu/food-ordering-frontend:1.0.0` Deployment + `NodePort` Service `frontend` (`80:30081`)

## 9. Database Configuration

MySQL 8.0 is configured via `food-config` and `food-secret`, persisting MySQL system/database files to `/var/lib/mysql` backed by `mysql-pvc`. The backend connects via Kubernetes Service DNS:
`jdbc:mysql://mysql.food-ordering.svc.cluster.local:3306/food?useSSL=false&allowPublicKeyRetrieval=true`.

> **Note on Demo Behavior:** In the supplied `MenuController.java`, `/api/menu` is served from an in-memory `CopyOnWriteArrayList` and `POST /api/orders` generates a demo `FOOD-<timestamp>` order ID in memory without writing order rows to MySQL (`spring.sql.init.mode=never`). MySQL connectivity from the backend pod (`mysql.food-ordering.svc.cluster.local:3306` open) and Actuator `UP` status are verified.

## 10. Application Access URL

```powershell
kubectl port-forward -n food-ordering svc/frontend 18080:80
```

- **Frontend UI:** `http://localhost:18080` (or `http://<minikube-ip>:30081`)

## 11. Menu Retrieval Verification

```powershell
curl.exe -s http://localhost:18080/api/menu
```

Expected output: JSON array containing `Margherita Pizza`, `Veg Burger`, and `Pasta Alfredo`.

## 12. Demo Order Verification

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:18080/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

Expected output: `{"message":"Demo order received","orderId":"FOOD-...","items":[...]}`.

## 13. Prometheus Setup

```powershell
kubectl apply -f monitoring/00-namespace.yaml
kubectl create configmap prometheus-config --from-file=prometheus.yml=prometheus/prometheus.yml -n monitoring --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f monitoring/01-kube-state-metrics.yaml
kubectl apply -f monitoring/02-prometheus.yaml
kubectl port-forward -n monitoring svc/prometheus 19090:9090
```

## 14. Prometheus Target URL

- **Prometheus UI:** `http://localhost:19090` (Targets: `http://localhost:19090/targets`)
- **Scraped Backend Target:** `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`UP`)
- **Scraped Cluster Exporter:** `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (`UP`)

## 15. PromQL Queries and Explanations

1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second HTTP request rate across all endpoints over a 5-minute sliding window.
2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates histogram buckets (`le`) over 5 minutes and estimates the 95th percentile response time in seconds.
3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side `5xx` errors over 5 minutes (empty/`0` when no `5xx` responses occur).

## 16. Grafana Dashboard Setup

```powershell
kubectl create secret generic grafana-secret -n monitoring `
  --from-literal=GF_SECURITY_ADMIN_USER=admin `
  --from-literal=GF_SECURITY_ADMIN_PASSWORD=<YOUR_GRAFANA_PASSWORD>
kubectl apply -f monitoring/03-grafana.yaml
kubectl port-forward -n monitoring svc/grafana 13000:3000
```

- **Grafana URL:** `http://localhost:13000` (anonymous access disabled; authenticate with the credentials stored in `grafana-secret`, see `monitoring/grafana-secret.example.yaml`)
- **Dashboard:** Import `grafana/food-ordering-dashboard.json` (`Food Ordering Application Performance`, 4 panels: HTTP Request Rate, p95 Latency, HTTP 5xx Rate, Backend Pod Readiness).

## 17. Alert Rule Explanation

- **Rule Name:** `Food Ordering High p95 Latency`
- **Query:** `(histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))) and (sum(rate(http_server_requests_seconds_count[5m])) > 0.01)`
- **Condition:** Threshold `> 1` second, evaluated every `1m`, pending period `2m`, `noDataState: OK`.
- **False-Alert Prevention:** The `> 0.01 req/s` minimum-traffic guard ensures no alert evaluates or fires when the service is idle.

## 18. Verification Commands

```powershell
kubectl get all,pvc -n food-ordering
kubectl get pods,svc -n monitoring
curl.exe -s http://localhost:18080/health
curl.exe -s http://localhost:18080/api/menu
curl.exe -s http://localhost:18080/actuator/prometheus | Select-String "http_server_requests_seconds_bucket" | Select-Object -First 5
```

## 19. Cleanup Commands

```powershell
kubectl delete namespace food-ordering
kubectl delete namespace monitoring
kubectl delete clusterrolebinding kube-state-metrics
kubectl delete clusterrole kube-state-metrics
```

## 20. Evidence & Documentation References

- **Screenshots & Index:** [evidence/EVIDENCE_INDEX.md](evidence/EVIDENCE_INDEX.md) (22 screenshots in `evidence/`)
- **Initial Audit:** [docs/INITIAL_AUDIT.md](docs/INITIAL_AUDIT.md)
- **Test Results:** [docs/TEST_RESULTS.md](docs/TEST_RESULTS.md)
- **Completion Report:** [docs/FINAL_COMPLETION_REPORT.md](docs/FINAL_COMPLETION_REPORT.md)
- **Final Project Report:** [docs/FINAL_PROJECT_REPORT.pdf](docs/FINAL_PROJECT_REPORT.pdf)master
