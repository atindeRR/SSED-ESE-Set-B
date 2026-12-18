# PromQL Queries & Explanations — Online Food Ordering System

All queries were executed against the live Prometheus instance (`http://localhost:9090`) scraping the Spring Boot backend at `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`.

## Verified Active Metric Names
- `http_server_requests_seconds_count` (counter of completed HTTP requests by `uri`, `method`, `status`, `outcome`)
- `http_server_requests_seconds_bucket` (cumulative histogram buckets across `le` boundaries enabled via `management.metrics.distribution.percentiles-histogram.http.server.requests=true`)
- `kube_pod_status_ready` (from `kube-state-metrics`)

---

## Query 1 — HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

- **What it calculates:** The total per-second rate of HTTP requests handled by the Spring Boot backend across all endpoints, methods, and status codes, averaged over a 5-minute sliding window.
- **Why `rate()` is used:** `http_server_requests_seconds_count` is a monotonically increasing Prometheus counter. `rate(...[5m])` computes the per-second average rate of increase over the 5-minute range vector and automatically handles counter resets when pods restart. `sum(...)` aggregates across all label combinations (`uri`, `method`, `status`).
- **Observed Output:** `0.2507148369346727` requests/second during verification traffic.
- **What the output means:** The backend is actively receiving and serving roughly `0.25` HTTP requests per second (around 15 requests/minute).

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

- **What the 95th percentile represents:** The response-time threshold (in seconds) below which 95% of all HTTP requests complete. Only 5% of requests are slower than this value, making p95 a reliable measure of tail latency experienced by users.
- **Why `histogram_quantile()` is used:** Prometheus histograms record cumulative request counts in latency buckets (`le`, "less than or equal to"). `histogram_quantile(0.95, ...)` interpolates across those bucket counts over the `rate(...[5m])` window to estimate the 95th percentile latency.
- **Why `sum by (le)` is required:** `http_server_requests_seconds_bucket` carries multiple dimensional labels (`uri`, `method`, `status`, `instance`). Aggregating with `sum by (le)` merges all endpoints/statuses while preserving the `le` bucket boundary label required by `histogram_quantile()`.
- **Observed Output:** `0.4386760896343282` seconds (~438.7 ms during initial warmup + traffic; drops below ~10 ms under steady-state fast requests).
- **What the output means:** 95% of HTTP requests completed within ~0.44 seconds, well under the 1-second SLA alert threshold.

---

## Query 3 — HTTP 5xx Response Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

*(Note: In Grafana panels, `or vector(0)` is appended so `0` is plotted cleanly when no 5xx time series exist yet.)*

- **What 5xx responses represent:** HTTP `5xx` status codes (`500`–`599`) indicate server-side failures where the Spring Boot backend failed to fulfill a valid request (e.g., unhandled exceptions or database errors).
- **How the query identifies server errors:** The regex label matcher `{status=~"5.."}` filters `http_server_requests_seconds_count` to only series whose `status` label starts with `5` followed by two characters.
- **Observed Output:** Empty query result (`[]`) because zero `5xx` responses occurred during live operation.
- **What the output means:** No internal server errors (`5xx`) have occurred on the backend; server error rate is `0 req/s`.
