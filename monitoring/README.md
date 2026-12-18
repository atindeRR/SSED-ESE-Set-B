# Monitoring Setup — Online Food Ordering System (Q2)

This directory contains the Grafana dashboard export and documentation for Prometheus monitoring, PromQL analysis, Grafana visualization, and latency alerting.

## Architecture

- **Spring Boot Backend (`/actuator/prometheus`)**: Exposes Micrometer & JVM metrics (`http_server_requests_seconds_count`, `http_server_requests_seconds_bucket`) via Spring Boot Actuator.
- **kube-state-metrics**: Exposes Kubernetes Pod readiness and availability metrics (`kube_pod_status_ready`) in the `monitoring` namespace.
- **Prometheus (`monitoring` namespace)**: Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080` every `15s`.
- **Grafana (`monitoring` namespace)**: Connected to Prometheus (`http://prometheus.monitoring.svc.cluster.local:9090`), pre-provisioned with the **Food Ordering Application Performance** dashboard and the **High 95th Percentile HTTP Response Latency (> 1s)** alert rule.

## Deploy Monitoring Stack

```bash
kubectl apply -f k8s/monitoring/
kubectl get pods -n monitoring
```

## Access URLs

- **Prometheus**: `http://localhost:30090` (or `kubectl port-forward -n monitoring svc/prometheus 9090:9090`)
- **Grafana**: `http://localhost:30300` (credentials: `admin` / `admin`)

## PromQL Queries

1. **HTTP Request Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total incoming HTTP requests per second across all backend endpoints.

2. **95th Percentile HTTP Response Latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Computes the 95th percentile response time (in seconds) across all HTTP requests using Micrometer histogram buckets.

3. **HTTP 5xx Response Rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Tracks server-side HTTP 5xx errors per second to detect backend failures.

4. **Backend Pod Readiness**
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Reports the number of ready backend Pods from `kube-state-metrics`.

## Alerting Rule & False-Alert Prevention

- **Rule Name**: `High 95th Percentile HTTP Response Latency (> 1s)`
- **Condition**: `$A > 1 && $B > 0.05` where:
  - `$A = histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
  - `$B = sum(rate(http_server_requests_seconds_count[2m]))`
- **Evaluation Interval**: `30s`
- **Pending Period (`for`)**: `2m`
- **False-Alert Prevention**: Requiring `$B > 0.05` (minimum traffic > 0.05 req/s) and `noDataState: OK` prevents `NaN` or low-sample spikes during idle periods from triggering false alerts.

## Triggering the Alert (Controlled Test)

Send requests with `?delayMs=1500` to `/api/menu` for ~2.5 minutes:

```powershell
1..160 | ForEach-Object { curl.exe -s "http://localhost:30080/api/menu?delayMs=1500" | Out-Null; Start-Sleep -Seconds 1 }
```
