# SSED ESE Set B: Online Food Ordering System on Kubernetes

**Name:** Ravi Kishan
**Roll Number:** 202401100400154
**GitHub Fork:** https://github.com/RAVI-KISHAN-ui/SSED-ESE-Set-B

## Docker Images
- Backend: `docker.io/orlihocks/food-backend:v1`
- Frontend: `docker.io/orlihocks/food-frontend:v1`

## Q1: Deployment

### Build and push
```bash
docker build -t orlihocks/food-backend:v1 ./backend
docker build -t orlihocks/food-frontend:v1 ./frontend
docker push orlihocks/food-backend:v1
docker push orlihocks/food-frontend:v1
```

### Deploy (Minikube)
```bash
minikube start --driver=docker --cpus=4 --memory=6144
kubectl apply -f k8s/
kubectl get pods,svc,pvc -n food-ordering
```

### Access
```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
```
App URL: http://localhost:8081

### Test
```bash
curl http://localhost:8081/api/menu
curl -X POST http://localhost:8081/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Veg Burger","price":129}]}'
```

### Kubernetes resources
| Resource | File |
|---|---|
| Namespace `food-ordering` | k8s/00-namespace.yaml |
| ConfigMap (DB host, DB name, port) | k8s/01-configmap.yaml |
| Secret (MySQL credentials) | k8s/02-secret.yaml |
| PVC for MySQL | k8s/03-database-pvc.yaml |
| MySQL Deployment and Service (ClusterIP) | k8s/04-database.yaml |
| Backend Deployment and Service (ClusterIP), probes, resources | k8s/05-backend.yaml |
| Frontend Deployment and Service (NodePort) | k8s/06-frontend.yaml |
| Ingress | k8s/07-ingress.yaml |

- Backend connects to MySQL using Service DNS: `mysql.food-ordering.svc.cluster.local`.
- Liveness and readiness probes use `/health` on port 8080.
- CPU and memory requests/limits are set for frontend and backend.
- Both Dockerfiles use multi-stage builds.

## Q2: Monitoring

### Setup
```bash
kubectl apply -f prometheus/monitoring.yaml
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```
- Prometheus: http://localhost:9090 (target `food-ordering-spring` is UP)
- Grafana: http://localhost:3000 (admin / admin123)
- Metrics endpoint: `/actuator/prometheus`
- Actuator and Micrometer Prometheus registry are enabled in `pom.xml`. HTTP histogram buckets are enabled with
  `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.

### PromQL queries
1. **Request rate**
   `sum(rate(http_server_requests_seconds_count[5m]))`
   Average requests per second over the last 5 minutes (total traffic).
2. **p95 latency**
   `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
   95% of requests finished within this many seconds.
3. **5xx rate**
   `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`
   Server errors per second. Empty or 0 means no server errors occurred.

### Grafana dashboard
Dashboard: **Food Ordering Application Performance** (`grafana/food-ordering-dashboard.json`)
Panels: request rate, p95 latency, 5xx rate, backend availability.
Note: kube-state-metrics is not installed, so the availability panel uses the Prometheus `up` metric.

### Alert rule
- Name: High P95 Latency - Food Ordering Backend
- Condition: p95 latency > 1s for 2 minutes
- Evaluation interval: 1m, pending period: 2m
- False alerts are avoided with a minimum traffic condition (request rate > 0.05 req/s) and "No data" is set to Normal.
- Demo: the threshold was temporarily lowered to 0.0001 s to trigger the alert, then restored to 1 s.

## Screenshots
See the `screenshots/` folder.