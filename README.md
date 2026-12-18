# SSED (AI316B) ESE - Set B: Online Food Ordering System

Campus Eats (Angular + Spring Boot + MySQL) deployed on Docker Desktop Kubernetes (`kind`, `v1.36.1`) with Prometheus and Grafana.

- **Author:** Vineet Singh
- **Forked Repository:** https://github.com/VineetSinghSF/SSED-ESE-Set-B
- **Pull Request:** https://github.com/atindeRR/SSED-ESE-Set-B/pull/208
- **Backend Image:** `vineetsingh7457/food-ordering-backend:1.0.0` (`sha256:cf42caec1303cdc06b6d4f5072524efabd915a2782587f13c29e658fce62982d`)
- **Frontend Image:** `vineetsingh7457/food-ordering-frontend:1.0.0` (`sha256:f5af8b0329768b71771325eacf8c46e60490423d00f3655236f27330a4015c15`)

## Q1: Containerization & Kubernetes (`food-ordering` namespace)

Multi-stage Dockerfiles: `backend/Dockerfile` (Spring Boot 3.3.5, environment-variable DB config) and `frontend/Dockerfile` (Angular + Nginx).

Manifests applied:
- `k8s/00-namespace.yaml` - Namespace `food-ordering`
- `k8s/01-configmap.yaml` - ConfigMap `food-ordering-config`
- `k8s/02-secret.yaml` - Secret `mysql-secret`
- `k8s/03-database-pvc.yaml` - PVC `mysql-pvc` (`1Gi`, `ReadWriteOnce`, default StorageClass `hostpath`)
- `k8s/04-database.yaml` - MySQL `8.0` Deployment & ClusterIP Service (`mysql:3306`)
- `k8s/05-backend.yaml` - Backend Deployment & ClusterIP Service (`backend:8080`, `/health` probes, `250m`/`512Mi` req, `500m`/`1Gi` lim)
- `k8s/06-frontend.yaml` - Frontend Deployment & NodePort Service (`frontend`, `80:30080/TCP`, `100m`/`128Mi` req, `250m`/`256Mi` lim)

Note: `k8s/07-ingress.yaml` is unused because `NodePort` (`30080`) and `kubectl port-forward` are used.

Deploy and verify:

    kubectl apply -f k8s\00-namespace.yaml -f k8s\01-configmap.yaml -f k8s\02-secret.yaml -f k8s\03-database-pvc.yaml -f k8s\04-database.yaml -f k8s\05-backend.yaml -f k8s\06-frontend.yaml
    kubectl get all,pvc,cm,secret -n food-ordering
    kubectl port-forward svc/frontend 8080:80 -n food-ordering

URLs & Verified Endpoints:
- **Campus Eats UI:** http://localhost:8080 (NodePort `30080`)
- **GET `/api/menu`:** Margherita Pizza (`249`), Veg Burger (`129`), Pasta Alfredo (`199`)
- **GET `/api/health`:** `{"status":"ok"}` (Kubernetes backend probes hit `/health` on port `8080`)
- **POST `/api/orders`:** `Demo order received` (sample order IDs: `FOOD-1797587561664`, `FOOD-1797587794541`)
- **GET `/actuator/prometheus`:** Micrometer metrics (`http_server_requests_seconds_bucket`, `_count`, `_sum`, `_max`)

## Q2: Monitoring, Dashboarding & Alerting (`monitoring` namespace)

See `monitoring/README.md` for full reproduction steps.

- **Prometheus:** http://localhost:9090 (scrapes `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` as job `food-ordering-spring` and `http://localhost:9090/metrics` every `15s`; both targets `UP`)
- **Grafana:** http://localhost:3000 (`admin` / `admin`; default datasource `http://prometheus.monitoring.svc.cluster.local:9090`)
- **Dashboard Export:** `monitoring/food-ordering-dashboard.json` (`Food Ordering Application Performance`, UID `food-ordering-perf`)
  - Panels: HTTP Request Rate, 95th Percentile HTTP Response Latency, HTTP 5xx Response Rate (`or vector(0)`), and Backend Availability
  - Note: `kube-state-metrics` is not installed in this cluster, so Panel 4 uses `up{job="food-ordering-spring"}` to report backend availability
- **Alert Rule:** `High P95 HTTP Response Latency`
  - Query: `(histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))) and (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)`
  - Threshold: `IS ABOVE 1` (seconds)
  - Pending period (`For`): `2m`
  - Folder / Evaluation group: `Food Ordering Monitoring` / `latency-alerts`
  - No data handling: `OK` / `Normal` (minimum-traffic guard `> 0.05 req/s` avoids false alerts when idle)

PromQL Queries:
1. `sum(rate(http_server_requests_seconds_count[5m]))` - total HTTP requests per second over a 5-minute window
2. `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` - 95th percentile HTTP response latency (seconds) over 5 minutes
3. `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` - HTTP 5xx error rate per second (returns `Empty query result` when zero 5xx errors exist; Panel 3 appends `or vector(0)` to plot `0 req/s`)

## Screenshots (`screenshots/`)

- `fig01_docker_images.png`
- `fig02_dockerhub.png`
- `fig03_k8s_resources.png`
- `fig04_app_ui.png`
- `fig05_api_health.png`
- `fig06_actuator_prometheus.png`
- `fig07_prometheus_targets.png`
- `fig08_promql_rate.png`
- `fig09_promql_p95.png`
- `fig10_promql_5xx.png`
- `fig11_grafana_dashboard.png`