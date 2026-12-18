# Online Food Ordering System — SSED (AI316B) Set B Submission

- **Student Name:** Akshat Gupta
- **University Roll No.:** `202401100400023`
- **Class:** AIML-A
- **Forked Repository:** https://github.com/akshat-xcode/SSED-ESE-Set-B
- **Docker Hub Images:**
  - Backend: `akshat1818/food-backend:1.0.0` (https://hub.docker.com/r/akshat1818/food-backend)
  - Frontend: `akshat1818/food-frontend:1.0.0` (https://hub.docker.com/r/akshat1818/food-frontend)

---

## Application & Monitoring URLs

| Component | Access URL | Details |
|---|---|---|
| **Frontend (Angular + Nginx)** | `http://localhost:30080` | Kubernetes `NodePort` (`food-ordering/frontend` `80:30080`) |
| **Backend Health Endpoint** | `http://localhost:30080/health` | Proxied through Nginx to `backend:8080/health` |
| **Menu API (`GET`)** | `http://localhost:30080/api/menu` | Returns JSON food menu items |
| **Orders API (`POST`)** | `http://localhost:30080/api/orders` | Accepts demo food orders |
| **Actuator Prometheus Metrics** | `http://localhost:30080/actuator/prometheus` | Exposes Micrometer metrics + histogram buckets |
| **Prometheus UI & API** | `http://localhost:30090` | Targets: `http://localhost:30090/targets` |
| **Grafana UI** | `http://localhost:30030` | Credentials: `admin` / `admin` · Dashboard: **Food Ordering Application Performance** |

---

## Setup & Deployment Instructions

### 1. Build & Push Multi-Stage Docker Images (Q1 Part A)
```bash
docker build -t akshat1818/food-backend:1.0.0 ./backend
docker build -t akshat1818/food-frontend:1.0.0 ./frontend
docker push akshat1818/food-backend:1.0.0
docker push akshat1818/food-frontend:1.0.0
```
- **Backend ([backend/Dockerfile](./backend/Dockerfile)):** Multi-stage `maven:3.9-eclipse-temurin-17` build -> minimal `eclipse-temurin:17-jre-alpine` runtime. Reads `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` from environment variables.
- **Frontend ([frontend/Dockerfile](./frontend/Dockerfile)):** Multi-stage `node:20-alpine` Angular 18 production build -> `nginx:1.27-alpine` serving `/usr/share/nginx/html` and reverse-proxying `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
- **Local Compose Option:** `docker compose up -d --build` (defined in [docker-compose.yml](./docker-compose.yml)).

### 2. Deploy Application & Monitoring to Kubernetes (Q1 Part B & Q2)
```bash
kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl get pods,svc -n monitoring
```
- **Namespace:** `food-ordering` ([k8s/00-namespace.yaml](./k8s/00-namespace.yaml))
- **ConfigMap & Secret:** `food-config` ([k8s/01-configmap.yaml](./k8s/01-configmap.yaml)) and `mysql-secret` ([k8s/02-secret.yaml](./k8s/02-secret.yaml))
- **MySQL Persistence:** `mysql-pvc` (`1Gi` `ReadWriteOnce`, Bound) ([k8s/03-database-pvc.yaml](./k8s/03-database-pvc.yaml)) and `mysql` Deployment + `ClusterIP` Service ([k8s/04-database.yaml](./k8s/04-database.yaml))
- **Backend:** 2 replicas with CPU/memory requests & limits and `/health` liveness/readiness probes, exposed internally as `ClusterIP` `backend:8080` ([k8s/05-backend.yaml](./k8s/05-backend.yaml))
- **Frontend:** 2 replicas exposed via `NodePort` `30080` ([k8s/06-frontend.yaml](./k8s/06-frontend.yaml)) and Ingress definition ([k8s/07-ingress.yaml](./k8s/07-ingress.yaml))
- **Monitoring Stack:** `prometheus` (`30090`), `kube-state-metrics`, and `grafana` (`30030`) deployed in `monitoring` namespace ([k8s/08-monitoring.yaml](./k8s/08-monitoring.yaml), [prometheus/prometheus.yml](./prometheus/prometheus.yml))

### 3. Verification Steps
```bash
# 1. Verify Kubernetes resources
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl get pods,svc -n monitoring

# 2. Verify API endpoints
curl http://localhost:30080/health
curl http://localhost:30080/api/menu
curl -X POST http://localhost:30080/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# 3. Verify Spring Boot Prometheus metrics (including histogram buckets)
curl http://localhost:30080/actuator/prometheus | grep http_server_requests_seconds_bucket | head -n 5
```

### 4. PromQL Queries & Grafana Alerting (Q2)
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
   ```
3. **HTTP 5xx Response Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
4. **Grafana Dashboard & Alert Rule:**
   - Dashboard JSON: [grafana/food-ordering-dashboard.json](./grafana/food-ordering-dashboard.json) (**Food Ordering Application Performance**)
   - Alert Rule YAML: [grafana/alert-rule.yaml](./grafana/alert-rule.yaml) (**High API P95 Latency (>1s for 2m)**)
   - Minimum-traffic guard (`sum(rate(http_server_requests_seconds_count{uri=~"/api/.*"}[2m])) > 0.05` + `noDataState: OK`) prevents false alerts / `NaN` histogram divisions when no API traffic is present.
   - Controlled latency demonstration (`GET /api/menu?delayMs=1800`) transitioned the Grafana alert rule from `Normal` -> `Pending` -> `Alerting` (`firing`) after 2 consecutive minutes.

Full submission evidence and answers are available in [SUBMISSION_REPORT.md](./SUBMISSION_REPORT.md).

---

# SET B — ESE Question Paper SSED (AI316B)

## Task: Deployment of Fullstack Applications in Kubernetes

| Particular | Details |
|---|---|
| Task | Deployment and Monitoring of an Online Food Ordering System |
| Duration | 3 Hours |
| Maximum Marks | 100 |
| Questions | 2 (50 marks each) |
