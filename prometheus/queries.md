# PromQL Queries for Q2 Verification

## Query 1 — HTTP Request Rate
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
**Interpretation:** Computes the total per-second rate of HTTP requests handled by the Spring Boot backend averaged over a 5-minute sliding window.

## Query 2 — 95th Percentile HTTP Response Latency
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```
**Interpretation:** Estimates the 95th percentile (p95) response duration in seconds across all HTTP endpoints using Micrometer Prometheus histogram buckets (`management.metrics.distribution.percentiles-histogram.http.server.requests=true`).

## Query 3 — HTTP 5xx Response Rate
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
**Interpretation:** Measures the per-second rate of server-side 5xx errors returned by the backend over the last 5 minutes.
