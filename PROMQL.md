# PromQL Queries and Interpretation — Online Food Ordering System

This document details the PromQL queries used to monitor the Spring Boot backend (`food-ordering/backend`) via Prometheus (`monitoring/prometheus`) scraping `/actuator/prometheus`.

## Exposed Application Metrics

In `backend/src/main/resources/application.properties`, Spring Boot Actuator and Micrometer Prometheus are configured with histogram buckets enabled:

```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.endpoint.health.probes.enabled=true
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
management.metrics.tags.application=food-ordering-backend
```

Observed Micrometer HTTP metric families on `/actuator/prometheus`:
- `http_server_requests_seconds_count` (counter with labels `application`, `error`, `exception`, `method`, `outcome`, `status`, `uri`)
- `http_server_requests_seconds_bucket` (cumulative histogram buckets with `le` upper-bound labels)
- `http_server_requests_seconds_sum` / `http_server_requests_seconds_max`

Additionally, `kube-state-metrics` in the `monitoring` namespace exposes Kubernetes Pod state metrics such as `kube_pod_status_ready`.

---

## Query 1 — HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

### Explanation
- `http_server_requests_seconds_count` is a monotonically increasing counter recording total completed HTTP requests handled by Tomcat/Spring MVC.
- `rate(...[5m])` computes the per-second average rate of increase over a 5-minute sliding window, automatically handling counter resets across Pod restarts.
- `sum(...)` aggregates across all label dimensions (`uri`, `method`, `status`, `outcome`, `instance`) to produce total cluster-wide HTTP requests per second (`req/s`).

### Observed Result (Controlled Normal + 5xx Traffic Test)
- **Observed Value:** `0.6256103274837005` req/s (`~0.63 req/s`)
- **Interpretation:** Reflects steady API traffic across `/health`, `/api/menu`, `/api/orders`, and `/actuator/prometheus` scrapes.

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

### Explanation
- `http_server_requests_seconds_bucket` exposes cumulative request counts falling into duration buckets (`le="..."` in seconds).
- `rate(...[5m])` converts cumulative bucket counts into per-second rates over the 5-minute window.
- `sum by (le)` merges bucket rates across all endpoints, HTTP methods, and Pods while preserving the `le` bucket boundary label required by `histogram_quantile`.
- `histogram_quantile(0.95, ...)` interpolates the 95th percentile response time in seconds—meaning 95% of HTTP requests completed faster than this value.

### Observed Result (Normal Traffic)
- **Observed Value:** `0.028787362225654096` seconds (`~28.8 ms`)
- **Interpretation:** Under normal load with MySQL persistence active, 95% of requests complete in under 30 milliseconds, well below the 1.0 second SLO threshold.

---

## Query 3 — HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

### Explanation
- The regex label selector `{status=~"5.."}` filters the HTTP request counter to server-side 5xx responses (500–599).
- `rate(...[5m])` computes the per-second rate of server errors over the 5-minute window.
- `sum(...)` produces the aggregate 5xx error rate (`req/s`) across all endpoints and Pods.

### Observed Result (Controlled 5xx Test via `/api/error-test`)
- **Observed Value:** `0.03382983333333334` req/s (`~0.034 errors/sec`)
- **Interpretation:** Verified with 15 controlled HTTP 500 responses from `/api/error-test`; under normal operation with zero 5xx responses, this query evaluates cleanly to `0` (or empty before any 5xx series exists).

---

## Bonus Panel 4 Query — Backend Pod Availability & Readiness (`kube-state-metrics`)

```promql
kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}
```

### Explanation
- Exposed by `kube-state-metrics` in the `monitoring` namespace.
- Filters for Pods matching `backend-.*` in namespace `food-ordering` where the Kubernetes `Ready` condition is `"true"`.
- Evaluates to `1` when the Pod passes its `/health` readiness probe and `0` when unready.

### Observed Result
- **Observed Value:** `1` (`pod="backend-7fc49986f9-rcdqs"`)

---

## Alert Rule PromQL Expressions (`High Backend P95 Response Latency`)

To avoid false alerts when traffic is zero (`histogram_quantile` returns `NaN` when the denominator rate is `0`), the Grafana-managed alert rule pairs P95 latency (`2m` window) with a minimum request-rate guard and replaces `NaN` values with `0`:

- **Query A (P95 Latency):**
  ```promql
  histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))
  ```
- **Query B (Request Rate Guard):**
  ```promql
  sum(rate(http_server_requests_seconds_count[2m]))
  ```
- **Reduce C / D:** `last(A)` and `last(B)` with `replaceNN(0)`
- **Threshold Condition E:** `$C > 1 && $D >= 0.1`
- **Evaluation:** Every `30s`, pending duration `for: 2m`, `noDataState: OK`, `execErrState: Error`.
