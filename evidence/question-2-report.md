# Question 2 — Performance monitoring, dashboarding and alerting

## Prometheus

The Spring Boot metrics endpoint returned HTTP 200 and exposed the HTTP request histogram. Both `food-ordering-spring` and `kube-state-metrics` were UP in the recorded target check.

Configuration: [prometheus.yml](../prometheus/prometheus.yml). The backend is scraped through its Kubernetes Service on port 8080 at `/actuator/prometheus`.

## Queries and recorded results

| Measurement | Recorded result | Interpretation |
| --- | --- | --- |
| HTTP request rate | 0.4474 req/s | Average requests per second over five minutes. |
| HTTP p95 latency | 1.8954 s | Estimated 95th percentile during the controlled test. |
| HTTP 5xx rate | No matching series | No matching 5xx samples were returned. The dashboard displays zero for this case. |
| Backend ready pods | 1 | One backend pod reported ready. |

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

These are point-in-time results from [live-verification.txt](live-verification.txt). An earlier run is recorded in [verification-output.txt](verification-output.txt).

## Grafana dashboard

[Dashboard JSON export](../grafana/food-ordering-dashboard.json) contains the four panels below.

| Panel | Visualization |
| --- | --- |
| HTTP Request Rate Over Time | Time series |
| 95th Percentile HTTP Response Latency | Time series |
| HTTP 5xx Response Rate | Time series, with zero fallback |
| Backend Pod Readiness | Stat, using kube-state-metrics |

## Alert

[Provisioned alert rule](../grafana/alert-rule.yaml) evaluates every 30 seconds. The rule requires p95 latency above 1 second for 2 minutes and a request rate above 0.05 req/s. No-data state is OK. The recorded controlled test showed the rule firing with evaluation health OK.

## Reproduce

Follow the [README](../README.md) monitoring setup and port-forward instructions. Open Prometheus at `http://127.0.0.1:9090` and Grafana at `http://127.0.0.1:3000`. The dashboard is named **Food Ordering Application Performance**.

The linked logs are recorded verification evidence. Grafana and Prometheus UI screenshots are not included in this report.
