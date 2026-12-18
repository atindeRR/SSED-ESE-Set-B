# Campus Eats — Online Food Ordering System

## AI316B — Software System Engineering and DevOps
### End Semester Examination — Set B

| Student Details | Information |
|---|---|
| Name |Prathvi Raj Chauhan |
| University Roll Number | 202401100400145|
| Course Code | AI316B |
| Question Set | B |
| Maximum Marks | 100 |

## 1. Project Overview

Campus Eats is a full-stack online food ordering application
that allows users to browse a food menu and place demo orders.

The application is containerized using Docker, deployed on
Kubernetes using Minikube, and monitored using Prometheus
and Grafana.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Frontend | Angular 18 |
| Backend | Spring Boot 3.3.5 |
| Java | Java 17 |
| Database | MySQL 8.0 |
| Web Server | Nginx |
| Containerization | Docker |
| Container Registry | Docker Hub |
| Orchestration | Kubernetes |
| Local Cluster | Minikube |
| Metrics Collection | Prometheus |
| Visualization | Grafana |
| Application Metrics | Spring Boot Actuator and Micrometer |
| Environment | Windows with WSL2 Ubuntu |

## 3. System Architecture

```text
                  User Browser
                       |
                       v
              Angular + Nginx
                NodePort Service
                       |
                       v
              Spring Boot Backend
                ClusterIP Service
                  /          \
                 v            v
              MySQL       Actuator Metrics
                |              |
                v              v
          Persistent       Prometheus
            Volume             |
                               v
                            Grafana
                               |
                               v
                         Alert Rules
```

## 4. Project Structure

```text
SSED-ESE-Set-B/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/
├── k8s/
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-database-pvc.yaml
│   ├── 04-database.yaml
│   ├── 05-backend.yaml
│   ├── 06-frontend.yaml
│   ├── 07-ingress.yaml
│   ├── 08-prometheus.yaml
│   └── 09-grafana.yaml
├── prometheus/
│   ├── prometheus.yml
│   └── queries.md
├── grafana/
│   ├── dashboard.json
│   ├── dashboard-export.json
│   ├── dashboard-provider.yaml
│   └── alerts.yaml
├── screenshots/
├── QUESTION-PAPER.md
└── README.md
```

# Q1 — Containerization and Kubernetes Deployment

## 5. Prerequisites

- Docker Desktop
- WSL2 Ubuntu
- Git
- Minikube
- kubectl
- Docker Hub account for publishing images
- curl
- OpenSSL
- Apache Bench

## 6. Clone Repository

```bash
git clone https://github.com/Prathvi-Raj-Chauhan/SSED-ESE-Set-B.git
cd SSED-ESE-Set-B
```

## 7. Docker Containerization

Both applications use multi-stage Docker builds.

The Angular frontend is compiled using Node.js and served
through Nginx.

The Spring Boot backend is compiled using Maven and executed
using Java 17 JRE.

### Build Images

```bash
docker build -t prc2503/food-backend:1.0.0 ./backend

docker build -t prc2503/food-frontend:1.0.0 ./frontend
```

### Push Images

The following commands require write access to the specified
Docker Hub repositories.

```bash
docker login

docker push prc2503/food-backend:1.0.0

docker push prc2503/food-frontend:1.0.0
```

### Docker Hub Repositories

| Application | Image |
|---|---|
| Frontend | [prc2503/food-frontend:1.0.0](https://hub.docker.com/r/prc2503/food-frontend) |
| Backend | [prc2503/food-backend:1.0.0](https://hub.docker.com/r/prc2503/food-backend) |

## 8. Start Kubernetes Cluster

```bash
minikube start --driver=docker

kubectl get nodes
```

Load application images into Minikube.

```bash
minikube image load prc2503/food-backend:1.0.0

minikube image load prc2503/food-frontend:1.0.0
```

## 9. Kubernetes Resources

| Resource | Purpose |
|---|---|
| Namespace | Isolates application resources |
| Deployment | Manages application Pods |
| ConfigMap | Stores non-sensitive configuration |
| Secret | Stores database credentials |
| PersistentVolumeClaim | Provides persistent database storage |
| ClusterIP | Enables internal service communication |
| NodePort | Exposes the frontend |
| Ingress | Defines optional hostname-based routing |

## 10. Deploy Application

### Namespace and ConfigMap

```bash
kubectl apply -f k8s/00-namespace.yaml

kubectl apply -f k8s/01-configmap.yaml
```

### Database Secret

Database passwords are generated at deployment time.
The repository contains a Secret template with placeholders.

```bash
if ! kubectl get secret food-secret -n food-ordering >/dev/null 2>&1; then
  sed \
    -e "s/__ROOT_PASSWORD__/$(openssl rand -hex 16)/g" \
    -e "s/__DB_PASSWORD__/$(openssl rand -hex 16)/g" \
    k8s/02-secret.yaml | kubectl create -f -
fi
```

Apply the manifests individually to preserve the generated
database credentials.

### MySQL Deployment

```bash
kubectl apply -f k8s/03-database-pvc.yaml

kubectl apply -f k8s/04-database.yaml

kubectl rollout status deployment/mysql \
  -n food-ordering --timeout=300s
```

### Backend Deployment

```bash
kubectl apply -f k8s/05-backend.yaml

kubectl rollout status deployment/backend \
  -n food-ordering --timeout=300s
```

### Frontend Deployment

```bash
kubectl apply -f k8s/06-frontend.yaml

kubectl apply -f k8s/07-ingress.yaml

kubectl rollout status deployment/frontend \
  -n food-ordering --timeout=300s
```

## 11. Resource Configuration

| Component | Replicas | CPU Request | CPU Limit | Memory Request | Memory Limit |
|---|---:|---:|---:|---:|---:|
| Frontend | 2 | 50m | 250m | 64Mi | 128Mi |
| Backend | 1 | 200m | 1000m | 256Mi | 768Mi |
| MySQL | 1 | 100m | 1000m | 256Mi | 768Mi |

The backend uses startup, readiness and liveness probes
through the `/health` endpoint.

MySQL uses a 1Gi PersistentVolumeClaim.

The Spring Boot datasource connects to MySQL using the
Kubernetes Service DNS name `mysql`.

The supplied demo order controller returns an order
confirmation without writing order records to MySQL.
Database persistence is configured separately through
the MySQL PVC.

## 12. Verify Kubernetes Deployment

```bash
kubectl get pods -n food-ordering

kubectl get deployments -n food-ordering

kubectl get services -n food-ordering

kubectl get pvc -n food-ordering

kubectl get configmaps -n food-ordering

kubectl get secrets -n food-ordering

kubectl get ingress -n food-ordering
```

## 13. Access Application

Run the following command in a dedicated terminal.

```bash
kubectl port-forward svc/frontend 8095:80 -n food-ordering
```

Application URL: http://localhost:8095

NodePort: 30081

The frontend is accessed using port forwarding on the
local WSL2 environment. The optional Ingress requires
an Ingress controller and hostname configuration.

## 14. API Verification

### Health Check

```bash
curl http://localhost:8095/health
```

Expected response:

```json
{"status":"ok"}
```

### Retrieve Menu

```bash
curl http://localhost:8095/api/menu
```

### Place Demo Order

```bash
curl -X POST http://localhost:8095/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
```

A successful response contains a generated order ID
and an order confirmation message.

# Q2 — Performance Monitoring and Alerting

## 15. Spring Boot Metrics

Spring Boot Actuator and Micrometer expose Prometheus
metrics through `/actuator/prometheus`.

HTTP request duration histogram collection is enabled
through the Kubernetes ConfigMap.

```bash
kubectl port-forward svc/backend 8096:8080 -n food-ordering
```

Metrics URL: http://localhost:8096/actuator/prometheus

```bash
curl -s http://localhost:8096/actuator/prometheus \
  | grep http_server_requests_seconds
```

## 16. Prometheus Deployment

Create the Prometheus configuration.

```bash
kubectl create configmap prometheus-config \
  --from-file=prometheus.yml=prometheus/prometheus.yml \
  -n food-ordering \
  --dry-run=client -o yaml | kubectl apply -f -
```

Deploy Prometheus.

```bash
kubectl apply -f k8s/08-prometheus.yaml

kubectl rollout status deployment/prometheus -n food-ordering
```

Expose Prometheus in a separate terminal.

```bash
kubectl port-forward svc/prometheus 9095:9090 -n food-ordering
```

Prometheus URL: http://localhost:9095

Target verification: http://localhost:9095/targets

### Scrape Configuration

| Property | Value |
|---|---|
| Job | food-backend |
| Scrape Interval | 5 seconds |
| Evaluation Interval | 5 seconds |
| Target | backend.food-ordering.svc.cluster.local:8080 |
| Metrics Path | /actuator/prometheus |

Prometheus uses temporary storage for this local
demonstration. Historical metrics are lost if its Pod
is recreated.

## 17. PromQL Queries

### Query 1 — HTTP Request Rate

```promql
sum(rate(http_server_requests_seconds_count[5m]))
```

Measures the average number of HTTP requests per second
over a five-minute window.

### Query 2 — P95 HTTP Response Latency

```promql
histogram_quantile(
  0.95,
  sum by (le) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

Estimates the response time within which 95% of HTTP
requests are completed.

### Query 3 — HTTP 5xx Error Rate

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
```

Measures the average number of server-side HTTP errors
per second over five minutes.

### Additional Query — Backend Availability

```promql
up{job="food-backend"}
```

Returns 1 for a successful metrics scrape and 0 for
an unsuccessful scrape.

This measures endpoint availability. Individual Pod
readiness metrics require kube-state-metrics, which
was not deployed in this environment.

## 18. Grafana Deployment

Create the dashboard and alert ConfigMaps.

```bash
kubectl create configmap grafana-dashboard \
  --from-file=dashboard.json=grafana/dashboard.json \
  -n food-ordering \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-provider \
  --from-file=dashboard.yaml=grafana/dashboard-provider.yaml \
  -n food-ordering \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create configmap grafana-alerts \
  --from-file=alerts.yaml=grafana/alerts.yaml \
  -n food-ordering \
  --dry-run=client -o yaml | kubectl apply -f -
```

Deploy Grafana.

```bash
kubectl apply -f k8s/09-grafana.yaml

kubectl rollout status deployment/grafana -n food-ordering
```

Expose Grafana in a separate terminal.

```bash
kubectl port-forward svc/grafana 3005:3000 -n food-ordering
```

Grafana URL: http://localhost:3005

Initial login for a fresh installation:

- Username: admin
- Password: admin

Change the initial password after signing in.

Prometheus is automatically provisioned as a data source
using the internal URL `http://prometheus:9090`.

## 19. Grafana Dashboard

Dashboard Name: Food Ordering Application Performance

Dashboard URL: http://localhost:3005/d/food-performance

| Panel | Visualization | Purpose |
|---|---|---|
| HTTP Request Rate | Time Series | Monitor API traffic |
| P95 HTTP Response Latency | Time Series | Identify slow responses |
| HTTP 5xx Error Rate | Time Series | Detect server errors |
| Backend Availability | Stat | Monitor backend accessibility |

Dashboard configuration and export are stored in the
`grafana` directory.

## 20. Traffic Generation

Install Apache Bench.

```bash
sudo apt install -y apache2-utils
```

Generate HTTP requests while the backend port-forward
is running.

```bash
ab -n 2000 -c 10 http://localhost:8096/api/menu
```

Observe the request rate and latency changes in Grafana.

## 21. Grafana Alert Configuration

| Property | Configuration |
|---|---|
| Alert Name | Food Ordering High P95 Latency |
| Metric | P95 HTTP response latency |
| Threshold | Greater than 1 second |
| Pending Duration | 2 consecutive minutes |
| Evaluation Interval | 10 seconds |
| Severity | Critical |
| Minimum Traffic | 10 requests in 5 minutes |

The alert evaluates HTTP latency using the histogram
quantile function.

A minimum traffic condition prevents latency alerts
during periods with insufficient request samples.

The rule configuration is available in `grafana/alerts.yaml`.

## 22. Alert Demonstration

A controlled simulation was performed using the following
PromQL expression.

```promql
vector(1.5)
```

This simulated a response latency of 1.5 seconds while
retaining the original threshold and pending duration.

The expected alert lifecycle is:

1. Normal
2. Pending
3. Alerting
4. Normal after restoration

The simulation validates the alert evaluation mechanism.
It does not represent measured application latency.

The original P95 latency query was restored after testing.

## 23. Application URLs

| Service | URL |
|---|---|
| Campus Eats | http://localhost:8095 |
| Health | http://localhost:8095/health |
| Menu API | http://localhost:8095/api/menu |
| Orders API | http://localhost:8095/api/orders |
| Actuator Metrics | http://localhost:8096/actuator/prometheus |
| Prometheus | http://localhost:9095 |
| Prometheus Targets | http://localhost:9095/targets |
| Grafana | http://localhost:3005 |
| Grafana Alerts | http://localhost:3005/alerting/list |

These URLs require the corresponding local Kubernetes
port-forward commands to be running.

## 24. Screenshots and Evidence

Deployment and monitoring evidence is available in
the [screenshots](./screenshots/) directory.

- Docker image builds and registry publishing
- Kubernetes Pods, Deployments and Services
- PersistentVolumeClaim status
- Campus Eats application
- Demo order confirmation
- Spring Boot Actuator metrics
- Prometheus target status
- PromQL query results
- Grafana dashboard
- Grafana alert configuration
- Controlled alert demonstration

## 25. Conclusion

The Campus Eats application was containerized using
multi-stage Docker builds and deployed on a local
Kubernetes cluster.

The deployment includes internal service discovery,
resource management, database storage, application
health probes and external frontend access.

Prometheus collects application metrics, while Grafana
provides visualization and latency alerting for
performance monitoring and incident detection.