# Campus Eats — Set B ESE Implementation

This solution targets the Set B AI316B practical: containerize the supplied Angular frontend and Spring Boot backend, deploy frontend/backend/MySQL on Kubernetes, then monitor the same backend with Prometheus and Grafana.

## A. Inspect the baseline

- Frontend: Angular 18, static build served by Nginx. `frontend/nginx.conf` routes `/api/*` and `/actuator/*` to the Kubernetes `backend` Service.
- Backend: Spring Boot 3.3.5 / Java 17. Dependencies already include Web, JDBC, MySQL Connector, Actuator and Micrometer Prometheus.
- API: `GET /api/menu`, `POST /api/orders`, `GET /health`, `GET /actuator/prometheus`.
- Database: MySQL 8.4 with Service DNS `mysql.food-ordering.svc.cluster.local`.

## B. Configure secrets and images

Fork the instructor repository into your own account, clone your fork, and work in that fork (do not push to the instructor's repository). Copy `.env.example` to `.env` for Docker Compose and change the placeholder passwords. Do not commit `.env`.

Replace `YOUR_DOCKERHUB_USERNAME` in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml` with your Docker Hub username. Change `k8s/02-secret.yaml` values to match the credentials you intend to use. For a real deployment, create the Secret with `kubectl create secret` rather than committing credentials.

## C. Build and push both images

Run from the repository root:

```bash
docker login
docker build -t YOUR_DOCKERHUB_USERNAME/food-ordering-backend:1.1 ./backend
docker build -t YOUR_DOCKERHUB_USERNAME/food-ordering-frontend:1.0 ./frontend
docker push YOUR_DOCKERHUB_USERNAME/food-ordering-backend:1.1
docker push YOUR_DOCKERHUB_USERNAME/food-ordering-frontend:1.0
```

Both Dockerfiles use multi-stage builds: Maven/Node build stages are discarded; the backend runs on a JRE and the frontend on Nginx.

## D. Deploy to Kubernetes

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml

kubectl get pods,svc,pvc -n food-ordering
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
```

The frontend Service is NodePort `30081`; backend and MySQL are ClusterIP. For Minikube, use:

```bash
minikube service frontend -n food-ordering
```

Or use a portable local tunnel:

```bash
kubectl port-forward svc/frontend 8081:80 -n food-ordering
```

Then open `http://localhost:8081`. Ingress is an alternative when an Nginx Ingress controller is installed:

```bash
kubectl apply -f k8s/07-ingress.yaml
```

Map `food-ordering.local` to the Ingress controller address in the local hosts file.

## E. Verify app/API

```bash
curl http://localhost:8081/api/menu
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://localhost:8081/health
curl http://localhost:8081/actuator/prometheus
```

The Angular UI should show the menu; click **Place demo order** and check the order ID message. Nginx forwards these same-origin paths to the backend.

## F. Monitoring (Q2)

Use `prometheus/prometheus.yml` to configure Prometheus. The backend scrape target is:

`backend.food-ordering.svc.cluster.local:8080`

and the metrics path is `/actuator/prometheus`. In Prometheus **Status → Targets**, confirm the backend target is **UP**.

Configure Grafana with `grafana/provisioning/datasources/prometheus.yml`, import `grafana/dashboard.json`, and provision `grafana/alerting/food-ordering-latency.yml`. Dashboard title: **Food Ordering Application Performance**. Required panels are request rate, p95 latency, 5xx rate and optional Pod readiness (requires kube-state-metrics).

PromQL:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Alert: p95 HTTP latency > 1 second for 2 minutes, evaluated every 30 seconds. The expression also requires a positive request rate so that no-traffic windows do not create false alerts.

See `monitoring/README.md` for the monitoring-only steps.

## G. Optional Compose smoke test

```bash
cp .env.example .env
docker compose up --build
```

Open `http://localhost:8081`; backend is also exposed on `http://localhost:8080`.

## H. Submission/evidence checklist

- [ ] Your fork URL and Pull Request URL to the instructor repository.
- [ ] Dockerfiles and pushed image references.
- [ ] `kubectl get pods,svc,pvc -n food-ordering` output.
- [ ] Browser screenshot of menu and successful demo order.
- [ ] `/actuator/prometheus` output and Prometheus target UP screenshot.
- [ ] Grafana screenshot showing all dashboard panels.
- [ ] Grafana alert rule and evaluation-state screenshot.
- [ ] README with exact URLs, commands and verification details.

## Important limitations / examiner notes

- The starter `MenuController` implements demo orders in memory and does not persist order records. The JDBC properties connect Spring Boot to MySQL, but the sample endpoints do not use database tables. Do not claim order persistence unless you implement it separately.
- PVC binding depends on the cluster's default StorageClass. If no default StorageClass exists, the PVC may remain Pending; use a suitable StorageClass or document the environment limitation.
- The dashboard's namespace label filter assumes Prometheus adds the configured `namespace` target label to scraped samples. Inspect actual labels in Prometheus and remove/adjust that selector if your setup differs.
- Change all demonstration passwords before use. Kubernetes Secret manifests contain base64/clear text values in Git and are not a production secrets-management system.
