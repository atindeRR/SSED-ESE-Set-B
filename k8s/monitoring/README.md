# Monitoring Setup Guide (Prometheus, kube-state-metrics & Grafana)

## 1. Deploy Monitoring Components

Apply the manifests in order into the `monitoring` namespace:

```powershell
kubectl apply -f k8s/monitoring/00-monitoring-namespace.yaml
kubectl apply -f k8s/monitoring/01-kube-state-metrics.yaml
kubectl apply -f k8s/monitoring/02-prometheus.yaml
kubectl apply -f k8s/monitoring/03-grafana.yaml

kubectl wait --for=condition=ready pod --all -n monitoring --timeout=180s
kubectl get pods,svc -n monitoring
```

## 2. Verify Prometheus Scraping

- Open Prometheus at `http://localhost:30090/targets` (or `kubectl port-forward -n monitoring svc/prometheus 9090:9090`).
- Confirm all three targets are `UP`:
  - `food-ordering-spring` -> `http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`
  - `kube-state-metrics` -> `http://kube-state-metrics.monitoring.svc.cluster.local:8080/metrics`
  - `prometheus` -> `http://localhost:9090/metrics`

## 3. Import Grafana Dashboard & Alert Rule

1. Open Grafana at `http://localhost:30030` (`admin` / `admin`). The Prometheus datasource (`uid: prometheus`) is automatically provisioned.
2. Import [../../grafana/food-ordering-dashboard.json](../../grafana/food-ordering-dashboard.json) via **Dashboards -> Import** (or `/api/dashboards/db`).
3. Create the alert rule `High Backend P95 Latency (>1s)` using [../../grafana/latency-alert-rule.json](../../grafana/latency-alert-rule.json) via Grafana Alerting UI or API (`POST /api/v1/provisioning/alert-rules`), with a `30s` group evaluation interval and `for: 2m`.

## 4. Test Controlled Latency Alert

```powershell
$end = (Get-Date).AddSeconds(180)
while ((Get-Date) -lt $end) {
  1..4 | ForEach-Object {
    Invoke-RestMethod "http://localhost:30080/api/simulate-latency?ms=1600" | Out-Null
  }
  Start-Sleep -Milliseconds 200
}
```

Watch the rule under **Alerting -> Alert rules** transition `Normal -> Pending -> Firing` once p95 latency stays above `1s` (with request rate `> 0.05 req/s`) for 2 consecutive minutes.
