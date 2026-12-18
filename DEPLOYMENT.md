# SET B - Online Food Ordering System

## Q1: Containerization and Kubernetes Deployment

- Built backend and frontend using multi-stage Dockerfiles.
- Backend image: food-ordering-backend:1.0.0
- Frontend image: food-ordering-frontend:1.0.0
- Deployed MySQL with persistent volume storage.
- Configured Kubernetes Namespace, ConfigMap, Secret, PVC, Deployments, Services and Ingress.
- Verified backend and frontend application endpoints.

## Q2: Monitoring, Dashboarding and Alerting

- Deployed Prometheus and Grafana.
- Configured Prometheus to scrape Spring Boot metrics.
- Verified food-ordering-spring target is UP.
- Imported Food Ordering Application Performance dashboard.
- Configured High HTTP p95 Latency alert (>1s for 2m).

## Verification

- Backend, frontend and MySQL pods verified Running.
- MySQL PVC verified Bound.
- Frontend and API endpoints tested successfully.
- Prometheus metrics endpoint verified.
- Grafana dashboard and alert rule configured.

## Tools Used

Docker, Kubernetes, Minikube, MySQL, Prometheus, Grafana, Spring Boot and GitHub.
