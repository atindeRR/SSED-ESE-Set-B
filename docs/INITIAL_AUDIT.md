# Initial Repository Audit — SSED ESE Practical Examination (Set B / AI316B)

## 1. Assignment Requirements Summary

- **Exam:** SSED (AI316B) Set B — 100 Marks (Q1: 50 Marks, Q2: 50 Marks)
- **Application:** Online Food Ordering System ("Campus Eats")
- **Stack:** Angular 18 frontend (Nginx runtime), Java 17 / Spring Boot 3.3.5 backend, MySQL database, Kubernetes (`food-ordering` namespace), Prometheus, and Grafana.
- **Q1 (Containerization & Kubernetes):**
  - Multi-stage Dockerfiles for frontend and backend, built, tagged, and pushed to a container registry.
  - Kubernetes manifests (`00-namespace.yaml` through `07-ingress.yaml`) in namespace `food-ordering` with ConfigMap, Secret, PVC, MySQL, Backend (probes + resource requests/limits), Frontend (NodePort/Ingress), and working end-to-end menu/order flows.
- **Q2 (Monitoring, Dashboarding & Alerting):**
  - Spring Boot Actuator + Micrometer Prometheus at `/actuator/prometheus`.
  - Prometheus scraping the backend service in `food-ordering` and verifying 3 PromQL queries (request rate, p95 latency, 5xx rate).
  - Grafana dashboard `Food Ordering Application Performance` with 4 panels (exported to `grafana/food-ordering-dashboard.json`).
  - Grafana alert rule: p95 HTTP latency > 1s for 2 consecutive minutes (with minimum-traffic guard).
- **Evidence & Documentation:** Genuine screenshots in `evidence/`, `evidence/EVIDENCE_INDEX.md`, updated `README.md` with Mermaid architecture diagram, `docs/FINAL_COMPLETION_REPORT.md`, and `docs/TEST_RESULTS.md`.

## 2. Existing Implementation Status

| Component | File(s) | Status | Details |
|---|---|---|---|
| **Backend Source** | `backend/pom.xml`, `FoodApiApplication.java`, `MenuController.java`, `application.properties` | **Present & Complete** | Spring Boot 3.3.5, Java 17, `spring-boot-starter-web`, `spring-boot-starter-actuator`, `micrometer-registry-prometheus`, `spring-boot-starter-jdbc`, `mysql-connector-j`. Exposes `/api/menu`, `/api/orders`, `/api/health`, `/health`, `/actuator/prometheus`. MySQL env vars configured (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`). |
| **Backend Target** | `backend/target/` | **Pre-existing partial** | Contains `classes/` and `test-classes/` (no packaged JAR yet). |
| **Frontend Source** | `frontend/package.json`, `angular.json`, `src/main.ts`, `src/index.html`, `src/styles.css` | **Present & Complete** | Angular 18.2.0 standalone app (`@angular-devkit/build-angular:application`). `outputPath` is `dist/food-ui` (Angular 18 `application` builder outputs browser assets to `dist/food-ui/browser`). Calls `/api/menu` and `/api/orders`. |
| **Nginx Config** | `frontend/nginx.conf` | **Present** | Listens on port 80, serves `/usr/share/nginx/html`, proxies `/api/` to `http://backend:8080/api/` and `/actuator/` to `http://backend:8080/actuator/`. |
| **Dockerfiles** | `frontend/Dockerfile`, `backend/Dockerfile` | **Empty (0 bytes)** | Both files exist but are completely empty. |
| **Docker Compose** | `docker-compose.yml` | **Empty (0 bytes)** | Exists but empty. |
| **Env Template** | `.env.example` | **Present** | Defines `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`. |
| **Kubernetes Manifests** | `k8s/00-namespace.yaml` .. `k8s/07-ingress.yaml` | **Empty (0 bytes)** | All 8 YAML files exist but are completely empty. |
| **Prometheus Config** | `prometheus/prometheus.yml` | **Present (needs review)** | `scrape_interval: 15s`, `metrics_path: /actuator/prometheus`, `targets: ['backend:8080']`. Needs Kubernetes Service DNS (`backend.food-ordering.svc.cluster.local:8080`) if Prometheus runs outside `food-ordering` namespace. |
| **Grafana** | `grafana/` | **Missing** | Directory and `grafana/food-ordering-dashboard.json` do not exist yet. |
| **Evidence & Docs** | `evidence/`, `docs/` | **Missing** | Directories do not exist yet. |

## 3. Identified Technical Issues & Observations

1. **Git Repository:** `c:\SSED-ESE` currently has no `.git` directory (`git status` reports not a git repository). Per instructions, Git remotes/branches must not be altered or initialized/pushed without user action.
2. **Angular 18 Build Output Path:** `angular.json` uses `@angular-devkit/build-angular:application` with `outputPath: "dist/food-ui"`. In Angular 18, this places static files in `dist/food-ui/browser`, not `dist/food-ui`. The frontend `Dockerfile` must copy from `/app/dist/food-ui/browser`.
3. **Spring Boot & MySQL Dependency:** `pom.xml` includes `spring-boot-starter-jdbc` and `mysql-connector-j`, and `application.properties` configures `spring.datasource.url=${SPRING_DATASOURCE_URL:jdbc:mysql://mysql:3306/food}` with `spring.sql.init.mode=never`. Spring Boot's `DataSourceHealthIndicator` (via Actuator) or startup pool will attempt to connect to MySQL, so MySQL must be running and reachable at `mysql:3306` before/when the backend starts.
4. **Nginx Proxy Target:** `frontend/nginx.conf` proxies `/api/` and `/actuator/` to `http://backend:8080/`. Therefore, the backend Kubernetes Service in the `food-ordering` namespace must be named `backend` on port `8080`.
5. **Prometheus Cross-Namespace Target:** `prometheus/prometheus.yml` currently targets `backend:8080`. When Prometheus is deployed in a monitoring namespace (or via `kube-prometheus-stack` / dedicated `monitoring` namespace), it should target `backend.food-ordering.svc.cluster.local:8080` (or use `food-ordering` namespace if co-located). Using FQDN `backend.food-ordering.svc.cluster.local:8080` works from any namespace in the cluster.
6. **Cluster State:** Docker Desktop (`v29.9.3`) is running; Minikube (`v1.39.0`) is installed and currently `Stopped`.

## 4. Planned Implementation Sequence

1. **Phase 1:** Repository audit (`docs/INITIAL_AUDIT.md`) — *Complete*.
2. **Phase 2:** Author multi-stage `frontend/Dockerfile` and `backend/Dockerfile`; build and tag images.
3. **Phase 3:** Push images to Docker Hub (prompting user for `docker login` if unauthenticated).
4. **Phase 4:** Implement `k8s/00-namespace.yaml` through `k8s/07-ingress.yaml` and `k8s/secret.example.yaml`.
5. **Phase 5:** Start Minikube, deploy manifests, verify pods/services/PVC/DNS/API/frontend, and capture Q1 screenshots.
6. **Phase 6:** Deploy Prometheus (and verify `/actuator/prometheus`, targets `UP`, and all 3 PromQL queries with generated traffic).
7. **Phase 7:** Deploy Grafana, connect Prometheus datasource, create & export `Food Ordering Application Performance` dashboard (`grafana/food-ordering-dashboard.json`).
8. **Phase 8:** Configure and test Grafana latency alert rule (>1s p95 for 2m with minimum-traffic guard).
9. **Phase 9:** Capture all 21 genuine screenshots in `evidence/` and create `evidence/EVIDENCE_INDEX.md`.
10. **Phase 10:** Update `README.md` (with Mermaid diagram), write `docs/FINAL_COMPLETION_REPORT.md` and `docs/TEST_RESULTS.md`.
11. **Phase 11:** Final end-to-end verification and handoff.
