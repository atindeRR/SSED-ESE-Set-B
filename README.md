# Student Implementation and Deployment

## Student Details

- Name: Prashant Tiwari
- University Roll Number: 202401100400142
- Examination: SSED ESE Set B
- GitHub: prashanttiwari08
- Docker Hub: prashanttiwari08

## Repository Links

- Repository: https://github.com/prashanttiwari08/SSED-ESE-Set-B
- Pull Request: https://github.com/atindeRR/SSED-ESE-Set-B/pull/95

## Docker Images

- Backend: prashanttiwari08/food-backend:1.0.0
- Frontend: prashanttiwari08/food-frontend:1.0.0

Docker Hub Links:

- https://hub.docker.com/r/prashanttiwari08/food-backend
- https://hub.docker.com/r/prashanttiwari08/food-frontend

## Kubernetes Deployment

The application uses Angular, Spring Boot and MySQL.

Namespace: food-ordering

The deployment includes:

- Frontend, Backend and MySQL Deployments
- ClusterIP and NodePort Services
- ConfigMap and Secret
- Persistent Volume Claim
- CPU and memory requests and limits
- Backend liveness and readiness probes

### Deployment Commands

    minikube start --driver=docker
    kubectl apply -f k8s/00-namespace.yaml
    kubectl apply -f k8s/
    kubectl get pods,svc,pvc -n food-ordering

## Prometheus and Grafana Setup

    kubectl apply -f prometheus/configmap.yaml
    kubectl apply -f prometheus/deployment.yaml
    kubectl apply -f grafana/deployment.yaml

## Port Forwarding

Run these commands in separate terminals:

    kubectl port-forward -n food-ordering svc/frontend 8087:80
    kubectl port-forward -n food-ordering svc/prometheus 9091:9090
    kubectl port-forward -n food-ordering svc/grafana 3100:3000

## Application URLs

- Application: http://localhost:8087
- Prometheus: http://localhost:9091
- Grafana: http://localhost:3100
- Metrics: http://localhost:8087/actuator/prometheus

These URLs require active local port forwarding.

## PromQL Queries

### HTTP Request Rate

    sum(rate(http_server_requests_seconds_count[5m]))

Measures HTTP requests per second.

### P95 Response Latency

    histogram_quantile(0.95,sum by (le)(rate(http_server_requests_seconds_bucket[5m])))

Estimates the 95th percentile response latency in seconds.

### HTTP 5xx Error Rate

    sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)

Measures server errors per second.

### Backend Availability

    up{job="food-ordering-spring"}

Measures Prometheus scrape availability.
This is not equivalent to Kubernetes pod readiness.

## Grafana Dashboard

Dashboard Name: Food Ordering Application Performance

Prometheus Data Source: http://prometheus:9090

Dashboard Panels:

1. HTTP Request Rate
2. P95 Response Latency
3. HTTP 5xx Error Rate
4. Backend Availability

Dashboard Export: grafana/dashboard.json

Import the dashboard and select the configured Prometheus data source.

## Alert Configuration

- Alert Name: High P95 Latency Alert
- Threshold: Above 1 second
- Pending Period: 2 minutes
- Evaluation Interval: 30 seconds
- Minimum Traffic: Above 0.1 requests per second
- No Data State: Normal

Alert Query:

    histogram_quantile(0.95,sum by (le)(rate(http_server_requests_seconds_bucket[5m]))) and on() (sum(rate(http_server_requests_seconds_count[5m])) > 0.1)

Simulated Alert Test:

    vector(1.5)

The simulated metric is used only to demonstrate alert firing and does not represent actual application latency.

## Verification Steps

1. Verify that all application pods are Running and Ready.
2. Verify that the MySQL PVC is Bound.
3. Open the frontend and retrieve the menu.
4. Place a demo food order.
5. Verify the Prometheus backend target is UP.
6. Execute all required PromQL queries.
7. Verify all four Grafana dashboard panels.
8. Verify the alert configuration and evaluation status.

## Limitations

- Deployment uses a local Minikube cluster.
- NodePort is used instead of Ingress.
- Backend availability represents scrape status.
- Database credentials are for demonstration purposes only.
- Grafana alert rules are configured through the Grafana UI.

## Conclusion

The project implements containerization, Kubernetes deployment,
persistent storage, application monitoring, Grafana visualization
and latency alerting for the Online Food Ordering System.