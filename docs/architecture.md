# Architecture Overview — Online Food Ordering System (SSED ESE Set B)

## 1. Application Architecture
The Online Food Ordering System is a three-tier web application:
- **Frontend (`frontend`):** Angular 18 standalone SPA (`food-ordering-ui`) served by Nginx (`nginx:1.27-alpine`). Nginx serves static assets on port `80` and reverse-proxies `/api/` and `/actuator/` requests to `http://backend:8080`.
- **Backend (`backend`):** Java 17 Spring Boot 3.3.5 REST API (`food-api`) exposing:
  - `GET /api/menu` — returns the food menu items.
  - `POST /api/orders` — accepts a demo order payload and returns an order confirmation ID (`FOOD-<timestamp>`).
  - `GET /health` and `GET /api/health` — application health endpoints used by Kubernetes liveness and readiness probes.
  - `GET /actuator/prometheus` — Micrometer Prometheus metrics endpoint with HTTP request histograms (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).
- **Database (`mysql`):** MySQL 8.0 (`mysql:8.0`) backed by a `2Gi` PersistentVolumeClaim (`mysql-pvc`) using the cluster's `standard` StorageClass (`rancher.io/local-path`), exposed internally via ClusterIP Service `mysql:3306`.

## 2. Kubernetes & Monitoring Architecture
- **`food-ordering` Namespace:**
  - `Deployment/mysql` + `Service/mysql` (`ClusterIP:3306`) + `PVC/mysql-pvc` (`2Gi`, `RWO`)
  - `Deployment/backend` + `Service/backend` (`ClusterIP:8080`) + `ConfigMap/food-ordering-config` + `Secret/mysql-secret`
  - `Deployment/frontend` + `Service/frontend` (`NodePort:30180` -> `80`)
- **`monitoring` Namespace:**
  - `Deployment/prometheus` (`prom/prometheus:v2.53.3`) scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` every `15s`.
  - `Deployment/kube-state-metrics` (`v2.13.0`) exporting Kubernetes Pod readiness metrics.
  - `Deployment/grafana` (`grafana/grafana:11.3.0`) provisioned with the Prometheus datasource, the **Food Ordering Application Performance** dashboard (4 panels), and the **Food Ordering - High API Response Latency** alert rule.
