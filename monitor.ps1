if (!(kubectl get secret grafana-admin -n food-ordering --ignore-not-found -o name)) {
  kubectl create secret generic grafana-admin -n food-ordering --from-literal=password=$([guid]::NewGuid().ToString('N'))
}
kubectl apply -k .
