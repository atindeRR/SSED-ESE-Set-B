# SUBMISSION

## Identity (REQUIRED — fill before PR/Moodle submission)

- **Name:** TODO (not provided)
- **University Roll Number:** TODO (not provided)
- **Course/Set:** SSED (AI316B) — ESE Set B
- **Task:** Deployment and Monitoring of an Online Food Ordering System

## Repository / PR Status (Actual)

- **Current local repo:** `C:\Users\saksh\SSED-ESE-Set-B`
- **Current `origin`:** `https://github.com/gravity0309/SSED-ESE-Set-B.git` (fetch/push)
- **Upstream (instructor Set B repo):** NOT VERIFIED. The exam paper contains a typo mentioning "Set A"; verify the correct official Set B instructor repository before forking/PR.
- **Fork URL:** NOT CONFIRMED / NOT CREATED BY THIS AGENT. (Cannot confirm ownership of `gravity0309` account; no GitHub CLI/auth.)
- **Pull Request URL:** NOT CREATED. Blockers: no `gh` CLI installed, no GitHub authentication, no confirmed fork/upstream, missing student identity (name/roll no).
- **PR target (when ready):** verified instructor Set B repository (confirm URL first).
- **PR source:** your fork `main`/working branch containing this work.

## What Was Completed (Actual)

- Reviewed supplied starter (Angular frontend, Spring Boot backend, MySQL config, k8s/prometheus placeholders).
- Implemented optimized multi-stage Dockerfiles + `.dockerignore` for frontend and backend.
- Configured Nginx SPA routing and `/api` + `/actuator` proxy to backend.
- Configured Spring Boot MySQL env-var connection and enabled Actuator/Prometheus + HTTP histogram buckets.
- Created complete Kubernetes manifests: namespace, configmap, secret (demo template), PVC, MySQL/backend/frontend deployments+services, NodePort + Ingress, resource requests/limits, backend `/health` probes.
- Created Prometheus scrape config (backend service in `food-ordering` namespace) and in-cluster Prometheus/Grafana manifests.
- Created Grafana dashboard JSON ("Food Ordering Application Performance") with required panels/queries/units.
- Created Grafana alert rule ("High Backend P95 Latency", p95 > 1s for 2m, eval 30s, min-traffic guard).
- Created README, DELIVERABLES mapping, evidence folder, and real environment/validation evidence.
- Validated all YAML/JSON manifests parse successfully (`evidence/q2/manifest-validation.txt`).

## Not Completed / Blocked (Actual)

| Item | Status | Reason |
|---|---|---|
| Docker image builds | BLOCKED | Docker daemon not running; Docker Desktop not installed/found. |
| Docker Hub/registry push | BLOCKED | No Docker daemon; no registry credentials. |
| Kubernetes deployment/verification | BLOCKED | No reachable cluster; no minikube/kind with working Docker backend. |
| Live `/api/menu` and `/api/orders` verification on cluster | BLOCKED | No deployment. |
| Prometheus target UP screenshot/output | BLOCKED | No running Prometheus/cluster. |
| PromQL live outputs | BLOCKED | No running Prometheus/cluster. |
| Grafana dashboard live screenshot | BLOCKED | No running Grafana/cluster. |
| Alert firing demonstration | BLOCKED | No running Grafana/Prometheus/cluster. |
| GitHub fork/PR creation | BLOCKED | No gh CLI/auth; fork/upstream not verified; missing identity. |

## Exact Manual Actions Required

1. **Provide identity:** name and university roll number.
2. **Verify repo:** confirm whether `gravity0309/SSED-ESE-Set-B` is your fork or instructor repo; fork the verified official Set B repo if needed.
3. **Start Docker Desktop** (or Docker Engine) and confirm `docker ps` works.
4. **Login to registry:** `docker login` (Docker Hub) and set your username.
5. **Build/push images** (replace `DOCKERHUB_USERNAME`): see README.
6. **Update image names** in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml`.
7. **Create/start a cluster** (Minikube/Kind/Docker Desktop Kubernetes) and ensure `kubectl get nodes` works.
8. **Deploy Q1 manifests** and capture outputs into `evidence/q1/`:
   - `kubectl get pods -n food-ordering`
   - `kubectl get svc -n food-ordering`
   - `kubectl get pvc -n food-ordering`
   - `kubectl rollout status ...`
   - menu/order curl outputs and browser screenshot.
9. **Deploy monitoring manifests** and capture outputs into `evidence/q2/`:
   - Prometheus target UP screenshot
   - 3 PromQL query screenshots/outputs
   - Grafana dashboard screenshot
   - alert rule screenshot + firing/Pending/Firing evidence
10. **Restore normal behavior** after alert test.
11. **Commit/push to your fork** and create PR to verified instructor Set B repo with name, roll number, deployment details, URL, completed tasks, evidence.
12. **Submit on Moodle** (only if separately authorized) with fork URL, PR URL, evidence, README.

## PR Description Template (fill in)

```md
## Student
- Name: <YOUR NAME>
- University Roll Number: <YOUR ROLL NUMBER>

## Deployment Details
- Cluster: <Minikube/Kind/other>
- Namespace: food-ordering
- Backend image: <registry>/food-ordering-backend:1.0.0
- Frontend image: <registry>/food-ordering-frontend:1.0.0
- Frontend URL: <NodePort/Ingress/port-forward URL>

## Monitoring
- Prometheus URL: <url>
- Grafana URL: <url>
- Dashboard: Food Ordering Application Performance
- Alert: High Backend P95 Latency (p95 > 1s for 2m, eval 30s, min traffic guard)

## Completed Tasks
- [x] Q1 Dockerfiles + .dockerignore + Nginx SPA/API proxy
- [x] Q1 Kubernetes manifests (namespace/deployments/services/configmap/secret/PVC/probes/resources/ingress+nodeport)
- [x] Q2 Actuator + Prometheus scrape config
- [x] Q2 Grafana dashboard JSON + alert rule
- [ ] Live build/push evidence (attach)
- [ ] Live deployment evidence (attach)
- [ ] Live Prometheus/Grafana evidence (attach)

## Evidence
- See `evidence/` and `README.md`
```
