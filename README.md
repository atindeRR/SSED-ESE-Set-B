# Online Food Ordering System — SSED (AI316B) Set B

Complete containerization, Kubernetes deployment, and Prometheus + Grafana observability implementation for the **Online Food Ordering System** (`food-ordering`).

> Original examination question paper preserved in [`EXAM_QUESTION.md`](EXAM_QUESTION.md).

## Architecture

```mermaid
flowchart LR
  User["User / Browser"] -->|"NodePort 30080 / localhost:8080"| FE["Frontend (Angular 18 + Nginx)"]
  FE -->|"/api/* & /actuator/*"| BE["Backend (Spring Boot 3.3.5)"]
  BE -->|"JDBC :3306"| DB["MySQL 8.0 + PVC (standard)"]
  Prom["Prometheus (:9090)"] -->|"Scrape /actuator/prometheus (15s)"| BE
  Graf["Grafana (:3000)"] -->|"PromQL"| Prom
```

## Technology Stack
- **Frontend**: Angular 18.2.0, Nginx (`nginx:alpine`)
- **Backend**: Java 17, Spring Boot 3.3.5, Spring Actuator, Micrometer Prometheus Registry, Spring JDBC
- **Database**: MySQL 8.0 with `1Gi` `PersistentVolumeClaim` (`standard` StorageClass)
- **Orchestration**: Kubernetes (`docker-desktop` Kind v1.36.1)
- **Monitoring**: Prometheus (`prom/prometheus:v2.53.0`) & Grafana (`grafana/grafana:11.1.0`)

## Docker Images & Registry Links
- **Backend**: [`aryantomar09/food-ordering-backend:v1`](https://hub.docker.com/r/aryantomar09/food-ordering-backend)
- **Frontend**: [`aryantomar09/food-ordering-frontend:v1`](https://hub.docker.com/r/aryantomar09/food-ordering-frontend)

```powershell
docker build -t aryantomar09/food-ordering-backend:v1 ./backend
docker build -t aryantomar09/food-ordering-frontend:v1 ./frontend
docker push aryantomar09/food-ordering-backend:v1
docker push aryantomar09/food-ordering-frontend:v1
```

## Kubernetes Deployment

```powershell
kubectl apply -f k8s/
kubectl create configmap grafana-dashboards -n food-ordering --from-file=grafana/dashboards/food-ordering-dashboard.json --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/monitoring/
```

## Access URLs (via `kubectl port-forward` or NodePort `30080`)
- **Frontend**: `http://localhost:8080` (`kubectl port-forward -n food-ordering svc/frontend 8080:80`)
- **Prometheus**: `http://localhost:9090` (`kubectl port-forward -n food-ordering svc/prometheus 9090:9090`)
- **Grafana**: `http://localhost:3000` (`kubectl port-forward -n food-ordering svc/grafana 3000:3000`, login: `admin` / `admin`)

## API Verification Commands (PowerShell)

```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/menu
Invoke-RestMethod -Uri http://localhost:8080/api/orders -Method Post -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod -Uri http://localhost:8080/api/health
```

## PromQL Queries
1. **HTTP Request Rate**: `sum(rate(http_server_requests_seconds_count[5m]))`
2. **95th Percentile HTTP Response Latency**: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
3. **HTTP 5xx Response Rate**: `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`

## Grafana Dashboard & Alerting
- **Dashboard**: `Food Ordering Application Performance` ([`grafana/dashboards/food-ordering-dashboard.json`](grafana/dashboards/food-ordering-dashboard.json))
- **Alert Rule**: `High Food Ordering API Latency` (`p95 > 1s` for `2m`, `30s` evaluation interval, minimum-traffic guard `sum(rate(http_server_requests_seconds_count[5m])) > 0.01`)

## Known Limitations
- `kube-state-metrics` is not installed in the cluster; Panel 4 displays Prometheus scrape target availability (`up{job="food-ordering-spring"}`) instead.
- `07-ingress.yaml` is intentionally a documented placeholder because `NodePort` (`30080`) and `kubectl port-forward` are used per exam instructions.

## Completion Checklist
- **Q1**: Multi-stage Dockerfiles, Docker Hub push, `food-ordering` namespace, ConfigMap, Secret, MySQL PVC (`Bound`), MySQL/Backend/Frontend Deployments & Services, `/health` probes, resource limits, and verified end-to-end menu + order persistence.
- **Q2**: `/actuator/prometheus` with histogram buckets, Prometheus scraping `backend.food-ordering.svc.cluster.local:8080` (`UP`), all 3 PromQL queries verified, Grafana dashboard provisioned & exported, and `High Food Ordering API Latency` alert rule provisioned.
