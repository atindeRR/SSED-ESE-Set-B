$ErrorActionPreference = 'Stop'
function Invoke-KubeStep {
    kubectl @args
    if ($LASTEXITCODE) { throw "kubectl failed: $args" }
}
Invoke-KubeStep apply -f k8s/00-namespace.yaml
Invoke-KubeStep apply -f k8s/01-configmap.yaml
$existing = Invoke-KubeStep -n food-ordering get secret food-db --ignore-not-found -o name
if (!$existing) {
    $manifest = (Get-Content k8s/02-secret.yaml -Raw).Replace('${DB_PASSWORD}',[guid]::NewGuid().ToString('N')).Replace('${ROOT_PASSWORD}',[guid]::NewGuid().ToString('N'))
    $manifest | kubectl create -f -
    if ($LASTEXITCODE) { throw 'Could not initialize credentials' }
}
foreach ($file in '03-database-pvc','04-database','05-backend','06-frontend') {
    Invoke-KubeStep apply -f "k8s/$file.yaml"
    if ($file -eq '04-database') { Invoke-KubeStep -n food-ordering rollout status deploy/mysql --timeout=240s }
}
foreach ($app in 'backend','frontend') { Invoke-KubeStep -n food-ordering rollout status "deploy/$app" --timeout=240s }
