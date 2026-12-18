# PromQL Queries for Online Food Ordering System

All application HTTP metrics are exposed by Spring Boot Actuator + Micrometer Prometheus registry at `/actuator/prometheus` on `backend.food-ordering.svc.cluster.local:8080`.

## Query 1 — HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**Explanation:**
- `http_server_requests_seconds_count` is a Micrometer counter tracking the total number of HTTP requests handled by the Spring Boot server.
- `rate(...[5m])` computes the per-second average rate of increase over a 5-minute rolling window.
- `sum(...)` aggregates across all URI paths, HTTP methods, and status codes, yielding total **HTTP requests per second (req/s)**.

---

## Query 2 — 95th Percentile HTTP Response Latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

**Explanation:**
- `http_server_requests_seconds_bucket` provides cumulative histogram buckets (`le` = less than or equal to upper bound in seconds), enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`.
- `rate(...[5m])` calculates the per-second request rate in each bucket over the last 5 minutes.
- `sum by (le)` aggregates the histogram buckets across all endpoints and status codes while preserving the `le` bucket label.
- `histogram_quantile(0.95, ...)` estimates the 95th percentile (P95) response duration in **seconds**, meaning 95% of HTTP requests completed within this latency.

---

## Query 3 — HTTP 5xx Response Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

**Explanation:**
- Filters `http_server_requests_seconds_count` to server error responses where `status` matches `5..` (500–599).
- `rate(...[5m])` and `sum(...)` compute total **server error responses per second**.
- **Note on absent series:** Micrometer only creates time series for status codes that have actually been observed since startup. When the backend is healthy and no 5xx error has occurred, `http_server_requests_seconds_count{status=~"5.."}` returns no series (empty result in Prometheus). In Grafana panels, `or vector(0)` (when `up{job="food-ordering-backend"} == 1`) can be used as a fallback display while preserving the exact query above.

---

## Query 4 — Backend Pod Readiness (kube-state-metrics)

```promql
sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"})
```

**Explanation:**
- Reported by `kube-state-metrics` for pods in the `food-ordering` namespace whose name starts with `backend-` and whose Kubernetes `Ready` condition is `true`.
- Directly reflects the Kubernetes Pod readiness probe state rather than only Prometheus target reachability (`up`).
