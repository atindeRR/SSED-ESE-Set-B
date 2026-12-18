param([ValidateSet('minikube','kind-food')][string]$Context='minikube')
$ErrorActionPreference='Stop'
function Invoke-Kube {
  kubectl --context $Context -n food-ordering @args
  if ($LASTEXITCODE) { throw "kubectl failed" }
}
Invoke-Kube apply -f k8s/00-namespace.yaml
Invoke-Kube apply -f k8s/01-configmap.yaml
if (!(Invoke-Kube get secret food-db --ignore-not-found -o name)) {
  $s = Invoke-Kube create --dry-run=client -f k8s/02-secret.yaml -o json | ConvertFrom-Json
  $s | Add-Member -NotePropertyName stringData -NotePropertyValue @{MYSQL_USER='food';MYSQL_PASSWORD=[guid]::NewGuid().ToString('N');MYSQL_ROOT_PASSWORD=[guid]::NewGuid().ToString('N')}
  $s | ConvertTo-Json -Depth 10 | kubectl --context $Context create -f -
  if ($LASTEXITCODE) {throw 'Secret creation failed'}
}
Get-ChildItem k8s/0[3-7]*.yaml | Sort-Object Name | ForEach-Object { Invoke-Kube apply -f $_.FullName; if ($_.Name -like "04-*") { Invoke-Kube rollout status deployment/mysql --timeout=300s } }
foreach ($app in 'mysql','backend','frontend') { Invoke-Kube rollout status deployment/$app --timeout=300s }


