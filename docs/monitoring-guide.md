# Monitoring & Alerting Guide — SSED ESE Set B (AI316B)

## 1. Monitoring Stack
- **Prometheus (`prom/prometheus:v2.53.3`):** Scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` and `kube-state-metrics.monitoring.svc.cluster.local:8080/metrics` every `15s`.
- **kube-state-metrics (`v2.13.0`):** Exposes Kubernetes Pod readiness (`kube_pod_status_ready`) for Panel 4.
- **Grafana (`grafana/grafana:11.3.0`):** Pre-provisioned with the Prometheus datasource, the **Food Ordering Application Performance** dashboard, and the **Food Ordering - High API Response Latency** alert rule.

## 2. Reproducing the Monitoring Setup
```powershell
kubectl apply -f k8s/monitoring/00-monitoring-namespace.yaml
kubectl create configmap grafana-datasources -n monitoring --from-file=grafana/provisioning/datasources/prometheus.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards-provisioning -n monitoring --from-file=grafana/provisioning/dashboards/dashboards.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-alerting-provisioning -n monitoring --from-file=grafana/provisioning/alerting/high-latency-alert.yaml --dry-run=client -o yaml | kubectl apply -f -
kubectl create configmap grafana-dashboards -n monitoring --from-file=grafana/dashboards/food-ordering-performance.json --dry-run=client -o yaml | kubectl apply -f -

kubectl apply -f k8s/monitoring/01-prometheus.yaml
kubectl apply -f k8s/monitoring/02-kube-state-metrics.yaml
kubectl apply -f k8s/monitoring/03-grafana.yaml
```

## 3. Accessing Prometheus and Grafana
```powershell
kubectl port-forward -n monitoring svc/prometheus 19090:9090
kubectl port-forward -n monitoring svc/grafana 13001:3000
```
- **Prometheus:** `http://localhost:19090/targets`
- **Grafana:** `http://localhost:13001/d/food-ordering-perf/food-ordering-application-performance`

## 4. Alert Rule Logic & False-Alert Prevention
The alert rule **Food Ordering - High API Response Latency** evaluates every `30s` with a `2m` pending duration (`for: 2m`) using:
- Query A: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
- Query B: `sum(rate(http_server_requests_seconds_count[5m]))`
- Condition C: `$A > 1 && $B > 0.01`
- `noDataState: OK`, `execErrState: OK`

This guarantees the alert only fires when p95 latency exceeds `1s` for 2 consecutive minutes **and** there is active request traffic (`> 0.01 req/s`), preventing false alerts during idle periods.
