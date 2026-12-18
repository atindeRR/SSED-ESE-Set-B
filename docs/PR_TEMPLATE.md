## Student Details
- **Name:** Amit Kumar
- **University Roll Number:** 2400291530030
- **University Registration No:** 202401100400031
- **Branch & Section:** CSE(AIML) Sec A
- **Course / Assessment:** SSED (AI316B) — ESE Set B
- **Forked Repository URL:** https://github.com/amit7451/SSED-ESE-Set-B

## Deployment Details
- **Kubernetes Cluster:** Minikube (`v1.39.0`, Kubernetes `v1.37.0`, Docker driver)
- **Namespace:** `food-ordering`
- **Backend Image:** `amit7451/food-ordering-backend:1.0.0` (https://hub.docker.com/r/amit7451/food-ordering-backend)
- **Frontend Image:** `amit7451/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/amit7451/food-ordering-frontend)
- **Application Access URL:** `http://localhost:8081` (`kubectl port-forward -n food-ordering svc/frontend 8081:80`; NodePort `30080`; Ingress host `food-ordering.local`)
- **Prometheus URL:** `http://localhost:9090` (`kubectl port-forward -n food-ordering svc/prometheus 9090:9090`)
- **Grafana URL:** `http://localhost:3000` (`kubectl port-forward -n food-ordering svc/grafana 3000:3000`)

## Short Solution Overview — Q1 & Q2

### Q1 — Containerization and Kubernetes Deployment (Online Food Ordering System)
- **Backend (`backend/`):** Refactored the starter API into a clean layered Spring Boot 3.3.5 (Java 17) architecture (`controller`, `service`, `repository`, `dto`) backed by Spring JDBC (`JdbcTemplate`) and MySQL 8.0 (`menu_items`, `orders`, `order_items` via `schema.sql`). Implemented idempotent startup menu seeding, transactional `POST /api/orders` with authoritative DB pricing and unique `FOOD-*` references, clean `GET /health` probes, and `6/6` automated tests (`FoodApiApplicationTests` using H2 in MySQL mode).
- **Frontend (`frontend/`):** Enhanced the standalone Angular 18.2 (`Campus Eats`) interface with loading, error, retry, and order confirmation states, added `proxy.conf.json` and `package-lock.json`, and configured `nginx.conf` to serve the production bundle and reverse-proxy `/api/`, `/actuator/`, and `/health` to `http://backend:8080`.
- **Docker & Kubernetes (`k8s/`):** Authored multi-stage `Dockerfile`s (`maven:3.9.9-eclipse-temurin-17-alpine` -> `eclipse-temurin:17-jre-alpine` and `node:20-slim` -> `nginx:1.27-alpine`), `docker-compose.yml`, and `scripts/build-push.sh`, and pushed `1.0.0` images to Docker Hub (`amit7451`). Deployed standard manifests in namespace `food-ordering`: `ConfigMap`, `Secret`, `mysql-pvc` (`1Gi` `Bound`), `mysql`, `backend` (with `wait-for-mysql` `initContainer` using `mysql.food-ordering.svc.cluster.local`, CPU/memory requests & limits, and `/health` probes), `frontend` (`NodePort 30080`), and `Ingress` (`food-ordering.local`). Verified menu loading, demo order placement, and MySQL persistence across `kubectl rollout restart deployment/backend`.

### Q2 — Performance Monitoring, Dashboarding and Alerting
- **Metrics & Prometheus (`prometheus/`, `k8s/monitoring/prometheus.yaml`):** Enabled Spring Boot Actuator (`/actuator/prometheus`) with Micrometer Prometheus registry and HTTP server latency histograms (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`). Deployed Prometheus (`v2.55.1`) scraping `backend:8080/actuator/prometheus` (`job_name: food-ordering-backend`, `15s` interval), confirmed target `UP`, and verified PromQL queries for HTTP request rate, 95th percentile response latency, and HTTP 5xx error rate.
- **Grafana Dashboard (`grafana/dashboards/food-ordering-dashboard.json`, `k8s/monitoring/grafana.yaml`):** Deployed Grafana (`11.3.0`) with auto-provisioned Prometheus datasource (`http://prometheus:9090`) and the **Food Ordering Application Performance** dashboard containing all 4 panels (HTTP Request Rate, 95th Percentile Response Latency, HTTP 5xx Response Rate, and Backend Availability using `up{job="food-ordering-backend"}` as documented fallback without `kube-state-metrics`).
- **Grafana Unified Alerting (`grafana/provisioning/alerting/high-latency-alert.yaml`):** Provisioned rule **Food Ordering - High API Latency** (`30s` evaluation interval, `2m` pending window, condition `$A > 1 && $B > 0.01` combining p95 latency `> 1s` with minimum request rate `> 0.01 req/s`). Verified `Normal` state on Minikube and demonstrated the `Pending -> Firing` transition via a controlled temporary threshold test before keeping the final rule at `1s`.

## Summary of Completed Tasks & Evidence
- [x] Q1: Multi-stage Dockerfiles, image tagging, and Docker Hub push (`amit7451/food-ordering-backend:1.0.0`, `amit7451/food-ordering-frontend:1.0.0`)
- [x] Q1: Kubernetes manifests (`food-ordering` namespace, ConfigMap, Secret, MySQL PVC `Bound`, Backend/Frontend/MySQL Deployments & Services, Ingress, probes, resource limits)
- [x] Q1: Automated JUnit tests (`6/6`), Angular production build, `scripts/smoke-test.sh`, and MySQL persistence verified across backend Pod restart
- [x] Q2: Actuator Prometheus metrics, Prometheus target `UP`, and 3 PromQL queries executed
- [x] Q2: Auto-provisioned Grafana datasource, dashboard JSON export, and 4 populated panels
- [x] Q2: Grafana alert rule (`Food Ordering - High API Latency`) configured, verified, and transition demonstrated
- [x] Real screenshots, command/API outputs, formatted Word report (`docs/SSED_Set_B_Documentation_Amit_Kumar_2400291530030.docx`), and solution guide (`README_SOLUTION.md`) included
