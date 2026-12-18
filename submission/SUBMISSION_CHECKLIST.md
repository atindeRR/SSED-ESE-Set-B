# Submission Checklist — SSED ESE Set B (AI316B)

## Question 1 — Containerization & Kubernetes Deployment (50 Marks)
- [x] Angular multi-stage `frontend/Dockerfile`
- [x] Spring Boot multi-stage `backend/Dockerfile`
- [x] Both Docker images built successfully (`food-ordering-frontend:v1`, `food-ordering-backend:v1`)
- [ ] Both images tagged with Docker Hub username and pushed to registry (pending Docker Hub username)
- [x] `food-ordering` Namespace created (`k8s/00-namespace.yaml`)
- [x] `ConfigMap` (`k8s/01-configmap.yaml`) and `Secret` template (`k8s/02-secret.example.yaml`)
- [x] MySQL `PVC` (`k8s/03-database-pvc.yaml`) Bound (`2Gi`, `standard`) and persistence verified across pod restart
- [x] MySQL, Backend, and Frontend Deployments & Services running (`1/1 Ready`)
- [x] CPU/Memory requests and limits configured for all Deployments
- [x] Backend liveness and readiness probes configured on `/health`
- [x] Menu API (`GET /api/menu`) and Order API (`POST /api/orders`) verified end-to-end

## Question 2 — Monitoring, Dashboarding & Alerting (50 Marks)
- [x] Spring Boot Actuator & Micrometer Prometheus registry enabled (`/actuator/prometheus`)
- [x] HTTP server request histogram buckets enabled in `application.properties`
- [x] Prometheus deployed and scraping `backend.food-ordering.svc.cluster.local:8080` (`UP`)
- [x] `kube-state-metrics` deployed and scraping (`UP`)
- [x] All 3 PromQL queries executed and verified against live Prometheus
- [x] Grafana deployed with provisioned Prometheus datasource (`connected`)
- [x] Dashboard **Food Ordering Application Performance** (`grafana/dashboards/food-ordering-performance.json`) with all 4 mandatory panels
- [x] Alert rule **Food Ordering - High API Response Latency** (`> 1s` for `2m` with minimum-traffic guard `> 0.01 req/s`)
- [ ] Alert controlled test demonstration & live UI screenshots (pending Chrome remote debugging)
- [ ] Final Word document (`submission/SSED_ESE_Set_B_Implementation_and_Evidence.docx`) with embedded screenshots & student details
- [ ] Push to `origin/feat/ssed-ese-set-b` and open Pull Request to `atindeRR/SSED-ESE-Set-B`
