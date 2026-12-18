# Set B verification evidence

The evidence was collected from the `ssed-set-b` Kind cluster on December 18, 2026. That cluster maps the storefront to local port `18080` because port `8080` was occupied. The setup in the main README uses port `8080` on a fresh cluster.

## Q1 · Deployment and ordering

- Both application images were built and pushed to the public GHCR registry. [Registry push log](image-push.txt)
- All six Pods reached `Running` and `Ready`, and the MySQL PVC was `Bound`. The menu returned three items. The order ID was still present after the MySQL Pod UID changed. [Kubernetes and API output](q1-deployment.txt)
- The Angular storefront loaded the menu and confirmed a demo order placed in the browser. [Storefront screenshot](q1-storefront-order.png)

## Q2 · Prometheus, Grafana, and alerting

- Both Prometheus targets reported `UP`. The backend exposed HTTP counter and histogram series. [Targets output](q2-prometheus-targets.json) · [Targets screenshot](q2-prometheus-targets.png) · [Actuator metrics](q2-metrics.txt)
- Each of the three exam PromQL expressions was executed against recorded traffic. [Sample values](q2-promql-results.json) · [Request rate](q2-request-rate.png) · [p95 latency](q2-p95-latency.png) · [HTTP 5xx rate](q2-5xx-rate.png)
- Grafana showed the three HTTP panels and the Ready backend Pod panel. [Dashboard screenshot](q2-grafana-dashboard.png) · [Live dashboard JSON export](q2-grafana-dashboard-export.json)
- The latency rule transitioned from `inactive` to `pending` to `firing` with `health=ok`. The drill injected controlled HTTP 500 responses and successful orders delayed in MySQL. [Alert state history](q2-alert-states.txt) · [Firing evaluation](q2-alert-firing.json) · [Grafana rule screenshot](q2-grafana-alert-firing.png) · [Drill log](q2-alert-drill.txt)
