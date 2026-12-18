# Deployment & Verification Guide (Set B — Online Food Ordering System)

## Architecture Overview

- **Frontend (`frontend/`)**: Angular 18 standalone SPA served by Nginx on port `80`. Proxies `/api/*` and `/actuator/*` to `http://backend:8080`.
- **Backend (`backend/`)**: Java 17 Spring Boot `3.3.5` REST API on port `8080`. Exposes `/api/menu`, `/api/orders`, `/api/health`, `/health`, and `/actuator/prometheus`. Connects to MySQL via `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.
- **Database (`k8s/04-database.yaml`)**: MySQL `8.4` backed by a `1Gi` `PersistentVolumeClaim` (`mysql-pvc`) and exposed internally via ClusterIP service `mysql.food-ordering.svc.cluster.local:3306`.
- **Monitoring (`prometheus/`, `monitoring/`)**: Prometheus scrapes `backend.food-ordering.svc.cluster.local:8080/actuator/prometheus`; Grafana auto-provisions the Prometheus datasource, `Food Ordering Application Performance` dashboard, and `High P95 HTTP Response Latency` alert rule.

## Q1 — Build, Tag, Push & Deploy

### 1. Build and Tag Docker Images

```powershell
docker build -t niviaa/food-ordering-backend:1.0.0 ./backend
docker build -t niviaa/food-ordering-frontend:1.0.0 ./frontend
```

Push to Docker Hub:

```powershell
docker login
docker push niviaa/food-ordering-backend:1.0.0
docker push niviaa/food-ordering-frontend:1.0.0
```

### 2. Deploy to Kubernetes

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
kubectl apply -f k8s/07-ingress.yaml
```

### 3. Verify Q1 Deployment

```powershell
kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering
kubectl get ingress -n food-ordering
```

Access the application:
- NodePort: `http://localhost:30080` (on clusters that expose NodePorts directly on localhost)
- Port-forward (required for Docker Desktop kind clusters): `kubectl port-forward -n food-ordering svc/frontend 8081:80` -> `http://localhost:8081`

Test API endpoints through the frontend proxy:

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/menu"
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/api/orders" -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Invoke-RestMethod -Uri "http://localhost:8081/actuator/prometheus" | Select-String "http_server_requests"
```

## Q2 — Monitoring, Dashboarding & Alerting

See [monitoring/README.md](monitoring/README.md) for Kubernetes ConfigMap creation, Prometheus/Grafana deployment, PromQL query explanations, and the controlled latency alert test.

## Local Docker Compose Verification (Optional)

```powershell
docker compose up --build -d
```

- Frontend: `http://localhost:8081`
- Backend Health: `http://localhost:8080/health`
- Backend Prometheus Metrics: `http://localhost:8080/actuator/prometheus`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (`admin` / `admin`)
