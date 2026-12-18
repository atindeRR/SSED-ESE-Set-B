# Backend queries

~~~promql
sum(rate(http_server_requests_seconds_count[5m]))
~~~
Requests per second, including health probes and scrapes.

~~~promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
~~~
Estimated p95 in seconds across all HTTP routes.

~~~promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
~~~
Server errors per second. An absent series means no recorded 5xx samples. The panel uses a zero fallback while the target is up.

~~~promql
up{job="food-ordering-spring"}
~~~
Service scrape success, not Kubernetes Pod readiness.
