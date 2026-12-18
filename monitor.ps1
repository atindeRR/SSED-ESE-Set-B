$ns = 'food-ordering'
if (!(kubectl -n $ns get secret grafana-admin --ignore-not-found -o name)) {
    @{apiVersion='v1';kind='Secret';metadata=@{name='grafana-admin'};stringData=@{password=[guid]::NewGuid().ToString('N')}} | ConvertTo-Json | kubectl -n $ns create -f -
}
kubectl -n $ns create configmap scrape --from-file=prometheus/prometheus.yml --dry-run=client -o yaml | kubectl apply -f -
kubectl -n $ns create configmap charts --from-file=grafana --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f monitoring.yaml
