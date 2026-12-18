# Submission & Evidence Checklist — Set B (Online Food Ordering System)

This repository contains a complete solution for **Q1 (Dockerization + Kubernetes deployment)** and **Q2 (Prometheus + Grafana monitoring, dashboard, and alerting)**. Everything was verified end-to-end on a live Kubernetes cluster (Kind v1.31.0) and with Docker Compose locally.

## Student / Submission Details

| Field | Value |
|---|---|
| Student name | Yash Jangid |
| University registration number | 202401100400216 |
| University roll number | 2400291530216 |
| Forked GitHub repository | https://github.com/yjid/SSED-ESE-Set-B |
| Pull Request | https://github.com/atindeRR/SSED-ESE-Set-B/pull/86 (`yjid:master` → `atindeRR:master`) |
| Docker Hub frontend image | `gochistuff/food-ordering-frontend:v1` — https://hub.docker.com/r/gochistuff/food-ordering-frontend |
| Docker Hub backend image | `gochistuff/food-ordering-backend:v1` — https://hub.docker.com/r/gochistuff/food-ordering-backend |
| Application URL (NodePort) | `http://172.21.0.2:30080` (verified on Kind; on Minikube use `http://$(minikube ip):30080`) |
| Application URL (Ingress) | `http://food-ordering.local` (manifest applied; requires an ingress controller, e.g. `minikube addons enable ingress`) |
| Prometheus URL | `http://172.21.0.2:30090` (verified on Kind; on Minikube use `http://$(minikube ip):30090`) |
| Grafana URL | `http://172.21.0.2:30030` (`admin` / `admin`; verified on Kind) |
| Kubernetes namespace | `food-ordering` (application), `monitoring` (Prometheus, Grafana, kube-state-metrics) |
| Verified cluster | Kind v1.31.0 (Minikube-compatible scripts; `bash scripts/deploy.sh` works with either cluster) |

## Reproduce From Scratch

```bash
bash scripts/configure-images.sh gochistuff
docker login
DOCKERHUB_USER=gochistuff PUSH=1 bash scripts/build-images.sh

# Any Kubernetes cluster (Minikube example):
minikube start --driver=docker --cpus=2 --memory=4096
# Optional ingress controller:
minikube addons enable ingress

bash scripts/deploy.sh
bash scripts/smoke-test.sh
bash scripts/deploy-monitoring.sh
bash scripts/verify-monitoring.sh
```

Local Docker Compose fallback (no Kubernetes required):

```bash
cp .env.example .env
docker compose up -d --build
# Frontend: http://localhost:8088
docker compose down -v
```

## Q1 Evidence — Containerization and Kubernetes Deployment

| Requirement | Implementation / Verification | Evidence |
|---|---|---|
| Multi-stage Dockerfiles | `frontend/Dockerfile` (`node:22-alpine` → `nginx:1.27-alpine`), `backend/Dockerfile` (`maven:3.9.9-eclipse-temurin-17` → `eclipse-temurin:17-jre-alpine`, non-root) | `frontend/Dockerfile`, `backend/Dockerfile` |
| Images built, tagged, pushed | Pushed to Docker Hub: `gochistuff/food-ordering-frontend:v1`, `gochistuff/food-ordering-backend:v1` | Repo links above |
| Namespace, Deployments, Services | Namespace `food-ordering`; MySQL + backend + frontend Deployments; MySQL/backend ClusterIP (3306/8080), frontend NodePort 30080; Ingress manifest `food-ordering-ingress` | `k8s/00`–`07*.yaml`; `screenshots/q1-frontend-menu.png` |
| ConfigMap + Secret | Non-sensitive DB/port config in ConfigMap; MySQL credentials in Secret; backend consumes both via env | `k8s/01-configmap.yaml`, `k8s/02-secret.yaml` |
| PVC | `mysql-pvc` (1 Gi, default `standard` StorageClass) mounted at `/var/lib/mysql`, PVC `Bound` | `k8s/03-database-pvc.yaml`, output below |
| Requests/limits + probes | Requests/limits on frontend/backend; `/health` liveness + readiness + startup probes on backend | `k8s/05-backend.yaml`, `k8s/06-frontend.yaml` |
| DNS + demo flow | Backend connects to MySQL Service `mysql:3306`; menu loads through nginx and demo order succeeds | `screenshots/q1-frontend-menu.png`, `screenshots/q1-demo-order.png` |

Live cluster output (Kind v1.31.0):

```text
$ kubectl get pods -n food-ordering -o wide
NAME                        READY   STATUS    RESTARTS   AGE   IP           NODE                          NOMINATED NODE   READINESS GATES
backend-77b75745d8-52pv8    1/1     Running   0          16m   10.244.0.5   food-ordering-control-plane   <none>           <none>
frontend-65cd99bf89-mtkg9   1/1     Running   0          16m   10.244.0.6   food-ordering-control-plane   <none>           <none>
mysql-f66ddf856-rn6kg       1/1     Running   0          16m   10.244.0.8   food-ordering-control-plane   <none>           <none>

$ kubectl get svc,pvc,ingress -n food-ordering
NAME               TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
service/backend    ClusterIP   10.96.108.138   <none>        8080/TCP       16m
service/frontend   NodePort    10.96.181.197   <none>        80:30080/TCP   16m
service/mysql      ClusterIP   10.96.113.56    <none>        3306/TCP       16m

NAME                              STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE
persistentvolumeclaim/mysql-pvc   Bound    pvc-3c603fbd-e7dd-43b3-bac2-44fd93a6d47f   1Gi        RWO            standard       <unset>                 16m

NAME                                              CLASS   HOSTS                 ADDRESS   PORTS   AGE
ingress.networking.k8s.io/food-ordering-ingress   nginx   food-ordering.local             80      16m
```

Backend deployment checks: `/health` startup, readiness, and liveness probes; CPU/memory requests+limits; JSON key fields:

```text
image=gochistuff/food-ordering-backend:v1 probes=/health,/health,/health resources={"limits":{"cpu":"750m","memory":"768Mi"},"requests":{"cpu":"150m","memory":"384Mi"}}
```

Smoke test through nginx/NodePort: `GET /api/menu` returned the 3 menu items, `POST /api/orders` returned `{"message":"Demo order received","orderId":"FOOD-..."}`, and `GET /health` returned `{"status":"ok"}`. The demo order is also visible in the UI (`screenshots/q1-demo-order.png`).

## Q2 Evidence — Prometheus, Grafana Dashboard, Alerting

| Requirement | Implementation / Verification | Evidence |
|---|---|---|
| Actuator + Micrometer Prometheus | `/actuator/prometheus` exposed; `http.server.requests` histogram buckets enabled via `percentiles-histogram` | `backend/src/main/resources/application.properties` |
| Prometheus scrape config | Job `food-ordering-spring` scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`; `kube-state-metrics` job scrapes KSM Service | `monitoring/01-prometheus-config.yaml`, `prometheus/prometheus.yml` |
| Target UP | `food-ordering-spring` target health `up` (also KSM `up`) | `screenshots/q2-prometheus-target.png`, script output below |
| 3 PromQL queries | Request rate, p95 latency, 5xx rate all return data against live backend metrics | `screenshots/q2-promql-query1.png`, `screenshots/q2-promql-query2.png`, `screenshots/q2-promql-query3.png` |
| Dashboard | Title **Food Ordering Application Performance**; 4 panels (HTTP Request Rate, 95th Percentile HTTP Response Latency, HTTP 5xx Response Rate, Backend Pods Ready); auto-provisioned via ConfigMap | `screenshots/q2-grafana-dashboard.png`, `grafana/grafana-dashboard.json` |
| Alert rule | **Online Food Ordering: p95 HTTP latency above 1s**; evaluation every 30s; `for: 2m`; threshold `> 1`; traffic gate `> 0.01 req/s`; `No Data = OK`; auto-provisioned | `screenshots/q2-alert-rule.png`, `grafana/alerting-provisioning.yaml`, `monitoring/07-grafana-alerting.yaml` |
| Controlled alert demonstration | 150 slow requests (`/api/menu?delay=1500`) moved the rule Normal → Pending → Firing; screenshot shows Firing with p95 ≈ 1.744s; returns to Normal after traffic stops | `screenshots/q2-alert-rule.png` |

PromQL queries (exact, as required):

```promql
# Query 1 — HTTP request rate (req/s)
sum(rate(http_server_requests_seconds_count[5m]))

# Query 2 — p95 HTTP response latency (seconds)
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))

# Query 3 — HTTP 5xx response rate (req/s)
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Live `scripts/verify-monitoring.sh` check on the cluster (with normal traffic and controlled 5xx / slow traffic):

```text
=== Prometheus scrape target ===
job=food-ordering-spring instance=backend.food-ordering.svc.cluster.local:8080 health=up lastError=

=== Query 1: HTTP request rate ===
sum(rate(http_server_requests_seconds_count[5m])) => ~0.24–0.62 req/s under test traffic

=== Query 2: p95 HTTP response latency (seconds) ===
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m]))) => ~0.012s idle, ~1.74s during controlled slow traffic

=== Query 3: HTTP 5xx response rate ===
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) => ~0.005 req/s after controlled 500s (0 when no new errors)

=== Grafana dashboards ===
dash-folder   Food Ordering
dash-db       Food Ordering    Food Ordering Application Performance

=== Grafana provisioned alert rule ===
Online Food Ordering: p95 HTTP latency above 1s | for=2m | condition=C | uid=food-ordering-high-latency

=== Grafana alert evaluation state ===
Online Food Ordering: p95 HTTP latency above 1s | state=inactive (firing during slow-traffic test) | health=ok
```

Alert rule expression:

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[2m])
  )
) and sum(rate(http_server_requests_seconds_count[2m])) > 0.01
```

The `and ... > 0.01` clause suppresses evaluations when request traffic is negligible. Combined with `No Data = OK`, no false alert fires when the app is idle. During the controlled test, the rule stayed Pending for 2 minutes and then transitioned to Firing (shown in `screenshots/q2-alert-rule.png` with p95 = 1.74423 and condition `> 1`).

Traffic used for the dashboard and alert demonstration:

```bash
APP="http://172.21.0.2:30080"
bash scripts/generate-traffic.sh normal "$APP" 60
bash scripts/generate-traffic.sh errors "$APP" 20
bash scripts/generate-traffic.sh slow   "$APP" 150
```

## Captured Screenshots

### Q1 — Application

![Frontend menu](screenshots/q1-frontend-menu.png)

![Demo order response](screenshots/q1-demo-order.png)

### Q2 — Monitoring, Dashboard, Alert

![Prometheus targets](screenshots/q2-prometheus-target.png)

![PromQL Query 1 — HTTP request rate](screenshots/q2-promql-query1.png)

![PromQL Query 2 — p95 latency](screenshots/q2-promql-query2.png)

![PromQL Query 3 — 5xx rate](screenshots/q2-promql-query3.png)

![Grafana dashboard — all 4 panels populated](screenshots/q2-grafana-dashboard.png)

![Grafana alert rule — firing](screenshots/q2-alert-rule.png)

## Additional Verification Performed

- `kubeconform -strict` validation passed for all Kubernetes and monitoring manifests (26 resources across `k8s/` and `monitoring/`); final manifests also pass live `kubectl apply --dry-run=server` validation.
- `promtool check config prometheus/prometheus.yml` passed.
- `docker compose config -q` passed; Docker Compose stack verified healthy with MySQL, backend, and frontend; `/api/menu`, `/api/orders`, `/health`, `/api/error-test` (controlled 500), and `/actuator/prometheus` returned expected responses.
- Both multi-stage Docker images built successfully and were pushed to Docker Hub.
- `scripts/*.sh` pass `bash -n` syntax check.
- Live Kind cluster: all application pods Ready, MySQL PVC Bound, Prometheus target UP, KSM target UP, dashboard panels populated, and alert rule transitioned to Firing under controlled slow traffic with the exact repository provisioning (`for: 2m`, interval `30s`).
- The monitoring ConfigMap embedded dashboard and alerting provisioning match the standalone files in `grafana/grafana-dashboard.json` and `grafana/alerting-provisioning.yaml`.
- No PDF files are included in the repository (as required).
