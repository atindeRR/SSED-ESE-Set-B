# SSED ESE Set B — Deployment and Monitoring

**Student:** ______________________________ | **University roll number:** ______________________________
**GitHub fork:** https://github.com/Vaishnavi2-dot/SSED-ESE-Set-B

## Project overview

This project deploys the supplied Online Food Ordering application. Customers can view a sample menu and submit a demo order. The Angular single-page frontend sends API requests through Nginx to a Spring Boot REST API. Spring Boot connects to MySQL using environment-based connection settings. Docker packages the frontend and backend as multi-stage images and Docker Compose runs the three services locally. Kubernetes runs the same application as Deployments and Services in the `food-ordering` namespace, with a PersistentVolumeClaim for MySQL. Spring Boot Actuator exposes health and Micrometer metrics; Prometheus scrapes the backend, and Grafana presents a performance dashboard and evaluates a latency alert.

**Architecture:** Angular browser UI → Nginx reverse proxy → Spring Boot REST API → MySQL; Docker images → Docker Compose for local containers and Kubernetes for cluster deployment; Spring Boot Actuator/Micrometer → Prometheus → Grafana dashboard and alert.

## Implementation

| Layer | Implementation |
| --- | --- |
| Frontend | Angular 18 production build, served by Nginx; `/api/` and `/actuator/` are proxied to the backend service. |
| Backend | Java 17 Spring Boot REST API with Actuator health and Prometheus metrics. Database settings are read from environment variables. |
| Database | MySQL 8.4. Docker Compose uses a named volume; Kubernetes uses a 1 GiB PersistentVolumeClaim. |
| Container registry | `vaishnavirai44/food-ordering-frontend:1.0.0` and `vaishnavirai44/food-ordering-backend:1.0.1`. |
| Kubernetes | Namespace-scoped ConfigMap, Secret, PVC, Deployments, Services, probes, resource requests/limits, Prometheus and Grafana. |
| Monitoring | Prometheus scrapes the backend Service. Grafana provisions a Prometheus data source, a three-panel dashboard and a p95 latency alert. |

The Kubernetes frontend is exposed as NodePort 30081. The Minikube `ssed4` profile had no Ingress controller, so no Ingress controller was installed. The active MySQL claim is `mysql-data-retry` (Bound, 1 GiB). The earlier `mysql-data` claim was preserved after an initial MySQL startup ran out of memory; no volume was deleted.

Secrets are supplied locally through ignored `.env` and generated ignored Kubernetes Secret manifests. Do not put actual credentials in tracked files. Set `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, and optionally `FRONTEND_PORT` in the local `.env` file.

## Docker build and Compose instructions

Run these commands in PowerShell from the repository root. The image tags match the published images.

```powershell
docker build -t vaishnavirai44/food-ordering-backend:1.0.1 -f backend/Dockerfile backend
docker build -t vaishnavirai44/food-ordering-frontend:1.0.0 -f frontend/Dockerfile frontend
```

Create `.env` from `.env.example`, replace both password values with local secrets, then start the Compose stack:

```powershell
Copy-Item .env.example .env
# Edit .env locally before starting.
docker compose up --build -d
docker compose ps
```

Open the frontend at **http://localhost:8088** (or the configured `FRONTEND_PORT`). Stop the three Compose services while retaining the MySQL named volume with:

```powershell
docker compose stop
```

Start them again with `docker compose up -d`. No `docker compose down` is needed for the normal stop/start workflow.

### Application endpoints

Use the frontend origin so Nginx proxies API calls to the backend:

| Method | URL | Purpose |
| --- | --- | --- |
| GET | `http://localhost:8088/api/menu` | Retrieve the sample menu. |
| POST | `http://localhost:8088/api/orders` | Submit a demo order. |
| GET | `http://localhost:8088/health` | Backend health route through the proxy. |
| GET | `http://localhost:8088/actuator/health` | Spring Boot Actuator health, including database status. |
| GET | `http://localhost:8088/actuator/prometheus` | Prometheus-format backend metrics. |

Example order request body:

```json
{
  "items": [
    { "id": 1, "name": "Margherita Pizza", "price": 249 }
  ]
}
```

Example PowerShell checks:

```powershell
Invoke-RestMethod http://localhost:8088/api/menu
Invoke-RestMethod -Uri http://localhost:8088/api/orders -Method Post -ContentType 'application/json' -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod http://localhost:8088/actuator/health
```

## Kubernetes deployment and access

The manifests target the existing Minikube profile `ssed4`; they do not reset or recreate it. From the repository root, start/reuse that profile and apply resources in dependency order:

```powershell
minikube start -p ssed4
kubectl apply -f k8s/00-namespace.yaml
.\k8s\prepare-registry-secret.ps1
kubectl apply -f k8s/01-configmap.yaml
.\k8s\prepare-secret.ps1
kubectl apply -f k8s/02-secret.local.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl wait --for=jsonpath='{.status.phase}'=Bound pvc/mysql-data-retry -n food-ordering --timeout=180s
kubectl rollout status deployment/mysql -n food-ordering --timeout=240s
kubectl apply -f k8s/05-backend.yaml
kubectl rollout status deployment/backend -n food-ordering --timeout=240s
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
kubectl rollout status deployment/frontend -n food-ordering --timeout=180s
```

The registry helper uses the existing Docker credential helper without printing credentials. The database Secret helper reads local `.env`; generated Secret files are ignored by Git. Apply monitoring after the application is ready:

```powershell
kubectl apply -f k8s/08-prometheus.yaml
$dashboard = kubectl create configmap grafana-dashboard -n food-ordering --from-file=food-ordering-dashboard.json=grafana/food-ordering-dashboard.json --dry-run=client -o yaml
$dashboard | kubectl apply -f -
kubectl apply -f k8s/09-grafana.yaml
kubectl rollout status deployment/prometheus -n food-ordering --timeout=240s
kubectl rollout status deployment/grafana -n food-ordering --timeout=240s
kubectl get pods,services,pvc -n food-ordering
```

For a local browser on Windows, leave each port-forward running in its own terminal:

```powershell
kubectl port-forward -n food-ordering svc/frontend 8081:80
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```

Access the application at **http://localhost:8081**, Prometheus at **http://localhost:9090**, and Grafana at **http://localhost:3000**. Grafana is configured for anonymous read-only viewing in this local lab. For direct NodePort access where the Minikube driver supports it, use `minikube service frontend -n food-ordering -p ssed4 --url`.

## Prometheus and Grafana

Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` every 15 seconds. The Spring Boot HTTP request histogram is enabled so the latency quantile query can be calculated. The provisioned Grafana dashboard is titled **Food Ordering Application Performance** and includes request rate, p95 latency and HTTP 5xx rate panels. The cluster did not have kube-state-metrics, so the optional backend Pod readiness panel is omitted.

Queries used in Prometheus and Grafana:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

The Grafana rule **Food Ordering p95 latency above 1 second** evaluates every minute and uses a two-minute pending period. It requires request traffic; no-data is treated as OK. No controlled threshold breach was simulated.

## Verification evidence and limitations

During the implementation verification, all five application and monitoring Pods were reported Ready with zero restarts. Recorded results:

- The frontend returned HTTP 200; `GET /api/menu` returned three menu entries.
- `POST /api/orders` returned “Demo order received” and an order ID; `/actuator/health` reported UP, including MySQL connectivity.
- The MySQL PVC was Bound and mounted. Prometheus reported the backend scrape target UP.
- PromQL returned approximately 0.30 requests/second and 0.035 seconds p95 latency; no 5xx series appeared in the queried five-minute window.
- Grafana health, the provisioned dashboard and the alert rule were checked. The alert was not firing because measured latency was below its threshold.

**Current evidence limitation:** no genuine application, Kubernetes dashboard, Prometheus, or Grafana screenshots were found in the repository. During this documentation pass, the localhost ports 8081, 3000, 9090 and 8001 were closed. Windows denied access to `C:\Users\vaish\.kube\config`, preventing a fresh Kubernetes context/status check. No cluster configuration was changed to bypass that access restriction. The verification above is identified as the recorded implementation verification, not a fresh check from this documentation pass.

## Repository and submission

GitHub fork URL: https://github.com/Vaishnavi2-dot/SSED-ESE-Set-B

The exam question paper remains in the root `README.md`. Project-specific deployment and monitoring instructions are in `k8s/README.md`; the implementation includes Dockerfiles, Compose configuration, Kubernetes manifests, Prometheus configuration and the Grafana dashboard export. A pull request URL and screenshots are not included in this report.
