# PromQL Queries and Explanations — SSED ESE Set B

## Query 1 — HTTP Request Rate
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
- **Purpose:** Calculates the total number of HTTP requests per second (`req/s`) served by the Spring Boot backend across all endpoints and status codes, averaged over a 5-minute sliding window.
- **How it works:** `http_server_requests_seconds_count` is a Micrometer counter incremented on every completed HTTP request. `rate(...[5m])` computes the per-second rate of increase over 5 minutes, and `sum(...)` aggregates across all URI, method, and status label combinations.

## Query 2 — 95th Percentile HTTP Response Latency
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```
- **Purpose:** Estimates the 95th percentile (p95) HTTP server response latency in seconds — i.e., 95% of requests complete faster than this value.
- **How it works:** Enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true` in `application.properties`, Micrometer exports cumulative histogram buckets (`http_server_requests_seconds_bucket` with `le` upper-bound labels). `rate(...[5m])` computes per-second bucket rates, `sum by (le)` aggregates across all endpoints while preserving bucket boundaries, and `histogram_quantile(0.95, ...)` interpolates the 95th percentile latency.

## Query 3 — HTTP 5xx Response Rate
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
- **Adapted Query (for zero-error display):**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
```
- **Purpose:** Measures the rate of server-side error responses (HTTP status codes `500`–`599`) per second over a 5-minute window.
- **Verification & Adaptation:** Querying `sum by (status) (http_server_requests_seconds_count)` confirmed `status="200"` (`161` requests) with zero `5xx` series. Because Prometheus returns an empty vector when no `5xx` time series exist, appending `or vector(0)` (and `OR on() vector(0)` in Grafana) explicitly outputs `0` instead of an empty result.
