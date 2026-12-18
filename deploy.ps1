$ErrorActionPreference = 'Stop'
function New-RandomValue {
    $bytes = New-Object byte[] 30
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    [Convert]::ToBase64String($bytes)
}
kubectl apply -f k8s/00-namespace.yaml
if ($LASTEXITCODE) { throw 'Namespace failed' }
if (!(kubectl -n food-ordering get secret database --ignore-not-found -o name)) {
    (Get-Content -Raw k8s/02-secret.yaml).Replace('${MYSQL_USER}','foodapp').Replace('${MYSQL_PASSWORD}',(New-RandomValue)).Replace('${MYSQL_ROOT_PASSWORD}',(New-RandomValue)) | kubectl create -f -
    if ($LASTEXITCODE) { throw 'Secret failed' }
}
Get-ChildItem k8s/0[13456]*.yaml | ForEach-Object {
    kubectl apply -f $_.FullName
    if ($LASTEXITCODE) { throw "Apply failed for $_" }
}
