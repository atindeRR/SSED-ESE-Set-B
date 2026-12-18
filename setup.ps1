$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (!(Test-Path k8s/secret.env)) {
    $lines = foreach ($key in 'MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD','GF_SECURITY_ADMIN_PASSWORD') {
        "$key=$([guid]::NewGuid().ToString('N'))"
    }
    $lines | Set-Content k8s/secret.env -Encoding ascii
}
kubectl apply -k .
if ($LASTEXITCODE) { throw "Kustomize apply failed" }
foreach ($app in 'mysql','backend','frontend','prometheus','grafana') {
    kubectl -n food-ordering rollout status deployment/$app --timeout=600s
    if ($LASTEXITCODE) { throw "Check $app pod events and logs" }
}
kubectl -n food-ordering get pods,svc,pvc
