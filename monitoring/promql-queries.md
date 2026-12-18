# PromQL Queries — Online Food Ordering System

All three queries use Micrometer's Prometheus metrics exported by the Spring Boot
backend at `/actuator/prometheus` and scraped by the `food-ordering-spring` job.

## Query 1 — HTTP request rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**What it does:** `http_server_requests_seconds_count` is the cumulative number of
HTTP requests handled by the backend, labelled by method, URI, status, etc. `rate(...[5m])`
computes the per-second increase averaged over the last 5 minutes, and `sum(...)`
adds all series together. The result is the overall throughput of the API in
requests per second (req/s). It is used for the **HTTP Request Rate** dashboard
panel and to confirm the service is receiving traffic.

## Query 2 — 95th percentile HTTP response latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

**What it does:** Spring Boot is configured with
`management.metrics.distribution.percentiles-histogram.http.server.requests=true`
so Micrometer publishes cumulative histogram buckets as
`http_server_requests_seconds_bucket{le="..."}`. `rate(...[5m])` converts each
bucket to a per-second rate, `sum by (le)` aggregates across all HTTP endpoints
while keeping the bucket boundary label `le`, and `histogram_quantile(0.95, ...)`
interpolates the bucket values to estimate the response time (in seconds) below
which 95% of requests fall. It is used for the **95th Percentile HTTP Response
Latency** panel and is the metric behind the latency alert rule.

## Query 3 — HTTP 5xx response rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

**What it does:** Filters the request counter to HTTP status labels matching the
regular expression `5..` (500–599 server errors), then sums the 5-minute rate of
those series. It returns the rate of server errors per second. A non-zero value
indicates backend failures. The dashboard panel adds `or vector(0)` so the graph
shows a flat zero line when there are no 5xx responses instead of "No data".

## Supporting query — backend pod readiness (kube-state-metrics)

```promql
kube_deployment_status_replicas_ready{namespace="food-ordering",deployment="backend"}
kube_deployment_spec_replicas{namespace="food-ordering",deployment="backend"}
```

**What it does:** Compares the number of ready backend pods reported by
`kube-state-metrics` with the desired replica count, powering the **Backend Pod
Availability / Readiness** panel.

## Alert rule PromQL

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{job="food-ordering-spring"}[5m])))
and on()
(sum(rate(http_server_requests_seconds_count{job="food-ordering-spring"}[5m])) >= 0.05)
```

The latency estimate is only returned when overall traffic is at least
0.05 requests/second (≈15 requests over the 5-minute window). With no (or
negligible) traffic the query returns an empty vector, which the alert rule
treats as `OK`; this minimum-traffic guard prevents false latency alerts when
the application is idle.
