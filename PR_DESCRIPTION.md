# Pull Request — SET B: Deployment and Monitoring of an Online Food Ordering System

**Name:** Satyam Kumar   
**University Roll Number:**  2400291530167     
**Forked repository:** https://github.com/Satyam-1o/SSED-ESE-Set-B  
**Target upstream repository:** https://github.com/atindeRR/SSED-ESE-Set-B

## Deployment details

- **Cluster:** kind v0.33.0 (`kindest/node:v1.37.0`) on Docker Desktop, host ports mapped via `kind-config.yaml`
- **Namespace:** `food-ordering` (monitoring stack in `monitoring`, ingress controller in `ingress-nginx`)
- **Images built and pushed to Docker Hub:**
  - Backend: `satyam3120/food-backend:v1` — https://hub.docker.com/r/satyam3120/food-backend
  - Frontend: `satyam3120/food-frontend:v1` — https://hub.docker.com/r/satyam3120/food-frontend
- **Kubernetes resources:** Namespace `food-ordering`, ConfigMap `food-config`, Secret `mysql-secret`, PVC `mysql-data` (1Gi, Bound via default `standard` StorageClass), Deployments/Services `mysql` (ClusterIP), `backend` (ClusterIP), `frontend` (NodePort `30080`, 2 replicas), Ingress `food-ordering-ingress` (`food-ordering.local`, ingress-nginx v1.12.1)
- **Health/resource configuration:** backend startup/readiness/liveness probes on `/health`; CPU/memory requests and limits for frontend, backend and MySQL; backend connects to MySQL via `mysql.food-ordering.svc.cluster.local:3306`
- **Monitoring:** Prometheus v2.55.1 scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` + kube-state-metrics, Grafana 11.3.1 with provisioned datasource, dashboard **Food Ordering Application Performance** (4 panels) and alert rule **Food Ordering API P95 Latency Above 1s** (`> 1s` for `2m`, evaluated every `30s`, minimum-traffic guard `>= 0.05 req/s`).

## Application URLs

- Frontend (NodePort): http://localhost:30080
- Ingress: http://food-ordering.local (`Host: food-ordering.local` verified)
- Prometheus: http://localhost:30090
- Grafana: http://localhost:30300 (`admin` / `admin`)

## Completed tasks summary

### Q1 — Containerization and Kubernetes deployment
- [x] Multi-stage Dockerfiles for Angular frontend (Node build → nginx runtime) and Spring Boot backend (Maven build → JRE Alpine runtime, non-root user)
- [x] Images built, tagged and pushed to Docker Hub, loaded into kind
- [x] Backend DB configuration via environment variables (ConfigMap + Secret)
- [x] Namespace, Deployments, ClusterIP Services, NodePort, Ingress, ConfigMap, Secret, PVC
- [x] Resource requests/limits, liveness/readiness/startup probes on `/health`
- [x] Verified menu retrieval, demo order submission, health check and DB connectivity through the deployed frontend

### Q2 — Monitoring, dashboarding and alerting
- [x] Spring Boot Actuator + Micrometer Prometheus metrics at `/actuator/prometheus` with HTTP histogram buckets
- [x] Prometheus scrape config targeting backend Service in `food-ordering`; all targets `UP`
- [x] Executed and explained PromQL queries for request rate, P95 latency and 5xx rate (`monitoring/promql-queries.md`)
- [x] Grafana dashboard **Food Ordering Application Performance** with 4 panels (request rate, P95 latency, 5xx rate, backend pod readiness via kube-state-metrics)
- [x] Provisioned Grafana alert rule with 2-minute `for` duration and minimum-traffic condition; demonstrated `Pending` → `Firing` using controlled latency injection (`X-Delay-Ms: 1500`) — P95 ≈ 1.75 s while firing
- [x] Evidence, screenshots, dashboard export and reproduction steps committed under `docs/`, `monitoring/` and `README.md`

## Evidence

- `README.md` — setup commands, URLs, verification steps
- `docs/evidence/` — kubectl output, smoke tests, ingress check, Prometheus targets, PromQL results, Grafana dashboard/alert JSON
- `docs/screenshots/` — frontend, Prometheus targets/queries, Grafana dashboard (normal + alert), Grafana alert rule (normal, pending, firing)
