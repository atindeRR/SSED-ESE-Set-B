# SSED-ESE-Set-B — Project Progress & Final Readiness Audit

- **Audit Date:** 2026-12-18
- **Project Directory:** `SSED-ESE-Set-B-master/`
- **Cluster:** Minikube `v1.39.0` (Kubernetes `v1.37.0`) | Docker Engine `29.10.2` | Docker Compose `v5.8.1`

---

## 1. Build Verification

### Frontend (`frontend/`)
- **Command:** `npm run build` (`ng build`)
- **Result:** Passed (`exit code 0`, `3.302s`)
- **Output:** `frontend/dist/food-ui/browser/` (`main.js` 138.46 kB, `polyfills.js` 34.52 kB, `styles.css` 754 B; total 173.73 kB)

### Backend (`backend/`)
- **Command:** `docker compose build backend` (runs `mvn dependency:go-offline -B` and `mvn clean package -DskipTests -B` on `maven:3.9.9-eclipse-temurin-17-alpine`)
- **Result:** Passed (`exit code 0`), producing `food-ordering-backend:1.0` (`eclipse-temurin:17-jre-alpine`, non-root `appuser`)

---

## 2. Docker Hub & Docker Compose Verification

- **Published Docker Hub Images (Verified via `docker manifest inspect`):**
  - Backend: `mandiranirankari/food-ordering-backend:1.0` (digest `sha256:4aa0245c58bd16c5b80c5aeb8b73510ac3913e9ade9f3dabf6732b938538e37d`) — https://hub.docker.com/r/mandiranirankari/food-ordering-backend
  - Frontend: `mandiranirankari/food-ordering-frontend:1.0` (digest `sha256:a0ac0f15ee31cf05a94e9095ae96a5bf786bf28930231549f6056e0310511457`) — https://hub.docker.com/r/mandiranirankari/food-ordering-frontend
- **Local Images Built:**
  - `food-ordering-backend:1.0` / `mandiranirankari/food-ordering-backend:1.0`
  - `food-ordering-frontend:1.0` / `mandiranirankari/food-ordering-frontend:1.0`
- **Services Started (`docker compose up -d`):**
  - `food-mysql` (`mysql:8.0`): `healthy` (`3306`)
  - `food-backend` (`food-ordering-backend:1.0`): `healthy` (`8081->8080`)
  - `food-frontend` (`food-ordering-frontend:1.0`): `healthy` (`4200->80`) *(Audit caught and fixed IPv6 `localhost` healthcheck in `frontend/Dockerfile` and `docker-compose.yml` by switching `wget` probe to `http://127.0.0.1:80/`)*
  - `food-prometheus` (`prom/prometheus:v2.55.1`): `running` (`9090`)
  - `food-grafana` (`grafana/grafana:11.3.0`): `running` (`3001->3000`)
- **Functional & Monitoring Checks:**
  - `GET http://localhost:4200/` -> HTTP `200`
  - `GET http://localhost:8081/health` -> `{"status":"ok"}`
  - `GET http://localhost:4200/api/menu` -> 3 items (`Margherita Pizza`, `Veg Burger`, `Pasta Alfredo`)
  - `POST http://localhost:4200/api/orders` -> `{"message":"Demo order received","orderId":"FOOD-1797585655436","persisted":true}`
  - `GET http://localhost:4200/api/orders` -> returned persisted orders from MySQL
  - Prometheus target `food-ordering-spring` -> `up`
  - Grafana `/api/health` -> `database: "ok"`, alert rule `High P95 HTTP Response Latency (> 1s for 2m)` loaded
- **Cleanup:** `docker compose down` executed cleanly after test so host ports remain free.

---

## 3. Kubernetes (Minikube) Verification

### Namespace `food-ordering`
- **Deployments (`1/1` Ready):**
  - `mysql` (`mysql:8.0`)
  - `backend` (`mandiranirankari/food-ordering-backend:1.0`, `imagePullPolicy: IfNotPresent`)
  - `frontend` (`mandiranirankari/food-ordering-frontend:1.0`, `imagePullPolicy: IfNotPresent`)
- **Docker Hub Pull & Rollout Observation:**
  - Initial anonymous pull from Minikube returned `429 Too Many Requests` from `registry-1.docker.io` due to Docker Hub anonymous IP rate limiting.
  - Confirmed both images exist on Docker Hub via authenticated `docker manifest inspect`.
  - Loaded `mandiranirankari/food-ordering-backend:1.0` and `mandiranirankari/food-ordering-frontend:1.0` into Minikube via `minikube image load`; both Deployments rolled out to `1/1 Running` (`0` restarts) with zero `ImagePullBackOff` / `ErrImagePull`.
- **Services:**
  - `backend` (`ClusterIP 10.108.224.185:8080`)
  - `mysql` (`ClusterIP 10.111.246.64:3306`)
  - `frontend` (`NodePort 10.109.105.78:80:30080/TCP`)
- **Storage:** `pvc/mysql-pvc` -> `Bound` (`1Gi`, `RWO`, StorageClass `standard`)
- **Config & Secrets:** `configmap/food-config` (5 keys), `secret/food-secret` (3 keys)
- **Functional & Persistence Checks (via `kubectl port-forward -n food-ordering svc/frontend 18080:80`):**
  - `GET /` -> HTTP `200`
  - `GET /api/menu` -> 3 seeded items from MySQL
  - `POST /api/orders` -> `FOOD-1797587107191` (`persisted: true`)
  - `GET /api/orders` -> 3 persisted orders returned from MySQL
  - `GET /actuator/health` -> `UP` (`db: MySQL`, `livenessState: UP`, `readinessState: UP`)
  - **PVC Survival Test:** Deleted `pod/mysql-db64c476d-hztgj`; replacement `pod/mysql-db64c476d-vprz6` became Ready in 20s and retained previously persisted orders.
- **Ingress Note:** `k8s/07-ingress.yaml` is implemented, while `minikube addons enable ingress` was disabled after `registry.k8s.io/ingress-nginx/controller:v1.15.1` stalled pulling over the network. Frontend access works via `NodePort 30080` and `kubectl port-forward`.

---

## 4. Prometheus & Grafana Verification (`monitoring` Namespace)

- **Deployments (`1/1` Ready):** `prometheus`, `kube-state-metrics`, `grafana`
- **Services:** `prometheus` (`NodePort 9090:30090`), `kube-state-metrics` (`ClusterIP 8080,8081`), `grafana` (`NodePort 3000:30300`)
- **Prometheus Targets (all `up`):**
  - `food-ordering-spring` -> `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`
  - `kube-state-metrics` -> `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`
  - `prometheus` -> `http://localhost:9090/metrics`
- **PromQL Queries Verified:**
  - `sum(rate(http_server_requests_seconds_count[5m]))` -> `0.3684 req/s`
  - `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` -> `0.00874s` (baseline), `1.623s–1.750s` (during controlled latency test)
  - `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` -> `0` (verified after `/api/simulate-error` HTTP `500`)
  - `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` -> `1`
- **Grafana Verification:**
  - Datasource: `Prometheus` (`uid: prometheus`, `http://prometheus.monitoring.svc.cluster.local:9090`)
  - Dashboard: `Food Ordering Application Performance` (`uid: food-ordering-perf`) with 4 panels (`HTTP Request Rate Over Time`, `95th Percentile HTTP Response Latency`, `HTTP 5xx Response Rate`, `Backend Pod Readiness`)
  - Alert Rule: `High P95 HTTP Response Latency (> 1s for 2m)` (`interval: 30s`, `for: 2m`, `noDataState: OK`, `execErrState: OK`, minimum traffic condition `> 0.05 req/s`)
  - **Controlled Latency Trigger Test:** Sent slow requests (`GET /api/menu?delayMs=1500`); observed alert transition `inactive/Normal` -> `pending` (`activeAt=09:12:50Z`) -> `firing/Alerting` (`activeAt=09:14:50Z`), then auto-recover to `inactive` once traffic returned to normal.

---

## 5. Security & `.gitignore` Hygiene Check

- `.gitignore` excludes `.env`, `.env.*` (except `!.env.example`), `node_modules/`, `.angular/`, `.angular/cache/`, `dist/`, `target/`, `*.log`, `*.pem`, `*.key`, and `.DS_Store`.
- `.env.example`, `k8s/02-secret.yaml`, `k8s/monitoring/03-grafana.yaml`, `application.properties`, and `docker-compose.yml` contain only safe placeholder strings (`change-me`, `change-root-me`).
- No real credentials, API tokens, or private keys exist in any file.

---

## 6. Remaining Examination Requirements

1. **GitHub Fork, Commit, Push & Pull Request**: Initialize Git cleanly on `upstream/master`, commit to `feature/devops-exam-implementation`, push to your GitHub fork, and open the PR to `atindeRR/SSED-ESE-Set-B` (`master`).
2. **Evidence Screenshots**: Capture screenshots listed in `README.md` (including Docker Hub repository pages, `kubectl get pods,svc,pvc`, Campus Eats UI, `/actuator/prometheus`, Prometheus targets & 3 PromQL queries, Grafana dashboard & firing alert).
3. **Optional Kubernetes Ingress**: `k8s/07-ingress.yaml` is ready; `NodePort 30080` / `kubectl port-forward` currently serve the frontend.
