# Set B — Online Food Ordering deployment and monitoring

**Aditi Verma · University roll number 202401100400014**

I containerized the Angular frontend and Spring Boot API with multi-stage builds. The food-ordering namespace uses a persistent MySQL volume, generated Secrets, DNS-based services and HTTP probes. The frontend uses NodePort 30081 on Kind.

Open [Campus Eats](http://127.0.0.1:8081/) on the deployment host after running the port forwards in the README. The endpoints are local to that host.

The monitoring namespace contains Prometheus, kube-state-metrics and Grafana. The dashboard tracks request rate, p95 latency, 5xx rate and backend readiness. High p95 latency evaluates every minute with a two-minute hold and a minimum request rate.

See README.md for reproduction commands, monitoring/ for the dashboard and alert configuration, and evidence/ for the test results.

Both Docker Hub repositories are public. Compose and Kind returned three menu items and accepted the demo order. All six pods were Ready, the MySQL PVC was Bound and both scrape targets were UP. Controlled delayed requests raised p95 to 1.74 seconds. The alert progressed from Pending to Firing after two minutes at its original threshold.
