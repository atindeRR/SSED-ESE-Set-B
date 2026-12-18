# Evidence & Screenshots Checklist

Store all captured screenshots in `docs/screenshots/` using the filenames listed below.

| # | Evidence Item | Command / URL to Capture | Suggested Filename |
|---|---|---|---|
| 1 | Pods Running/Ready | `kubectl get pods -n food-ordering` | `docs/screenshots/01-kubectl-get-pods.png` |
| 2 | Services Exposed | `kubectl get svc -n food-ordering` | `docs/screenshots/02-kubectl-get-svc.png` |
| 3 | PersistentVolumeClaim Bound | `kubectl get pvc -n food-ordering` | `docs/screenshots/03-kubectl-get-pvc.png` |
| 4 | Frontend UI & Menu Loaded | `http://localhost:30081` (or `kubectl port-forward svc/frontend -n food-ordering 8081:80`) | `docs/screenshots/04-frontend-menu.png` |
| 5 | Demo Order Submitted | Click **Place demo order** in UI or `curl -X POST http://localhost:30081/api/orders -H "Content-Type: application/json" -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'` | `docs/screenshots/05-demo-order-response.png` |
| 6 | Backend Health Endpoint | `curl http://localhost:30081/health` (or port-forward backend `8080/health`) | `docs/screenshots/06-backend-health.png` |
| 7 | Spring Actuator Prometheus Metrics | `curl http://localhost:30081/actuator/prometheus` | `docs/screenshots/07-actuator-prometheus.png` |
| 8 | Prometheus Target UP | `http://localhost:30091/targets` (`food-ordering-spring` UP) | `docs/screenshots/08-prometheus-targets.png` |
| 9 | PromQL: HTTP Request Rate | `http://localhost:30091/graph` — `sum(rate(http_server_requests_seconds_count[5m]))` | `docs/screenshots/09-promql-request-rate.png` |
| 10 | PromQL: 95th Percentile Latency | `http://localhost:30091/graph` — `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` | `docs/screenshots/10-promql-p95-latency.png` |
| 11 | PromQL: HTTP 5xx Rate | `http://localhost:30091/graph` — `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` | `docs/screenshots/11-promql-5xx-rate.png` |
| 12 | Grafana Dashboard with Data | `http://localhost:30301` -> **Food Ordering Application Performance** | `docs/screenshots/12-grafana-dashboard.png` |
| 13 | Grafana Alert Rule & Evaluation | `http://localhost:30301/alerting/list` -> **High 95th Percentile HTTP Latency** | `docs/screenshots/13-grafana-alert-rule.png` |

## Generating Traffic Before Capturing Monitoring Screenshots

Run the following loop to generate real HTTP traffic so Prometheus and Grafana panels populate cleanly:

### PowerShell
```powershell
1..30 | ForEach-Object {
  Invoke-RestMethod http://localhost:30081/api/menu | Out-Null
  Invoke-RestMethod -Method Post -Uri http://localhost:30081/api/orders `
    -ContentType "application/json" `
    -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' | Out-Null
  Start-Sleep -Milliseconds 300
}
```

### Bash
```bash
for i in $(seq 1 30); do
  curl -s http://localhost:30081/api/menu > /dev/null
  curl -s -X POST http://localhost:30081/api/orders \
    -H "Content-Type: application/json" \
    -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' > /dev/null
  sleep 0.3
done
```
