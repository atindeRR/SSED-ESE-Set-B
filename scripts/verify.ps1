param([string]$Context='food-lab')
$ErrorActionPreference='Stop'
foreach($resource in 'all','pods','deployments','svc','pvc','configmap','secret','ingress','endpointslices'){
  kubectl --context $Context -n food-ordering get $resource -o wide
  if($LASTEXITCODE){throw "Failed to inspect $resource"}
}
kubectl --context $Context -n food-ordering get events --sort-by=.metadata.creationTimestamp
kubectl --context $Context -n food-ordering exec deploy/prometheus -- promtool check config /etc/prometheus/prometheus.yml
if($LASTEXITCODE){throw 'Invalid Prometheus configuration'}
