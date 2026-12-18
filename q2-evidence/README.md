# Q2 Monitoring Evidence
- Target: food-ordering backend Service scraped at /actuator/prometheus (UP)
- Request rate: verified via sum(rate(http_server_requests_seconds_count[5m])) (~0.367 req/s)
- Latency note: http_server_requests_seconds_bucket empty/uninstrumented; fallback max(http_server_requests_seconds_max) documented
- Pod readiness: kube_pod_status_ready{namespace="food-ordering",condition="true"} (document if kube-state-metrics absent)
- Alert rule: p95 latency > 1s for 2m with no-traffic guard sum(rate(http_server_requests_seconds_count[5m])) > 0
