# Campus Eats verification evidence

The text files in this directory are captured command and API results from the local kind lab. The alert run intentionally added a 1.5-second menu delay during the test.

| Evidence | Contents |
| --- | --- |
| [01-docker.txt](01-docker.txt) | Image builds, locally inspected tags and registry checks |
| [02-kubernetes-and-api.txt](02-kubernetes-and-api.txt) | Nodes, namespaces, workloads, Services, PVC, Angular shell, menu, order, health and metric samples |
| [03-prometheus-grafana.txt](03-prometheus-grafana.txt) | Scrape target, PromQL results, Grafana data source, dashboard and alert |
| [04-alert-demonstration.txt](04-alert-demonstration.txt) | Alert evaluation during controlled menu traffic |
| [05-mysql-persistence.txt](05-mysql-persistence.txt) | Test record retrieved after MySQL pod replacement |
| [Frontend order](frontend-demo-order.png) | Angular menu and confirmed demo order |
| [Prometheus UP](prometheus-target-up.png) | Healthy backend Service scrape target |
| [Grafana dashboard](grafana-dashboard.png) | Four dashboard panels during the controlled load |
| [Grafana alert firing](grafana-alert-firing.png) | Grafana rule showing Firing and p95 above one second |

To add browser screenshots, run the port-forwards in the [project README](../README.md). Open the frontend and place a demo order, open Prometheus Targets and run the three documented queries, then open the Grafana dashboard and Alert Rules during the controlled load test. Save each capture here with a descriptive filename.
