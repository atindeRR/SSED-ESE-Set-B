# Pull Request Description — SSED ESE Set B (AI316B)

Copy and paste this description when opening the Pull Request from your forked repository to `atindeRR/SSED-ESE-Set-B`:

---

## Student Details
- **Name:** Shaurya Rastogi
- **Email:** shaurya.2428cseaiml2@kiet.edu
- **University Roll Number:** `202401100400172`
- **Exam Set:** Set B — Deployment and Monitoring of an Online Food Ordering System (`food-ordering`)

## Container Images (Docker Hub)
- **Backend:** `shaurya2428/food-backend:1.0.0` (`shaurya2428/food-backend:latest`)
- **Frontend:** `shaurya2428/food-frontend:1.0.0` (`shaurya2428/food-frontend:latest`)

## Deployment Details & URLs
- **Kubernetes Cluster:** Local Kubernetes (K3s)
- **Application Namespace:** `food-ordering`
- **Monitoring Namespace:** `monitoring`
- **Frontend Application URL:** `http://localhost:30080` (NodePort) / `http://localhost` (Ingress)
- **Backend Health Endpoint:** `http://localhost:30080/health` (ClusterIP `backend.food-ordering.svc.cluster.local:8080/health`)
- **Prometheus Metrics Endpoint:** `http://localhost:30080/actuator/prometheus`
- **Prometheus UI URL:** `http://localhost:30090`
- **Grafana UI URL:** `http://localhost:30300`

## Summary of Completed Tasks

### Q1 — Containerization & Kubernetes Deployment
- Implemented MySQL persistence (`menu_items` and `orders` tables) in `MenuController.java` via `JdbcTemplate` and configured Micrometer HTTP server latency histograms in `application.properties`.
- Enhanced Angular frontend (`frontend/src/main.ts`, `frontend/nginx.conf`) to display live menu items, place demo orders, and view MySQL-persisted orders.
- Created optimized multi-stage `Dockerfile`s for Spring Boot backend (`maven:3.9.9-eclipse-temurin-17` -> `eclipse-temurin:17-jre-alpine`) and Angular frontend (`node:20-alpine` -> `nginx:1.27-alpine`), plus `docker-compose.yml`.
- Built, tagged, and pushed both images to Docker Hub (`shaurya2428/food-backend:1.0.0`, `shaurya2428/food-frontend:1.0.0`).
- Created and deployed Kubernetes manifests in `k8s/`: `food-ordering` Namespace, ConfigMap (`food-config`), Secret (`food-secret`), MySQL PVC (`mysql-pvc`), MySQL Deployment & ClusterIP Service, Backend Deployment & ClusterIP Service (with resource requests/limits, `/health` liveness & readiness probes, and Service DNS `mysql.food-ordering.svc.cluster.local`), Frontend Deployment & NodePort Service (`30080`), and Ingress (`food-ingress`).

### Q2 — Performance Monitoring, Dashboarding & Alerting
- Verified `/actuator/prometheus` exposes `http_server_requests_seconds_count` and `http_server_requests_seconds_bucket`.
- Deployed `kube-state-metrics`, Prometheus, and Grafana in the `monitoring` namespace (`k8s/monitoring/`).
- Configured Prometheus (`prometheus/prometheus.yml`) to scrape `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics`.
- Executed and documented the three required PromQL queries (request rate, p95 latency, 5xx error rate).
- Built and exported the **Food Ordering Application Performance** Grafana dashboard (`monitoring/grafana/food-ordering-dashboard.json`) with all 4 required panels.
- Configured and triggered the Grafana latency alert rule (**High 95th Percentile HTTP Response Latency (> 1s)** for 2 consecutive minutes with a minimum-traffic guard `> 0.05 req/s`).
- Included verification screenshots (`docs/screenshots/`), `monitoring/README.md`, `README.md`, and final report PDF (`docs/SSED_ESE_SetB_Report.pdf`).
