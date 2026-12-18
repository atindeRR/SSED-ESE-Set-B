# Campus Eats — Online Food Ordering System

## Software System Engineering and DevOps (AI316B)
SET B — End Semester Examination

GitHub: https://github.com/Himanshu2428cseaiml-droid/SSED-ESE-Set-B

## Architecture

Angular Frontend → Nginx → Spring Boot Backend → MySQL

Spring Boot Metrics → Prometheus → Grafana Dashboard and Alerts

## Technology Stack
- Angular 18
- Java 17 / Spring Boot
- MySQL 8
- Docker and Docker Hub
- Kubernetes / Minikube
- Prometheus
- Grafana

## Docker Images
- https://hub.docker.com/r/himanshu2428kumar/food-frontend
- https://hub.docker.com/r/himanshu2428kumar/food-backend

## Build and Push

```bash
docker build -t himanshu2428kumar/food-backend:1.0 ./backend
docker build -t himanshu2428kumar/food-frontend:1.0 ./frontend
docker push himanshu2428kumar/food-backend:1.0
docker push himanshu2428kumar/food-frontend:1.0
```

## Kubernetes Deployment

```bash
minikube start --driver=docker
kubectl apply -f k8s/
kubectl get pods,svc,pvc -n food-ordering
```

The deployment includes a namespace, ConfigMap, Secret, MySQL PVC,
Deployments, ClusterIP Services, NodePort, resource limits,
and backend health probes.

The database credentials are disposable local demo credentials.
Replace them before using this configuration outside the lab.

## Application Access

```bash
kubectl port-forward -n food-ordering svc/frontend 8088:80 &
kubectl port-forward -n food-ordering svc/prometheus 9095:9090 &
kubectl port-forward -n food-ordering svc/grafana 3005:3000 &
```

- Application: http://localhost:8088
- Prometheus: http://localhost:9095
- Grafana: http://localhost:3005
- Metrics: http://localhost:8088/actuator/prometheus

## Application Verification

```bash
curl http://localhost:8088/api/menu

curl -X POST http://localhost:8088/api/orders \
-H "Content-Type: application/json" \
-d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

curl http://localhost:8088/actuator/health
```

The supplied starter application supports demo orders.
MySQL runs with a persistent volume; demo order responses use the
starter application's in-memory logic.

## Prometheus Monitoring

Prometheus scrapes the backend Service in the food-ordering namespace
every 15 seconds.

### HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Measures HTTP requests per second.

### P95 Response Latency

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

Estimates the 95th percentile HTTP response latency in seconds.

### HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
```

Measures server errors per second. Zero is displayed when no
matching error series exists.

## Grafana Dashboard

Dashboard: Food Ordering Application Performance

Panels:
1. HTTP Request Rate
2. P95 Response Latency
3. HTTP 5xx Error Rate
4. Backend Scrape Availability

Kube-state-metrics is not installed. Prometheus up metric is used
to show backend scrape availability instead of pod readiness.

Dashboard JSON: grafana/dashboard.json

Import the dashboard JSON through Grafana Dashboard Import.

## Grafana Alert

- Rule: Food Ordering High P95 Latency
- Threshold: P95 API latency greater than 1 second
- Pending period: 2 minutes
- Evaluation interval: 1 minute
- Minimum API traffic: 0.1 requests/second
- Production rule: grafana/alert-rule.json
- Simulation: grafana/alert-test.json

To install the alert via the Grafana API:

```bash
curl -u admin:admin -H "Content-Type: application/json" \
-X POST http://localhost:3005/api/folders \
-d '{"uid":"food-monitoring","title":"Food Monitoring"}'

curl -u admin:admin -H "Content-Type: application/json" \
-X PUT http://localhost:3005/api/v1/provisioning/folder/food-monitoring/rule-groups/food-latency \
--data-binary @grafana/alert-rule.json
```

The controlled test uses a simulated latency of 1.5 seconds.
Use alert-test.json with the same PUT command to demonstrate firing.
Restore alert-rule.json immediately after testing.

## Observed PromQL Results

- HTTP request rate: approximately 0.918 requests/second
- P95 latency: approximately 8.4 milliseconds
- HTTP 5xx error rate: 0 errors/second

## Repository Structure

- frontend/ — Angular application and Dockerfile
- backend/ — Spring Boot application and Dockerfile
- k8s/ — Kubernetes deployment manifests
- prometheus/ — Prometheus scrape configuration
- grafana/ — Dashboard and alert configuration
- QUESTION-PAPER.md — Original examination instructions

