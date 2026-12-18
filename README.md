## Implementation and Deployment

### Application Stack

- Frontend: Angular 18 and Nginx
- Backend: Spring Boot 3.3.5 and Java 17
- Database: MySQL 8.0
- Containerization: Docker multi-stage builds
- Kubernetes: Minikube
- Monitoring: Prometheus and Grafana

### Docker Images

- https://hub.docker.com/r/gippu/food-backend
- https://hub.docker.com/r/gippu/food-frontend

Image tags: v1

### Kubernetes Deployment

Namespace: food-ordering

The application uses Kubernetes Deployments, ClusterIP Services, NodePort, ConfigMap, Secret, persistent volume claims, resource requests and limits, and backend health probes.

### Deployment Commands

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl get pods,svc,pvc -n food-ordering
```

### Application URLs

- Frontend: http://localhost:8081
- Backend health: http://localhost:8082/health
- Menu API: http://localhost:8082/api/menu
- Metrics: http://localhost:8082/actuator/prometheus
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000

### Monitoring Setup

```bash
kubectl create configmap prometheus-config --from-file=prometheus/prometheus.yml -n food-ordering --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/08-prometheus.yaml
kubectl apply -f k8s/09-grafana.yaml
```

### Access Commands

Run each port-forward command in a separate terminal.

```bash
kubectl port-forward svc/frontend 8081:80 -n food-ordering
kubectl port-forward svc/backend 8082:8080 -n food-ordering
kubectl port-forward svc/prometheus 9090:9090 -n food-ordering
kubectl port-forward svc/grafana 3000:3000 -n food-ordering
```

### PromQL Queries

HTTP request rate:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

95th percentile response latency:

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

HTTP 5xx response rate:

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
```

Backend scrape availability:

```promql
up{job="food-backend"}
```

### Grafana Dashboard

Dashboard name: Food Ordering Application Performance

The dashboard monitors request rate, P95 response latency, HTTP 5xx errors and backend scrape availability.

### Alert Configuration

- Rule: High Backend Response Latency
- Threshold: Above 1 second
- Pending period: 2 minutes
- Evaluation interval: 1 minute
- Minimum traffic: Above 0.1 requests per second


### Limitations

Backend scrape availability is used instead of kube-state-metrics Pod readiness metrics. Application URLs require active Kubernetes port-forwarding sessions.

