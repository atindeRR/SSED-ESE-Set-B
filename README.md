# SaffronBite — SSED (AI316B) ESE SET B

**Online Food Ordering System — Kubernetes Deployment, Persistence, Prometheus & Grafana Monitoring**

| Field | Details |
| :--- | :--- |
| **Student Name** | Abdul Rafey |
| **University Roll No.** | `2400291530003` |
| **University Reg No.** | `202401100400003` |
| **Branch / Section** | `CSEAIML A` |
| **KIET Email** | `abdul.2428cseaiml372@kiet.edu` |
| **GitHub Email** | `a.rafey4190@gmail.com` |
| **Forked Repository** | https://github.com/abdulrafey07/SSED-ESE-Set-B |
| **Upstream Repository** | https://github.com/atindeRR/SSED-ESE-Set-B |
| **Pull Request** | https://github.com/atindeRR/SSED-ESE-Set-B/pull/70 |
| **Docker Hub Backend** | https://hub.docker.com/r/arafey07/saffronbite-backend (`arafey07/saffronbite-backend:1.0`) |
| **Docker Hub Frontend** | https://hub.docker.com/r/arafey07/saffronbite-frontend (`arafey07/saffronbite-frontend:1.0`) |
| **Evidence Report** | [SSED_ESE_SetB_Abdul_Rafey_2400291530003_Report.pdf](SSED_ESE_SetB_Abdul_Rafey_2400291530003_Report.pdf) |

---

## Architecture Overview

- **Frontend (`frontend/`):** Angular 18 (`SaffronBite — Classic Plates, Rolls & Coolers`) served via `nginx:1.27-alpine`, reverse-proxying `/api/`, `/health`, and `/actuator/` to `backend-service.food-ordering.svc.cluster.local:8080`.
- **Backend (`backend/`):** Java 17 Spring Boot 3.3.5 REST API with MySQL JDBC persistence, idempotent schema/seed initialization for 5 vegetarian dishes, `SFB-` order IDs, `/health` probes, and Micrometer Prometheus histograms (`/actuator/prometheus`).
- **Database (`k8s/03..05`):** MySQL 8.0 with `1Gi` `PersistentVolumeClaim` (`mysql-pvc`), `Recreate` strategy, and `subPath: mysql`.
- **Monitoring (`monitoring/`):** Prometheus (`NodePort 31090`), `kube-state-metrics`, and Grafana OSS (`NodePort 31300`) with provisioned datasource, **Food Ordering Application Performance** dashboard, and **SaffronBite API Latency Alert (p95)**.

---

## Ports & Non-Production Lab Credentials

- **Frontend UI:** `http://localhost:31080` (port-forward fallback: `kubectl --kubeconfig .kube-abdul/config port-forward svc/frontend-service 18080:80 -n food-ordering`)
- **Prometheus UI:** `http://localhost:31090` (port-forward fallback: `19090:9090`)
- **Grafana UI:** `http://localhost:31300` (port-forward fallback: `13000:3000`)

> **Disclaimer (Non-Production Lab Credentials):** The MySQL credentials in `k8s/02-saffronbite-db-secret.yaml` (`saffronbite` / `sfb-lab-demo-pass`) and Grafana credentials in `monitoring/06-grafana-deploy-svc.yaml` (`admin` / `saffronbite-lab-admin`) are for local academic lab demonstration only.

---

## Reproducible Deployment Commands

```powershell
# 1. Create isolated Kind cluster
kind create cluster --name saffronbite-k8s --config scripts/kind-config-saffronbite.yaml --kubeconfig .kube-abdul/config

# 2. Deploy application (food-ordering namespace)
kubectl --kubeconfig .kube-abdul/config apply -f k8s/00-food-ordering-ns.yaml
kubectl --kubeconfig .kube-abdul/config apply -f k8s/
kubectl --kubeconfig .kube-abdul/config rollout status deployment/mysql deployment/backend deployment/frontend -n food-ordering

# 3. Deploy monitoring stack (monitoring namespace)
kubectl --kubeconfig .kube-abdul/config apply -f monitoring/00-monitoring-ns.yaml
kubectl --kubeconfig .kube-abdul/config apply -f monitoring/
```

### Alert Testing & Recovery

```powershell
# Baseline traffic (with ~3-4% 5xx for Panel 3)
node scripts/saffronbite_baseline_traffic.mjs

# Trigger p95 > 1s for 2m alert (Normal -> Pending -> Firing)
node scripts/saffronbite_latency_spike.mjs
```

After completing the alert demonstration, disable the env-gated debug routes by setting `ENABLE_ALERT_TEST: "false"` in `k8s/01-saffronbite-config.yaml` and restarting the backend deployment (`kubectl --kubeconfig .kube-abdul/config rollout restart deployment/backend -n food-ordering`).

---

## PromQL Queries Verified

1. **HTTP Request Rate:** `sum(rate(http_server_requests_seconds_count[5m]))`
2. **95th Percentile HTTP Latency:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
3. **HTTP 5xx Response Rate:** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`

---

## Evidence Screenshots

| SaffronBite Menu UI | Order Confirmation (`SFB-*`) |
| :---: | :---: |
| ![SaffronBite UI](screenshots/abdul_sfb_05_ui_menu.png) | ![Order Confirmation](screenshots/abdul_sfb_06_ui_order_confirmation.png) |

| Grafana 4-Panel Dashboard | Grafana Alert (`Firing`) |
| :---: | :---: |
| ![Grafana Dashboard](screenshots/abdul_sfb_14_grafana_dashboard.png) | ![Grafana Alert Firing](screenshots/abdul_sfb_16_grafana_alert_firing.png) |
