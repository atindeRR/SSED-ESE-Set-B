$ns = 'food-ordering'
kubectl -n $ns create configmap food-prometheus --from-file=prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n $ns create configmap food-grafana --from-file=grafana --dry-run=client -o yaml | kubectl apply -f -
if (!(kubectl -n $ns get secret food-dashboard --ignore-not-found -o name)) {
    $pass = [guid]::NewGuid().ToString('N')
    kubectl -n $ns create secret generic food-dashboard --from-literal=password=$pass
}
kubectl apply -f k8s/08-monitoring.yaml
kubectl -n $ns rollout status deployment/prometheus --timeout=120s
kubectl -n $ns rollout status deployment/grafana --timeout=120s
