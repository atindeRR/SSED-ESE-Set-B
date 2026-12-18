# SET B — ESE SSED (AI316B)
## Deployment and Monitoring of an Online Food Ordering System

This repository contains the complete solution for the Set B exam: containerization, Kubernetes deployment, Prometheus scraping, Grafana dashboard, and a Grafana alert rule for the supplied **Campus Eats / Online Food Ordering** application (Angular frontend + Spring Boot backend + MySQL).

---

## Repository structure

```
.
├── backend/                         # Spring Boot API (Java 17, Maven)
│   ├── Dockerfile                   # Multi-stage (Maven build -> JRE runtime)
│   ├── pom.xml                      # Includes Actuator + Micrometer Prometheus
│   └── src/
├── frontend/                        # Angular standalone app
│   ├── Dockerfile                   # Multi-stage (Node build -> Nginx runtime)
│   ├── nginx.conf                   # Serves SPA and proxies /api, /actuator to backend
│   └── src/
├── k8s/                             # Kubernetes manifests (apply in order)
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml             # MySQL Deployment + ClusterIP Service
│   ├── 05-backend.yaml              # Backend Deployment + ClusterIP Service + probes
│   ├── 06-frontend.yaml             # Frontend Deployment + NodePort Service
│   ├── 07-ingress.yaml              # Ingress (nginx) for frontend/api/actuator
│   └── monitoring/
│       ├── prometheus.yaml          # Prometheus RBAC/Config/Deployment/Service
│       └── grafana.yaml             # Grafana datasource/Deployment/Service
├── prometheus/
│   └── prometheus.yml               # Prometheus scrape config (Kubernetes service discovery)
├── grafana/
│   ├── food-ordering-dashboard.json # Dashboard export (import into Grafana)
│   └── latency-alert-rule.json      # Alert rule provisioning/export
├── docker-compose.yml               # Local smoke test (optional)
├── .env.example
└── README.md
```

---

## Application endpoints (baseline)

- `GET /api/menu` — returns demo menu
- `POST /api/orders` — places demo order (JSON body: `{"items":[...]}`)
- `GET /health` — app health (used by Kubernetes probes)
- `GET /actuator/prometheus` — Prometheus metrics (Micrometer)

---

## Prerequisites

- Docker (or compatible builder)
- kubectl
- Minikube / Kind / any Kubernetes cluster
- A Docker Hub account (or other accessible registry)
- (Optional) `curl` for verification

---

## Q1 — Containerization and Kubernetes Deployment

### 1. Configure image names

Set your registry username once (replace with your Docker Hub username):

```bash
export DOCKERHUB_USER=adityeah19
export BACKEND_IMAGE=docker.io/$DOCKERHUB_USER/food-ordering-backend:1.0.0
export FRONTEND_IMAGE=docker.io/$DOCKERHUB_USER/food-ordering-frontend:1.0.0
```

### 2. Build images (multi-stage)

```bash
# Backend (Maven build -> JRE runtime)
docker build -t $BACKEND_IMAGE ./backend

# Frontend (Node/Angular build -> Nginx runtime)
docker build -t $FRONTEND_IMAGE ./frontend
```

### 3. Push images to registry

```bash
docker login
docker push $BACKEND_IMAGE
docker push $FRONTEND_IMAGE
```

> If you use a different registry, tag/push accordingly and use the full image name in the manifests.

### 4. Update Kubernetes manifests with your images

Edit the image fields in:
- `k8s/05-backend.yaml`  -> `image: docker.io/adityeah19/food-ordering-backend:1.0.0`
- `k8s/06-frontend.yaml` -> `image: docker.io/adityeah19/food-ordering-frontend:1.0.0`

(Or use `kubectl set image` after apply; updating the YAML is preferred for submission.)

### 5. Start cluster (example: Minikube)

```bash
minikube start
# For Ingress (optional but recommended):
minikube addons enable ingress
```

### 6. Deploy to Kubernetes

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

Or apply the whole folder:

```bash
kubectl apply -f k8s/
```

### 7. Verify deployment

```bash
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
kubectl describe pod -n food-ordering -l app=backend
```

Expected:
- Pods: `mysql`, `backend`, `frontend` are `Running` and `READY 1/1` (backend may take ~30-60s while MySQL initializes).
- Services: `mysql` (ClusterIP), `backend` (ClusterIP), `frontend` (NodePort).
- PVC: `mysql-pvc` is `Bound` (when dynamic provisioning/default StorageClass is available).

### 8. Access the application

**Option A — NodePort (works everywhere):**
```bash
# Minikube:
minikube service frontend -n food-ordering --url
# or use the node IP + nodePort 30080
```

**Option B — Port-forward (always works):**
```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
# Open http://localhost:8081
```

**Option C — Ingress (when ingress controller is enabled):**
```bash
# Get minikube IP and map host
minikube ip
# Add to /etc/hosts:
# <MINIKUBE_IP>  food-ordering.local
# Then open: http://food-ordering.local
```

### 9. Functional test (menu + demo order)

```bash
# If using port-forward to frontend (8081):
curl -s http://localhost:8081/api/menu
curl -s -X POST http://localhost:8081/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Or directly against backend:
kubectl port-forward -n food-ordering svc/backend 8080:8080
curl -s http://localhost:8080/health
curl -s http://localhost:8080/api/menu
```

Expected order response includes `"message":"Demo order received"` and an `orderId`.

### 10. Q1 evidence to capture (screenshots/output)

- `docker images` showing both images
- Docker Hub/registry page showing pushed images
- `kubectl get pods,svc,pvc -n food-ordering`
- Browser showing menu loaded + successful demo order message
- `curl` output for `/api/menu` and `/api/orders`

---

## Q2 — Monitoring, Dashboarding and Alerting

The backend already exposes Prometheus metrics via Spring Boot Actuator + Micrometer:
- `GET /actuator/prometheus` (enabled in `backend/src/main/resources/application.properties`)

### 1. Deploy Prometheus and Grafana (in-cluster, no Helm required)

```bash
kubectl apply -f k8s/monitoring/prometheus.yaml
kubectl apply -f k8s/monitoring/grafana.yaml
kubectl get pods -n food-ordering -l app=prometheus
kubectl get pods -n food-ordering -l app=grafana
```

Access:
```bash
# Prometheus UI
kubectl port-forward -n food-ordering svc/prometheus 9090:9090
# open http://localhost:9090

# Grafana UI (admin / admin (change immediately after first login))
kubectl port-forward -n food-ordering svc/grafana 3000:3000
# open http://localhost:3000
```

(Also exposed as NodePort: Prometheus `30090`, Grafana `30300`.)

### 2. Verify Prometheus target is UP

1. Open Prometheus -> **Status > Targets**.
2. Confirm `food-ordering-backend` (or the `backend` endpoint) is **UP**.
3. Screenshot the Targets page.

You can also verify metrics directly:
```bash
kubectl port-forward -n food-ordering svc/backend 8080:8080
curl -s http://localhost:8080/actuator/prometheus | head
```

### 3. PromQL queries (run in Prometheus > Graph)

**Query 1 — HTTP request rate (req/s):**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
*Explanation:* Calculates the per-second rate of HTTP server requests over the last 5 minutes, summed across all instances/endpoints. Shows overall API traffic.

**Query 2 — 95th percentile HTTP response latency (seconds):**
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```
*Explanation:* Computes the 95th percentile latency from the histogram buckets (5m rate). 95% of requests complete faster than this value; useful for tail-latency SLOs.

**Query 3 — HTTP 5xx response rate (req/s):**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
*Explanation:* Measures the rate of server error responses (HTTP 5xx) over 5 minutes. A non-zero sustained value indicates backend failures.

> If your Micrometer version exposes different metric names, use the Metrics explorer in Prometheus/Grafana to confirm and substitute the equivalent `http_server_requests_*` metrics.

### 4. Grafana dashboard

1. Login to Grafana (`admin` / `admin`).
2. Confirm the Prometheus datasource is configured (provisioned automatically via `k8s/monitoring/grafana.yaml`).
3. Import `grafana/food-ordering-dashboard.json`:
   - Dashboards -> New -> Import -> Upload JSON file -> select Prometheus datasource -> Import.
4. Dashboard name: **Food Ordering Application Performance**.

Panels included:
- **HTTP Request Rate** (timeseries) — Query 1
- **95th Percentile HTTP Response Latency** (timeseries) — Query 2
- **HTTP 5xx Response Rate** (timeseries) — Query 3
- **Backend Pod Readiness (kube-state-metrics)** (stat) — `sum(kube_pod_container_status_ready{namespace="food-ordering", pod=~"backend.*", condition="true"})`

> The readiness panel requires `kube-state-metrics` in the cluster. If not available (common on minimal exam clusters), the panel will show "No data"; keep it in the dashboard and document the missing exporter. The three application-metric panels work with Prometheus + Actuator alone.

### 5. Alert rule (Grafana)

**Rule:** `Food Ordering API p95 latency > 1s`  
**Condition:** 95th percentile HTTP response latency exceeds **1 second** for **2 consecutive minutes**.  
**Evaluation interval:** 1 minute (group `food-ordering-alerts`).  
**For:** 2m.

**Minimum-traffic guard (avoids false alerts when there is no traffic):**
The alert condition requires BOTH:
- `p95 latency > 1` (Query A), AND
- `request rate > 0.01 req/s` (Query B)

This prevents false positives during idle periods where histogram quantiles can behave unexpectedly with no samples. (Alternative acceptable approach: use `NoData = OK/NoData` and document the no-traffic behaviour.)

**Create the rule (UI):**
1. Grafana -> Alerting -> Alert rules -> New alert rule.
2. Name: `Food Ordering API p95 latency > 1s`.
3. Query A (Prometheus): `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
4. Query B (Prometheus): `sum(rate(http_server_requests_seconds_count[5m]))`
5. Expression: threshold — A is above 1 AND B is above 0.01 (use Reduce + Threshold/Math expressions or classic condition).
6. Folder: `Food Ordering`; Evaluation group: `food-ordering-alerts`, interval `1m`.
7. Pending period (For): `2m`.
8. Save.

A provisioning/export reference is provided in `grafana/latency-alert-rule.json`.

**Demonstrate the alert:**
- Generate traffic: `for i in $(seq 1 200); do curl -s http://localhost:8081/api/menu > /dev/null; done`
- To simulate a breach (controlled): temporarily lower threshold to `0.001` in the rule UI, observe Pending -> Firing after 2 minutes, then restore to `1`.
- Screenshot the rule configuration and its evaluation state.

### 6. Q2 evidence to capture

- Prometheus Targets page showing backend target UP
- Prometheus graph/table for each of the 3 PromQL queries
- Grafana dashboard screenshot; request-rate and p95 show live data, the 5xx panel has no series when no errors occur, and optional readiness requires kube-state-metrics
- Alert rule configuration page + alert state (Normal/Pending/Firing during demo)
- Exported dashboard JSON (`grafana/food-ordering-dashboard.json`)

---

## Local smoke test (optional, Docker Compose)

```bash
cp .env.example .env   # optional, defaults work
docker compose up --build
# Frontend: http://localhost:8081
# Backend:  http://localhost:8080/api/menu
# Prometheus: http://localhost:9090
```

---

## Cleanup

```bash
kubectl delete -f k8s/monitoring/grafana.yaml --ignore-not-found
kubectl delete -f k8s/monitoring/prometheus.yaml --ignore-not-found
kubectl delete -f k8s/ --ignore-not-found
kubectl delete namespace food-ordering --ignore-not-found
```

---

## Submission checklist

- [ ] Forked repo (your GitHub account) + PR to original instructor repo
- [ ] Backend Dockerfile (multi-stage) + Frontend Dockerfile (multi-stage)
- [ ] Docker image names/tags and registry links
- [ ] K8s manifests: Namespace, ConfigMap, Secret, PVC, Deployments, Services, Ingress
- [ ] Probes (`/health`) and resource requests/limits on frontend & backend
- [ ] Prometheus scrape config + target UP screenshot
- [ ] 3 PromQL queries + output screenshots
- [ ] Grafana dashboard JSON export + panel screenshots
- [ ] Alert rule (p95 > 1s for 2m, min-traffic guard) + screenshot
- [ ] Screenshots/output evidence for deployment and monitoring
- [ ] README with commands/URLs (this file)

### PR description template

```
Name: <Your Name>
University Roll No: <Roll No>

Deployment details:
- Cluster: Minikube/Kind
- Backend image: docker.io/<user>/food-ordering-backend:1.0.0
- Frontend image: docker.io/<user>/food-ordering-frontend:1.0.0
- App URL: http://food-ordering.local (or NodePort/port-forward URL)

Completed tasks:
- Q1: Multi-stage Dockerfiles, images pushed, K8s namespace/deployments/services/configmap/secret/PVC/ingress, probes, resources, verified menu + order.
- Q2: Actuator/Prometheus metrics verified, Prometheus scrape config + target UP, 3 PromQL queries, Grafana dashboard (4 panels) exported, latency alert rule (>1s for 2m, min-traffic guard) demonstrated.
```

---

## Notes / assumptions

- The backend uses `/health` (app endpoint) for Kubernetes liveness/readiness probes as required; Actuator health is also available at `/actuator/health`.
- MySQL is deployed as a single-replica Deployment with a PVC (`Recreate` strategy) — appropriate for this exam/demo.
- `k8s/07-ingress.yaml` routes `/`, `/api`, and `/actuator` to the appropriate services; NodePort (`30080`) is the fallback.
- The Prometheus config uses Kubernetes endpoint service discovery scoped to the `food-ordering` namespace and keeps only the `backend:http` endpoint.
- Replace `YOUR_DOCKERHUB_USERNAME` placeholders before applying manifests.


## Verified deployment (Minikube)

Images published to Docker Hub:

- Backend: `docker.io/adityeah19/food-ordering-backend:1.0.0` ([Docker Hub](https://hub.docker.com/r/adityeah19/food-ordering-backend))
- Frontend: `docker.io/adityeah19/food-ordering-frontend:1.0.0` ([Docker Hub](https://hub.docker.com/r/adityeah19/food-ordering-frontend))

The app, Prometheus, and Grafana were deployed to the `food-ordering` namespace. A local access URL is available while the port-forward is running: frontend `http://localhost:18081`, Prometheus `http://localhost:19090`, and Grafana `http://localhost:13000`. For a clean local setup, use the README port-forward commands and the usual `8081`, `9090`, and `3000` ports.

Verified: frontend menu response, demo order response, backend health probe, Spring Boot `/actuator/prometheus`, and Prometheus target status `UP`. Micrometer histogram buckets are enabled through `SPRING_APPLICATION_JSON` in the ConfigMap so the p95 query returns data. The alert rule was created in Grafana with a 1 minute evaluation interval, 2 minute pending period, and a minimum request-rate guard.

## Screenshot evidence

Eight captures are included in `evidence/screenshots/` and in the Moodle report PDF appendix, including the successful order, Kubernetes/Prometheus health evidence, all three PromQL outputs, Grafana dashboard and alert, and Spring Boot `/actuator/prometheus` output. The HTTP 5xx query returned no series because no 5xx responses were observed in the captured window. The optional backend readiness panel has no data because kube-state-metrics was unavailable in this cluster.

Database credentials for the running local cluster were generated at deploy time and were not stored in this repository. The checked-in Secret remains a development template; replace its placeholder values before reproducing deployment.
