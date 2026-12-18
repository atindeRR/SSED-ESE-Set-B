$ErrorActionPreference='Stop'
function Invoke-Cluster { kubectl --context minikube @args; if($LASTEXITCODE){throw 'kubectl failed'} }
foreach ($row in 'food-ordering frontend 18081:80','monitoring prometheus 19091:9090','monitoring grafana 13001:3000','food-ordering backend 18082:8080') {
  $ns,$svc,$ports=$row.Split(' ')
  Invoke-Cluster -n $ns rollout status deployment/$svc --timeout=300s
  if (!(Get-NetTCPConnection -LocalPort ($ports.Split(':')[0]) -State Listen -ErrorAction SilentlyContinue)) {
    Start-Process -FilePath kubectl -ArgumentList '--context','minikube','-n',$ns,'port-forward',"svc/$svc",$ports -WindowStyle Hidden -RedirectStandardError "$env:TEMP/food-$svc-forward.log"
  }
}
Start-Sleep 3
Invoke-Cluster get nodes
Invoke-Cluster get namespaces
Invoke-Cluster -n food-ordering get 'pods,deployments,services,pvc,configmaps,secrets'
Invoke-Cluster -n monitoring get 'pods,deployments,services'
Invoke-Cluster -n food-ordering logs deploy/backend --tail=8
Invoke-RestMethod http://127.0.0.1:18082/health | ConvertTo-Json
./verify.ps1 http://127.0.0.1:18081 http://127.0.0.1:19091

