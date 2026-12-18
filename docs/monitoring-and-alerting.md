# Monitoring, Dashboarding & Alerting Guide

## 1. Spring Boot Actuator & Micrometer Setup

In [application.properties](../backend/src/main/resources/application.properties):

```properties
management.endpoints.web.exposure.include=health,info,prometheus
management.endpoint.health.probes.enabled=true
management.endpoint.health.show-details=always
management.prometheus.metrics.export.enabled=true
management.metrics.distribution.percentiles-histogram.http.server.requests=true
management.metrics.tags.application=food-api
```

Enabling `percentiles-histogram.http.server.requests=true` instructs Micrometer to emit `http_server_requests_seconds_bucket{...,le="..."}` time series required by `histogram_quantile(...)`.

## 2. PromQL Queries & Explanations

### Query 1 — HTTP Request Rate
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```
Computes the per-second rate of all HTTP requests handled by the Spring Boot backend over a 5-minute sliding window, summed across all URIs, HTTP methods, and status codes.

### Query 2 — 95th Percentile HTTP Response Latency
```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```
Aggregates the per-second rate of requests across each histogram bucket (`le` upper bound) over 5 minutes and estimates the 95th percentile latency in seconds (95% of requests finish faster than this value).

### Query 3 — HTTP 5xx Response Rate
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```
Filters `http_server_requests_seconds_count` to server error codes (`500`–`599`) and computes the per-second error rate over 5 minutes. In Grafana, `or vector(0)` is appended so zero errors render cleanly as `0` instead of `No data`.

### Query 4 — Backend Pod Availability / Readiness
```promql
sum(kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}) or vector(0)
```
Uses `kube-state-metrics` to count how many `backend-*` pods in the `food-ordering` namespace currently have `Ready=True`.

## 3. Grafana Alert Rule: `High API Response Latency`

Provisioned configuration is stored in [alert-rules.yaml](../monitoring/grafana/provisioning/alerting/alert-rules.yaml):

- **Rule Group / Interval:** `food-ordering-latency` evaluated every `30s`
- **For Duration:** `2m` (must breach continuously for 2 consecutive minutes before firing)
- **Condition A (p95 Latency):** `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[2m])))`
- **Condition B (Minimum Traffic Guard):** `sum(rate(http_server_requests_seconds_count{uri!="/actuator/prometheus"}[2m]))`
- **Math Expression C:** `($A > 1) && ($B > 0.05)`
- **NoData / Error Handling:** `noDataState: OK`, `execErrState: OK`

### Why the Minimum-Traffic Guard Matters
Prometheus scrapes `/actuator/prometheus` every 15s, which does not represent user API traffic. By excluding `/actuator/prometheus` and requiring at least `0.05 req/s` (`> 3 req/min`) of real application traffic alongside `noDataState: OK`, a single stray slow call or idle cluster will not trigger false-positive latency alerts.

### Demonstrating the Alert
Run the controlled latency generator while port-forwards (`8081`, `9090`, `3000`) are active:

```bash
python3 scripts/trigger_latency_alert.py 200
```

It calls `GET /api/menu?delayMs=1500` concurrently and logs the live state transition `inactive -> pending -> firing` once p95 latency stays above `1s` for `2m`.
