# Pull Request — SSED (AI316B) ESE Set B

- **Name:** <your name>
- **University Roll Number:** <your roll number>
- **Fork URL:** <your fork URL>
- **Docker images:** `<dockerhub-user>/food-backend:v1`, `<dockerhub-user>/food-frontend:v1`
- **Application URL:** `http://localhost:8080` (port-forward) / `http://<minikube-ip>:30080` (NodePort)
- **Prometheus:** `http://localhost:9090`  **Grafana:** `http://localhost:3000` (admin/admin)

## Summary of completed tasks
- Q1: multi-stage Dockerfiles, images pushed, namespace `food-ordering`, Deployments, ClusterIP Services, ConfigMap, Secret, PVC, NodePort/Ingress, resource limits, `/health` probes.
- Q2: Actuator + Micrometer metrics, Prometheus scrape of backend Service, 3 PromQL queries, Grafana dashboard "Food Ordering Application Performance" (4 panels), alert rule "P95 latency above 1s for 2m", README + evidence.
