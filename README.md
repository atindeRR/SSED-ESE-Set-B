# Campus Eats — Set B ESE Implementation

This repository implements Set B for SSED (AI316B): containerize and deploy the supplied Angular frontend and Spring Boot backend with MySQL on Kubernetes, then scrape backend Actuator/Micrometer metrics with Prometheus and visualize them in Grafana.

## Repository layout

- `backend/` — Spring Boot API and multi-stage Dockerfile
- `frontend/` — Angular 18 application and Nginx/Docker configuration
- `k8s/` — namespace and application resources
- `prometheus/prometheus.yml` — backend scrape configuration
- `grafana/dashboard.json` — dashboard definition
- `grafana/alerting/food-ordering-latency.yml` — Grafana alert provisioning
- `submission-evidence/` — screenshots and evidence placeholders

## Container images

The repository manifests reference:

- `akarshi27/food-ordering-backend:1.1`
- `akarshi27/food-ordering-frontend:1.0`

These Docker Hub references are implementation configuration, not evidence that the images were built or published from this environment. Publishing must be verified in Docker Hub before it is reported as complete.

```bash
docker login
docker build -t akarshi27/food-ordering-backend:1.1 ./backend
docker build -t akarshi27/food-ordering-frontend:1.0 ./frontend
docker push akarshi27/food-ordering-backend:1.1
docker push akarshi27/food-ordering-frontend:1.0
```

The backend Dockerfile uses Maven and JRE stages. The frontend Dockerfile uses Node build and Nginx runtime stages.

## Kubernetes deployment

Apply resources from the repository root:

```bash
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/08-prometheus.yaml
```

Useful checks:

```bash
kubectl get pods,svc,pvc -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/frontend -n food-ordering
kubectl rollout status deployment/mysql -n food-ordering
```

The frontend Service is NodePort `30081`. For local access:

```bash
kubectl port-forward -n food-ordering svc/frontend 8081:80
```

Then open `http://localhost:8081`.

## Application and monitoring

Backend/Actuator endpoints:

```bash
curl http://localhost:8081/api/menu
curl -X POST http://localhost:8081/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
curl http://localhost:8081/health
curl http://localhost:8081/actuator/prometheus
```

The in-cluster Prometheus scrape target is `backend.food-ordering.svc.cluster.local:8080` and the metrics path is `/actuator/prometheus`. The Kubernetes static scrape labels include `namespace="food-ordering"`.

Three working PromQL expressions are:

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

```promql
histogram_quantile(0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket{namespace="food-ordering"}[5m])
  )
)
```

```promql
sum(rate(http_server_requests_seconds_count{namespace="food-ordering",status=~"5.."}[5m]))
```

The p95 expression requires an exported `http_server_requests_seconds_bucket` histogram. Histogram export is enabled with `management.metrics.distribution.percentiles-histogram[http.server.requests]=true`. The 5xx expression can validly return no series or zero if no 5xx requests have been observed.

## Verified environment observations

At the time of final repository inspection:

- namespace `food-ordering` was active;
- backend, frontend, MySQL and in-cluster Prometheus pods were `Running/Ready`;
- MySQL PVC `mysql-pvc` was `Bound`;
- frontend and backend Services and the frontend NodePort `30081` were present;
- the Campus Eats menu and demo-order confirmation were reachable through the forwarded frontend;
- the in-cluster Prometheus target `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus` was UP.

These observations must be timestamped/screenshotted again for final submission if the cluster state changes.

## Known limitations

- Demo order creation is in memory. Spring Data/JDBC configuration is present, but the supplied menu/order endpoints do not implement MySQL-backed order persistence. Do not claim order persistence.
- Kubernetes pod readiness monitoring is not implemented by this repository by default; it requires kube-state-metrics and appropriate Prometheus discovery/configuration.
- No successful 5xx observation has been verified, and no alert-firing state has been verified. Absence of evidence is not evidence of absence.
- Grafana is not deployed by the repository's `k8s/` resources. Dashboard and alert files require an external/provisioned Grafana instance.
- Docker Hub publishing/public availability was not verifiable without credentials and has not been falsely claimed.
- Secret manifests contain demonstration credentials and are unsuitable for production secret management.

## Submission links

- Fork: https://github.com/Akarshi27/SSED-ESE-Set-B
- PR: https://github.com/atindeRR/SSED-ESE-Set-B/pull/185

