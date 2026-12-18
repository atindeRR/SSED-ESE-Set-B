# Food Ordering Application — Docker, Kubernetes & Monitoring

A containerized food-ordering application deployed on Kubernetes using Docker, Angular, Spring Boot, MySQL, Prometheus, and Grafana.

## 1. Technology Stack

| Component | Technology |
|---|---|
| Frontend | Angular |
| Backend | Java 17, Spring Boot |
| Database deployment | MySQL 8.4 |
| Containerization | Docker |
| Orchestration | Kubernetes, Minikube |
| Metrics | Spring Boot Actuator, Micrometer |
| Monitoring | Prometheus |
| Dashboard and Alerting | Grafana |
| Source Control | Git and GitHub |

## 2. Docker Images

The application images are published on Docker Hub:

- Backend: `rajatsh1788/food-backend:v2`
- Frontend: `rajatsh1788/food-frontend:v1`

Both application components use multi-stage Dockerfiles to separate build and runtime environments.

## 3. Kubernetes Architecture

All application resources are deployed in the `food-ordering` namespace.

| Resource | Name | Purpose |
|---|---|---|
| Deployment | backend | Spring Boot API |
| Deployment | frontend | Angular frontend |
| Deployment | mysql | MySQL database |
| Deployment | prometheus | Metrics collection |
| Deployment | grafana | Monitoring dashboard |
| Service | backend | Backend ClusterIP |
| Service | frontend | Frontend ClusterIP |
| Service | mysql | MySQL ClusterIP |
| Service | prometheus | Prometheus ClusterIP |
| Service | grafana | Grafana ClusterIP |
| PVC | mysql-pvc | Persistent database storage |
| ConfigMap | food-config | Application configuration |
| Secret | food-secret | Database credentials |
| Ingress | food-ingress | HTTP routing |

The backend uses Kubernetes service DNS to communicate with MySQL. The frontend uses Nginx reverse proxy configuration to route API requests to the backend service.

### Resource Management

CPU and memory requests and limits are configured for application and monitoring workloads.

The backend also uses Kubernetes readiness and liveness probes through Spring Boot Actuator endpoints.

## 4. Run the Project

### Prerequisites

- Docker Desktop
- kubectl
- Minikube
- Git

### Start Kubernetes

```powershell
minikube start --driver=docker --cpus=2 --memory=2048
minikube addons enable ingress
kubectl create namespace food-ordering
```

### Deploy the application

Apply the Kubernetes manifests:

```powershell
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

### Deploy monitoring

```powershell
kubectl apply -f prometheus/
```

Check the deployed resources:

```powershell
kubectl get pods -n food-ordering
kubectl get services -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
```

## 5. Access the Application

For local access with the Minikube Docker driver, forward the Ingress controller port:

```powershell
kubectl port-forward -n ingress-nginx svc/ingress-nginx-controller 8082:80
```

Open:

`http://localhost:8082`

The menu API can be tested at:

`http://localhost:8082/api/menu`

Demo order endpoint:

`POST http://localhost:8082/api/orders`

Example request:

```json
{
  "items": [
    {
      "id": 1,
      "name": "Margherita Pizza",
      "price": 249
    }
  ]
}
```

The application returns a demo order confirmation.

## 6. Prometheus Monitoring

Prometheus collects Spring Boot application metrics from:

`http://backend:8080/actuator/prometheus`

The scrape configuration is maintained in `prometheus/prometheus.yml`.

Access Prometheus locally:

```powershell
kubectl port-forward svc/prometheus 9091:9090 -n food-ordering
```

Open `http://localhost:9091`.

### PromQL Queries

**Request Rate**

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

**95th Percentile Response Latency**

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

**HTTP 5xx Error Rate**

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)
```

Histogram buckets are enabled for HTTP server request metrics to support percentile calculations.

## 7. Grafana Dashboard and Alerting

Access Grafana locally:

```powershell
kubectl port-forward svc/grafana 3000:3000 -n food-ordering
```

Open `http://localhost:3000`.

Configure the Prometheus data source using the internal Kubernetes URL:

`http://prometheus:9090`

The dashboard is named:

**Food Ordering Application Performance**

It includes:

1. Request Rate
2. P95 Response Latency
3. HTTP 5xx Error Rate

The exported dashboard configuration is available in:

`grafana-dashboard.json`

### Alerting

A Grafana alert rule named **High P95 Latency** monitors the 95th percentile HTTP response latency.

The intended alert condition is:

- P95 latency greater than 1 second.
- Condition sustained for 2 minutes.
- Minimum traffic condition greater than 0.1 requests per second.

Kubernetes pod readiness monitoring through kube-state-metrics is not included in this deployment.

## 8. Configuration and Security

Application configuration is stored in a Kubernetes ConfigMap, while database credentials are supplied through a Kubernetes Secret.

The credentials in the supplied Secret manifest are demonstration credentials only. Replace them before using this deployment outside a local exam environment. Kubernetes Secrets are not automatically encrypted merely because they are stored as Secret resources.

Do not commit real credentials, API keys, or `.env` files.

## 9. Implementation Notes

- The MySQL Deployment and PersistentVolumeClaim are configured and deployed.
- The backend currently uses in-memory demo menu and order data. Database-backed order persistence is not implemented.
- The frontend-to-backend API flow was tested through the Ingress controller.
- Prometheus successfully scrapes backend metrics.
- Grafana is configured with Prometheus as its data source.
- The dashboard JSON is exported for submission.

## 10. Repository Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── Dockerfile
│   └── src/
├── frontend/
│   ├── Dockerfile
│   └── src/
├── k8s/
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   └── 07-ingress.yaml
├── prometheus/
│   ├── prometheus.yml
│   ├── deployment.yaml
│   ├── service.yaml
│   ├── grafana-deployment.yaml
│   └── grafana-service.yaml
├── grafana-dashboard.json
├── .gitignore
└── README.md
```

## 11. Author

**Rajat Sharma**

Repository: [SSED-ESE-Set-B](https://github.com/rajatsh1788/SSED-ESE-Set-B)
