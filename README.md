# Food Ordering System — Kubernetes and Monitoring

This repository deploys a small Angular/Spring Boot food-ordering application with MySQL, Prometheus, and Grafana. The UI loads `GET /api/menu` and submits demo orders to `POST /api/orders`; Spring Boot also exposes `/health` and `/actuator/prometheus`.

## Contents

- `frontend/` — Angular UI, production Nginx image, and same-origin API proxy.
- `backend/` — Spring Boot REST API with Actuator and Micrometer Prometheus metrics.
- `k8s/` — application namespace, configuration, database PVC, workloads, services, Ingress, and ServiceMonitor.
- `prometheus/` — configuration for Compose and standalone in-cluster Prometheus.
- `grafana/` — provisioned data source, dashboard export, and latency alert rule.
- `docker-compose.yml` — one-command local application and monitoring stack.

## Prerequisites

- Docker with Docker Compose v2 for the local stack.
- Kubernetes 1.19+ and `kubectl` for the cluster deployment.
- An Ingress controller only if using `food-ordering.local`.
- Docker Hub (or another registry) credentials when publishing the two application images.

## Run locally

Copy the password template and replace both passwords before starting:

```powershell
Copy-Item .env.example .env
docker compose up --build -d
```

Open the application at `http://localhost:8080`, Prometheus at `http://localhost:9090`, and Grafana at `http://localhost:3000` (`admin` / `admin`). Grafana automatically provisions the **Food Ordering Application Performance** dashboard and the alert rule.

Stop the stack without deleting database or Grafana data:

```powershell
docker compose down
```

## Build and publish images

The manifests currently refer to `kartikey777/food-api:v1` and `kartikey777/food-ui:v1`. Replace `kartikey777` below (and in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml`) with the registry namespace that you can push to.

```powershell
docker build -t <registry>/food-api:v1 ./backend
docker build -t <registry>/food-ui:v1 ./frontend
docker push <registry>/food-api:v1
docker push <registry>/food-ui:v1
```

Both Dockerfiles are multi-stage builds. The backend image compiles the Maven project in the build stage and runs as an unprivileged user in the JRE stage.

## Deploy to Kubernetes

1. Change the two demo passwords in `k8s/02-secret.yaml` before applying to any shared environment. For a real environment, create the Secret through your CI/CD system instead of committing credentials.
2. Ensure the image names in `k8s/05-backend.yaml` and `k8s/06-frontend.yaml` point to images you published.
3. Apply the application manifests. The ServiceMonitor is applied separately after Prometheus is installed because its CRD is not present in a plain Kubernetes cluster:

```powershell
kubectl apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml -f k8s/02-secret.yaml -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml -f k8s/05-backend.yaml -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml
kubectl rollout status deployment/mysql -n food-ordering
kubectl rollout status deployment/backend -n food-ordering
kubectl rollout status deployment/food-frontend -n food-ordering
kubectl get pods,svc,pvc,ingress -n food-ordering
```

The backend reaches MySQL with Kubernetes Service DNS (`mysql:3306`). MySQL data is held in the `mysql-pvc` PersistentVolumeClaim; it binds automatically when the cluster has a default StorageClass.

### Access the UI

The frontend Service is a NodePort on `30080`, so it works even without an Ingress controller:

```powershell
minikube service frontend -n food-ordering --url
# Or: kubectl port-forward -n food-ordering service/frontend 8080:80
```

When NGINX Ingress is installed, add this hosts entry and browse to `http://food-ordering.local`:

```text
<ingress-controller-address> food-ordering.local
```

`k8s/07-ingress.yaml` uses the `nginx` IngressClass. Change `spec.ingressClassName` if your controller uses a different class.

### Verify the application

```powershell
kubectl port-forward -n food-ordering service/backend 8081:8080
curl http://localhost:8081/health
curl http://localhost:8081/api/menu
curl -Method Post http://localhost:8081/api/orders -ContentType application/json -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

Expected results: `/health` returns `{"status":"ok"}`, the menu returns three demo items, and the order response includes a `FOOD-...` order ID.

## Monitoring

Spring Boot exposes `health`, `info`, and `prometheus` Actuator endpoints. Histogram buckets are enabled for HTTP server requests so the p95 query is available.

### Option A: kube-prometheus-stack (recommended)

Install the stack, then apply the ServiceMonitor:

```powershell
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo update
helm upgrade --install monitoring prometheus-community/kube-prometheus-stack --namespace monitoring --create-namespace
kubectl apply -f k8s/08-servicemonitor.yaml
kubectl get servicemonitor -n monitoring
```

The ServiceMonitor selects the labelled `backend` Service in `food-ordering` and scrapes `/actuator/prometheus` every 15 seconds. Its `release: monitoring` label matches the Helm release above; change that label if using another release name.

Port-forward the installed services to inspect targets and Grafana:

```powershell
kubectl port-forward -n monitoring service/monitoring-kube-prometheus-prometheus 9090:9090
kubectl port-forward -n monitoring service/monitoring-grafana 3000:80
```

In Prometheus, **Status → Targets** should show `food-ordering-spring` as `UP`. Import `grafana/dashboards/food-ordering-performance.json` in Grafana and create a Prometheus data source pointing to the in-cluster Prometheus service. Provision `grafana/provisioning/alerting/food-ordering-latency.yaml` through Grafana's alerting provisioning directory, or reproduce that rule in the Grafana UI.

### Option B: standalone Prometheus

For a Prometheus pod running in the `monitoring` namespace, use `prometheus/kubernetes-prometheus.yml`; it resolves `backend.food-ordering.svc.cluster.local:8080`. The Compose configuration instead uses `prometheus/prometheus.yml`, where the Docker service is simply named `backend`.

### Dashboard panels and PromQL

| Panel | PromQL |
|---|---|
| HTTP request rate | `sum(rate(http_server_requests_seconds_count[5m]))` |
| HTTP p95 latency | `histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))` |
| HTTP 5xx rate | `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))` |
| Available backend replicas | `max(kube_deployment_status_replicas_available{namespace="food-ordering",deployment="backend"})` |

The fourth panel needs `kube-state-metrics`, which kube-prometheus-stack installs. If it is unavailable, the panel will show no data while the application metric panels continue to work.

`grafana/provisioning/alerting/food-ordering-latency.yaml` defines **Food Ordering API p95 latency is high**. Grafana evaluates it every 30 seconds and fires after p95 latency exceeds one second for two minutes. The query requires more than `0.1` requests/second, and no-data is treated as OK, preventing an alert when the API is idle.

## Submission evidence checklist

Capture actual results from your own cluster rather than committing fabricated output:

```powershell
kubectl get pods,svc,pvc,ingress -n food-ordering
kubectl get servicemonitor -n monitoring
kubectl get endpoints backend -n food-ordering
```

Include screenshots of the running Pods/PVC, the frontend menu and successful demo order, the Prometheus target, all four dashboard panels, and the configured alert rule/evaluation state. Record your published image links, application URL, name, roll number, and pull-request URL in the PR description.
