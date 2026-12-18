# Verification Evidence — AI316B SSED Practical Exam (Set B)

- **Student Name:** Adarsh Dixit
- **Roll Number:** 202401100400011
- **Repository:** https://github.com/Adarshdixit80/SSED-ESE-Set-B
- **Cluster:** Minikube (`--driver=docker`, Kubernetes `v1.37.0`)

---

## 1. Docker Images (Built & Pushed to Docker Hub)

- `bsdgdydg/food-ordering-backend:1.0.0` (Multi-stage Maven + Eclipse Temurin 17 JRE Alpine, non-root `appuser`)
- `bsdgdydg/food-ordering-frontend:1.0.0` (Multi-stage Node 20 Alpine Angular 18 build + Nginx Alpine reverse proxy)

---

## 2. Kubernetes Resources (`food-ordering` Namespace)

### `kubectl get pods -n food-ordering -o wide`
```text
NAME                       READY   STATUS    RESTARTS   AGE   IP           NODE       NOMINATED NODE   READINESS GATES
backend-78fdcb45cf-f8ngr   1/1     Running   0          13m   10.244.0.4   minikube   <none>           <none>
frontend-669d8b954-2d64f   1/1     Running   0          13m   10.244.0.5   minikube   <none>           <none>
mysql-9b988f7c8-lfrl8      1/1     Running   0          13s   10.244.0.6   minikube   <none>           <none>
```

### `kubectl get svc -n food-ordering`
```text
NAME               TYPE        CLUSTER-IP       EXTERNAL-IP   PORT(S)        AGE
backend-service    ClusterIP   10.108.27.71     <none>        8080/TCP       13m
frontend-service   NodePort    10.106.144.197   <none>        80:30080/TCP   13m
mysql-service      ClusterIP   10.106.187.250   <none>        3306/TCP       13m
```

### `kubectl get pvc -n food-ordering`
```text
NAME        STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE
mysql-pvc   Bound    pvc-7f8971d2-9914-4c10-ae1b-691ed0ad3ca2   1Gi        RWO            standard       <unset>                 13m
```

---

## 3. Live Application & API Connectivity Tests

Verified via `kubectl port-forward -n food-ordering svc/frontend-service 18080:80`:

- **Frontend (`GET /`)**: Returned Angular SPA (`<title>Campus Eats</title>`).
- **Health (`GET /health`)**:
  ```json
  {"status":"ok"}
  ```
- **Menu (`GET /api/menu`)**:
  ```json
  [{"id":1,"price":249,"name":"Margherita Pizza"},{"id":2,"price":129,"name":"Veg Burger"},{"id":3,"price":199,"name":"Pasta Alfredo"}]
  ```
- **Create Demo Order (`POST /api/orders`)**:
  ```json
  {"message":"Demo order received","items":[{"id":1,"name":"Margherita Pizza","qty":2}],"orderId":"FOOD-1797587005304"}
  ```
- **Prometheus Metrics (`GET /actuator/prometheus`)**: Confirmed `http_server_requests_seconds_bucket`, `_count`, `_sum`, and `_max` series exported.

---

## 4. Monitoring Namespace (`monitoring`)

### `kubectl get pods,svc -n monitoring`
```text
NAME                              READY   STATUS    RESTARTS   AGE
pod/grafana-5b6769776-xtlvn       1/1     Running   0          9m58s
pod/prometheus-5c96484584-54vhz   1/1     Running   0          9m58s

NAME                         TYPE       CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
service/grafana-service      NodePort   10.102.69.235   <none>        3000:30300/TCP   9m58s
service/prometheus-service   NodePort   10.102.81.69    <none>        9090:30090/TCP   9m58s
```

### Prometheus Targets (`/api/v1/targets`)
```json
{
  "job": "food-ordering-backend",
  "health": "up",
  "lastScrape": "2026-12-18T09:55:34.798837724Z",
  "scrapeUrl": "http://backend-service.food-ordering.svc.cluster.local:8080/actuator/prometheus"
}
```

### PromQL Query Results (after 50 demo requests: 25 `GET /api/menu` + 25 `POST /api/orders`)

1. **HTTP Request Rate:** `sum(rate(http_server_requests_seconds_count[5m]))`
   ```json
   [{"metric": {}, "value": [1797587739.816, "0.7138915866310771"]}]
   ```
   *(~0.71 req/s across the 5m rate window.)*

2. **95th Percentile HTTP Response Latency:** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
   ```json
   [{"metric": {}, "value": [1797587739.838, "0.19396574743339137"]}]
   ```
   *(~0.194s / 194ms p95 latency.)*

3. **HTTP 5xx Response Rate:** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`
   ```json
   []
   ```
   *(No 5xx responses recorded — 0 server errors.)*

### Grafana Provisioning & Alert Rule Verification
- **Grafana Health (`/api/health`)**: `{"database": "ok", "version": "13.4.0"}`
- **Datasource**: `Prometheus` (`uid: prometheus-ds`, `http://prometheus-service.monitoring.svc.cluster.local:9090`)
- **Dashboard**: `Food Ordering Application Performance` (`uid: food-ordering-perf`, folder `Food Ordering`)
- **Alert Rule**: `High HTTP 95th Percentile Latency` (`uid: high-http-p95-latency`, group `food-ordering-alerts`, `for: 2m`, `interval: 30s`, `state: inactive`, `health: ok`, `lastEvaluation: 2026-12-18T09:55:30Z`)

---

## 5. Screenshot Checklist for Moodle Submission

1. **Kubernetes Resources (`food-ordering`):** Terminal showing `kubectl get pods,svc,pvc -n food-ordering` with all Pods `1/1 Running` and `mysql-pvc` `Bound`.
2. **Frontend UI & Demo Order:** Browser showing the **Campus Eats** Angular UI (`http://127.0.0.1:18080` or `minikube service frontend-service -n food-ordering`) with menu items and a submitted demo order response.
3. **Prometheus Targets:** Prometheus UI (`Status -> Targets`) showing `food-ordering-backend` as `UP`.
4. **PromQL Query Outputs:** Prometheus Graph/Table showing evaluated results for all 3 PromQL queries.
5. **Grafana Dashboard:** Grafana dashboard **"Food Ordering Application Performance"** showing populated panels with live traffic data.
6. **Grafana Alert Rule:** Grafana Alerting -> Alert rules showing **High HTTP 95th Percentile Latency** (`Normal` / `Inactive`, `health: ok`, `for: 2m`, condition `$A > 1 && $B > 0`).
