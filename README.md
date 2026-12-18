# Food Ordering Application — SSED ESE Set B

## Overview
Containerized food ordering application deployed on Kubernetes.

## Technology
- Angular frontend with Nginx
- Spring Boot 3.3.5, Java 17 backend
- MySQL 8.4
- Docker, Kubernetes, Prometheus and Grafana

## Docker Images
- Frontend: https://hub.docker.com/r/mahimabhat10/food-ordering-frontend
- Backend: https://hub.docker.com/r/mahimabhat10/food-ordering-backend

## Kubernetes
Manifest: `k8s/complete.yaml`
Namespace: `food-ordering`

Resources include frontend, backend and MySQL Deployments, Services, ConfigMap, Secret, PVC, resource requests/limits and backend health probes.

Apply:
`kubectl apply -f k8s/complete.yaml`

Check:
`kubectl get pods -n food-ordering`
`kubectl get services,pvc -n food-ordering`

Frontend: `http://localhost:8081`

## Monitoring
Prometheus scrapes:
`backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`

Grafana dashboard: `Food Ordering Application Performance`

Panels:
- HTTP request rate
- Maximum request latency
- 5xx error rate
- Backend availability

The backend currently exposes summary metrics rather than histogram buckets. Therefore latency is shown as maximum observed latency, not p95.

Alert condition: maximum observed latency above 1 second, pending for 2 minutes, evaluated every minute.

## Verification
- Backend health: `/actuator/health`
- Prometheus metrics: `/actuator/prometheus`
- Menu: `GET /api/menu`
- Demo order: `POST /api/orders`

## Author
Mahima Bhat
