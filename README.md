# Online Food Ordering System – Kubernetes Deployment & Monitoring

## Project Overview

This project demonstrates the containerization, Kubernetes deployment, monitoring, and alerting of an Online Food Ordering System.

### Technology Stack
- Frontend: Angular 18
- Backend: Spring Boot 3.3.5
- Database: MySQL 8.0
- Containerization: Docker
- Orchestration: Kubernetes (Kind)
- Monitoring: Prometheus
- Dashboard and Alerting: Grafana

## 1. Docker Containerization

Multi-stage Dockerfiles are provided for both frontend and backend.

Build images:

```bash
docker build -t food-frontend:v1 ./frontend
docker build -t food-backend:v1 ./backend
```

## 2. Kubernetes Deployment

Kubernetes namespace: `food-ordering`

Resources:
- Frontend Deployment and NodePort Service
- Backend Deployment and ClusterIP Service
- MySQL Deployment and ClusterIP Service
- ConfigMap and Secret
- PersistentVolumeClaim for MySQL
- Resource requests and limits
- Backend health probes

Apply manifests:

```bash
kubectl apply -f k8s/
```

Check resources:

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
```

## 3. Application Access

Frontend:

```bash
kubectl port-forward -n food-ordering svc/frontend 8080:80
```

Open: http://localhost:8080

Backend API:
- `/api/menu`
- `/api/orders`
- `/health`
- `/actuator/health`
- `/actuator/prometheus`

## 4. Prometheus Monitoring

Prometheus monitors the Spring Boot backend.

Target:
`backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`

Access Prometheus:

```bash
kubectl port-forward -n monitoring svc/prometheus 9090:9090
```

Open: http://localhost:9090

### PromQL Queries

HTTP Request Rate:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

95th Percentile Latency:

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

HTTP 5xx Error Rate:

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

## 5. Grafana Dashboard

Access Grafana:

```bash
kubectl port-forward -n monitoring svc/grafana 3001:3000
```

Open: http://localhost:3001

Dashboard: **Food Ordering Application Performance**

Panels:
1. HTTP Request Rate
2. 95th Percentile HTTP Latency
3. HTTP 5xx Error Rate
4. Backend Pod Availability

Default login:
- Username: admin
- Password: admin

Change the default password after first login.

## 6. Alerting

Alert Rule: Food Ordering High P95 HTTP Latency

Condition:
- P95 latency greater than 1 second.
- Duration: 2 consecutive minutes.
- Evaluation interval: 30 seconds.

## 7. Screenshots and Evidence

The `screenshots/` folder contains:
1. Grafana Dashboard
2. Grafana Alert Rule
3. Kubernetes Pods
4. Kubernetes Services
5. MySQL PVC
6. Food Ordering Application
7. Successful Demo Order

## 8. Project Structure

```text
.
├── backend/
├── frontend/
├── k8s/
├── prometheus/
├── grafana/
├── screenshots/
├── docker-compose.yml
└── README.md
```

## 9. Verification

The following were verified in the local Kind cluster:
- Frontend, backend, MySQL, Prometheus and Grafana Pods Running.
- MySQL PVC Bound.
- Food menu successfully displayed.
- Demo order successfully submitted.
- Prometheus backend target UP.
- Grafana dashboard and latency alert configured.

## 10. Repository

GitHub Fork:

https://github.com/Ashishmanish/SSED-ESE-Set-B_202401100400056

Pull Request: To be added after submission.

---
**Subject:** AI316B – Software System Engineering & DevOps – Set B
