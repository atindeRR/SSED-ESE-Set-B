# Verification Record — SSED ESE (AI316B) Set B

All checks below were executed against the live Kubernetes cluster (`kind-ssed-lab`, Node `ssed-lab-control-plane` v1.32.2) and Docker Hub registry.

## 1. Docker Build & Registry Verification

| Image | Tag | Compressed Size | Registry URL |
|---|---|---:|---|
| `krishnav2104/food-ordering-backend` | `v1` | 122.69 MB | https://hub.docker.com/r/krishnav2104/food-ordering-backend |
| `krishnav2104/food-ordering-frontend` | `v1` | 21.03 MB | https://hub.docker.com/r/krishnav2104/food-ordering-frontend |

Verified via `docker manifest inspect` and Docker Hub v2 API (`https://hub.docker.com/v2/repositories/krishnav2104/.../tags/v1`).

---

## 2. Kubernetes Resources (`food-ordering` and `monitoring`)

### Namespaces
- `food-ordering` (`Active`)
- `monitoring` (`Active`)
- Existing `default` namespace Set A deployments were preserved untouched.

### Deployments & Pods (`food-ordering`)
- `pod/mysql-77cd586d5f-tdv5r` — `1/1 Running` (`10.244.0.15`)
- `pod/backend-7fc49986f9-rcdqs` — `1/1 Running` (`10.244.0.17`), initContainer `wait-for-mysql` succeeded, Spring Boot `FoodApiApplication` initialized `menu_items` and `orders` in MySQL
- `pod/frontend-7b8d5dc56c-9dppc` — `1/1 Running` (`10.244.0.18`)

### Services (`food-ordering`)
- `service/mysql` — `ClusterIP 10.96.20.189:3306/TCP`
- `service/backend` — `ClusterIP 10.96.252.54:8080/TCP`
- `service/frontend` — `NodePort 10.96.140.29:80:30081/TCP`
- `ingress.networking.k8s.io/food-ordering-ingress` — created (`food-ordering.local` -> `frontend:80`)

### PersistentVolumeClaim, ConfigMap, Secret (`food-ordering`)
- `pvc/mysql-pvc` — `Bound` to `pvc-91e915ac-2316-46de-9356-2dc80a1f2c35` (`1Gi`, `RWO`, StorageClass `standard` / `rancher.io/local-path`)
- `configmap/food-ordering-config` — 7 non-sensitive keys (`MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `SERVER_PORT`, `SPRING_DATASOURCE_URL`, Actuator/Micrometer settings)
- `secret/food-ordering-secret` — `Opaque`, 5 keys generated locally via `scripts/generate-k8s-secret.ps1`

### Monitoring Stack (`monitoring`)
- `pod/prometheus-78d6878b84-pfjxj` — `1/1 Running` (`10.96.223.69:9090:30091/TCP`)
- `pod/kube-state-metrics-66d5bbdf64-9tc9t` — `1/1 Running` (`10.96.31.153:8080/TCP`)
- `pod/grafana-675dc9878c-9rlvd` — `1/1 Running` (`10.96.213.190:3000:30092/TCP`)

---

## 3. Application Endpoint & End-to-End Verification

Accessed via `kubectl port-forward -n food-ordering svc/frontend 8088:80`:

| Endpoint | Method | Verified Output |
|---|---|---|
| `http://localhost:8088/` | `GET` | `200 OK` — Campus Eats Angular UI |
| `http://localhost:8088/health` | `GET` | `{"status":"ok","database":"connected"}` |
| `http://localhost:8088/api/menu` | `GET` | JSON array of 5 seeded MySQL menu items |
| `http://localhost:8088/api/orders` | `POST` | `201 Created` (`"storage":"mysql"`, `orderId: "FOOD-..."`) |
| `http://localhost:8088/api/orders` | `GET` | Returns persisted orders from MySQL `orders` table |
| `http://localhost:8088/actuator/prometheus` | `GET` | Exposes `http_server_requests_seconds_count` & `_bucket` histograms |

Direct MySQL query verification via `kubectl exec -n food-ordering deploy/mysql` confirmed both `menu_items` (5 rows) and `orders` (persisted `CONFIRMED` orders) exist in database `food`.

---

## 4. Prometheus, PromQL, Grafana Dashboard & Alert Verification

- **Prometheus Targets (`http://localhost:9091/targets`):**
  - `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`): **UP**
  - `kube-state-metrics` (`http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`): **UP**
  - `prometheus` (`http://localhost:9090/metrics`): **UP**
- **PromQL Queries Verified (`http://localhost:9091`):**
  - `sum(rate(http_server_requests_seconds_count[5m]))` -> `0.6256103274837005` req/s
  - `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` -> `0.028787362225654096` s (~28.8 ms)
  - `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` -> `0.03382983333333334` req/s (controlled `/api/error-test` run)
  - `kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}` -> `1`
- **Grafana (`http://localhost:3003`):**
  - Datasource `Prometheus` (`http://prometheus.monitoring.svc.cluster.local:9090`): `200 OK`
  - Dashboard `Food Ordering Application Performance` (`uid: food-ordering-perf`): 4 panels live, exported to `grafana/food-ordering-dashboard.json`
  - Alert Rule `High Backend P95 Response Latency` (`uid: high-backend-p95-latency`):
    - Initial state: `inactive` (`Normal`, `health: ok`)
    - Controlled latency test (`?delayMs=1600`): transitioned to `pending` at `09:09:10Z` (`14:39:10 IST`) and `firing` at `09:11:10Z` (`14:41:20 IST`) after persisting for 2 minutes
    - Recovery verified: restored normal traffic (`80` iterations) and confirmed alert returned to `inactive` (`Normal`, `health: ok`) at `09:14:40Z` (`14:44:40 IST`)
