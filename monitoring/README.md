# Monitoring Setup — Prometheus & Grafana (Q2)

## 1. Metrics Exposure (Spring Boot Actuator)

The backend exposes Prometheus metrics at `/actuator/prometheus` via `spring-boot-starter-actuator` and `micrometer-registry-prometheus`.
In `backend/src/main/resources/application.properties`:

- `management.endpoints.web.exposure.include=health,info,prometheus`
- `management.prometheus.metrics.export.enabled=true`
- `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (publishes `http_server_requests_seconds_bucket` required for `histogram_quantile`)

## 2. Deploy Prometheus & Grafana on Kubernetes

Create the ConfigMaps from the repository files and apply the manifests in the `food-ordering` namespace:

```powershell
kubectl create configmap prometheus-config -n food-ordering --from-file=prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-datasources -n food-ordering --from-file=monitoring/grafana/provisioning/datasources/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards-provider -n food-ordering --from-file=monitoring/grafana/provisioning/dashboards/dashboards.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alerting -n food-ordering --from-file=monitoring/grafana/provisioning/alerting/latency-alert.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards -n food-ordering --from-file=monitoring/grafana/dashboards/food-ordering-performance.json --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f monitoring/k8s/
```

Access URLs (NodePort or port-forward):
- Prometheus: `http://localhost:30090` (or `kubectl port-forward -n food-ordering svc/prometheus 9090:9090`)
- Grafana: `http://localhost:30030` (or `kubectl port-forward -n food-ordering svc/grafana 3000:3000`), login `admin` / `admin`.

## 3. PromQL Queries & Explanations

1. **HTTP request rate**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Computes the total per-second rate of HTTP requests handled by the Spring Boot backend over a 5-minute sliding window.

2. **95th percentile HTTP response latency**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Aggregates request duration histogram buckets across all endpoints/instances by `le` over 5 minutes and interpolates the 95th percentile response time in seconds.

3. **HTTP 5xx response rate**
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures the per-second rate of server-side error responses (`500`–`599`) over a 5-minute window.

## 4. Grafana Dashboard & Latency Alert Rule

- **Dashboard**: `monitoring/grafana/dashboards/food-ordering-performance.json` (`Food Ordering Application Performance`), auto-provisioned with panels for HTTP request rate, P95 latency, HTTP 5xx rate, and backend availability (`up{job="food-ordering-spring"}`).
- **Alert Rule**: `monitoring/grafana/provisioning/alerting/latency-alert.yml` (`High P95 HTTP Response Latency`):
  - Evaluates every `30s` and fires when condition holds `for: 2m`.
  - Condition: `($A > 1) && ($B > 0.05)` where `A` is P95 latency (`> 1s`) and `B` is request rate (`> 0.05 req/s`).
  - **False-alert prevention**: Requiring `B > 0.05` and setting `noDataState: OK` ensures zero-traffic windows (where `histogram_quantile` evaluates to `NaN`) never trigger false alerts.

### Controlled Latency Test to Trigger Alert

Generate slow requests (`delayMs=1500`) for ~3 minutes against the backend:

```powershell
# Using port-forward on backend (8080) or frontend (30080)
for ($i = 0; $i -lt 180; $i++) {
  Invoke-RestMethod -Uri "http://localhost:30080/api/menu?delayMs=1500" | Out-Null
  Start-Sleep -Seconds 1
}
```
