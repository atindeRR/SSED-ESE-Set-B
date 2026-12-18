# Required PromQL and interpretation

1. HTTP request rate, requests/second:
   `sum(rate(http_server_requests_seconds_count[5m]))`
   rate computes the per-second increase of each cumulative request counter over
   five minutes; sum combines HTTP routes, methods and status codes.
2. p95 response latency, seconds:
   `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
   Convert cumulative histogram buckets into per-second rates, combine buckets
   with the same upper bound (le), and estimate the latency below which 95% of
   requests fall. Histogram publishing is enabled in application.properties.
3. HTTP 5xx response rate, errors/second:
   `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`
   Select responses with a three-digit 5xx status before calculating the rate.
   If no error has ever occurred, Prometheus may return an empty vector. This
   is different from an observed 5xx series whose recent rate is zero. Generate
   controlled errors for evidence rather than fabricating an output.
4. Backend readiness (additional required panel when exporter is available):
   `sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})`
   Count Ready backend Pods. kube-state-metrics is restricted to this namespace.

All three examination queries are retained exactly (whitespace aside). The
alert additionally filters job="food-ordering-spring" to avoid other jobs,
requires traffic above 0.1 requests/second and p95 above 1 second, and uses
Grafana's 2m pending period with 30-second evaluation. No data is OK; query
execution errors remain Error. A 5-minute rate window retains slow traffic
for a while after the test stops, so alert recovery is delayed by that window.
