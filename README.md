# Online Food Ordering System — Kubernetes & Observability (SSED AI316B ESE Set B)

> **Original Question Paper:** Preserved in [QUESTION_PAPER.md](./QUESTION_PAPER.md)

## 1. Architecture & Prerequisites

- **Frontend:** Angular 18 SPA served via Nginx (`80`), proxying `/api/`, `/actuator/`, and `/health` to `backend:8080`.
- **Backend:** Java 17 Spring Boot 3.3.5 REST API (`8080`) with Spring Boot Actuator, Micrometer Prometheus registry, HTTP latency histograms, and JDBC persistence.
- **Database:** MySQL 8.0 (`3306`) backed by a `1Gi` PersistentVolumeClaim (`mysql-pvc`).
- **Monitoring:** Prometheus (`9090`) scraping `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and Grafana (`3000`) with provisioned Prometheus data source, performance dashboard, and latency alert rule.
- **Prerequisites:** Docker Desktop, Kind (`v0.33.0`), `kubectl` (`v1.36.1`).

---

## 2. Docker Images & Registry Links

Multi-stage Dockerfiles and `.dockerignore` files are in `backend/` and `frontend/`:

- **Backend:** [`amandockercocker/food-ordering-backend:1.0.0`](https://hub.docker.com/r/amandockercocker/food-ordering-backend)
- **Frontend:** [`amandockercocker/food-ordering-frontend:1.0.0`](https://hub.docker.com/r/amandockercocker/food-ordering-frontend)

```powershell
# Build & Push Backend
docker build -t amandockercocker/food-ordering-backend:1.0.0 -t amandockercocker/food-ordering-backend:latest ./backend
docker push amandockercocker/food-ordering-backend:1.0.0
docker push amandockercocker/food-ordering-backend:latest

# Build & Push Frontend
docker build -t amandockercocker/food-ordering-frontend:1.0.0 -t amandockercocker/food-ordering-frontend:latest ./frontend
docker push amandockercocker/food-ordering-frontend:1.0.0
docker push amandockercocker/food-ordering-frontend:latest
```

---

## 3. Kubernetes Deployment (Q1)

Manifests in `k8s/` deploy Namespace `food-ordering`, ConfigMap `food-config`, Secret `food-secret`, PVC `mysql-pvc`, and Deployments/Services for `mysql`, `backend`, and `frontend`.

```powershell
# Create Kind cluster (if none exists)
kind create cluster

# Load local images into Kind (optional if pulling from Docker Hub)
kind load docker-image amandockercocker/food-ordering-backend:1.0.0 amandockercocker/food-ordering-frontend:1.0.0

# Deploy application
kubectl apply -f k8s/
kubectl wait --for=condition=ready pod --all -n food-ordering --timeout=180s

# Verify
kubectl get pods,svc,pvc -n food-ordering
```

### Port-Forwarding (Windows Kind)
Because Kind NodePorts (`30080`, `30090`, `30300`) are bound inside the Kind container network on Windows, use `kubectl port-forward`:

```powershell
kubectl port-forward -n food-ordering svc/frontend 8080:80
kubectl port-forward -n monitoring svc/prometheus 9090:9090
kubectl port-forward -n monitoring svc/grafana 3000:3000
```

### Service URLs
- **Application (Frontend + API Proxy):** http://localhost:8080
- **Prometheus:** http://localhost:9090
- **Grafana:** http://localhost:3000 (credentials: `admin` / `admin`)

---

## 4. API & Database Verification

```powershell
# Health check (verifies MySQL connectivity)
Invoke-RestMethod http://localhost:8080/health

# Menu retrieval
Invoke-RestMethod http://localhost:8080/api/menu

# Demo order submission (persisted in MySQL orders table)
Invoke-RestMethod -Uri http://localhost:8080/api/orders -Method Post -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'

# Prometheus metrics endpoint
Invoke-WebRequest http://localhost:8080/actuator/prometheus -UseBasicParsing
```

---

## 5. Monitoring, PromQL & Alerting (Q2)

### Deploy Monitoring Stack
```powershell
kubectl apply -f monitoring/
kubectl wait --for=condition=ready pod --all -n monitoring --timeout=180s
```

### PromQL Queries
1. **HTTP Request Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total HTTP requests per second across all endpoints and status codes over a 5-minute window.

2. **95th Percentile HTTP Response Latency:**
   ```promql
   histogram_quantile(0.95, sum by(le)(rate(http_server_requests_seconds_bucket[5m])))
   ```
   Computes the 95th percentile response time in seconds using Micrometer's `http_server_requests_seconds_bucket` histogram.

3. **HTTP 5xx Error Rate:**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures server error responses per second (`500–599`). When no `5xx` responses have occurred, Prometheus returns an **empty vector (`[]`)** (no matching time series), which is not inherently a numeric `0`. In the Grafana panel, `or vector(0)` is appended (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)`) solely to display a continuous `0` baseline during error-free periods.

### Grafana Dashboard & Alerting
- **Dashboard:** `Food Ordering Application Performance` ([monitoring/grafana-dashboard.json](./monitoring/grafana-dashboard.json))
  - Panels: HTTP Request Rate, P95 Latency, HTTP 5xx Error Rate, and Backend Scrape Availability (`up{job="food-ordering-spring"}`).
- **Alert Rule:** `High Backend P95 Response Latency` ([monitoring/grafana-alert-rule.json](./monitoring/grafana-alert-rule.json))
  - **Condition:** `$A > 1 && $B > 0.05` (P95 latency > 1s **and** request rate > 0.05 req/s to prevent false alerts during idle periods)
  - **Duration (`for`):** `2m`
  - **Evaluation Interval:** `30s`
  - **Controlled Latency Test:** `Invoke-RestMethod "http://localhost:8080/api/menu?delayMs=1500"` triggers real >1s latency buckets on the backend until the alert reaches `firing` state.

### Reproducible Grafana Dashboard & Alert Import
With Grafana port-forwarded to `http://localhost:3000`:
```powershell
$cred = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("admin:admin"))
$headers = @{ Authorization = "Basic $cred"; "Content-Type" = "application/json" }

# 1. Import Dashboard
$dashJson = Get-Content monitoring/grafana-dashboard.json -Raw
$dashPayload = "{`"dashboard`": $dashJson, `"overwrite`": true}"
Invoke-RestMethod -Uri "http://localhost:3000/api/dashboards/db" -Method Post -Headers $headers -Body $dashPayload

# 2. Import Alert Rule (create folder first, then import rule & set 30s group interval)
Invoke-RestMethod -Uri "http://localhost:3000/api/folders" -Method Post -Headers $headers -Body '{"uid":"food-ordering","title":"Food Ordering"}'
$rules = Get-Content monitoring/grafana-alert-rule.json -Raw | ConvertFrom-Json
$ruleBody = $rules[0] | ConvertTo-Json -Depth 15
$created = Invoke-RestMethod -Uri "http://localhost:3000/api/v1/provisioning/alert-rules" -Method Post -Headers $headers -Body $ruleBody
$groupPayload = @{ title = "food-ordering-latency"; folderUid = "food-ordering"; interval = 30; rules = @($created) } | ConvertTo-Json -Depth 15
Invoke-RestMethod -Uri "http://localhost:3000/api/v1/provisioning/folder/food-ordering/rule-groups/food-ordering-latency" -Method Put -Headers $headers -Body $groupPayload
```

---

## 6. Evidence & Manual Screenshot Instructions

Command-line and API verification evidence is saved in `evidence/`:
- [evidence/docker-registry-digests.txt](./evidence/docker-registry-digests.txt) — Verified Docker Hub registry manifest digests
- [evidence/k8s-verification.txt](./evidence/k8s-verification.txt) — Pods, Services, and Bound PVC
- [evidence/api-verification.txt](./evidence/api-verification.txt) — Frontend, `/health`, `/api/menu`, `/api/orders`, and MySQL row verification
- [evidence/actuator-prometheus.txt](./evidence/actuator-prometheus.txt) — `/actuator/prometheus` histogram buckets
- [evidence/prometheus-targets.txt](./evidence/prometheus-targets.txt) — Prometheus target `UP` status
- [evidence/promql-queries.txt](./evidence/promql-queries.txt) — All 3 PromQL query outputs
- [evidence/grafana-alert-status.txt](./evidence/grafana-alert-status.txt) — Alert evaluation status

For visual UI screenshots (if required for Moodle):
1. Open http://localhost:8080 and place a demo order.
2. Open http://localhost:9090/targets and http://localhost:9090/graph for Prometheus target and PromQL graphs.
3. Open http://localhost:3000/d/food-ordering-perf for the Grafana dashboard and http://localhost:3000/alerting/list for the alert rule state.

---

## 7. Completed Requirements & Limitations

- **Completed:** Multi-stage Dockerfiles, Docker Hub push, full `food-ordering` K8s stack with ConfigMap/Secret/PVC/probes/limits, MySQL persistence, Prometheus scraping, all 3 PromQL queries, Grafana dashboard JSON, and Grafana alert rule with controlled latency verification.
- **Limitations:**
  - `kube-state-metrics` is not deployed in this lightweight Kind cluster; therefore, Panel 4 displays Prometheus scrape availability (`up`) instead of Kubernetes pod readiness metrics.
  - External email notifications are not configured for the Grafana alert (not required).
  - Accessed via `kubectl port-forward` on Windows Kind.

---


## 8. GitHub Submission

- **Forked Repository:** https://github.com/aman2428cseaiml1702/SSED-ESE-Set-B
- **Pull Request:** Created to the upstream instructor repository (see PR link in submission).

