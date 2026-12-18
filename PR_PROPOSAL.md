# Final Pull Request description archive

**Status:** Authorized and submitted as [Pull Request #31](https://github.com/atindeRR/SSED-ESE-Set-B/pull/31). The committed demo credentials remain a documented security limitation.

## Proposed title

Set B: Online Food Ordering deployment and monitoring — Arnav Gupta

## Proposed description

### Student

- Name: Arnav Gupta
- University roll number: 202401100400048
- Set: B — Online Food Ordering System
- Fork: https://github.com/arnav-gupta-303/SSED-ESE-Set-B

### Deployment

- Cluster: local Minikube, Kubernetes v1.37.0; namespace: `food-ordering`.
- Application: `http://localhost:8081/` after `kubectl port-forward -n food-ordering svc/frontend 8081:80`.
- Prometheus: `http://localhost:9090/targets` after `kubectl port-forward -n food-ordering svc/prometheus 9090:9090`.
- Grafana dashboard: `http://localhost:3000/d/food-ordering-performance` after `kubectl port-forward -n food-ordering svc/grafana 3000:3000`.
- Docker Hub images: [backend](https://hub.docker.com/r/arnavgupta303/food-ordering-backend) and [frontend](https://hub.docker.com/r/arnavgupta303/food-ordering-frontend), both tagged `1.0.0`.

### Q1: containerization and deployment

- Added multi-stage frontend and backend Dockerfiles, a locked Angular dependency tree, and Docker Compose configuration.
- Deployed frontend, Spring Boot backend and MySQL with namespace, ConfigMap, Secret, Services, NodePort/optional Ingress, health probes, resource limits and persistent MySQL storage.
- Verified all five application/monitoring Pods Ready, the MySQL PVC Bound, the menu UI and successful demo order response.
- Verified Spring Boot Hikari opened a MySQL JDBC connection using Kubernetes Service DNS.

### Q2: monitoring and alerting

- Saved the live `/actuator/prometheus` response and HTTP histogram screenshot.
- Verified the Prometheus backend target UP and captured the three required PromQL query screens.
- Provisioned the four-panel **Food Ordering Application Performance** Grafana dashboard and exported its JSON.
- Configured a one-second p95 latency threshold with a two-minute pending period and minimum-traffic condition. Captured Normal operation and a simulated Firing test; restored the real alert query afterward.

### Evidence and limitations

- [Complete illustrated PDF report](https://github.com/arnav-gupta-303/SSED-ESE-Set-B/blob/master/report/Set_B_Final_Report_Arnav_Gupta.pdf)
- [Screenshots and verification output](https://github.com/arnav-gupta-303/SSED-ESE-Set-B/tree/master/evidence)
- [Reproduction instructions](https://github.com/arnav-gupta-303/SSED-ESE-Set-B#implementation-and-reproduction)
- The supplied demo order handler returns an order ID but does not persist orders. The MySQL connection and PVC were verified separately.
- The exact 5xx PromQL query returned no series because no 5xx error occurred; the dashboard displays zero.
- Local port-forwards are required for the listed URLs in this WSL setup. No paid cloud infrastructure was used.

**Credential review:** The committed demo credentials and the proposed rotation/template correction are documented in the README. No credential rotation was performed for this submission.
