# PromQL Queries - Food Ordering Application Performance

1. HTTP request rate (5m)
sum(rate(http_server_requests_seconds_count[5m]))

2. 95th percentile HTTP response latency (5m)
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))

3. HTTP 5xx response rate (5m)
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
