# Campus Eats — Online Food Ordering Deployment and Monitoring (Set B)

End-to-end containerized Online Food Ordering application (**Angular 18.2 + Nginx**, **Spring Boot 3.3.5 / Java 17 + Spring JDBC**, and **MySQL 8.0**) deployed with Kubernetes manifests, Prometheus scraping, a provisioned Grafana performance dashboard, and a Grafana Unified Alerting rule.

> The original Set B question paper has been preserved at [docs/SET-B-REQUIREMENTS.md](docs/SET-B-REQUIREMENTS.md).

---

## 1. Project Overview

**Campus Eats** lets users browse a persistent restaurant menu (`GET /api/menu`), place demo orders (`POST /api/orders`) with authoritative backend pricing and MySQL persistence, expose health probes (`GET /health`), and publish Micrometer/Prometheus HTTP metrics (`/actuator/prometheus`).

This repository satisfies both **Q1 (Containerization & Kubernetes Deployment)** and **Q2 (Prometheus Monitoring, Grafana Dashboarding & Alerting)** of SSED (AI316B) Set B without unnecessary infrastructure overhead.

---

## 2. Architecture

```text
                    USER / BROWSER
                          |
                          v
                  Kubernetes Ingress
               or NodePort (30080) / PF
                          |
                          v
                 FRONTEND SERVICE (frontend:80)
                          |
                          v
                Angular + Nginx Pod
                          |
                /api, /actuator, /health
                          |
                          v
                  BACKEND SERVICE (backend:8080)
                          |
                          v
                 Spring Boot Pod
                          |
                 Spring JDBC / SQL
                          |
                          v
                   MYSQL SERVICE (mysql:3306)
                          |
                          v
                   MySQL Pod (mysql:8.0)
                          |
                          v
                    MySQL PVC (mysql-pvc)


             MONITORING COMPONENTS (Namespace: food-ordering)

                  Spring Boot (backend:8080)
                       |
             /actuator/prometheus
                       |
                       v
                  Prometheus (prometheus:9090)
                       |
                       v
                    Grafana (grafana:3000)
                       |
              Dashboard + Latency Alert
```

All application and monitoring resources live in the `food-ordering` namespace and communicate via Kubernetes Service DNS (`frontend`, `backend`, `mysql`, `prometheus`, `grafana`).

---

## 3. Technologies Used

| Layer | Technology |
|---|---|
| Frontend | Angular 18.2 (standalone `AppComponent`), TypeScript 5.5, Nginx 1.27 Alpine |
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring JDBC (`JdbcTemplate`), Spring Boot Actuator, Micrometer Prometheus Registry |
| Database | MySQL 8.0 (`mysql:8.0`), H2 (MySQL compatibility mode for JUnit tests) |
| Containers | Docker multi-stage builds (`maven:3.9.9-eclipse-temurin-17-alpine` -> `eclipse-temurin:17-jre-alpine`, `node:20-slim` -> `nginx:1.27-alpine`) |
| Orchestration | Standard Kubernetes YAML manifests (Minikube / Kind / Docker Desktop compatible) |
| Monitoring & Alerting | Prometheus (`prom/prometheus:v2.55.1`), Grafana (`grafana/grafana:11.3.0`) with provisioned datasource, dashboard, and Unified Alerting |

---

## 4. Repository Structure

```text
SSED-ESE-Set-B/
├── README.md
├── README_SOLUTION.md
├── .env.example
├── .gitignore
├── docker-compose.yml
├── backend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/edu/lab/food/
│       │   │   ├── FoodApiApplication.java
│       │   │   ├── controller/
│       │   │   │   ├── HealthController.java
│       │   │   │   ├── MenuController.java
│       │   │   │   └── OrderController.java
│       │   │   ├── dto/
│       │   │   │   └── CreateOrderRequest.java
│       │   │   ├── repository/
│       │   │   │   ├── MenuRepository.java
│       │   │   │   └── OrderRepository.java
│       │   │   └── service/
│       │   │       ├── MenuService.java
│       │   │       └── OrderService.java
│       │   └── resources/
│       │       ├── application.properties
│       │       └── schema.sql
│       └── test/
│           ├── java/edu/lab/food/FoodApiApplicationTests.java
│           └── resources/application-test.properties
├── frontend/
│   ├── .dockerignore
│   ├── Dockerfile
│   ├── angular.json
│   ├── nginx.conf
│   ├── package.json
│   ├── package-lock.json
│   ├── proxy.conf.json
│   ├── tsconfig.json
│   ├── tsconfig.app.json
│   └── src/
│       ├── index.html
│       ├── main.ts
│       └── styles.css
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   ├── 07-ingress.yaml
│   └── monitoring/
│       ├── prometheus.yaml
│       └── grafana.yaml
├── prometheus/
│   └── prometheus.yml
├── grafana/
│   ├── dashboards/
│   │   └── food-ordering-dashboard.json
│   └── provisioning/
│       ├── alerting/
│       │   └── high-latency-alert.yaml
│       ├── dashboards/
│       │   └── dashboards.yaml
│       └── datasources/
│           └── datasource.yaml
├── scripts/
│   ├── build-push.sh
│   └── smoke-test.sh
├── docs/
│   └── SET-B-REQUIREMENTS.md
└── evidence/
    └── ...
```

---

## 5. Prerequisites

- Git
- Java 17 (`JAVA_HOME` configured) and Apache Maven 3.9+
- Node.js 20+ and npm (Node 20 LTS used in Docker; verified locally with Node 24 as well)
- Docker Desktop (or Docker Engine + Buildx + Compose v2)
- `kubectl`
- A local Kubernetes cluster (`minikube` or `kind`, or Docker Desktop Kubernetes)
- Docker Hub account (only if pushing images to Docker Hub)

---

## 6. Environment Configuration

Copy `.env.example` to `.env` for local Docker Compose overrides if desired:

```bash
cp .env.example .env
```

Default placeholders in `.env.example`:

- `MYSQL_DATABASE=food`
- `MYSQL_USER=food`
- `MYSQL_PASSWORD=change-me`
- `MYSQL_ROOT_PASSWORD=change-root-me`

### Kubernetes ConfigMap & Secret

- **ConfigMap (`k8s/01-configmap.yaml`)**: `MYSQL_HOST=mysql`, `MYSQL_PORT=3306`, `MYSQL_DATABASE=food`, `SERVER_PORT=8080`, `SPRING_DATASOURCE_URL`.
- **Secret (`k8s/02-secret.yaml`)**: contains local demonstration placeholders for `MYSQL_ROOT_PASSWORD`, `MYSQL_USER`, `MYSQL_PASSWORD`, `GRAFANA_ADMIN_USER`, and `GRAFANA_ADMIN_PASSWORD`.

> **Security Note:** Replace the placeholder values in `k8s/02-secret.yaml` (or create the secret imperatively via `kubectl create secret generic food-ordering-secret -n food-ordering ...`) before deploying to any shared cluster. Never commit real credentials.

---

## 7. Local Backend, Frontend, and Docker Compose Execution

### Run with Docker Compose (full stack)

```bash
docker compose up --build -d
docker compose ps
```

Note: `docker-compose.yml` defaults host port mappings to `3307:3306` (MySQL), `8082:8080` (Backend), and `8081:80` (Frontend) so local host services on `3306`/`8080` do not collide. Override via `MYSQL_HOST_PORT`, `BACKEND_HOST_PORT`, or `FRONTEND_HOST_PORT`.

Frontend will be available at `http://localhost:8081`.

### Run Backend & Frontend Separately for Development

1. Start a local MySQL 8 instance with database `food`, or export `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`:

```bash
cd backend
mvn spring-boot:run
```

2. Start the Angular dev server (uses `frontend/proxy.conf.json` to forward `/api`, `/actuator`, and `/health` to `http://localhost:8080`):

```bash
cd frontend
npm ci
npm start
```

---

## 8. Docker Build Commands

```bash
docker build -t food-ordering-backend:local ./backend
docker build -t food-ordering-frontend:local ./frontend
```

---

## 9. Docker Hub Login, Tagging, and Push Commands

Using the helper script:

```bash
docker login
DOCKERHUB_USERNAME=amit7451 VERSION=1.0.0 ./scripts/build-push.sh
```

Or manually:

```bash
docker login
docker tag food-ordering-backend:local amit7451/food-ordering-backend:1.0.0
docker tag food-ordering-frontend:local amit7451/food-ordering-frontend:1.0.0
docker push amit7451/food-ordering-backend:1.0.0
docker push amit7451/food-ordering-frontend:1.0.0
```

The Kubernetes manifests (`k8s/05-backend.yaml` and `k8s/06-frontend.yaml`) are already configured to use `amit7451/food-ordering-backend:1.0.0` and `amit7451/food-ordering-frontend:1.0.0`.

---

## 10. Minikube / Kind Setup

### Option A: Minikube

```bash
minikube start --cpus=2 --memory=4096
minikube addons enable ingress   # Optional, required only for k8s/07-ingress.yaml
```

If using local Docker images without pushing to Docker Hub:

```bash
minikube image load food-ordering-backend:local
minikube image load food-ordering-frontend:local
```

### Option B: Kind

```bash
kind create cluster --name food-ordering
kind load docker-image food-ordering-backend:local --name food-ordering
kind load docker-image food-ordering-frontend:local --name food-ordering
```

---

## 11. Kubernetes Deployment Commands

Apply namespace first, then core resources and monitoring:

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/
kubectl apply -f k8s/monitoring/
```

If using locally loaded images (`food-ordering-backend:local` / `food-ordering-frontend:local`):

```bash
kubectl set image deployment/backend backend=food-ordering-backend:local -n food-ordering
kubectl set image deployment/frontend frontend=food-ordering-frontend:local -n food-ordering
```

Wait for Pods and verify status:

```bash
kubectl wait --for=condition=ready pod -l app=mysql -n food-ordering --timeout=180s
kubectl wait --for=condition=ready pod -l app=backend -n food-ordering --timeout=180s
kubectl wait --for=condition=ready pod -l app=frontend -n food-ordering --timeout=120s
kubectl wait --for=condition=ready pod -l app=prometheus -n food-ordering --timeout=120s
kubectl wait --for=condition=ready pod -l app=grafana -n food-ordering --timeout=120s

kubectl get namespaces
kubectl get pods -n food-ordering
kubectl get deployments -n food-ordering
kubectl get services -n food-ordering
kubectl get pvc -n food-ordering
```

---

## 12. Application Access URL

### Port-Forward (Recommended across Minikube / Kind / Docker Desktop)

```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

- Application UI: `http://localhost:8081`

### NodePort Fallback

The `frontend` Service exposes NodePort `30080`:

- Minikube: `minikube service frontend -n food-ordering --url`
- Kind / Docker Desktop: `http://localhost:30080` (with Kind port mapping or node IP)

### Optional Ingress (`food-ordering.local`)

1. Enable Ingress controller (`minikube addons enable ingress`).
2. Add `<minikube-ip> food-ordering.local` (or `127.0.0.1 food-ordering.local` with `minikube tunnel`) to your hosts file.
3. Open `http://food-ordering.local`.

---

## 13. API Endpoints

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/menu` | Fetches all menu items from MySQL `menu_items` table |
| `POST` | `/api/orders` | Validates items, resolves authoritative prices from MySQL, stores `orders` + `order_items` in a transaction, returns order reference |
| `GET` | `/health` | Unauthenticated Kubernetes liveness/readiness probe (`{"status":"ok"}`) |
| `GET` | `/actuator/prometheus` | Exposes Micrometer & HTTP histogram metrics in Prometheus format |

Example `POST /api/orders` request:

```json
{
  "items": [
    { "id": 1, "quantity": 1 }
  ]
}
```

Example response (`201 Created`):

```json
{
  "message": "Order placed successfully",
  "orderId": "FOOD-447DDBB1",
  "items": [
    {
      "id": 1,
      "name": "Margherita Pizza",
      "price": 249,
      "quantity": 1,
      "lineTotal": 249
    }
  ],
  "totalAmount": 249
}
```

---

## 14. Database Configuration and PVC Verification

- Schema is defined in `backend/src/main/resources/schema.sql` (`menu_items`, `orders`, `order_items`) with foreign keys `fk_order_items_order` and `fk_order_items_menu_item`.
- Sample menu items (`Margherita Pizza` ₹249, `Veg Burger` ₹129, `Pasta Alfredo` ₹199) are seeded idempotently at startup via `MenuService.seedDefaultMenu()` without duplicating records on restart.
- Verify PVC and persisted orders in Kubernetes:

```bash
kubectl get pvc -n food-ordering
kubectl exec -n food-ordering deploy/mysql -- mysql -ufood -p"$(kubectl get secret food-ordering-secret -n food-ordering -o jsonpath='{.data.MYSQL_PASSWORD}' | base64 -d)" food -e "SELECT * FROM menu_items; SELECT * FROM orders; SELECT * FROM order_items;"
```

Verify persistence across backend restart:

```bash
kubectl rollout restart deployment/backend -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
```

---

## 15. Prometheus Access URL and Target Verification

```bash
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
```

- Prometheus UI: `http://localhost:9090`
- Targets Page: `http://localhost:9090/targets` — confirm job `food-ordering-backend` (`http://backend:8080/actuator/prometheus`) is **`UP`**.
- Target Query check:

```promql
up{job="food-ordering-backend"}
```

---

## 16. Grafana Access URL and Login

```bash
kubectl port-forward -n food-ordering svc/grafana 3000:3000
```

- Grafana URL: `http://localhost:3000`
- Default demo login (from `k8s/02-secret.yaml`):
  - Username: `admin`
  - Password: `demo-grafana-password-change-me`
- Both the `Prometheus` datasource (`http://prometheus:9090`) and the dashboard (`Food Ordering Application Performance` under folder **Food Ordering**) are auto-provisioned at startup.

---

## 17. Dashboard Panels and PromQL Queries

Dashboard JSON export: [grafana/dashboards/food-ordering-dashboard.json](grafana/dashboards/food-ordering-dashboard.json)  
Dashboard title: **Food Ordering Application Performance**

1. **HTTP Request Rate** (Time series, unit: requests/sec)
   ```promql
   sum(rate(http_server_requests_seconds_count{job="food-ordering-backend"}[5m]))
   ```
   *Interpretation:* Calculates the total incoming HTTP requests per second across all endpoints and status codes on `food-ordering-backend` averaged over a 5-minute sliding window.

2. **95th Percentile Response Latency** (Time series, unit: seconds)
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket{job="food-ordering-backend"}[5m])
     )
   )
   ```
   *Interpretation:* Aggregates the per-bucket request rates (`le`) over 5 minutes and estimates the 95th percentile response time (95% of requests complete faster than this duration).

3. **HTTP 5xx Response Rate** (Time series, unit: errors/sec)
   ```promql
   sum(rate(http_server_requests_seconds_count{job="food-ordering-backend",status=~"5.."}[5m]))
   ```
   *Interpretation:* Tracks the per-second rate of server-side HTTP `5xx` failures over 5 minutes to surface backend errors immediately.

4. **Backend Availability** (Stat panel, `1` = `UP`, `0` = `DOWN`)
   ```promql
   up{job="food-ordering-backend"}
   ```
   *Interpretation:* Reports whether Prometheus can actively scrape `/actuator/prometheus` on the `backend` Service (`1` = reachable/`UP`). Used directly instead of adding a separate `kube-state-metrics` exporter, keeping the monitoring stack minimal as noted in the Set B examiner notes.

---

## 18. Alert Rule Configuration & Demonstration

Provisioned via Grafana Unified Alerting in [grafana/provisioning/alerting/high-latency-alert.yaml](grafana/provisioning/alerting/high-latency-alert.yaml) and `k8s/monitoring/grafana.yaml`:

- **Rule name:** `Food Ordering - High API Latency`
- **Evaluation interval:** `30s`
- **Pending period (`for`):** `2m`
- **Query A (p95 latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-backend"}[5m])))`
- **Query B (minimum traffic):** `sum(rate(http_server_requests_seconds_count{job="food-ordering-backend"}[5m]))`
- **Alert condition (Math expression C):** `$A > 1 && $B > 0.01`

This ensures false alerts do not fire when traffic is zero or negligible (`<= 0.01` req/s).

### Demonstrating the Alert Transition (`Normal -> Pending -> Firing`)

1. Temporarily lower the threshold in `k8s/monitoring/grafana.yaml` (`$A > 0.005 && $B > 0.01`), apply, and restart Grafana:
   ```bash
   kubectl apply -f k8s/monitoring/grafana.yaml
   kubectl rollout restart deployment/grafana -n food-ordering
   ```
2. Generate steady API traffic for ~2.5 minutes:
   ```bash
   while true; do curl -fsS http://localhost:8081/api/menu >/dev/null; sleep 2; done
   ```
3. Observe `Food Ordering - High API Latency` transition from `Normal` -> `Pending` -> `Firing` in Grafana (**Alerting -> Alert rules**) or via `/api/prometheus/grafana/api/v1/rules`.
4. **Restore the required `1` second threshold (`$A > 1 && $B > 0.01`)**, re-apply `k8s/monitoring/grafana.yaml`, and restart Grafana.

---

## 19. Test Commands

### Backend Unit & Integration Tests (H2 in MySQL mode)

```bash
cd backend
mvn test
```

### Frontend TypeScript & Production Build Check

```bash
cd frontend
npm ci
npm run typecheck
npm run build
```

### End-to-End Smoke Test

```bash
BASE_URL=http://localhost:8081 PROMETHEUS_URL=http://localhost:9090 ./scripts/smoke-test.sh
```

---

## 20. Troubleshooting

- **Backend pod waiting on `wait-for-mysql`:** Check `kubectl logs -n food-ordering deploy/mysql` and verify `kubectl get pvc -n food-ordering` is `Bound`.
- **`ImagePullBackOff` on Minikube/Kind:** Ensure images were either pushed to Docker Hub with matching tags in `k8s/05-backend.yaml` / `k8s/06-frontend.yaml` or loaded into the cluster (`minikube image load` / `kind load docker-image`) and `imagePullPolicy: IfNotPresent` is used.
- **Prometheus `rate()` / `histogram_quantile()` returns `NaN`:** Send a few requests to `/api/menu` or `/api/orders` and wait 15–30 seconds for at least two Prometheus scrapes.
- **Local port `3306` or `8080` already in use with Compose:** Use `MYSQL_HOST_PORT=3307` and `BACKEND_HOST_PORT=8082` (defaulted in `docker-compose.yml`).

---

## 21. Cleanup Commands

### Kubernetes

```bash
kubectl delete namespace food-ordering
```

### Docker Compose

```bash
docker compose down -v
```

---

## 22. GitHub Submission & Pull Request Steps

1. Review your modified files:
   ```bash
   git status
   ```
2. Stage and commit changes:
   ```bash
   git add .
   git commit -m "Complete Set B food ordering app, Kubernetes manifests, Prometheus and Grafana monitoring"
   ```
3. Push to your forked GitHub repository:
   ```bash
   git push origin <your-branch>
   ```
4. Open a Pull Request from your fork to the instructor's original Set B repository using the template below:

### Pull Request Description Template

```markdown
## Student Details
- **Name:** Amit Kumar
- **University Roll Number:** 2400291530030
- **University Registration No:** 202401100400031
- **Branch:** CSE(AIML) Sec A
- **Forked Repository URL:** https://github.com/amit7451/SSED-ESE-Set-B

## Deployment Details
- **Kubernetes Cluster:** Minikube (Docker driver)
- **Namespace:** `food-ordering`
- **Frontend Image:** `amit7451/food-ordering-frontend:1.0.0` (https://hub.docker.com/r/amit7451/food-ordering-frontend)
- **Backend Image:** `amit7451/food-ordering-backend:1.0.0` (https://hub.docker.com/r/amit7451/food-ordering-backend)
- **Application Access URL:** `http://localhost:8081` (or NodePort `30080` / `http://food-ordering.local`)
- **Prometheus URL:** `http://localhost:9090`
- **Grafana URL:** `http://localhost:3000`

## Summary of Completed Tasks
- Implemented layered Spring Boot backend (`controller`, `service`, `repository`, `dto`) with Spring JDBC and MySQL persistence (`menu_items`, `orders`, `order_items`) plus idempotent menu seeding.
- Updated Angular 18 standalone frontend (`Campus Eats`) with loading/error/order states, `proxy.conf.json`, committed `package-lock.json`, and Nginx reverse proxy (`/api/`, `/actuator/`, `/health`).
- Created multi-stage Dockerfiles (`backend/Dockerfile`, `frontend/Dockerfile`), `docker-compose.yml`, and `scripts/build-push.sh`.
- Authored Kubernetes manifests in `k8s/` (Namespace, ConfigMap, Secret, MySQL PVC + Deployment/Service, Backend Deployment/Service with `/health` probes and initContainer, Frontend Deployment/NodePort Service, optional Ingress).
- Deployed Prometheus scraping `/actuator/prometheus` and Grafana with auto-provisioned datasource, `Food Ordering Application Performance` dashboard (`grafana/dashboards/food-ordering-dashboard.json`), and `Food Ordering - High API Latency` alert rule.
- Verified automated backend/frontend tests, Minikube deployment, MySQL PVC persistence across pod restarts, Prometheus metrics/targets, Grafana dashboard & alert rule, and `scripts/smoke-test.sh`; attached outputs in `evidence/`.
```
