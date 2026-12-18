# Architecture Overview — Online Food Ordering System

## 1. High-Level Request & Data Flow

1. **Client Browser** accesses the Angular 18 SPA served by **Nginx** (`frontend-service`, NodePort `30080` / Ingress `/`).
2. **Nginx Reverse Proxy** ([frontend/nginx.conf.template](../frontend/nginx.conf.template)) serves static Angular assets and proxies `/api/*` and `/actuator/*` to the backend Kubernetes Service DNS (`http://backend-service.food-ordering.svc.cluster.local:8080`) using runtime environment variables (`BACKEND_HOST`, `BACKEND_PORT`), avoiding hardcoded `localhost` URLs.
3. **Spring Boot 3.3.5 Backend** ([MenuController.java](../backend/src/main/java/edu/lab/food/MenuController.java)) exposes:
   - `GET /api/menu` — reads menu items from MySQL `menu_items` (auto-created and seeded on startup; supports optional `?delayMs=` for controlled latency testing).
   - `POST /api/orders` — persists orders into MySQL `orders` table and returns `orderId`.
   - `GET /api/orders` — returns persisted orders from MySQL.
   - `GET /health` & `GET /api/health` — lightweight liveness/readiness probes.
   - `GET /actuator/health` & `GET /actuator/prometheus` — Spring Boot Actuator health (including MySQL validation) and Micrometer Prometheus metrics with HTTP histogram buckets.
4. **MySQL 8.0 Database** (`mysql.food-ordering.svc.cluster.local:3306`) runs inside `food-ordering` namespace backed by `mysql-pvc` (`1Gi`, `ReadWriteOnce`, `standard` StorageClass), ensuring order data persists across pod restarts.

## 2. Monitoring & Alerting Pipeline

1. **Prometheus** (`monitoring` namespace) scrapes:
   - `backend-service.food-ordering.svc.cluster.local:8080/actuator/prometheus` every `15s` (`job: food-ordering-spring`).
   - `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` every `15s` (`job: kube-state-metrics`).
2. **Grafana** (`monitoring` namespace) connects to `http://prometheus-service.monitoring.svc.cluster.local:9090` as its default Prometheus datasource.
3. **Dashboard (`Food Ordering Application Performance`)** visualizes HTTP Request Rate, 95th Percentile HTTP Response Latency, HTTP 5xx Response Rate, and Backend Pod Availability / Readiness.
4. **Alert Rule (`High API Response Latency`)** evaluates every `30s` and fires when p95 latency exceeds `1s` for `2m` while real application traffic exceeds `0.05 req/s`.

## 3. Kubernetes Namespace Layout

- `food-ordering`: `frontend`, `backend`, `mysql` Deployments, Services, `app-config` ConfigMap, `mysql-secret` Secret, `mysql-pvc` PersistentVolumeClaim, and `food-ordering-ingress` Ingress.
- `monitoring`: `prometheus`, `grafana`, and `kube-state-metrics` Deployments, Services, ConfigMaps, and RBAC resources.
