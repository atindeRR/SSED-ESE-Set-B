# Grafana Alert Rule — High HTTP Response Latency

## Rule Configuration
- **Rule Name:** `High HTTP Response Latency`
- **Folder / Rule Group:** `Food Ordering Alerts` / `FoodOrderingLatencyGroup`
- **Rule UID:** `ag7n3qzajj2tcc`
- **Data Source:** `Prometheus` (`prometheus-ds` → `http://prometheus.monitoring.svc.cluster.local:9090`)
- **Evaluation Interval:** `10s`
- **Pending Period (`for`):** `2m` (2 consecutive minutes)
- **No-Data State:** `OK`
- **Execution Error State:** `Error`
- **Labels:** `severity=warning`, `service=food-ordering-backend`

## PromQL Expressions & Minimum-Traffic Guard

To prevent false alerts during idle periods when there are zero or negligible HTTP requests (which can cause `histogram_quantile()` to return `NaN` or skew on a single warmup call), the alert combines two Prometheus queries using a math expression:

1. **Query A — 95th Percentile HTTP Response Latency (`A`):**
   ```promql
   histogram_quantile(
     0.95,
     sum by (le) (
       rate(http_server_requests_seconds_bucket[5m])
     )
   )
   ```
2. **Query B — Total HTTP Request Rate (`B`):**
   ```promql
   sum(rate(http_server_requests_seconds_count[5m]))
   ```
3. **Reduce Expressions (`C`, `D`):**
   - `C = last(A)` (latest p95 latency in seconds)
   - `D = last(B)` (latest request rate in req/s)
4. **Alert Condition (`E` — Math Expression):**
   ```text
   $C > 1 && $D > 0.05
   ```
   - `$C > 1`: Triggers only when 95th percentile HTTP response latency exceeds `1 second`.
   - `$D > 0.05`: Minimum-traffic guard requiring more than `0.05 req/s` (~3 requests/min) so idle periods or isolated cold-start outliers do not trigger false alerts.

## Controlled Verification & Restoration
1. **Baseline (Normal):** Under normal traffic (`~0.25 req/s`, p95 `~0.44s`), the rule evaluates as `Normal`.
2. **Controlled Latency Test:** Controlled delay requests were sent via `GET /api/menu?delayMs=2500`, pushing p95 latency above `1s` (`~6.75s` at `~0.27 req/s`).
   - During the 2-minute pending window, Grafana displayed `Pending` (`19-grafana-alert-rule.png`).
   - After 2 consecutive minutes (`activeAt: 2026-12-18T11:41:20Z`), the rule transitioned to `Firing` / `Alerting` (`20-grafana-alert-evaluation.png`).
3. **Restoration to Normal:** Fast normal requests (`GET /api/menu`) were sent to flush the 5-minute histogram window back below `1s`, restoring the alert state to `Normal`.
