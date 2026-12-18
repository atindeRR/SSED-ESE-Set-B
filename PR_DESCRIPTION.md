## Student Details
- **Name:** Aditya Sharma
- **University Roll No:** 202501200400001

## Deployment Details
- **Cluster:** Minikube (or Kind) — Kubernetes
- **Namespace:** `food-ordering`
- **Backend image:** `docker.io/adityeah19/food-ordering-backend:1.0.0`
- **Frontend image:** `docker.io/adityeah19/food-ordering-frontend:1.0.0`
- **Backend image digest:** `sha256:15b740d91ad1b5ec47e528e4199bf57d67f814f3dcb2348434d33701ca4f3c03`
- **Frontend image digest:** `sha256:596feb7afea09f4e184a29526993b0a2b66dc32df4071d5683f282f74ab7cc42`
- **Docker Hub:** https://hub.docker.com/r/adityeah19/food-ordering-backend , https://hub.docker.com/r/adityeah19/food-ordering-frontend
- **Frontend Service:** NodePort (`80:30080`) + Ingress (`food-ordering.local`)
- **Backend Service:** ClusterIP (`8080`)
- **Database:** MySQL 8.0 (ClusterIP `3306`) with PVC `mysql-pvc` (1Gi)

## Application URL
- Port-forward: `kubectl port-forward -n food-ordering svc/frontend 8081:80` → `http://localhost:8081`
- NodePort (Minikube): `minikube service frontend -n food-ordering --url` (or `http://<NODE_IP>:30080`)
- Ingress (if enabled): `http://food-ordering.local`

## Summary of Completed Tasks

### Q1 — Containerization and Kubernetes Deployment
- Built and pushed multi-stage Docker images for the Angular frontend and Spring Boot backend.
- Deployed namespace, ConfigMap, Secret, MySQL, backend and frontend Deployments/Services, PVC, probes, resources, NodePort, and optional Ingress.
- Verified menu retrieval, demo order submission, and MySQL credentials.
- Backed up MySQL before recovery, retained the original PV, and rebound `mysql-pvc` to it. PVC is now `Bound`; MySQL and all five namespace Pods are Ready/Running. Database login checks succeeded. The SQL backup remains local and is not committed.

### Q2 — Monitoring, Dashboarding and Alerting
- Enabled Actuator/Micrometer HTTP histograms; Prometheus scrapes the backend Service and target is UP.
- PromQL: request rate `sum(rate(http_server_requests_seconds_count[5m]))`; p95 latency `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))`; 5xx rate `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))`.
- Deployed Grafana dashboard **Food Ordering Application Performance** with request rate, p95 latency, 5xx rate, and optional kube-state-metrics readiness panel.
- Alert: p95 latency >1s for 2m, 1m evaluation, and >0.01 req/s minimum traffic. Controlled test reached Firing; the 1s threshold was restored and rule is Normal with health `ok`.

## Evidence
- Command/API/query evidence: `evidence/verification.md`.
- Dashboard and alert exports: `grafana/`.
- Live application and Grafana dashboard: localhost:8081 and localhost:13000 while Minikube port-forwards are running.
- Eight screenshot files are committed under `evidence/screenshots/`, including `/actuator/prometheus` output; all are embedded in the Moodle report PDF appendix.
