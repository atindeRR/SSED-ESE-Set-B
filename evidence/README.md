# Verification Evidence

All outputs and screenshots in this directory were captured from real executions on 2026-12-18 (local Maven/Angular builds, Docker Hub push for `amit7451`, and live Minikube deployment in namespace `food-ordering`).

## Screenshots (`evidence/screenshots/`)

| File | Description |
|---|---|
| `Screenshot 2026-12-18 145732.png` | Minikube startup (`v1.39.0`, Kubernetes `v1.37.0`) and `ingress` addon enabled |
| `Screenshot 2026-12-18 145842.png` | `docker login` (`amit7451`) and `kubectl apply` of namespace, app, and monitoring manifests |
| `Screenshot 2026-12-18 151500.png` | Initial `kubectl get` status prior to frontend image load (reference capture) |
| `Screenshot 2026-12-18 151514.png` | Kubernetes Services (`ClusterIP`, `NodePort 30080`), `mysql-pvc` `Bound`, and Ingress (`food-ordering.local`) |
| `Screenshot 2026-12-18 154600_k8s_running.png` | Final Kubernetes verification (`kubectl get namespaces`, `pods`, `deployments`, `svc`, `pvc -n food-ordering` showing all 5 Pods `1/1 Running` and `mysql-pvc` `Bound`) |
| `Screenshot 2026-12-18 151753.png` | Campus Eats Angular UI (`http://localhost:8081`) displaying menu items from MySQL |
| `Screenshot 2026-12-18 151942.png` | Spring Boot `/actuator/prometheus` metrics endpoint output |
| `Screenshot 2026-12-18 152009.png` | Prometheus Targets (`http://localhost:9090/targets`) showing `food-ordering-backend` **`UP`** |
| `Screenshot 2026-12-18 152113.png` | Campus Eats UI (`http://localhost:8081`) showing successful demo order (`FOOD-D0456714`, `Total: ₹129`) |
| `Screenshot 2026-12-18 152208.png` | Prometheus Graph (`http://localhost:9090/graph`) for Query 1 (HTTP request rate) |
| `Screenshot 2026-12-18 152236.png` | Prometheus Graph (`http://localhost:9090/graph`) for Query 2 (95th percentile latency) |
| `Screenshot 2026-12-18 152444.png` | Grafana Dashboard `Food Ordering Application Performance` (`http://localhost:3000`) with populated panels and `Backend Availability: UP` |
| `Screenshot 2026-12-18 152532.png` | Grafana Alert Rules (`http://localhost:3000/alerting/list`) showing `Food Ordering - High API Latency` in `Normal` state (`health: ok`) |
| `Screenshot 2026-12-18 152657.png` | Docker Hub repository showing `amit7451/food-ordering-backend:1.0.0` |
| `Screenshot 2026-12-18 152746.png` | Docker Hub repository showing `amit7451/food-ordering-frontend:1.0.0` |

## Command & API Outputs

| File | Description |
|---|---|
| `backend-tests.txt` | `mvn test` output (`FoodApiApplicationTests`: 6/6 passing tests using H2 in MySQL mode) |
| `frontend-build.txt` | `npm run typecheck` and `ng build --configuration production` output (`0` errors) |
| `docker-images.txt` | Local multi-stage builds (`food-ordering-backend`, `food-ordering-frontend`) |
| `docker-push.txt` | `./scripts/build-push.sh` build & push to Docker Hub (`amit7451/food-ordering-backend:1.0.0`, `amit7451/food-ordering-frontend:1.0.0`) |
| `k8s-resources.txt` | Final live Minikube `kubectl get namespaces` and `kubectl get pods,deployments,svc,pvc,ingress -n food-ordering -o wide` (all 5 Pods `1/1 Running`, `mysql-pvc` `Bound`) |
| `mysql-persistence.txt` | Live Minikube MySQL `menu_items`, `orders`, and `order_items` verified across `kubectl rollout restart deployment/backend` |
| `smoke-test-output.txt` | `scripts/smoke-test.sh` passing against live Minikube (`http://localhost:8081` and `http://localhost:9090`) |
| `actuator-prometheus-sample.txt` | Sample `http_server_requests_seconds_*` histogram metrics from `/actuator/prometheus` |
| `prometheus-targets.json` | Live Minikube Prometheus `/api/v1/targets` showing `food-ordering-backend` `up` |
| `prometheus-queries.json` | Live Minikube PromQL query results for `up`, request rate, p95 latency, and 5xx rate |
| `grafana-dashboard-live.json` | Provisioned `Food Ordering Application Performance` dashboard on Minikube Grafana |
| `grafana-alert-normal.json` | Live Minikube Grafana Unified Alerting rule (`$A > 1 && $B > 0.01`, `for: 2m`, `interval: 30s`) evaluating `Normal` |
| `grafana-alert-firing.json` | Controlled alert demonstration (temporary `$A > 0.005` threshold on a test container) capturing the 2-minute `Pending` -> `Alerting` (`firing`) transition |
