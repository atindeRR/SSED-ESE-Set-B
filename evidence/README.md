# Verification Evidence

Captured from the running `docker-desktop` cluster on 2026-12-18 UTC. These files are live command/API outputs, not fabricated examples.

- `deployment-status.txt`: Kubernetes workload, Pod, and Service status in `food-ordering` and `monitoring`.
- `pvc-status.txt`: MySQL PVC is Bound at 1Gi.
- `application-smoke.txt`, `api-menu.json`, `demo-order-response.json`, `backend-health.json`: live frontend-proxied menu/order checks and backend health/metrics endpoint checks; all returned HTTP 200.
- `prometheus-targets.json`: live target API shows `food-ordering-backend` UP with no scrape error.
- `prometheus-query-results.json`: live Prometheus instant-query results. The captured API rate was about 0.0105 requests/second, p95 was about 0.00204 seconds, and no 5xx series was returned in the query window.
- `grafana-live-configuration.json`: live Grafana API responses for the Prometheus datasource, dashboard panels, and provisioned alert rule. The alert is unpaused and configured for `2m`; no credentials are included.
- `grafana-alert-ui-status.txt`: live Grafana Alerting page showed one normal rule and a 30-second evaluation interval.
- `alert-simulation.rules.yaml` and `alert-simulation.test.yaml`: test-only synthetic cases mirroring the Grafana rule query and hold duration. `alert-simulation-result.txt` records a successful `promtool test rules` run: high latency plus sufficient traffic fires after the hold; high latency below the traffic gate does not. The test ran inside the existing Prometheus Pod; its temporary files were removed. The production Grafana rule was not changed and remained normal.

The browser tool produced a genuine inline dashboard screenshot in the working session, but cannot persist its image bytes into this workspace. `screenshots/` is therefore intentionally empty; no screenshot is fabricated or claimed as a repository file. Capture and save the live dashboard and alert pages locally if a screenshot file is mandatory for submission.

No Secret data, passwords, tokens, or generated credentials are included in this folder.
