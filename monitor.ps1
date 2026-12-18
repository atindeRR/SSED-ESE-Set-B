param([ValidateSet('minikube','kind-food')][string]$Context='minikube')
$ErrorActionPreference='Stop'
kubectl --context $Context create namespace monitoring --dry-run=client -o yaml | kubectl --context $Context apply -f -
if ($LASTEXITCODE) {throw 'Namespace failed'}
if (!(kubectl --context $Context -n monitoring get secret grafana-login --ignore-not-found -o name)) {
  @{apiVersion='v1';kind='Secret';metadata=@{name='grafana-login';namespace='monitoring'};stringData=@{password=[guid]::NewGuid().ToString('N')}} | ConvertTo-Json | kubectl --context $Context create -f -
  if ($LASTEXITCODE) {throw 'Grafana secret failed'}
}
kubectl --context $Context apply -k .
if ($LASTEXITCODE) {throw 'Monitoring failed'}

