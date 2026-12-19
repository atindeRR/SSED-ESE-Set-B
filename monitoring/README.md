# Prometheus and Grafana

1. Deploy Prometheus with `prometheus/prometheus.yml` mounted as its configuration. The target is the Kubernetes Service DNS name `backend.food-ordering.svc.cluster.local:8080` and metrics path `/actuator/prometheus`.
2. In Prometheus, open **Status → Targets** and confirm `food-ordering-backend` is **UP**.
3. Configure Grafana using `grafana/provisioning/datasources/prometheus.yml` (Prometheus URL `http://prometheus:9090`).
4. Import `grafana/dashboard.json`. It contains request rate, p95 latency, 5xx rate and an optional kube-state-metrics Pod readiness panel.
5. Provision the alert file under Grafana's provisioning/alerting directory. It evaluates every 30 seconds and remains pending/firing only when p95 > 1 second for 2 minutes and request rate > 0; idle traffic does not trigger it.

## PromQL

**HTTP request rate**
```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**95th percentile latency**
```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

**HTTP 5xx response rate**
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Metric labels vary depending on Spring Boot/Micrometer versions and scrape configuration. Inspect `/actuator/prometheus`; remove or adjust the `namespace` selector if that label is not present. kube-state-metrics is optional and should be omitted if it is not installed.
