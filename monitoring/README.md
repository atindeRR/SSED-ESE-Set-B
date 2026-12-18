# Monitoring Setup (Q2)

## 1. Pre-pull Images (avoids anonymous Docker Hub 429 limits)
    docker pull prom/prometheus:latest
    docker pull grafana/grafana:latest

## 2. Deploy Prometheus (prometheus/prometheus.yml, monitoring/prometheus.yaml)
    kubectl apply -f monitoring\prometheus.yaml
    kubectl rollout status deployment/prometheus -n monitoring --timeout=180s
    kubectl port-forward svc/prometheus 9090:9090 -n monitoring

Open http://localhost:9090/targets and confirm food-ordering-spring (http://backend.food-ordering.svc.cluster.local:8080/actuator/prometheus) and prometheus show UP.

## 3. Generate Traffic
    1..20 | ForEach-Object {
      Invoke-WebRequest -UseBasicParsing http://localhost:8080/api/menu | Out-Null
      Invoke-WebRequest -UseBasicParsing http://localhost:8080/api/health | Out-Null
      Invoke-WebRequest -UseBasicParsing -Method Post -Uri http://localhost:8080/api/orders -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' | Out-Null
      Start-Sleep -Seconds 1
    }

## 4. Deploy Grafana & Import Dashboard (monitoring/grafana.yaml)
    kubectl apply -f monitoring\grafana.yaml
    kubectl rollout status deployment/grafana -n monitoring --timeout=180s
    kubectl port-forward svc/grafana 3000:3000 -n monitoring

Open http://localhost:3000 (admin / admin), confirm Connections -> Data sources -> Prometheus (http://prometheus.monitoring.svc.cluster.local:9090, default), then go to Dashboards -> New -> Import and upload monitoring/food-ordering-dashboard.json.
Note: kube-state-metrics is not installed in this cluster, so Panel 4 uses up{job="food-ordering-spring"} for backend availability.

## 5. Alert Rule
- Name: High P95 HTTP Response Latency
- Query (Prometheus, Code mode): (histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))) and (sum(rate(http_server_requests_seconds_count[5m])) > 0.05)
- Condition: IS ABOVE 1 (seconds) | Pending period (For): 2m
- Folder / Group: Food Ordering Monitoring / latency-alerts
- No data handling: OK / Normal (minimum traffic > 0.05 req/s avoids false alerts when idle)
