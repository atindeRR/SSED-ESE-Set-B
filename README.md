# SSED ESE Set B (AI316B) — Solution & Deployment Documentation

**Name:** Nischhal Garg  
**GitHub Fork:** `https://github.com/Nischhal-ai/SSED-ESE-Set-B`  
**Docker Hub Images:**

- Backend: `nischhallll/food-backend:1.0.0` (also tagged `latest`)
- Frontend: `nischhallll/food-frontend:1.0.0` (also tagged `latest`)

---

## Application & Monitoring URLs

| Service                          | URL                                         |
| -------------------------------- | ------------------------------------------- |
| Frontend (Angular - Campus Eats) | `http://localhost:8090` (NodePort `30080`)  |
| Backend Prometheus Metrics       | `http://localhost:8091/actuator/prometheus` |
| Prometheus UI                    | `http://localhost:9090`                     |
| Grafana UI                       | `http://localhost:3000`                     |

---

## Q1 — Containerization & Kubernetes Deployment

### 1. Create Kind Cluster & Apply Manifests

```powershell
kind create cluster --name food-cluster
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml

2. Verify Deployment
PowerShell
kubectl get pods,svc,pvc,deployments -n food-ordering
All pods (backend, frontend, mysql) verified 1/1 Running.

mysql-pvc verified Bound (1Gi, RWO, standard).

Frontend UI accessible via kubectl port-forward -n food-ordering svc/frontend 8090:80 — menu loaded and demo order submitted (FOOD-1797585565199).

Q2 — Prometheus & Grafana Monitoring
1. Prometheus Queries Executed
HTTP Request Rate (RPS):

Code snippet
sum(rate(http_server_requests_seconds_count[5m]))
Observed: 0.232 req/sec

Average HTTP Response Latency:

Code snippet
sum(rate(http_server_requests_seconds_sum[5m])) / sum(rate(http_server_requests_seconds_count[5m]))
Observed: 0.183 seconds (~183 ms)

JVM Heap Memory Used:

Code snippet
jvm_memory_used_bytes{area="heap"}
Observed live series for Eden Space, Survivor Space, and Tenured Gen.

2. Grafana Dashboard & Alerting
Data Source: Prometheus (http://host.docker.internal:9090)

Dashboard: Food Ordering Application Performance

Alert Rule: High API Latency (Condition: IS ABOVE 1 second, evaluated every 1m, status: Normal)
```
