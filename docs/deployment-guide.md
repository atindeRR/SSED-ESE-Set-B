# Deployment Guide — SSED ESE Set B (AI316B)

## Prerequisites
- Docker Desktop with Kubernetes enabled (or Minikube/Kind)
- `kubectl` CLI configured for the target cluster
- Docker Hub account (`vanshikaa34`)

## Step 1: Build and Push Container Images
```powershell
docker build -t vanshikaa34/food-ordering-frontend:v1 ./frontend
docker build -t vanshikaa34/food-ordering-backend:v1 ./backend
docker push vanshikaa34/food-ordering-frontend:v1
docker push vanshikaa34/food-ordering-backend:v1
```

## Step 2: Deploy Namespace, ConfigMap, Secret, and MySQL
```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl create secret generic mysql-secret -n food-ordering `
  --from-literal=MYSQL_DATABASE=food `
  --from-literal=MYSQL_USER=food `
  --from-literal=MYSQL_PASSWORD='<secure-password>' `
  --from-literal=MYSQL_ROOT_PASSWORD='<secure-root-password>'
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml
```

## Step 3: Deploy Backend and Frontend
```powershell
kubectl apply -f k8s/05-backend.yaml
kubectl apply -f k8s/06-frontend.yaml
```

## Step 4: Verify Deployment
```powershell
kubectl get all -n food-ordering
kubectl get pvc -n food-ordering
kubectl port-forward -n food-ordering svc/frontend 8081:80
```
Open `http://localhost:8081` to access the Campus Eats application.
