Analyzed README.md:L1-210
Ran list workspace files
Analyzed .env.example:L1-4
Analyzed docker-compose.yml
Analyzed Dockerfile
Analyzed pom.xml:L1-14
Analyzed application.properties:L1-9
Analyzed FoodApiApplication.java:L1-7
Analyzed MenuController.java:L1-23
Analyzed Dockerfile
Analyzed nginx.conf:L1-6
Analyzed package.json:L1
Analyzed angular.json:L1
Analyzed main.ts:L1-25
Analyzed index.html:L1
Analyzed styles.css:L1-3
Analyzed tsconfig.json:L1
Analyzed tsconfig.app.json:L1
Analyzed 00-namespace.yaml
Analyzed 01-configmap.yaml
Analyzed 02-secret.yaml
Analyzed 03-database-pvc.yaml
Analyzed 04-database.yaml
Analyzed 05-backend.yaml
Analyzed 06-frontend.yaml
Analyzed 07-ingress.yaml
Analyzed prometheus.yml:L1-7
Ran check git and CLI tools · Exited with code 1

Checking your git remote and installed Docker/Kubernetes tools before planning the changes.

Ran check Java, Maven, Node, and WSL · Exited with code 1
Edited application.properties
Edited MenuController.java
Edited Dockerfile
Created .dockerignore
Edited Dockerfile
Created .dockerignore
Edited docker-compose.yml
Edited 00-namespace.yaml
Edited 01-configmap.yaml
Edited 02-secret.yaml
Edited 03-database-pvc.yaml
Edited 04-database.yaml
Edited 05-backend.yaml
Edited 06-frontend.yaml
Edited 07-ingress.yaml
Edited prometheus.yml
Created food-ordering-dashboard.json
Created alert-rule.yaml
Created 00-namespace.yaml
Created 01-kube-state-metrics.yaml
Created 02-prometheus.yaml
Created 03-grafana.yaml
Ran validate JSON and YAML syntax
Ran validate Grafana ConfigMap payloads
Edited README.md
Ran check git status of changes

I have updated the codebase to cover both **Question 1** and **Question 2**.

### Changes Made

#### 1. Backend & Frontend Configuration
- [application.properties](file:///e:/Projects/SSED-ESE-Set-B/backend/src/main/resources/application.properties):
  - Configured `server.port` via `APP_PORT`/`SERVER_PORT` and MySQL connection via `DB_HOST`, `DB_PORT`, `DB_NAME`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` (with `allowPublicKeyRetrieval=true` and `useSSL=false` for MySQL 8).
  - Enabled Micrometer Prometheus histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`) and explicit SLO buckets (`50ms,100ms,250ms,500ms,1s,2s,5s`) so `http_server_requests_seconds_bucket` works for Q2's 95th percentile latency query and 1-second alert.
- [MenuController.java](file:///e:/Projects/SSED-ESE-Set-B/backend/src/main/java/edu/lab/food/MenuController.java):
  - Kept `/api/menu`, `/api/orders`, `/api/health`, and `/health` intact while adding optional MySQL persistence (`demo_orders` table) with graceful fallback if the DB isn't ready yet.
  - Added optional `?delayMs=` on `/api/menu` (capped at `10000` ms) to easily trigger the Q2 latency alert, plus `/api/simulate-error` (HTTP 500) to test the 5xx rate query.

#### 2. Containerization (Q1 Part A)
- [backend/Dockerfile](file:///e:/Projects/SSED-ESE-Set-B/backend/Dockerfile) & [backend/.dockerignore](file:///e:/Projects/SSED-ESE-Set-B/backend/.dockerignore): Multi-stage build (`maven:3.9-eclipse-temurin-17` -> `eclipse-temurin:17-jre-alpine`) running as non-root `appuser`.
- [frontend/Dockerfile](file:///e:/Projects/SSED-ESE-Set-B/frontend/Dockerfile) & [frontend/.dockerignore](file:///e:/Projects/SSED-ESE-Set-B/frontend/.dockerignore): Multi-stage build (`node:20-alpine` -> `nginx:1.27-alpine`) copying Angular 18's `dist/food-ui/browser` output and `nginx.conf`.
- [docker-compose.yml](file:///e:/Projects/SSED-ESE-Set-B/docker-compose.yml): Optional local Compose stack for `mysql`, `backend`, and `frontend`.

#### 3. Kubernetes Deployment Manifests (Q1 Part B)
- [00-namespace.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/00-namespace.yaml): Creates the `food-ordering` Namespace.
- [01-configmap.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/01-configmap.yaml): `food-config` with `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT=3306`, `DB_NAME=food`, `APP_PORT=8080`.
- [02-secret.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/02-secret.yaml): `food-secret` with MySQL credentials.
- [03-database-pvc.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/03-database-pvc.yaml): `mysql-pvc` (`1Gi`, `ReadWriteOnce`).
- [04-database.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/04-database.yaml): `mysql:8.0` Deployment (`Recreate` strategy, PVC mount, probes, resource limits) and ClusterIP Service `mysql`.
- [05-backend.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/05-backend.yaml): Backend Deployment (CPU/memory requests & limits, `/health` liveness & readiness probes, Prometheus scrape annotations) and ClusterIP Service `backend`.
- [06-frontend.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/06-frontend.yaml): Frontend Deployment (CPU/memory requests & limits) and NodePort Service `frontend` (port `30080`).
- [07-ingress.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/07-ingress.yaml): `food-ordering-ingress` routing `/` to `frontend:80`.

#### 4. Monitoring, Dashboarding & Alerting (Q2)
- [prometheus.yml](file:///e:/Projects/SSED-ESE-Set-B/prometheus/prometheus.yml): Scrapes `backend.food-ordering.svc.cluster.local:8080` at `/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080`.
- [food-ordering-dashboard.json](file:///e:/Projects/SSED-ESE-Set-B/grafana/food-ordering-dashboard.json): Exported **Food Ordering Application Performance** dashboard with all 4 required panels (HTTP request rate, p95 latency with 1s threshold, HTTP 5xx rate, and backend Pod readiness).
- [alert-rule.yaml](file:///e:/Projects/SSED-ESE-Set-B/grafana/alert-rule.yaml): **High Backend P95 Latency** rule (`($A > 1) && ($B > 0.05)` over 2m, `noDataState: OK`, evaluated every `30s`, `for: 2m`).
- Monitoring K8s manifests in [k8s/monitoring/](file:///e:/Projects/SSED-ESE-Set-B/k8s/monitoring):
  - [00-namespace.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/monitoring/00-namespace.yaml) (`monitoring` Namespace)
  - [01-kube-state-metrics.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/monitoring/01-kube-state-metrics.yaml)
  - [02-prometheus.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/monitoring/02-prometheus.yaml) (NodePort `30090`)
  - [03-grafana.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/monitoring/03-grafana.yaml) (NodePort `30300`, pre-provisioned Prometheus datasource, dashboard, and alert rule)
- [README.md](file:///e:/Projects/SSED-ESE-Set-B/README.md): Appended a full setup, verification, PromQL explanation, and alert testing guide.

### Verification Status
- All YAML manifests and Grafana JSON files (including the payloads embedded inside [03-grafana.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/monitoring/03-grafana.yaml)) passed syntax validation.
- Docker builds, Maven/Java compilation, and Kubernetes deployment were **not** executed here because `docker`, `kubectl`, `minikube`, `kind`, `helm`, and `mvn` are not installed on this machine's PATH.

---

### What You Need to Do

1. **Ensure you are working on your own GitHub fork**:
   - Your `origin` is currently `https://github.com/atindeRR/SSED-ESE-Set-B.git`. If that is the instructor's repo rather than your fork, fork it on GitHub first and update `git remote set-url origin <your-fork-url>`.
2. **Install / start Docker & Kubernetes** (e.g., Docker Desktop with Kubernetes enabled, or Docker + Minikube/Kind).
3. **Update the image owner placeholder**:
   - Replace `your-dockerhub-username` in [k8s/05-backend.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/05-backend.yaml) and [k8s/06-frontend.yaml](file:///e:/Projects/SSED-ESE-Set-B/k8s/06-frontend.yaml) with your Docker Hub username.
4. **Build and push the images**:
   ```powershell
   docker login
   docker build -t <your-dockerhub-username>/food-ordering-backend:1.0.0 ./backend
   docker build -t <your-dockerhub-username>/food-ordering-frontend:1.0.0 ./frontend
   docker push <your-dockerhub-username>/food-ordering-backend:1.0.0
   docker push <your-dockerhub-username>/food-ordering-frontend:1.0.0
   ```
5. **Deploy Q1 and verify**:
   ```powershell
   kubectl apply -f k8s/
   kubectl get pods,svc,pvc,ingress -n food-ordering
   ```
   Open the frontend (`http://localhost:30080` or `minikube service frontend -n food-ordering --url`), verify the menu loads and place a demo order, and take screenshots of the `kubectl` outputs and working UI.
6. **Deploy Q2 monitoring and verify**:
   ```powershell
   kubectl apply -f k8s/monitoring/
   kubectl get pods,svc -n monitoring
   ```
   - **Prometheus (`http://localhost:30090`)**: Screenshot **Status -> Targets** showing `food-ordering-spring` `UP`, and execute/screenshot the 3 PromQL queries from [README.md](file:///e:/Projects/SSED-ESE-Set-B/README.md).
   - **Grafana (`http://localhost:30300`, login `admin`/`admin`)**: Open **Dashboards -> Food Ordering -> Food Ordering Application Performance**, generate some traffic on `/api/menu` and `/api/simulate-error`, and screenshot all 4 panels.
   - **Trigger the Alert Rule**: Run the 3-minute `?delayMs=1500` loop documented in [README.md](file:///e:/Projects/SSED-ESE-Set-B/README.md) (`http://localhost:30080/api/menu?delayMs=1500` every 2s) and screenshot **Alerting -> Alert rules -> High Backend P95 Latency** showing `Pending` / `Firing`.
7. **Commit, push, open a Pull Request, and submit on Moodle**:
   - Save screenshots (e.g., in a `screenshots/` folder) and update [README.md](file:///e:/Projects/SSED-ESE-Set-B/README.md) with your actual Docker Hub image links and cluster URLs.
   - Commit and push to your fork, open a Pull Request to the original instructor repository (with your name, roll number, deployment details, URLs, and summary), and submit the GitHub fork URL, PR URL, code, and screenshots on Moodle.