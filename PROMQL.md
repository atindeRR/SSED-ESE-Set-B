# Prometheus Queries and Verification

## Scrape targets

The backend exposes Spring Boot Actuator metrics at `/actuator/prometheus` through the Actuator and Micrometer Prometheus registry dependencies. The Kubernetes Prometheus scrape target is `backend.food-ordering.svc.cluster.local:8080`; the Compose-specific config uses `backend:8080`.

Verify the endpoint through a backend port-forward:

```powershell
kubectl port-forward -n food-ordering service/backend 8082:8080
Invoke-WebRequest http://localhost:8082/actuator/prometheus
```

In Prometheus, open **Status > Targets** and confirm job `food-ordering-spring` is `UP`. Query the metric name `http_server_requests_seconds_count` first; Spring Boot/Micrometer versions or instrumentation configuration may affect available series. If the standard names are absent, inspect `/actuator/prometheus` and adapt only to the actual emitted metric names.

## Required queries

### HTTP request rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Returns the total observed HTTP request rate per second over the trailing five minutes.

### 95th percentile HTTP response latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

Estimates the 95th percentile request duration in seconds from the histogram buckets. It is meaningful after enough requests have populated the buckets.

### HTTP 5xx response rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Returns the total server error response rate per second. It can be empty or zero when no 5xx samples exist.

## Dashboard and alert

The exported dashboard is `grafana/dashboards/food-ordering-performance.json`. It includes request rate, p95 latency, 5xx rate, and a backend readiness stat panel. The readiness query requires kube-state-metrics to be scraped into the same Prometheus instance; the application setup does not install kube-state-metrics.

The provisioned Grafana alert is `Food Ordering API p95 latency above 1s`. It checks p95 above one second and request rate above 0.1 requests/second, evaluates every minute, and requires the condition for two minutes. The traffic gate avoids alerting when the service has no meaningful traffic. A controlled Grafana clone test is documented in `DEPLOYMENT_GUIDE.md`.

No live target or query result is claimed until verified against a running cluster and Prometheus instance.
