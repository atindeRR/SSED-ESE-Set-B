# SUBMISSION — SET B ESE SSED (AI316B)

## Identity

| Field | Value |
|---|---|
| Student name | **Sakshi Kumari** |
| University roll number | **202401100400163** |
| Course / Set | SSED (AI316B) — ESE Set B |
| Task | Deployment and Monitoring of an Online Food Ordering System |
| Docker Hub username | `gravity0309` |
| GitHub username | `gravity0309` |

## Repository Links

| Item | URL / Status |
|---|---|
| Verified fork (`origin`) | https://github.com/gravity0309/SSED-ESE-Set-B |
| Verified instructor repo (`upstream`) | https://github.com/atindeRR/SSED-ESE-Set-B |
| Branch pushed | `master` (fork) |
| Mandatory Pull Request | **https://github.com/atindeRR/SSED-ESE-Set-B/pull/124** (created, open) |
| Docker Hub backend | https://hub.docker.com/r/gravity0309/food-ordering-backend |
| Docker Hub frontend | https://hub.docker.com/r/gravity0309/food-ordering-frontend |

Verification performed: `git ls-remote` succeeded for both remotes, and the GitHub fork page shows the `atindeRR/SSED-ESE-Set-B` fork relationship. The unauthenticated GitHub API was rate-limited (403), so git remote verification and the repository HTML were used.

## Live Deployment URLs (current)

| Component | URL | Verification |
|---|---|---|
| Application frontend | **http://localhost:30080** | HTTP 200, 3 menu items rendered, order confirmed |
| Backend API (port-forward) | http://127.0.0.1:18080/health | `{"status":"ok"}` |
| Prometheus NodePort | http://localhost:30090 | `/-/ready` HTTP 200 |
| Prometheus (port-forward) | http://127.0.0.1:19090 | Both scrape targets UP |
| Grafana NodePort | http://localhost:30300 | `/api/health` HTTP 200, Grafana 11.2.0 |
| Grafana dashboard/alert UI | **http://127.0.0.1:13001** | Login `admin` / `admin`; dashboard + restored alert state verified |
| Dashboard direct link | http://127.0.0.1:13001/d/food-ordering-perf/food-ordering-application-performance | 4 panels verified |
| Alert rules direct link | http://127.0.0.1:13001/alerting/list | Restored rule shows `Normal` |

Cluster: Kind `ssed-setb`, context `kind-ssed-setb`, namespace `food-ordering` plus `monitoring`. **Deployment intentionally left running; no cleanup performed.**

## Completed Work

- [x] Verified Docker daemon and Docker Hub authentication; pulled `hello-world` and pushed both application images.
- [x] Verified fork and instructor upstream; added `upstream` remote.
- [x] Created/used available Kubernetes cluster (Kind) because Minikube download was too slow.
- [x] Built, tagged, tested and pushed backend and frontend images to `gravity0309` Docker Hub.
- [x] Replaced placeholder image names in Kubernetes manifests.
- [x] Generated secure random MySQL credentials and applied them from a gitignored generated Secret file.
- [x] Deployed all application manifests; all rollouts succeeded; pods Running/Ready; PVC Bound.
- [x] Verified health, menu, demo order and actual MySQL persistence (API + direct SQL); source uses `JdbcTemplate`, not in-memory order storage.
- [x] Deployed Prometheus/Grafana/kube-state-metrics; both Prometheus targets UP.
- [x] Generated controlled traffic and captured real outputs for all three PromQL queries.
- [x] Verified all four dashboard panels; 5xx panel "No data" is expected because no 5xx responses occurred.
- [x] Demonstrated the p95 alert in Grafana using the permitted simulated-metrics approach (`vector(1.5)` and `vector(0.1)`), observed `Firing | for 2m`, then restored the original real PromQL rule and verified `Normal`.
- [x] Captured genuine browser screenshots and command outputs for Q1 and Q2.
- [x] Updated README.md, DELIVERABLES.md and SUBMISSION.md with actual URLs, digests, commands and evidence.
- [ ] Commit/push and PR URL finalization — see below.
- [x] Regenerated final ZIP (see below).

## Honest Caveats / Not Tested

| Item | Status | Reason |
|---|---|---|
| Natural backend p95 > 1s for 2m | NOT TESTED | Measured p95 was ~0.011 s. A slow-endpoint image build was attempted but Maven Central returned `429` for `slf4j-api:2.0.16`; per instruction, backend rebuild was stopped and simulated metrics were used. |
| Ingress hostname routing (`food-ordering.local`) | NOT TESTED | Ingress manifest applied, but no Ingress controller installed. Frontend NodePort was used and verified instead. |
| Grafana default credentials | Demo only | `admin`/`admin` used for the lab; change outside this environment. |

No screenshots, query results or deployment states were fabricated. The simulated alert is explicitly documented in `README.md`, `DELIVERABLES.md` and `evidence/q2/alert-firing-state.txt`.

## Final ZIP

`C:\Users\saksh\SSED-ESE-Set-B\SET_B_Food_Ordering_Final_Submission.zip`

Includes final source, Dockerfiles, Kubernetes manifests, Prometheus/Grafana config, evidence/screenshots and documentation. Excludes `.git`, `node_modules`, `target`, build caches and real/generated secrets.

## Pull Request Description

```md
## Student
- Name: Sakshi Kumari
- University Roll Number: 202401100400163
- Course/Set: SSED (AI316B) — ESE Set B

## Deployment Details
- Cluster: Kind `ssed-setb` (context `kind-ssed-setb`)
- Namespace: `food-ordering` (monitoring in `monitoring`)
- Backend image: `gravity0309/food-ordering-backend:1.0.0`
- Frontend image: `gravity0309/food-ordering-frontend:1.0.0`
- Application URL: http://localhost:30080
- Backend API (port-forward): http://127.0.0.1:18080

## Monitoring
- Prometheus: http://localhost:30090 / http://127.0.0.1:19090
- Grafana: http://localhost:30300 / http://127.0.0.1:13001 (admin/admin)
- Dashboard: Food Ordering Application Performance (4 panels)
- Alert: High Backend P95 Latency — p95 > 1s for 2m, min-traffic guard

## Completed Tasks
- [x] Q1 Dockerfiles + .dockerignore + Nginx SPA/API proxy
- [x] Q1 Kubernetes manifests (namespace/deployments/services/configmap/secret/PVC/probes/resources/ingress+NodePort)
- [x] Q1 Docker build/push, deployment, health/menu/order and MySQL persistence verification
- [x] Q2 Actuator + Prometheus scrape config + both targets UP
- [x] Q2 Grafana dashboard JSON + 4 verified panels
- [x] Q2 Grafana alert rule; firing demonstrated with permitted simulated metrics and original rule restored
- [x] Real evidence in `evidence/q1/` and `evidence/q2/`

## Caveats
- Ingress host routing not tested (no ingress controller); NodePort verified instead.
- Natural p95 firing not tested because backend rebuild was blocked by Maven Central 429; simulated-metrics demo used and documented.

## Evidence
- See `evidence/runtime-status.txt`, `evidence/q1/**`, `evidence/q2/**`, `README.md`, `DELIVERABLES.md`.
```
