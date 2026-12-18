# Genuine examination evidence

All logs, metric results and screenshots in this directory came from execution
against the local food-exam Kind cluster. Credentials and kubeconfig are excluded.

| Requirement | Actual evidence |
|---|---|
| Frontend multi-stage container build | frontend-build.txt |
| Backend multi-stage container build | backend-build.txt (includes Maven BUILD SUCCESS) |
| Image tags and IDs | images.txt |
| Both registry pushes and digests | registry-push.txt |
| Remote registry manifests | frontend-registry.txt, backend-registry.txt |
| Anonymous public registry access | frontend-public-manifest.json, backend-public-manifest.json (captured using a clean Docker configuration with no registry login) |
| Running Pods, Deployments, Services, PVC | kubernetes.txt, kubernetes-final.txt |
| MySQL PVC persistence after Pod replacement | mysql-persistence.txt (different Pod UIDs, same retained row) |
| Frontend menu accessible | frontend-menu.png |
| Demo order through Angular frontend | frontend-order.png |
| Menu/order/health/DB health HTTP assertions | application.json |
| Actual Actuator Prometheus endpoint | metrics.txt |
| Deployed Prometheus config validation | promtool.txt |
| Backend scrape target UP | targets.json, prometheus-targets.png |
| Three exact PromQL queries and actual output | queries.json, promql-1.png, promql-2.png, promql-3.png |
| Four dashboard panels with collected data | grafana-dashboard.png, dashboard-browser.txt |
| Real provisioned/imported dashboard API export | grafana-dashboard-api.json, ../grafana/dashboards/food-ordering-dashboard.json |
| Prometheus data source health | grafana-datasource.json |
| Grafana rule name, traffic guard, 2m duration | grafana-alert-rules.json |
| Actual alert Firing evaluation | grafana-alert-status.json, grafana-alert.png, alert-browser.txt |
| Controlled slow and expected 500 traffic | traffic.txt |
| Final disabled-demo state and recovered Normal alert | final-verification.txt, grafana-alert-final-status.json |
| Verified examiner PR | pull-request.json |

The demo used four workers making bounded 1.5-second slow requests, with
occasional intentional HTTP 500 responses. These are clearly controlled test
conditions, not production failures or fabricated measurements. The alert
evaluates every 30 seconds with a 2-minute pending period, a p95 threshold of
1 second and a minimum rate of 0.1 requests/second. The firing screenshot and
JSON were captured during that demonstration.

The required latency query returned a finite p95 above one second during the
demonstration. The dashboard's fourth panel shows one Ready backend Pod from
the namespace-scoped kube-state-metrics deployment.

Prometheus query screenshots use its real table view; related browser text
files are retained to make the query/result values searchable. Application and
Grafana screenshots use headless Chrome via Playwright; no image generation or
manual metric editing was involved.

Build output is raw Docker BuildKit/Maven output. Some initial readiness events
record normal startup retries; final status is recorded separately. MySQL
persistent evidence uses a dedicated ese_persistence_evidence table and does not
change the starter's demo order contract.

Local URLs are documented in the root README. They are accessible on the machine
running the cluster and port forwards, not from an examiner's remote browser.
The examiner can reproduce the deployment using the published images/manifests.
