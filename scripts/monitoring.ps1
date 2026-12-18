$ErrorActionPreference = 'Stop'
$existing = kubectl -n food-ordering get secret grafana-admin --ignore-not-found -o name
if ($LASTEXITCODE -ne 0) { throw 'Check namespace and cluster access.' }
if (!$existing) {
    $password = [Guid]::NewGuid().ToString('N')
    @{apiVersion='v1'; kind='Secret'; metadata=@{name='grafana-admin'; namespace='food-ordering'}; stringData=@{password=$password}} |
        ConvertTo-Json | kubectl create -f -
    if ($LASTEXITCODE -ne 0) { throw 'Cannot create Grafana Secret.' }
}
kubectl apply -k "$PSScriptRoot/.."
if ($LASTEXITCODE -ne 0) { throw 'Monitoring deployment failed.' }
