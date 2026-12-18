---

# Implementation and Submission Details

**Name:** Sneh Singh  
**University Roll Number:** 202401100400187  
**Subject:** SSED (AI316B)  
**Set:** B

## 1. Application Architecture

- Frontend: Angular with Nginx
- Backend: Java Spring Boot
- Database: MySQL
- Container Registry: Docker Hub
- Kubernetes Cluster: Docker Desktop Kubernetes
- Monitoring: Prometheus and Grafana
- Namespace: food-ordering

## 2. Docker Images

Backend: `snehsingh/food-api:1.0`

Frontend: `snehsingh/food-ui:1.0`

Registry links:

- https://hub.docker.com/r/snehsingh/food-api
- https://hub.docker.com/r/snehsingh/food-ui

### Build Commands

```bash
docker build -t snehsingh/food-api:1.0 ./backend
docker build -t snehsingh/food-ui:1.0 ./frontend
docker push snehsingh/food-api:1.0
docker push snehsingh/food-ui:1.0
```

## 3. Kubernetes Deployment

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
```

The deployment uses ConfigMaps, Secrets, ClusterIP Services, NodePort, persistent storage, CPU and memory limits, and backend health probes.

### Verification Commands

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

## 4. Application URLs

- Frontend: http://localhost:30080
- Menu API: http://localhost:30080/api/menu
- Order API: http://localhost:30080/api/orders
- Metrics: http://localhost:30080/actuator/prometheus
- Grafana: http://localhost:30300

## 5. Monitoring Setup

```bash
kubectl apply -f k8s/08-prometheus.yaml
kubectl apply -f k8s/09-grafana.yaml
```

Prometheus collects Spring Boot Actuator metrics from the backend service using `/actuator/prometheus`.

The HTTP request histogram is enabled using:

```yaml
- name: JAVA_TOOL_OPTIONS
  value: "-Dmanagement.metrics.distribution.percentiles-histogram.http.server.requests=true"
```

## 6. PromQL Queries

### HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Measures HTTP requests per second.

### P95 Response Latency

```promql
histogram_quantile(0.95,sum by(le)(rate(http_server_requests_seconds_bucket[5m])))
```

Estimates the response time below which 95% of requests complete.

### HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Measures server errors per second.

### Backend Availability

```promql
up{job="food-backend"}
```

Indicates whether Prometheus can successfully scrape the backend. This is scrape availability rather than Kubernetes pod readiness.

## 7. Grafana Dashboard

Dashboard name: **Food Ordering Application Performance**

Panels:

- Request Rate
- P95 Latency
- 5xx Error Rate
- Backend Availability

Dashboard export: `dashboard.json`

Import this file into Grafana and select the configured Prometheus data source.

## 8. Grafana Alert Configuration

- Alert name: High P95 Latency
- Threshold: Above 1 second
- Pending period: 2 minutes
- Evaluation interval: 1 minute
- Minimum traffic: Above 0.1 requests per second

```promql
histogram_quantile(0.95,sum by(le)(rate(http_server_requests_seconds_bucket[5m]))) and (sum(rate(http_server_requests_seconds_count[5m])) > 0.1)
```

The alert was tested by temporarily lowering the threshold to 0.001 seconds. The Pending and Firing states were observed. The original threshold of 1 second was then restored, and the alert returned to Normal.

External email notifications were not configured because they are not required.

## 9. Deployment Summary

The frontend, backend, MySQL, Prometheus and Grafana were deployed on Kubernetes. Application monitoring, histogram metrics, dashboard visualization and controlled latency alert testing were implemented.

## 10. Repository

https://github.com/316kiet/SSED-ESE-Set-B
