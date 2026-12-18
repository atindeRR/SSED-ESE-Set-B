# Verification results

The test ran on 18 December 2026 against a single-node Kind cluster running Kubernetes v1.35.0. The frontend, backend, MySQL, Prometheus and Grafana deployments each had one ready replica. MySQL used a bound 1 GiB volume. The application used the local image-loading procedure in the [setup guide](../README.md). The [registry build](https://github.com/kartik3311/SSED-ESE-Set-B/actions/runs/50254497110) published both images from the same application source.

| Check | Observed result | Evidence |
| --- | --- | --- |
| Kubernetes | Five ready deployments, frontend NodePort 30080, bound PVC | [kubectl output](kubernetes.txt) |
| Browser order | The menu loaded and clicking the first item returned an order ID | [Campus Eats](01-frontend-order.png) |
| MySQL persistence | The same order ID, item count and creation time appeared before and after replacing the MySQL pod | [SQL and rollout output](persistence.txt) |
| Instrumentation | Spring Boot returned HTTP 200 and exported order latency buckets | [Actuator response sample](metrics-sample.txt) |
| Scraping | The backend target reported UP | [Prometheus targets](02-prometheus-target.png) |
| Request rate | 0.766 completed API requests/s at the recorded sample | [PromQL result](03-request-rate.png) |
| p95 latency | 2.139 s while MySQL briefly delayed order writes | [PromQL result](04-latency.png) |
| HTTP 5xx | 0 server-error responses/s at the recorded sample | [PromQL result](05-errors.png) |
| Dashboard | All four panels displayed live data | [Grafana screenshot](06-grafana-dashboard.png) and [JSON exported from Grafana](grafana-dashboard-export.json) |
| Alert | The latency rule reached Firing with a healthy evaluation | [Rule screenshot](07-grafana-alert.png) and [observed rule states](monitoring-results.json) |

The bounded test placed **369 demo orders in 270 seconds**. Grafana reported Firing at 08:23:10 UTC. The numeric samples above were collected at 08:23:14 UTC. The screenshots were taken a little later, while the five-minute rate window was still moving. The fourth Grafana panel measures backend scrape availability. Pod readiness is recorded separately in the Kubernetes output.
