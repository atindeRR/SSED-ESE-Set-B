param([string]$Context = 'kind-food-ordering', [string]$RegistryUser = '', [string]$Version = '1.0.0', [switch]$SkipMonitoring, [switch]$SkipWait)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
function K { & kubectl --context $Context @args; if ($LASTEXITCODE -ne 0) { throw "kubectl failed: $args" } }
K apply -f k8s/00-namespace.yaml
$existingSecret = K -n food-ordering get secret food-secrets --ignore-not-found -o name
if (-not $existingSecret) {
    function New-Password {
        $bytes = New-Object byte[] 32
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($bytes)
        $rng.Dispose()
        [Convert]::ToBase64String($bytes)
    }
    $dbPassword = New-Password
    $secret = @{
        apiVersion = 'v1'; kind = 'Secret'
        metadata = @{name = 'food-secrets'; namespace = 'food-ordering'}
        type = 'Opaque'
        stringData = @{
            MYSQL_PASSWORD = $dbPassword
            MYSQL_ROOT_PASSWORD = (New-Password)
            SPRING_DATASOURCE_PASSWORD = $dbPassword
            GF_SECURITY_ADMIN_PASSWORD = (New-Password)
        }
    }
    $secret | ConvertTo-Json -Depth 8 | & kubectl --context $Context apply -f -
    if ($LASTEXITCODE -ne 0) { throw 'Secret creation failed' }
    Remove-Variable secret,dbPassword
}
K apply -k k8s
if ($RegistryUser) {
    K -n food-ordering set image deployment/frontend "frontend=${RegistryUser}/food-frontend:$Version"
    K -n food-ordering set image deployment/backend "backend=${RegistryUser}/food-backend:$Version"
}
if (-not $SkipMonitoring) { K apply -k monitoring }
if (-not $SkipWait) {
    $deployments = if ($SkipMonitoring) { @('mysql','backend','frontend') } else { @('mysql','backend','frontend','kube-state-metrics','prometheus','grafana') }
    foreach ($deployment in $deployments) {
        K -n food-ordering rollout status deployment/$deployment --timeout=600s
    }
}
