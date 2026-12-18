kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
$existing = kubectl get secret mysql-auth -n food-ordering --ignore-not-found -o name
if (!$existing) {
  (Get-Content k8s/02-secret.yaml -Raw).Replace('REPLACE_APP',[guid]::NewGuid().ToString('N')).Replace('REPLACE_ROOT',[guid]::NewGuid().ToString('N')) | kubectl create -f -
}
kubectl apply -f k8s/03-database-pvc.yaml
kubectl apply -f k8s/04-database.yaml

