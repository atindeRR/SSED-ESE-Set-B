# Pull Request — SSED (AI316B) ESE Set B Submission

## Student Details
- **Name:** `<Your Full Name>`
- **University Roll Number:** `202401100400117`
- **Forked Repository URL:** `https://github.com/<your-github-username>/SSED-ESE-Set-B`

## Deployment Details
- **Kubernetes Cluster:** Minikube (`food-ordering` namespace)
- **Docker Hub Images:**
  - Frontend: `maksud02/food-frontend:1.0.0`
  - Backend: `maksud02/food-backend:1.0.0`
- **Application URL:** `http://food-ordering.local` (Ingress) / `http://192.168.49.2:30080` (NodePort) / `http://localhost:8081` (Port-forward)
- **Prometheus URL:** `http://192.168.49.2:30090` (NodePort) / `http://localhost:9090` (Port-forward)
- **Grafana URL:** `http://192.168.49.2:30300` (NodePort) / `http://localhost:3000` (Port-forward)

## Summary of Completed Tasks

### Q1: Containerization & Kubernetes Deployment
- Created multi-stage `Dockerfile` for the Angular 18 frontend (`node:20-alpine` builder + `nginx:1.27-alpine` runtime) and Spring Boot 3.3.5 backend (`maven:3.9-eclipse-temurin-17-alpine` builder + `eclipse-temurin:17-jre-alpine` runtime).
- Configured `docker-compose.yml` for local verification.
- Created Kubernetes manifests in `k8s/`:
  - `00-namespace.yaml` (`food-ordering`)
  - `01-configmap.yaml` (`food-app-config` with Kubernetes Service DNS `mysql.food-ordering.svc.cluster.local`)
  - `02-secret.yaml` (`mysql-secret`)
  - `03-database-pvc.yaml` (`mysql-pvc`, `1Gi`)
  - `04-database.yaml` (MySQL 8.0 Deployment & ClusterIP Service)
  - `05-backend.yaml` (Spring Boot Deployment with `/health` probes, resource requests/limits, & ClusterIP Service)
  - `06-frontend.yaml` (Angular/Nginx Deployment with resource requests/limits & NodePort Service `30080`)
  - `07-ingress.yaml` (Ingress routing `food-ordering.local` to `frontend:80`)

### Q2: Performance Monitoring, Dashboarding & Alerting
- Configured `prometheus/prometheus.yml` and `k8s/monitoring/01-prometheus.yaml` to scrape `/actuator/prometheus` on `backend.food-ordering.svc.cluster.local:8080`.
- Deployed Grafana (`k8s/monitoring/02-grafana.yaml`) with auto-provisioned Prometheus datasource.
- Exported **Food Ordering Application Performance** dashboard (`grafana/food-ordering-dashboard.json`) with panels for HTTP request rate, p95 latency, HTTP 5xx rate, and backend availability.
- Configured Grafana alert rule (`grafana/latency-alert-rule.yaml`) for p95 HTTP latency `> 1s` for `2m` with a minimum-traffic guard (`> 0.01 req/s`) to prevent false alerts when idle.
- Added full setup, PromQL explanations, and verification steps in `DOCUMENTATION.md`.
