# Verification Evidence — Online Food Ordering System (SET B)

- **Student:** Aman Yadav (`202401100400028`)
- **Cluster:** Colima Kubernetes (`v1.35.0+k3s1`)

## 1. Kubernetes Workload & Storage Verification

```text
=== PODS (food-ordering) ===
NAME                       READY   STATUS    RESTARTS   AGE    IP           NODE
backend-69dc75b65-4wlqd    1/1     Running   0          10m    10.42.0.6    colima
frontend-cc959cc8c-7hrls   1/1     Running   0          9m4s   10.42.0.12   colima
mysql-6d47d86567-dwqkd     1/1     Running   0          42s    10.42.0.13   colima

=== SERVICES (food-ordering) ===
NAME       TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)        AGE
backend    ClusterIP   10.43.248.184   <none>        8080/TCP       10m
frontend   NodePort    10.43.208.250   <none>        80:30080/TCP   29m
mysql      ClusterIP   10.43.93.146    <none>        3306/TCP       10m

=== PVC (food-ordering) ===
NAME        STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS
mysql-pvc   Bound    pvc-643db762-5530-4193-bc92-e0d5a12d46fd   2Gi        RWO            local-path

=== MONITORING STACK ===
NAME                                     READY   STATUS    RESTARTS   AGE
pod/grafana-7d54dc5b46-gslvf             1/1     Running   0          10m
pod/kube-state-metrics-dc84f4b77-g6sdj   1/1     Running   0          10m
pod/prometheus-5d9b6d454-4pcxb           1/1     Running   0          10m

NAME                         TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)
service/grafana              NodePort    10.43.57.241    <none>        3000:30300/TCP
service/kube-state-metrics   ClusterIP   10.43.249.255   <none>        8080/TCP
service/prometheus           NodePort    10.43.39.29     <none>        9090:30090/TCP
```

## 2. API & MySQL PVC Persistence Evidence

- `GET http://localhost:30080/health` -> `{"status":"ok"}`
- `GET http://localhost:30080/api/menu` -> `[{"id":1,"price":249,"name":"Margherita Pizza"},{"id":2,"price":129,"name":"Veg Burger"},{"id":3,"price":199,"name":"Pasta Alfredo"}]`
- `POST http://localhost:30080/api/orders` -> `{"persisted":true,"orderId":"FOOD-1797586401270","items":[{"id":1,"name":"Margherita Pizza","price":249}],"message":"Demo order received"}`
- After deleting `pod/mysql-6d47d86567-fmcj5` and waiting for `pod/mysql-6d47d86567-dwqkd` to become Ready:
  `GET http://localhost:30080/api/orders` still returned all 4 persisted orders from `mysql-pvc`.

## 3. Prometheus Target & PromQL Verification

- Targets (`http://localhost:30090/api/v1/targets`):
  - `food-ordering-spring` (`http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`): `health: "up"`
  - `kube-state-metrics` (`http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`): `health: "up"`
- PromQL outputs (`http://localhost:30090/api/v1/query`):
  - `sum(rate(http_server_requests_seconds_count[5m]))` -> `0.6841225120816031`
  - `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` -> `1.4025309453153803`
  - `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` -> `0.03592030941509603`
  - `sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})` -> `1`

## 4. Grafana Alert Rule Firing Evidence

After running controlled `1.4s` latency requests (`/api/menu?delayMs=1400`) for 165 seconds:

```json
[
  {
    "labels": {
      "alertname": "High p95 HTTP Response Latency (> 1s)",
      "grafana_folder": "Food Ordering Alerts",
      "service": "food-ordering-backend",
      "severity": "warning"
    },
    "annotations": {
      "description": "p95 latency exceeded 1s while minimum HTTP traffic (> 0.05 req/s) was active.",
      "summary": "95th percentile HTTP response latency exceeded 1 second for 2 consecutive minutes"
    },
    "state": "Alerting",
    "activeAt": "2026-12-18T09:36:10Z",
    "value": "1e+00"
  }
]
```
