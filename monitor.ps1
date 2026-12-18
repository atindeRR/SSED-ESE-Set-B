$ErrorActionPreference='Stop'
kubectl --context minikube create namespace monitoring --dry-run=client -o yaml | kubectl --context minikube apply -f -
if ($LASTEXITCODE) {throw 'Namespace failed'}
if (!(kubectl --context minikube -n monitoring get secret grafana-login --ignore-not-found -o name)) {
  @{apiVersion='v1';kind='Secret';metadata=@{name='grafana-login';namespace='monitoring'};stringData=@{password=[guid]::NewGuid().ToString('N')}} | ConvertTo-Json | kubectl --context minikube create -f -
  if ($LASTEXITCODE) {throw 'Grafana secret failed'}
}
kubectl --context minikube apply -k .
if ($LASTEXITCODE) {throw 'Monitoring failed'}
