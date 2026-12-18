# Grafana Monitoring & Alerting Setup

This directory contains the exported Grafana dashboard and alert rule configuration for the Online Food Ordering System (`SSED ESE Set B`).

## Files

- [`k8s-grafana.yaml`](k8s-grafana.yaml): Deploys Grafana `11.3.0`, provisions the Prometheus datasource (`http://prometheus.food-ordering.svc.cluster.local:9090`), and exposes the `grafana` Service on NodePort `30301` (`targetPort: 3000`).
- [`food-ordering-dashboard.json`](food-ordering-dashboard.json): Complete Grafana dashboard titled **Food Ordering Application Performance**.
- [`alert-rule.json`](alert-rule.json): Exported Grafana-managed alert rule **Food Ordering - High P95 Response Latency**.

## Reproducing the Setup

1. Deploy Prometheus and Grafana into `food-ordering`:

```bash
kubectl apply -f prometheus/k8s-prometheus.yaml
kubectl apply -f grafana/k8s-grafana.yaml
kubectl rollout status deployment/grafana -n food-ordering
```

2. Port-forward Grafana locally:

```bash
kubectl port-forward -n food-ordering svc/grafana 3002:3000
```

3. Open `http://localhost:3002` in your browser.

4. Import the dashboard:
   - Go to **Dashboards -> New -> Import**
   - Upload `grafana/food-ordering-dashboard.json`
   - Select the provisioned **Prometheus** data source (`prometheus-ds`) and click **Import**.

## Alert Rule Specification

- **Rule Title:** `Food Ordering - High P95 Response Latency`
- **Condition:**
  - Query `A`: `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`
  - Query `B`: `sum(rate(http_server_requests_seconds_count[5m]))`
  - Math Expression `C`: `$A > 1 && $B > 0.1`
- **Threshold:** `> 1` second
- **Minimum Traffic Guard:** `> 0.1` requests/second (and `noDataState: OK`) to prevent false-positive alerts during zero-traffic intervals.
- **Evaluation Interval:** `30s`
- **Pending Duration (`for`):** `2m`

## Controlled Latency Alert Demonstration

To verify `Normal -> Pending -> Firing -> Normal` transitions without degrading normal traffic, the backend supports an explicit `?delayMs=` parameter on `GET /api/menu` (default `0`):

```bash
# 1. Generate controlled >1s latency for ~160s to trigger Pending -> Firing
for i in $(seq 1 400); do
  curl -s "http://localhost:8090/api/menu?delayMs=1550" > /dev/null &
  if [ $((i % 4)) -eq 0 ]; then wait; fi
done

# 2. Restore normal fast traffic to trigger recovery back to Normal
for i in $(seq 1 500); do
  curl -s "http://localhost:8090/api/menu" > /dev/null
done
```
