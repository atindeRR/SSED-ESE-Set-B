# Food Ordering - PromQL Queries

## 1. HTTP Request Rate

sum(rate(http_server_requests_seconds_count[5m]))

Measures HTTP requests per second over the last five minutes.

## 2. 95th Percentile HTTP Response Latency

histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))

Measures the 95th percentile HTTP response latency.

## 3. HTTP 5xx Response Rate

sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))

Measures server error responses per second.
