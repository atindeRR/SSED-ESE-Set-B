# SET B — Live Verification Evidence (`food-ordering` on Kind)

## 1. Kubernetes Cluster Resources (`kubectl get pods,svc,pvc,ingress -n food-ordering`)

```text
NAME                          READY   STATUS    RESTARTS        AGE
backend-684fb958ff-rk47q      1/1     Running   0               2m45s
frontend-5db5c5bcd6-bp6tm     1/1     Running   0               10m
grafana-65fd94f864-lvt56      1/1     Running   0               10m
mysql-5fd5bf5db4-6wxlk        1/1     Running   1 (8m34s ago)   10m
prometheus-8547b5c59b-pfczj   1/1     Running   0               10m

NAME         TYPE        CLUSTER-IP      EXTERNAL-IP   PORT(S)          AGE
backend      ClusterIP   10.96.198.209   <none>        8080/TCP         10m
frontend     NodePort    10.96.123.27    <none>        80:30081/TCP     10m
grafana      NodePort    10.96.118.106   <none>        3000:30030/TCP   10m
mysql        ClusterIP   10.96.200.231   <none>        3306/TCP         10m
prometheus   NodePort    10.96.193.135   <none>        9090:30090/TCP   10m

NAME        STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   VOLUMEATTRIBUTESCLASS   AGE
mysql-pvc   Bound    pvc-5bfea8ac-89cf-4ba3-a5e5-8182ead13262   1Gi        RWO            standard       <unset>                 10m

NAME                    CLASS    HOSTS   ADDRESS   PORTS   AGE
food-ordering-ingress   <none>   *                 80      10m
```

## 2. Q1 Application Endpoint Verification (`http://127.0.0.1:8082` via `kubectl port-forward`)

- **Frontend (`GET /`):**
  ```http
  HTTP/1.1 200 OK
  Server: nginx/1.27.5
  Content-Type: text/html
  Content-Length: 492
  ```
- **Menu Retrieval (`GET /api/menu`):**
  ```json
  [{"id":1,"name":"Margherita Pizza","price":249},{"id":2,"name":"Veg Burger","price":129},{"id":3,"name":"Pasta Alfredo","price":199}]
  ```
- **Demo Order Submission (`POST /api/orders`):**
  ```json
  {"orderId":"FOOD-1797583476145","items":[{"id":1,"name":"Margherita Pizza","price":249}],"message":"Demo order received"}
  ```

## 3. Q2 Spring Boot Actuator Metrics (`GET /actuator/prometheus`)

```text
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001048576"} 0
http_server_requests_seconds_bucket{error="none",exception="none",method="GET",outcome="SUCCESS",status="200",uri="/actuator/prometheus",le="0.001398101"} 0
```

## 4. Q2 Prometheus Targets & PromQL Query Results

- **Active Scrape Targets (`/api/v1/targets`):**
  ```json
  {
    "job": "food-ordering-spring",
    "health": "up",
    "scrapeUrl": "http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus"
  }
  {
    "job": "prometheus",
    "health": "up",
    "scrapeUrl": "http://localhost:9090/metrics"
  }
  ```
- **Query 1 — HTTP request rate (`sum(rate(http_server_requests_seconds_count[5m]))`):**
  ```json
  [{"metric": {}, "value": [1797583560.808, "0.3587050839440336"]}]
  ```
- **Query 2 — 95th percentile HTTP response latency (`histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`):**
  ```json
  [{"metric": {}, "value": [1797583560.856, "0.8158777510485067"]}]
  ```
- **Query 3 — HTTP 5xx response rate (`sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`):**
  ```json
  []
  ```

## 5. Q2 Grafana Datasource, Dashboard & Alert Rule Verification

- **Health (`/api/health`):** `{"database": "ok", "version": "11.3.0", "commit": "d9455ff7db73b694db7d412e49a68bec767f2b5a"}`
- **Datasource (`/api/datasources`):** `{"name": "Prometheus", "uid": "food-prom", "type": "prometheus", "url": "http://prometheus.food-ordering.svc.cluster.local:9090"}`
- **Dashboard (`/api/dashboards/uid/food-ordering-perf`):**
  ```json
  {
    "title": "Food Ordering Application Performance",
    "panel_count": 4,
    "panels": [
      "HTTP Request Rate (req/s)",
      "95th Percentile HTTP Response Latency",
      "HTTP 5xx Response Rate",
      "Backend Pod Availability / Readiness"
    ]
  }
  ```
- **Alert Rule (`/api/v1/provisioning/alert-rules` & `/api/prometheus/grafana/api/v1/rules`):**
  ```json
  {"uid": "food-ordering-p95-latency", "title": "Food Ordering High P95 Latency", "for": "2m", "condition": "C"}
  {"name": "food-ordering-latency-alerts", "rules": [{"name": "Food Ordering High P95 Latency", "state": "inactive", "health": "ok"}]}
  ```
