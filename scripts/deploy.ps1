param([string]$Context='food-lab')
$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/.."
function Invoke-Cluster {
  & kubectl --context $Context -n food-ordering @args
  if ($LASTEXITCODE) { throw "kubectl failed: $args" }
}
function New-Password {
  $bytes = New-Object byte[] 32
  [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  [Convert]::ToBase64String($bytes)
}
function Initialize-Secret($name,$values) {
  if (!(Invoke-Cluster get secret $name --ignore-not-found -o name)) {
    @{apiVersion='v1';kind='Secret';metadata=@{name=$name};stringData=$values} |
      ConvertTo-Json -Depth 4 | kubectl --context $Context -n food-ordering create -f -
    if ($LASTEXITCODE) { throw "Cannot create $name" }
  }
}
Invoke-Cluster get nodes
Invoke-Cluster get storageclass
Invoke-Cluster apply -f k8s/00-namespace.yaml
Invoke-Cluster apply -f k8s/01-configmap.yaml
if ((Invoke-Cluster get pvc mysql-data --ignore-not-found -o name) -and !(Invoke-Cluster get secret food-db --ignore-not-found -o name)) {
  throw 'Restore the original food-db Secret for this PVC'
}
Initialize-Secret food-db @{MYSQL_USER='foodapp';MYSQL_PASSWORD=New-Password;MYSQL_ROOT_PASSWORD=New-Password}
Initialize-Secret grafana-admin @{password=New-Password}
Invoke-Cluster apply -f k8s/03-database-pvc.yaml
foreach ($pair in @('04-database mysql','05-backend backend','06-frontend frontend')) {
  $file,$app=$pair.Split(' ')
  Invoke-Cluster apply -f "k8s/$file.yaml"
  Invoke-Cluster rollout status "deployment/$app" --timeout=420s
}
Invoke-Cluster apply -k monitoring
foreach ($app in 'prometheus','grafana') {
  Invoke-Cluster rollout status "deployment/$app" --timeout=420s
}
Invoke-Cluster get 'pods,svc,pvc,endpointslices'
