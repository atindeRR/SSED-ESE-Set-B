# Set B evidence

Run the [reproduction steps](../../README.md) from the repository root. Text files contain command output or selected lines. Docker builds and pushes ran locally. [Initial Kind run](https://github.com/VikasKSingh05/SSED-ESE-Set-B/actions/runs/50256347779) rolled out the workloads, then failed on a PowerShell argument in the report command. See [rollouts](q1/initial-rollouts.txt). The subsequent runs identified a scheduler mismatch and a MySQL socket issue on the runner, followed by a port-forward connection reset across CI steps. The fixes use a 30-second Grafana interval and TCP database checks, with forwards kept in one shell. [Clean cluster verification](https://github.com/VikasKSingh05/SSED-ESE-Set-B/actions/runs/50260685140).

## Local results

The Windows Docker host ran Kind v0.29.0, Kubernetes v1.33.1, context kind-food-set-b. Q1 and Q2 shared that deployment. These records use the local cluster except for the explicitly labeled initial rollout.

* [Cluster](q1/cluster.txt) shows namespace resources, Service endpoints, ConfigMap and Secret counts. [Resource limits and HTTP probe paths](q1/probes.txt) use kubectl custom columns. MySQL uses TCP and exec probes, so its HTTP columns are empty.
* [NodePort](q1/nodeport.txt) shows the Angular shell, API and SPA fallback fetched from inside the Docker network. The recorded node address is private and may change.
* [Smoke](q1/smoke.txt) shows the order, validation responses, health, and HTTP count, sum and bucket labels. [Persistence](q1/persistence.txt) shows the same FOOD-b94e161c-5500-49c5-82b8-e7de2fefd6e9 row and PVC before and after replacement. A second order confirmed recovery.
* [Promtool](q2/promtool.txt) checked the mounted configuration. [Prometheus](q2/queries.txt) returned 0.485 requests/s and 0.0282 s P95 across all routes. The raw 5xx vector was empty. The scoped panel returned zero with up=1 and samples. [Delayed traffic](q2/slow-queries.txt) pushed API P95 to 1.738 s.
* [Grafana](q2/grafana.json) records provisioned settings and sample counts from querying each deployed panel expression through Grafana's datasource proxy. [Alert log](q2/alert.txt) records Grafana rule states. Use the UTC evaluated timestamps for timing, since polling times are local. Initial NoData coincided with backend replacement. The healthy baseline precedes Pending at 08:46 UTC and Firing at 08:48 UTC. At 08:55 UTC Grafana evaluated the rule as inactive with health OK. [Final smoke test](q1/recovery.txt) confirmed the demo endpoint returned 404 and a normal order succeeded.

![Recorded panel samples and alert transitions](q2/timeline.svg)

The chart plots [49 samples per panel](q2/series.json) obtained by issuing each provisioned expression through Grafana's Prometheus datasource proxy. The chart is a data export.

## Browser verification

In a fresh Chrome session the Angular menu loaded and the first order button returned a confirmation. GET /api/menu and POST /api/orders returned HTTP 200. No JavaScript exceptions or console errors were recorded. The [MySQL readback](q1/browser-order.txt) matches the identifier shown in the confirmation.

| Test | Browser captures |
|---|---|
| Campus Eats | [Menu](q1/menu.png) · [Confirmed order](q1/confirmed.png) |
| HTTP telemetry | [Menu histogram](q2/actuator.png) · [Target UP](q2/targets.png) |
| Prometheus | [Request rate](q2/query0.png) · [P95](q2/query1.png) · [5xx](q2/query2.png) |
| Grafana | [Four panels](q2/dashboard.png) · [Rule](q2/rule.png) · [State history](q2/history.png) |

The Prometheus screenshots show a later run than queries.txt. The Grafana dashboard uses the original controlled test window. History displays IST, five hours and thirty minutes ahead of UTC. The separate NoData history corresponds to backend replacement.

## Final recovery check

A separate [MySQL rollout](q1/restart-check.txt) on 18 December 2026 retained the browser order and the same PVC. A request made with no ready MySQL endpoint returned HTTP 503 at 15:09:58 IST. The next order succeeded at 15:10:08 IST. All five Pods were ready.

The [Prometheus readback](q2/restart-metrics.txt) recorded one HTTP 503 for POST /api/orders. The first observed sample of this counter already included the error. The rate across subsequent unchanged samples was 0/s. The earlier baseline screenshots predate this test.

## PowerShell screenshots

[Running Pods and Services](q1/cluster.png) · [Orders](q1/order.png) · [Persistent data](q1/storage.png) · [Prometheus](q2/prometheus.png) · [Grafana evaluations](q2/alert.png)

## Assessment checklist

The checks combine browser captures, PowerShell output, SQL and Grafana API results.

| Requirement | Status | Reproduce and inspect |
|---|---|---|
| Q1 Dockerfiles and builds | PASS | docker build, [frontend](q1/frontend-build.txt), [backend](q1/backend-build.txt) |
| Q1 tagging and pushes | PASS | docker push, [frontend](q1/frontend-push.txt), [backend](q1/backend-push.txt) |
| Q1 namespace, Deployments, Services | PASS | scripts/deploy.ps1, [rollouts](q1/initial-rollouts.txt) |
| Q1 ConfigMap and Secret | PASS | k8s/01-configmap.yaml, scripts/deploy.ps1, kubectl get configmap,secret |
| Q1 PVC and persistence | PASS | scripts/persistence.ps1 |
| Q1 NodePort and connectivity | PASS | k8s/06-frontend.yaml, node scripts/check.mjs smoke |
| Q1 resources and probes | PASS | k8s/04 through 06, kubectl describe deploy, [ready Pods](q1/initial-rollouts.txt) |
| Q1 demonstration | PASS | [HTTP smoke test](q1/order.png) and [SQL readback](q1/storage.png) |
| Q1 documentation and submission | PASS | [README](../../README.md) and [PR #32](https://github.com/atindeRR/SSED-ESE-Set-B/pull/32) |
| Q2 Actuator and registry | PASS | backend/src/main/resources/application.properties, node scripts/check.mjs smoke |
| Q2 Prometheus target | PASS | monitoring/prometheus.yml, scripts/verify.ps1 |
| Q2 three queries | PASS | node scripts/check.mjs queries |
| Q2 datasource and dashboard | PASS | monitoring/food-ordering-performance.json, scripts/demo.ps1 |
| Q2 alert and demonstration | PASS | monitoring/alerting.yaml, scripts/demo.ps1 |
| Q2 documentation and evidence | PASS | [Prometheus](q2/prometheus.png), [Grafana results](q2/alert.png) and measured series |
