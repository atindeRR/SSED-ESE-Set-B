## Campus Eats – Online Food Ordering System

### Project Overview
Campus Eats is a containerized food ordering application deployed on Kubernetes with application monitoring and alerting.

### Technologies Used
- Frontend: Angular
- Backend: Spring Boot and Java
- Database: MySQL
- Containerization: Docker and Docker Hub
- Container Orchestration: Kubernetes and Minikube
- Ingress Controller: NGINX
- Monitoring: Prometheus
- Visualization: Grafana
- Alerting: Alertmanager
- Package Management: Helm

### Docker Images
- Backend: novus876/food-backend:v1
- Frontend: novus876/food-frontend:v1

### Kubernetes Deployment
The application is deployed in the food-ordering namespace using Deployments, Services, ConfigMaps, Secrets, PersistentVolumeClaims and Ingress.

### Monitoring
Prometheus collects backend application metrics through the Spring Boot Actuator endpoint `/actuator/prometheus` using a ServiceMonitor.

### Grafana Dashboard
The Campus Eats Application Monitoring dashboard contains six panels:

1. Backend Availability
2. Backend CPU Usage
3. JVM Memory Usage
4. HTTP Request Rate
5. P95 Response Latency
6. HTTP 5xx Error Rate

### Alerting Rules
- FoodBackendDown
- FoodHighLatency
- FoodHighErrorRate

Backend failure was simulated by scaling the backend deployment to zero replicas. Prometheus successfully generated a critical alert, which was received by Alertmanager. The backend was subsequently restored.

### Conclusion
The application was successfully containerized, deployed and monitored using DevOps tools. Kubernetes provides application orchestration, while Prometheus, Grafana and Alertmanager provide observability and failure detection.