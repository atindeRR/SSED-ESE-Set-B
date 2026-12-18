# Online Food Ordering System — Kubernetes Deployment & Monitoring
SSED (AI316B) · ESE Set B

Angular 17 frontend · Spring Boot 3.2 (Java 17) REST API · MySQL 8 · Prometheus · Grafana · kube-state-metrics

```
food-ordering/
├── frontend/          Angular app + nginx.conf + multi-stage Dockerfile
├── backend/           Spring Boot app + multi-stage Dockerfile
├── k8s/               Namespace, ConfigMap, Secret, MySQL(PVC), backend, frontend, Ingress
├── monitoring/        Prometheus, kube-state-metrics, Grafana (+ dashboard JSON, alert rule)
├── scripts/           build-push.sh, deploy.sh, load-test.sh, smoke-test.sh
├── docs/              PR description template, screenshots/
└── docker-compose.yml Quick local run without Kubernetes
```

## API
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/menu` | Sample menu (13 items, seeded on first start) |
| POST | `/api/orders` | Place a demo order `{customerName, phone, address, items:[{menuItemId, quantity}]}` → 201 |
| GET | `/api/orders` | 20 most recent orders |
| GET | `/health` | `{"status":"UP"}` — used by Kubernetes probes |
| GET | `/actuator/prometheus` | Micrometer metrics |
| GET | `/api/slow?ms=1500` | Test helper: slow response (alert demo) |
| GET | `/api/error` | Test helper: HTTP 500 (5xx panel demo) |

The browser only talks to the frontend; nginx proxies `/api` and `/health` to the `backend` Service, so no CORS/URL configuration is needed.

## 0. Fork / clone (mandatory per paper)
Fork the instructor repo on GitHub, clone **your fork**, copy this project's contents in, commit regularly, push, then open a Pull Request to the instructor repo (use `docs/PR_DESCRIPTION.md` as the PR body).

## 1. Quick local check (optional)
```bash
docker compose up --build        # http://localhost:8088
```

## 2. Q1 — Build, push, deploy
```bash
export DOCKERHUB_USER=<your-dockerhub-username>
./scripts/build-push.sh v1       # builds both images and pushes to Docker Hub

minikube start --cpus=4 --memory=6g          # or kind / any cluster
minikube addons enable ingress               # optional

./scripts/deploy.sh v1                       # app + monitoring
```
Manual equivalent for the app only:
```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-mysql.yaml
sed "s#DOCKERHUB_USER#$DOCKERHUB_USER#" k8s/04-backend.yaml  | kubectl apply -f -
sed "s#DOCKERHUB_USER#$DOCKERHUB_USER#" k8s/05-frontend.yaml | kubectl apply -f -
kubectl apply -f k8s/06-ingress.yaml
```

### Verification
```bash
kubectl get pods -n food-ordering          # mysql, backend, frontend -> Running 1/1
kubectl get svc  -n food-ordering          # backend (ClusterIP), mysql (ClusterIP), frontend (NodePort)
kubectl get pvc  -n food-ordering          # mysql-pvc -> Bound
kubectl port-forward -n food-ordering svc/frontend 8080:80    # http://localhost:8080
BASE_URL=http://localhost:8080 ./scripts/smoke-test.sh        # menu + demo order
```
Other access options: `minikube service frontend -n food-ordering --url` (NodePort 30080), or Ingress host `food.local` (add `$(minikube ip) food.local` to your hosts file).

Persistence test: place an order, `kubectl delete pod -n food-ordering -l app=mysql`, wait for the new pod, reload the UI — the order is still listed.

### Design notes
- **Config:** non-sensitive values (`DB_HOST=mysql`, `DB_NAME`, `DB_PORT`, `APP_PORT`) in ConfigMap `food-config`; credentials in Secret `mysql-secret`. The backend reads them as environment variables, and reaches MySQL through Service DNS name `mysql`.
- **Probes:** backend liveness and readiness use `GET /health`.
- **Resources:** frontend 50m/64Mi request, 200m/128Mi limit; backend 250m/512Mi request, 1 CPU/1Gi limit.
- An init container makes the backend wait until MySQL accepts connections.

## 3. Q2 — Monitoring
Deployed by `deploy.sh` (namespace `monitoring`): Prometheus (NodePort 30090), Grafana (NodePort 30300), kube-state-metrics.

```bash
kubectl port-forward -n food-ordering svc/backend 8081:8080
curl localhost:8081/actuator/prometheus | head          # Part A evidence: metrics endpoint

kubectl port-forward -n monitoring svc/prometheus 9090:9090   # Status -> Targets: food-ordering-backend UP
kubectl port-forward -n monitoring svc/grafana 3000:3000      # admin / admin
```

Prometheus scrape config: `monitoring/prometheus.yaml` (job `food-ordering-backend`, path `/actuator/prometheus`, target `backend.food-ordering.svc.cluster.local:8080`).
Spring side: `spring-boot-starter-actuator` + `micrometer-registry-prometheus` in `backend/pom.xml`; histogram buckets for `http.server.requests` enabled in `application.yml` (required for `histogram_quantile`).

Generate traffic first:
```bash
BASE_URL=http://localhost:8080 ./scripts/load-test.sh normal 300   # request rate + latency
BASE_URL=http://localhost:8080 ./scripts/load-test.sh error  120   # 5xx panel
```

### PromQL queries (run in Prometheus → Graph)
1. **Request rate** — `sum(rate(http_server_requests_seconds_count[5m]))`
   Per-second HTTP requests averaged over the last 5 minutes, summed across all endpoints/status codes. Shows traffic volume.
2. **p95 latency** — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
   The rate of each latency bucket is summed per bucket boundary (`le`), and `histogram_quantile` estimates the value below which 95% of requests complete. A rising value means slower responses for the slowest 5% of users.
3. **5xx rate** — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`
   Per-second server-error responses (status 500–599). Zero in a healthy system; try `load-test.sh error`.

### Grafana dashboard
Provisioned automatically as **Food Ordering Application Performance** (folder *Food Ordering*). Export: `monitoring/grafana/food-ordering-dashboard.json`.

| Panel | Visualization | Query |
|---|---|---|
| HTTP Request Rate (req/s) | Time series | Query 1 |
| 95th Percentile HTTP Response Latency | Time series | Query 2 |
| HTTP 5xx Response Rate | Time series | Query 3 |
| Backend Pod Availability | Stat | `sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})` and `sum(up{job="food-ordering-backend"})` |

### Alert rule
Provisioned from `monitoring/grafana/alert-rules.yaml` → Grafana → Alerting → Alert rules → **Food Ordering - P95 latency above 1s**.
- Condition: p95 latency > 1 s, `for: 2m`, evaluation interval 1 m.
- **False-alert protection:** the query uses `... and on() (sum(rate(...count[2m])) > 0.05)`, so it returns data only when the backend receives more than 0.05 req/s. With no traffic the query is empty (NoData) and `noDataState: OK` keeps the rule from firing.
- **Controlled test:**
```bash
BASE_URL=http://localhost:8080 ./scripts/load-test.sh slow 420
```
  The rule goes Normal → Pending → Firing after about 3–5 minutes. Stop the load and it returns to Normal. No e-mail contact point is required.

## Evidence checklist (put screenshots in `docs/screenshots/`)
`kubectl get pods/svc/pvc` · UI with menu · order confirmation · `/actuator/prometheus` output · Prometheus Targets (UP) · 3 PromQL results · dashboard with all 4 panels · alert rule + state · Docker Hub repo pages.

## Notes
- Metric/label names follow Micrometer defaults (Spring Boot 3.2). If your cluster differs, check `/actuator/prometheus` and adapt queries.
- Credentials in `k8s/02-secret.yaml` and the Grafana admin password are demo values.
