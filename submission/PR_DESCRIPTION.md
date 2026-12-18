# Pull Request Description — SSED ESE Set B (AI316B)

## Student & Assignment Details
- **Student Name:** Vanshika Aggarwal
- **University Roll Number:** 202401100400207
- **Programme / Branch:** B.Tech CSE (AI & ML)
- **Section:** C
- **Academic Year / Semester:** 3rd Year, 5th Semester
- **Subject:** Software Engineering and DevOps (SSED)
- **Course Code:** AI316B
- **Exam:** ESE — SET B
- **Project Title:** Deployment and Monitoring of an Online Food Ordering System using Docker, Kubernetes, Prometheus and Grafana

---

## Summary of Implementation

### Question 1 — Containerization & Kubernetes Deployment (50 Marks)
- **Frontend (`frontend/Dockerfile`):** Multi-stage build using `node:20-alpine` for Angular 18 production compilation and `nginx:1.27-alpine` to serve the SPA and reverse-proxy `/api/` and `/actuator/` to `http://backend:8080`.
- **Backend (`backend/Dockerfile`):** Multi-stage build using `maven:3.9-eclipse-temurin-17-alpine` and `eclipse-temurin:17-jre-alpine`, with Micrometer Prometheus histogram buckets enabled in `application.properties`.
- **Docker Hub Images:**
  - Frontend: `vanshikaa34/food-ordering-frontend:v1` ([Docker Hub](https://hub.docker.com/r/vanshikaa34/food-ordering-frontend))
  - Backend: `vanshikaa34/food-ordering-backend:v1` ([Docker Hub](https://hub.docker.com/r/vanshikaa34/food-ordering-backend))
- **Kubernetes Deployment (`food-ordering` namespace):**
  - `k8s/00-namespace.yaml` (`food-ordering`)
  - `k8s/01-configmap.yaml` (`food-ordering-config` for non-sensitive DB host/port/name/URL)
  - `k8s/02-secret.example.yaml` (template for `mysql-secret`; real credentials gitignored)
  - `k8s/03-database-pvc.yaml` (`mysql-pvc`, `2Gi`, `RWO`, `standard` StorageClass — verified `Bound` and data-persistent across Pod restart)
  - `k8s/04-database.yaml` (`mysql:8.0` Deployment + ClusterIP Service `mysql:3306`)
  - `k8s/05-backend.yaml` (`backend` Deployment + ClusterIP Service `backend:8080`, CPU/memory requests & limits, `/health` liveness & readiness probes)
  - `k8s/06-frontend.yaml` (`frontend` Deployment + NodePort Service `30180` -> `80`, CPU/memory requests & limits)
  - `k8s/07-ingress.yaml` (optional Ingress manifest)

### Question 2 — Performance Monitoring, Dashboarding & Alerting (50 Marks)
- **Prometheus (`prometheus/prometheus.yml`, `k8s/monitoring/01-prometheus.yaml`):**
  - Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` (`UP`) and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` (`UP`) every `15s`.
  - Executed and documented all 3 required PromQL queries (`sum(rate(http_server_requests_seconds_count[5m]))`, `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`, `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`).
- **Grafana (`k8s/monitoring/03-grafana.yaml`, `grafana/`):**
  - Provisioned Prometheus datasource (`http://prometheus.monitoring.svc.cluster.local:9090`).
  - Created & exported dashboard **Food Ordering Application Performance** (`grafana/dashboards/food-ordering-performance.json`) with all 4 mandatory panels:
    1. HTTP Request Rate Over Time
    2. 95th Percentile HTTP Response Latency (with 1.0s threshold)
    3. HTTP 5xx Response Rate
    4. Backend Pod Availability (Ready Replicas via `kube-state-metrics`)
  - Configured & provisioned alert rule **Food Ordering - High API Response Latency** (`grafana/provisioning/alerting/high-latency-alert.yaml`) triggering when p95 latency `> 1s` for `2m` with a minimum-traffic guard (`> 0.01 req/s`) and `noDataState: OK` to prevent false alerts.

---

## Access URLs (Local Kubernetes via `kubectl port-forward`)
- **Frontend Application:** `http://localhost:8081` (`kubectl port-forward -n food-ordering svc/frontend 8081:80`)
- **Backend Health & Metrics:** `http://localhost:18080/health`, `http://localhost:18080/actuator/prometheus` (`kubectl port-forward -n food-ordering svc/backend 18080:8080`)
- **Prometheus UI:** `http://localhost:19090` (`kubectl port-forward -n monitoring svc/prometheus 19090:9090`)
- **Grafana UI:** `http://localhost:13000` (`kubectl port-forward -n monitoring svc/grafana 13000:3000`)

---

## Evidence & Documentation
- **Comprehensive README:** `README.md`
- **Requirement Traceability & Guides:** `docs/`
- **CLI Outputs & Screenshots:** `evidence/command-outputs/`, `evidence/screenshots/`
- **Formal Submission Report:** `submission/SSED_ESE_Set_B_Implementation_and_Evidence.docx`
