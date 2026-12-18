# Q2 Monitoring Setup — Prometheus, kube-state-metrics & Grafana

This directory contains the Grafana dashboard export and monitoring documentation for the **Online Food Ordering System** deployed in the `food-ordering` Kubernetes namespace.

## Architecture

- **Spring Boot Actuator & Micrometer** (`backend` in `food-ordering`): exposes Prometheus metrics at `/actuator/prometheus` on port `8080` with HTTP request histogram buckets enabled (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).
- **Prometheus** (`monitoring` namespace, NodePort `30090`): scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` every `15s`.
- **kube-state-metrics** (`monitoring` namespace): exposes Kubernetes object readiness metrics such as `kube_pod_status_ready`.
- **Grafana** (`monitoring` namespace, NodePort `30300`): pre-provisioned with the Prometheus datasource (`http://prometheus.monitoring.svc.cluster.local:9090`), hosts the **Food Ordering Application Performance** dashboard (`food-ordering-performance.json`), and evaluates the high-latency alert rule.

## Reproduce the Monitoring Setup

```bash
# 1. Deploy Prometheus, kube-state-metrics, and Grafana
kubectl apply -f k8s/monitoring/

# 2. Wait for pods to become Ready
kubectl get pods -n monitoring

# 3. Access Prometheus and Grafana (NodePort or port-forward)
# Prometheus: http://localhost:30090 (or kubectl port-forward -n monitoring svc/prometheus 9090:9090)
# Grafana:    http://localhost:30300 (or kubectl port-forward -n monitoring svc/grafana 3000:3000)
# Default Grafana credentials: admin / admin123

# 4. Import the Grafana Dashboard & Alert Rule
# Note: Prometheus and Grafana pods use emptyDir storage, and k8s/monitoring/03-grafana.yaml
# auto-provisions the Prometheus datasource (uid: prometheus-ds). On a fresh cluster:
# - Dashboard: In Grafana UI go to Dashboards -> New -> Import and upload monitoring/grafana/food-ordering-performance.json.
# - Alert Rule: Recreate the rule in Alerting -> Alert rules (or POST monitoring/grafana/alert-rule.json
#   to /api/v1/provisioning/alert-rules with basic auth admin:admin123).
```

## PromQL Queries

1. **HTTP Request Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
   Measures total HTTP requests per second handled by the Spring Boot backend over a 5-minute rate window. An observed value of `0.3374 req/s` corresponds to ~`20.2 requests/minute` during the verification test run, confirming active backend traffic across endpoints.

2. **95th Percentile HTTP Response Latency**:
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
   Computes the 95th percentile (p95) response duration in seconds across all HTTP endpoints using Micrometer histogram buckets. During normal traffic, p95 stayed around `~0.4 s` (well below the `1 s` target); during the controlled slow-request test (`?delayMs=1500`), p95 rose to `1.7437 s`, meaning 95% of requests completed within `1.74 s` and 5% exceeded it—breaching the `1 s` latency threshold.

3. **HTTP 5xx Response Rate**:
   ```promql
   sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
   ```
   Measures server-side errors (HTTP 5xx) per second over a 5-minute window. It remained at `0 req/s` during normal operation and spiked to `0.0228 req/s` (~`1.37 errors/minute`) during the simulated `?fail=true` error test.

4. **Backend Pod Readiness**:
   ```promql
   sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
   ```
   Reports the number of `backend` pods in `food-ordering` currently in `Ready=true` condition.

## Alert Rule: High p95 HTTP Latency (> 1s for 2m)

- **Rule Name**: `High p95 HTTP Response Latency (>1s)`
- **Condition**:
  - Query A (p95 latency): `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query B (traffic guard): `sum(rate(http_server_requests_seconds_count[5m]))`
  - Math expression: `$A > 1 && $B > 0.01`
- **Minimum Traffic Guard**: `$B > 0.01` ensures the alert only triggers when there is actual request traffic (>0.01 req/s), preventing false positives or `NaN` bucket evaluations during idle periods.
- **Evaluation Interval**: `30s`, **Pending Period (`for`)**: `2m`.
- **Controlled Test**: Send requests with `?delayMs=1500` to `/api/menu?delayMs=1500` (via the frontend proxy or backend service) for ~2–3 minutes to drive p95 latency above `1s` and observe the alert state transition from `Normal` → `Pending` → `Firing`.
