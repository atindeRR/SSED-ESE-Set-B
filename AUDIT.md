# ESE Set B Project Audit

Audit basis: the question paper included in `README.md` (read only) and the repository state on `feature/docker-kubernetes-monitoring`. The README is the only copy of the paper found in the repository. No README edits were made during this audit. The branch already differs from `master` by a prior committed removal of nine `Examiner Notes` lines (commit `055c892`); that existing difference was left unchanged.

## Completed

- [x] Existing Angular application, Spring Boot API, MySQL configuration, Docker Compose file, Kubernetes manifests, and Prometheus config inspected.
- [x] Existing branch is `feature/docker-kubernetes-monitoring`.
- [x] Namespace manifest declares `food-ordering`.
- [x] MySQL Deployment and ClusterIP Service, PVC, backend Deployment and ClusterIP Service manifests exist; the frontend Deployment and NodePort Service have been added. `08-prometheus.yaml` provides in-cluster Prometheus scraping.
- [x] Frontend and backend Dockerfiles exist and use multi-stage builds.
- [x] Backend includes Spring Boot Actuator and Micrometer Prometheus registry dependencies; `/actuator/prometheus` is exposed by application properties.
- [x] Application source provides `/api/menu`, `/api/orders`, and `/health` endpoints.
- [x] Docker Compose defines MySQL, backend, frontend, Prometheus, and Grafana services.
- [x] All Kubernetes manifests pass strict `kubeconform` schema validation (14 resources across 9 files); Prometheus/Grafana YAML parses, and dashboard JSON parses with four panels.
- [x] Secret manifest has no embedded credential values; the deployment guide creates it from the ignored `.env` file.
- [x] ConfigMap now defines database host/name/port and application port, and database/backend workloads consume it.
- [x] Backend probes target the actual `/health` endpoint. Frontend and backend CPU/memory requests and limits are configured.
- [x] Kubernetes Prometheus scrape config now targets the backend Service DNS in `food-ordering`; a separate Compose target file supports local Compose DNS.
- [x] Grafana dashboard JSON, datasource/dashboard provisioning, alert rule provisioning, `DEPLOYMENT_GUIDE.md`, and `PROMQL.md` have been added.
- [x] Frontend and backend Dockerfiles built successfully in separate Docker builds, producing local tags `food-frontend:1.0.0` and `food-backend:1.0.0`.
- [x] Published and pulled `docker.io/shikhzztom/food-backend:1.0.0` and `docker.io/shikhzztom/food-frontend:1.0.0`; pull digests matched their push results.
- [x] Kubernetes backend and frontend manifests use the verified Docker Hub image references.
- [x] Strict Kubernetes schema validation passed again after the registry image update: 14 resources valid in 9 files.
- [x] `docker compose config --quiet` passed.
- [x] Local Compose stack was started; frontend menu returned 3 items and demo order returned `Demo order received` with an order ID. It was later stopped using `docker compose down` without `-v`; named volumes remain.
- [x] Compose Prometheus target reported `up`; `/actuator/prometheus` returned HTTP 200; request-rate and p95 queries returned data after enabling HTTP histogram buckets.
- [x] Grafana health API returned `ok`; after restart, Grafana logs confirm alerting and dashboard provisioning finished without provisioning errors.

## Incomplete

- [ ] Runtime behavior of Kubernetes manifests, ConfigMap/Secret wiring, health probes, and services still needs cluster verification.
- [ ] The 5xx query is syntactically successful but has no series because no server errors were generated during the smoke check.
- [ ] Grafana authenticated API verification returned HTTP 401; provisioning log confirms dashboard and alert files loaded, but live alert state and dashboard panel data were not retrieved.
- [ ] Kubernetes application, workload status, PVC binding, menu/order flow, Prometheus target in Kubernetes, and Ingress/NodePort reachability are pending.

## Missing

- [ ] Evidence screenshots or captured outputs for a successful deployment, Prometheus target, dashboard data, and alert evaluation.
- [ ] The paper asks for README setup instructions, but README remains the question paper and was left unchanged per instruction; `DEPLOYMENT_GUIDE.md` and `PROMQL.md` are supplemental documentation.
- [x] Existing Pull Request #144: https://github.com/atindeRR/SSED-ESE-Set-B/pull/144, from `ShikhTomar/SSED-ESE-Set-B:feature/docker-kubernetes-monitoring` to `atindeRR/SSED-ESE-Set-B:master`.
- [x] Updated the description of existing PR #144 with implementation, verification, and deployment status. Per the project owner, the existing title contains roll number `202401100400174`, student name `Shikha Tomar`, and department `CSEAIML-C`; the title was left unchanged.

## Verification required

- [x] The pre-existing Secret edit contained literal credential values. Those values were removed from the tracked manifest; a local Secret creation flow uses the ignored `.env` instead.
- [x] Docker image build and Compose config validation succeeded after using Docker outside the sandbox.
- [ ] Kubernetes API availability, cluster type, storage provisioner, ingress controller availability, and resulting Pod/Service/PVC states. `kubectl config current-context` reports no context; Minikube is installed but has no profile. The last recorded resource check showed 1.52 GiB free RAM, so cluster startup was deferred to avoid destabilizing the workstation.
- [x] Compose `/health` returned `ok`, its readiness healthcheck passed, `/actuator/prometheus` returned HTTP 200, and the frontend menu/order smoke check succeeded.
- [ ] Kubernetes liveness/readiness probes, service paths, and Kubernetes frontend menu/order flow remain unverified until a cluster is available.
- [x] Compose Prometheus target `UP`; request-rate and p95 query results observed. Grafana dashboard and alert provisioning completed in logs.
- [ ] Kubernetes Prometheus target status and Grafana alert rule evaluation under real or controlled traffic.
- [x] Docker Hub images were pushed and verified by pulling both exact tags: `docker.io/shikhzztom/food-backend:1.0.0` and `docker.io/shikhzztom/food-frontend:1.0.0`.
- [x] Fork repository and PR exist: `ShikhTomar/SSED-ESE-Set-B`, PR #144 to `atindeRR/SSED-ESE-Set-B`.
- [ ] Screenshots/evidence for Kubernetes deployment, live Prometheus queries, Grafana panel data, and alert evaluation; final Moodle submission.

## Latest completion attempt (2026-12-19)

- Audit began with a clean `feature/docker-kubernetes-monitoring` checkout at `51280c39f96c2b1fb0bdfa2e4ffde697127adc2c`.
- Docker daemon is reachable and has no containers. Docker volumes, including `ssed-ese-set-b_mysql_data` and `ssed-ese-set-b_grafana_data`, remain present. No volume was removed or pruned.
- Minikube v1.39.0 and kubectl v1.36.1 are installed. No Minikube profile exists and no kubectl context is selected. The last recorded host check reported 7.77 GiB total RAM and 1.52 GiB free; Docker reported 2 CPUs and 2.84 GiB memory. Kubernetes startup and deployment were deferred for resource safety.
- Static validation passed: 14 Kubernetes resources and 3 Grafana provisioning YAML files parse; Kubernetes and Compose Prometheus targets match their intended service DNS names; dashboard JSON parses and contains four panels.
- Runtime Kubernetes checks, live PromQL results, Grafana panel data, alert evaluation, and deployment screenshots remain pending because no cluster or monitoring stack is running.
- The frontend lockfile was generated; `npm ci` installed 841 packages and `npm run build` completed successfully. `package.json` has no test script. Java/Maven are unavailable, so backend build/tests were not run.
- `npm audit --json` reported 62 findings: 7 low, 33 moderate, 18 high, and 4 critical. The critical transitive development-tool packages are `piscina` 4.6.1 (prototype-pollution RCE, `<4.9.4`), `tar` 6.2.1 (archive decompression/parse DoS, `<=7.5.18`), `vite` 5.4.21 (network-exposed dev-server RCE, `>=4.0.0 <6.4.6`), and `websocket-driver` 0.7.5 (crafted-message corruption/DoS, `<0.8.0`). The production-only audit reported 5 findings (3 high in `@angular/common`, `@angular/compiler`, and `@angular/core`; 2 moderate in `@angular/animations` and `@angular/platform-browser`; 0 critical).
- `npm audit fix --dry-run` proposed only unrelated `npm-packlist`/`ignore-walk` changes and left all four critical findings. The current Angular 18 dependency tree pins these transitive tool versions/ranges; npm's suggested toolchain fixes require Angular 22.3.x, a major upgrade. No safe non-breaking fix was identified, and no audit fix was applied.
- Frontend Dockerfile now copies `package-lock.json` and runs `npm ci`; a Docker build was not run in this frontend task.
- PR #144 is open and points to the existing feature branch. The latest GitHub API query after the documentation push reports `mergeable: null` and `mergeable_state: unknown`; the commit status is pending with no status contexts and there are no review submissions. Branch protection requirements were not verified. Do not merge based on this audit.

## Scope and safety notes

The repository contains no separate question-paper file; the paper in `README.md` was used as the requirements source. README was not edited during this audit; the pre-existing `055c892` branch commit removes nine `Examiner Notes` lines relative to `master`, and that change was left untouched per instruction. The user's pre-existing `k8s/02-secret.yaml` edit was reviewed; its credential values were removed from the tracked manifest to honor the no-credentials rule. The local Secret creation flow uses the ignored `.env` file. The earlier configuration change was committed and pushed to the student's fork; this latest completion attempt has not deployed Kubernetes workloads or removed volumes. Docker image publication was previously verified by pull.
