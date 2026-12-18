# SSED ESE Set B (AI316B) — Complete Submission: Online Food Ordering System ("Campus Eats")

- **Student Name:** Anushka Jaiswal
- **University Roll Number:** 202401100400044
- **Project Title:** Deployment and Monitoring of an Online Food Ordering System (SSED ESE Set B)
- **Fork Repository:** https://github.com/aaaanushka/SSED-ESE-Set-B
- **Upstream Target:** https://github.com/atindeRR/SSED-ESE-Set-B *(Note: General Instruction #9 in the starter README references "Set A", whereas this repository and assessment are Set B; PR targets Set B as required.)*
- **Pull Request URL:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/110

---

## Deployment Details & Application URLs

- **Docker Hub Images:**
  - Backend: `anushkajai/food-ordering-backend:latest` (https://hub.docker.com/r/anushkajai/food-ordering-backend)
  - Frontend: `anushkajai/food-ordering-frontend:latest` (https://hub.docker.com/r/anushkajai/food-ordering-frontend)
- **Kubernetes Cluster:** Kind cluster `ssed-lab` (`v1.37.0`)
- **Namespaces:** `food-ordering` (application) and `monitoring` (Prometheus, kube-state-metrics, Grafana)
- **Application URLs (NodePort `30080` / `kubectl port-forward`):**
  - Frontend (`Campus Eats` Angular UI): `http://localhost:8088` (NodePort `30080`)
  - Backend API & Actuator: `http://localhost:8089` (`/api/menu`, `/api/orders`, `/health`, `/actuator/health`, `/actuator/prometheus`)
  - Prometheus UI: `http://localhost:9090`
  - Grafana UI: `http://localhost:3001`

---

## Summary of Completed Work

### Q1 — Containerization & Kubernetes Deployment (50 Marks)
- Built optimized multi-stage Dockerfiles for the Angular 18 + Nginx frontend (`frontend/Dockerfile`, `frontend/nginx.conf`) and Spring Boot 3.3.5 + Java 17 backend (`backend/Dockerfile`), plus `docker-compose.yml` for local testing.
- Built, tested locally, tagged, and pushed both images to Docker Hub (`anushkajai/food-ordering-backend:latest`, `anushkajai/food-ordering-frontend:latest`).
- Created and applied Kubernetes manifests (`k8s/00-namespace.yaml` through `k8s/07-ingress.yaml`) in namespace `food-ordering`:
  - `ConfigMap` (`food-ordering-config`) and `Secret` (`mysql-secret`)
  - `PersistentVolumeClaim` (`mysql-pvc`, `1Gi`, `Bound` via `standard` local-path StorageClass)
  - `Deployment` & `ClusterIP` Service for `mysql:8.0` and `backend`
  - `Deployment` & `NodePort` (`30080`) Service for `frontend` + `Ingress` (`food-ordering-ingress`)
  - CPU/memory requests & limits and `/health` liveness/readiness probes.

### Q2 — Performance Monitoring, Dashboarding & Alerting (50 Marks)
- Configured Spring Boot Actuator & Micrometer Prometheus registry with HTTP histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) exposing `/actuator/prometheus`.
- Deployed Prometheus (`v2.55.1`), `kube-state-metrics` (`v2.13.0`), and Grafana (`11.3.0`) in namespace `monitoring` (`k8s/monitoring/`).
- Verified `food-ordering-spring` and `kube-state-metrics` scrape targets are `UP` and executed all 3 required PromQL queries (HTTP request rate, p95 latency, HTTP 5xx rate).
- Created and exported the 4-panel Grafana dashboard **Food Ordering Application Performance** (`grafana/food-ordering-dashboard.json`).
- Configured and demonstrated the Grafana alert rule **High P95 HTTP Latency (>1s for 2m)** (`grafana/alert-rules.yaml`) with a `30s` evaluation interval and minimum-traffic guard (`($A > 1) && ($B > 0.05)`), verified transitioning to `Firing` under controlled `/api/menu?delayMs=1800` traffic.

---

## Verification Evidence

- **22 genuine screenshots** saved in `submission/evidence/` (`01-project-structure.png` to `22-grafana-alert-evaluation.png`)
- **100-mark verification matrix:** `submission/VERIFICATION_MATRIX.md`
- **Full reproducible guide:** `README.md`
