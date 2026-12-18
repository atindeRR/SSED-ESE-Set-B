# SET B — ESE Question Paper SSED (AI316B)

## Task: Deployment of Fullstack Applications in Kubernetes

| Particular | Details |
|---|---|
| Task | Deployment and Monitoring of an Online Food Ordering System |
| Duration | 3 Hours |
| Maximum Marks | 100 |
| Questions | 2 (50 marks each) |

## General Instructions

1. Attempt both questions. Both questions are based on the **same Online Food Ordering application** supplied in the Set B starter project.
2. Use Minikube, Kind, or any available Kubernetes cluster.
3. Build and push application images to Docker Hub or another accessible container registry.
4. Use standard Kubernetes resources and YAML manifests. Do not use cloud-provider-specific services.
5. Use Ingress where available; otherwise use NodePort or `kubectl port-forward`.
6. Use the supplied Angular frontend, Java Spring Boot backend, and MySQL database as the application baseline.
7. You may modify the supplied source code and configuration to complete the tasks.
8. Submit source code, Dockerfiles, Kubernetes manifests, Prometheus configuration, Grafana dashboard export, screenshots, and a README containing commands and URLs.
9. **Fork the Repository:** Before cloning the starter project, students must fork the official Set A repository into their own GitHub account.
10. **Clone Your Fork:** Clone the forked repository to your local system. Do not directly clone the instructor's original repository.
11. **Work on Your Fork:** Complete all tasks, including Dockerfiles, Kubernetes manifests, Prometheus configuration, Grafana dashboard exports, and documentation, within your forked repository.
12. **Commit and Push:** Commit your changes regularly with meaningful commit messages and push them to your forked GitHub repository.
13. **Create a Pull Request:** Once all tasks are completed, create a Pull Request (PR) from your forked repository to the original instructor repository.
14. **PR Documentation:** Include your name, university roll number, deployment details, application URL, and a summary of completed tasks in the Pull Request description.
15. **Final Submission:** Submit the following on Moodle:
    - GitHub repository URL (forked repository).
    - Pull Request URL.
    - Completed project source code and configuration files.
    - Screenshots and evidence of successful deployment and monitoring.
    - README.md containing setup instructions, application URLs, and verification steps.

**Important:** Submission through a GitHub Pull Request is mandatory. Submissions without a valid Pull Request will be considered incomplete.

---

## Submission Details

- **Student:** Shreya (`shreya.2428cseaiml25@kiet.edu`)
- **Forked Repository:** `https://github.com/Shreya0179/SSED-ESE-Set-B`
- **Pull Request:** `https://github.com/atindeRR/SSED-ESE-Set-B/pull/207`
- **Cluster:** `kind` (`ssed-b`) on WSL Ubuntu
- **Docker Hub Registry:** `shreya0179` (`food-ordering-backend:1.0.0`, `food-ordering-frontend:1.0.0`)

---

# Q1. Containerization and Kubernetes Deployment of the Online Food Ordering System (50 Marks)

## Scenario

A food delivery company wants to deploy an Online Food Ordering System. Customers can browse a sample menu, select food items, and place demo orders.

The supplied starter application contains:

- **Frontend:** Angular application.
- **Backend:** Java Spring Boot REST API.
- **Database:** MySQL configuration and service.
- **API endpoints:** `/api/menu`, `/api/orders`, `/health`, and `/actuator/prometheus`.

Your task is to containerize the application and deploy it on Kubernetes.

### Part A — Docker Containerization (10 Marks)

1. Review the supplied Angular and Spring Boot source code.
2. Create or optimize Dockerfiles for the Angular frontend and Spring Boot backend.
3. Use multi-stage builds to separate build-time and runtime environments.
4. Build and tag both images.
5. Push both images to Docker Hub or another accessible registry.
6. Configure the backend's MySQL connection using environment variables.

### Part B — Kubernetes Deployment (30 Marks)

Create and apply Kubernetes manifests to deploy the application.

1. Create a Namespace named `food-ordering`.
2. Create Deployments for frontend, backend, and MySQL.
3. Create ClusterIP Services for backend and MySQL.
4. Expose the frontend using Ingress or NodePort.
5. Create a ConfigMap for non-sensitive configuration such as database host, database name, and application port.
6. Create a Secret for MySQL credentials.
7. Create a PVC for MySQL data persistence.
8. Configure CPU and memory requests and limits for frontend and backend.
9. Configure liveness and readiness probes for the Spring Boot backend using `/health`.
10. Configure the backend to use Kubernetes Service DNS to connect to MySQL.
11. Verify that the frontend can retrieve the menu and submit a demo order through the backend.

### Verification & Commands

```bash
kubectl apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml -f k8s/02-secret.yaml \
  -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml -f k8s/05-backend.yaml \
  -f k8s/06-frontend.yaml -f k8s/07-ingress.yaml

kubectl get pods -n food-ordering
kubectl get svc -n food-ordering
kubectl get pvc -n food-ordering

# Port-forward for verification
kubectl port-forward -n food-ordering svc/backend 18080:8080
kubectl port-forward -n food-ordering svc/frontend 18081:80