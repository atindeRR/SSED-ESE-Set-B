# Kubernetes Manifest Ordering

Apply in numeric order (or `kubectl apply -f k8s/` which applies alphabetically):

1. `00-namespace.yaml` — `food-ordering` Namespace
2. `01-configmap.yaml` — Non-sensitive app/DB config (`MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `APP_PORT`)
3. `02-secret.yaml` — MySQL demo credentials
4. `03-database-pvc.yaml` — `mysql-pvc` (1Gi RWO)
5. `04-database.yaml` — `mysql` Deployment + ClusterIP Service
6. `05-backend.yaml` — `backend` Deployment (requests/limits + `/health` probes) + ClusterIP Service
7. `06-frontend.yaml` — `frontend` Deployment (requests/limits) + NodePort Service (`30080`)
8. `07-ingress.yaml` — `food-ordering-ingress` (used when an Ingress controller is present)
9. `08-monitoring-namespace.yaml` — `monitoring` Namespace
10. `09-prometheus.yaml` — `prometheus-config` ConfigMap + `prometheus` Deployment + NodePort Service (`30090`)
11. `10-grafana.yaml` — Provisioned datasources, dashboard (`Food Ordering Application Performance`), alert rule (`Food Ordering p95 Latency High`), `grafana` Deployment + NodePort Service (`30300`)
