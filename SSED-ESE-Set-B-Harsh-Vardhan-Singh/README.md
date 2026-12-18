# Online Food Ordering System on Kubernetes (SSED ESE Set B)

| | |
|---|---|
| Name | Harsh Vardhan Singh |
| Roll No. | 202401100400093 |
| Section | CSEAIML-B |
| Cluster | kind (Kubernetes in Docker) on Windows 11, Docker Desktop |

Angular frontend (nginx) -> Spring Boot backend -> MySQL 8, deployed in namespace `food-ordering`,
monitored with Prometheus + kube-state-metrics + Grafana in namespace `monitoring`.

```
browser --> Ingress (:80) / NodePort 30080 --> frontend (nginx)
                                             |-- /api/*  --> backend Service :8080 --> backend pods (x2)
                                                                     |--> mysql.food-ordering.svc.cluster.local:3306 (PVC)
Prometheus --(endpoints discovery, /actuator/prometheus)--> backend pods
Prometheus --> kube-state-metrics ;  Grafana --> Prometheus
```

## Repository layout

| Path | What |
|---|---|
| `backend/Dockerfile` | multi-stage: `maven:3.9-eclipse-temurin-17` build -> `eclipse-temurin:17-jre-alpine` runtime, non-root |
| `frontend/Dockerfile` | multi-stage: `node:20-alpine` (`ng build`) -> `nginx:1.27-alpine` |
| `frontend/nginx.conf` | serves the SPA, proxies `/api/` to the `backend` Service |
| `k8s/00..07-*.yaml` | Namespace, ConfigMap, Secret, PVC, MySQL, backend, frontend, Ingress |
| `k8s/monitoring/*.yaml` | Prometheus (+RBAC), kube-state-metrics, Grafana |
| `prometheus/prometheus.yml` | Prometheus scrape configuration |
| `grafana/` | datasource, dashboard provider, dashboard JSON export, alert rule |
| `kind-config.yaml` | local cluster with port mappings 80 / 30080 / 30090 / 30030 |
| `screenshots/` | evidence |

## Docker images

| Image | Registry link |
|---|---|
| `harshdubeydev/food-backend:1.0.0` | https://hub.docker.com/r/harshdubeydev/food-backend |
| `harshdubeydev/food-frontend:1.0.0` | https://hub.docker.com/r/harshdubeydev/food-frontend |

```powershell
docker build -t harshdubeydev/food-backend:1.0.0 backend
docker build -t harshdubeydev/food-frontend:1.0.0 frontend
docker login
docker push harshdubeydev/food-backend:1.0.0
docker push harshdubeydev/food-frontend:1.0.0
```

The backend reads its MySQL connection only from environment variables
(`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

## Q1 - Deploy on Kubernetes

```powershell
kind create cluster --name food --config kind-config.yaml
# Ingress controller for kind
kubectl apply -f https://kind.sigs.k8s.io/examples/ingress/deploy-ingress-nginx.yaml
kubectl wait -n ingress-nginx --for=condition=ready pod -l app.kubernetes.io/component=controller --timeout=180s

kubectl apply -f k8s/
kubectl get pods,svc,pvc,ingress -n food-ordering
```

What each manifest does:

- **ConfigMap `food-config`**: `DB_HOST=mysql.food-ordering.svc.cluster.local`, `DB_PORT`, `DB_NAME`, `SERVER_PORT`.
- **Secret `mysql-secret`**: `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD` (lab values).
- **PVC `mysql-pvc`**: 1Gi RWO, default StorageClass (`standard` in kind), mounted at `/var/lib/mysql`.
  MySQL uses `strategy: Recreate` so two pods never share the volume.
- **Backend**: 2 replicas, `SPRING_DATASOURCE_URL=jdbc:mysql://$(DB_HOST):$(DB_PORT)/$(DB_NAME)` built from the
  ConfigMap (Service DNS), credentials from the Secret. Requests 200m/256Mi, limits 500m/512Mi.
  Startup, liveness and readiness probes on `GET /health`.
- **Frontend**: 2 replicas, requests 50m/64Mi, limits 200m/128Mi, NodePort `30080`, plus Ingress on port 80.
- **Services**: `backend` and `mysql` are ClusterIP, `frontend` is NodePort.

### Application URLs

| URL | |
|---|---|
| http://localhost/ | frontend via Ingress |
| http://localhost:30080/ | frontend via NodePort |
| `kubectl port-forward -n food-ordering svc/frontend 8081:80` -> http://localhost:8081/ | fallback |

### Verify

```powershell
curl.exe http://localhost/api/menu
curl.exe -X POST http://localhost/api/orders -H "Content-Type: application/json" -d '{\"items\":[{\"id\":1,\"name\":\"Margherita Pizza\",\"price\":249}]}'
curl.exe http://localhost/actuator/health     # shows db: UP via the mysql Service
```

Results from my cluster (full output in `evidence/q1-deployment.txt`):

- 5/5 pods `Running` and `1/1 Ready` (2 backend, 2 frontend, 1 mysql); `backend` and `mysql` ClusterIP, `frontend` NodePort `80:30080`.
- `mysql-pvc` is `Bound`, 1Gi, StorageClass `standard`.
- `GET /api/menu` returns the 3 menu items through both Ingress and NodePort.
- `POST /api/orders` returns `{"message":"Demo order received", "orderId":"FOOD-...", ...}`.
- `/actuator/health` shows `db: UP (MySQL)`, so the backend reaches MySQL through the Service DNS name.
- Persistence: MySQL was scaled to 0 and back to 1 during the alert test; the new pod mounted the same PVC and `db` was `UP` again.

Screenshots: `screenshots/01-frontend-menu.png` (menu loaded), `screenshots/01b-frontend-order-placed.png`
(after clicking *Place demo order*: "Demo order received — FOOD-..."). Final state: `evidence/final-cluster-state.txt`.

## Q2 - Monitoring

```powershell
kubectl apply -f k8s/monitoring/00-namespace.yaml
kubectl -n monitoring create configmap prometheus-config --from-file=prometheus/prometheus.yml
kubectl -n monitoring create configmap grafana-config --from-file=grafana/
kubectl apply -f k8s/monitoring/
```

| URL | |
|---|---|
| http://localhost:30090/targets | Prometheus targets |
| http://localhost:30030/d/food-ordering-perf | Grafana dashboard (admin / admin123, anonymous view enabled) |

### Metrics endpoint

Spring Boot Actuator + `micrometer-registry-prometheus` are in `pom.xml`, and
`application.properties` exposes `health,info,prometheus`. I added
`management.metrics.distribution.percentiles-histogram.http.server.requests=true`, without it
Micrometer does not publish `http_server_requests_seconds_bucket` and the p95 query returns nothing.

### Prometheus scrape config

`prometheus/prometheus.yml` uses `kubernetes_sd_configs` (role `endpoints`) in namespace `food-ordering`
and keeps only the `backend` Service, port `http`. Each backend pod becomes its own target. A plain static
target `backend:8080` would hit a random pod on every scrape and mix the counters of the two replicas,
which breaks `rate()`.

### PromQL queries

| # | Query | Meaning |
|---|---|---|
| 1 | `sum(rate(http_server_requests_seconds_count[5m]))` | requests per second across all backend pods, averaged over 5 minutes |
| 2 | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | 95% of requests in the last 5 minutes finished faster than this many seconds |
| 3 | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | server errors per second; empty result means there were no 5xx responses |

Output from my cluster with the load generator running (`evidence/q2-promql-during-alert.txt`):

| Query | Normal traffic | During the alert test |
|---|---|---|
| 1 request rate | ~1.5 req/s | ~7.4 req/s |
| 2 p95 latency | ~0.015 s | ~3.1 s |
| 3 5xx rate | empty (no 5xx) | ~0.74 req/s (`503` from `/actuator/health`) |

Prometheus targets: `food-ordering-backend` 2/2 UP (one per pod) and `kube-state-metrics` 1/1 UP
(`screenshots/03-prometheus-targets.png`). Query graphs: `screenshots/04..06-promql-query*.png`.
Metrics endpoint: `screenshots/02-actuator-prometheus.png`.

### Grafana dashboard

Dashboard **Food Ordering Application Performance** (`grafana/food-ordering-dashboard.json`), provisioned automatically:

| Panel | Visualization | Query |
|---|---|---|
| HTTP request rate (req/s) | time series | query 1 |
| p95 HTTP response latency | time series, red line at 1s | query 2 |
| HTTP 5xx response rate (req/s) | time series | query 3 `or vector(0)` so the panel shows 0 instead of "No data" |
| Backend pods ready | stat | `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` |

### Alert rule

`grafana/alert-rules.yaml`, folder *Food Ordering*, group `food-ordering-latency`:

- Name: **Food Ordering - p95 latency above 1s**
- Evaluation interval: 30s, pending period (`for`): 2m
- A = p95 latency (query 2), B = request rate (query 1), condition C = `$A > 1 && $B > 0.05`
- No false alerts without traffic: with no requests A has no value and B is 0, so C is false;
  `noDataState: OK` keeps the rule Normal when Prometheus returns nothing.


### Alert demonstration (controlled test)

Normal traffic comes from a small curl pod:

```powershell
kubectl -n food-ordering run loadgen --image=curlimages/curl:8.10.1 --restart=Never --command -- sh -c 'while true; do curl -s -o /dev/null http://frontend/api/menu; curl -s -o /dev/null -X POST -H "Content-Type: application/json" -d "{\"items\":[{\"id\":2}]}" http://frontend/api/orders; sleep 0.3; done'
```

To push p95 above 1s I made the database unavailable and called the Actuator health endpoint, which
waits for a DB connection (Hikari timeout 30s) and then answers `503`:

```powershell
kubectl -n food-ordering scale deploy/mysql --replicas=0
kubectl -n food-ordering run slowgen --image=curlimages/curl:8.10.1 --restart=Never --command -- sh -c 'for i in 1 2 3 4 5 6 7 8 9 10 11 12; do (while true; do curl -s -o /dev/null http://backend:8080/actuator/health; done) & done; wait'
# restore
kubectl -n food-ordering delete pod slowgen
kubectl -n food-ordering scale deploy/mysql --replicas=1
```

Observed: rule went `Normal` -> `Pending` at 08:43:40 UTC (p95 1.05s at 5.2 req/s) -> `Firing` at
08:45:40 UTC, exactly 2 minutes later. The same test also fills the 5xx panel.
Evidence: `screenshots/07-grafana-dashboard.png`, `08-grafana-alert-rule.png`, `09-grafana-alert-list.png`,
`evidence/q2-alert-state.json`.

## Screenshots

| File | Shows |
|---|---|
| `01-frontend-menu.png` | Angular UI loading the menu from the backend |
| `01b-frontend-order-placed.png` | demo order placed from the UI |
| `02-actuator-prometheus.png` | `/actuator/prometheus` output |
| `03-prometheus-targets.png` | backend (2 pods) and kube-state-metrics targets UP |
| `04/05/06-promql-query*.png` | the three PromQL queries |
| `07-grafana-dashboard.png` | all four dashboard panels with data |
| `08-grafana-alert-rule.png` | alert rule Firing, evaluation every 30s |
| `09-grafana-alert-list.png` | alert rule list |

## Notes

- Images were also loaded straight into kind with `kind load docker-image` so the cluster does not depend on the registry.
- Secret values and the Grafana admin password are demo values for this lab cluster only.
