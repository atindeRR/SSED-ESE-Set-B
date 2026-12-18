# Test Results — SSED ESE Practical Examination (Set B / AI316B)

Verified against live Minikube (`v1.39.0` / Kubernetes `v1.37.0`) and Docker Hub (`ayushuu`) deployment.

| Requirement | Expected result | Actual result | Status |
|---|---|---|---|
| Frontend image build | Successful | Built `ayushuu/food-ordering-frontend:1.0.0` (73.9 MB) via multi-stage Node 20 + Nginx 1.27 Alpine build | PASS |
| Backend image build | Successful | Built `ayushuu/food-ordering-backend:1.0.0` (319 MB) via multi-stage Maven 3.9 + Temurin 17 JRE Alpine build | PASS |
| Registry push | Successful | Pushed both images to `docker.io/ayushuu/food-ordering-frontend:1.0.0` and `docker.io/ayushuu/food-ordering-backend:1.0.0` | PASS |
| Kubernetes pods | Ready | `backend`, `frontend`, and `mysql` pods all `1/1 Running` with `0` restarts in namespace `food-ordering` | PASS |
| MySQL PVC | Bound | `mysql-pvc` Bound (`1Gi`, `RWO`, StorageClass `standard`) | PASS |
| Menu API | Successful | `GET http://localhost:18080/api/menu` returned 3 menu items (Margherita Pizza, Veg Burger, Pasta Alfredo) | PASS |
| Demo order | Successful | `POST http://localhost:18080/api/orders` returned `Demo order received` with generated `FOOD-...` order ID | PASS |
| Prometheus target | UP | `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`) and `kube-state-metrics` both `UP` | PASS |
| PromQL queries | Valid results | Q1 (`0.2456 req/s`) and Q2 (`0.2328 s` p95) returned live data; Q3 returned empty/0 (no 5xx errors) | PASS |
| Grafana dashboard | Four populated panels | `Food Ordering Application Performance` (`food-ordering-perf`) displays live data across all 4 panels | PASS |
| Grafana alert | Configured and evaluated | `Food Ordering High p95 Latency` (>1s for 2m with `> 0.01 req/s` traffic guard) saved and actively evaluated (`Normal`, `0.02181 s`) | PASS |
