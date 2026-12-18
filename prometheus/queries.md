# PromQL Queries

## 1. HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Calculates the average number of HTTP requests per second
over the previous five minutes.

## 2. P95 HTTP Response Latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

Estimates the response time within which 95% of HTTP
requests are completed, measured in seconds.

## 3. HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Calculates the average number of server-side HTTP errors
per second over the previous five minutes.

## 4. Backend Availability

```promql
up{job="food-backend"}
```

Returns 1 when the backend metrics endpoint is reachable
and 0 when unavailable.

## Alert Configuration

- Alert name: Food Ordering High P95 Latency
- Threshold: 1 second
- Pending duration: 2 minutes
- Evaluation interval: 10 seconds
- Minimum traffic: 10 requests within five minutes

A controlled simulation using vector(1.5) was used to
demonstrate the alert lifecycle. The original PromQL
expression was restored after testing.
