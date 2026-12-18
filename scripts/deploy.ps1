param([string] $RolloutTimeout = '15m')

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true

Push-Location (Join-Path $PSScriptRoot '..')
try {
    if (-not (Test-Path -LiteralPath 'k8s/mysql.env')) {
        @(
            'MYSQL_USER=food'
            "MYSQL_PASSWORD=$([guid]::NewGuid().ToString('N'))"
            "MYSQL_ROOT_PASSWORD=$([guid]::NewGuid().ToString('N'))"
        ) | Set-Content -LiteralPath 'k8s/mysql.env' -Encoding ascii
    }

    kubectl apply -k k8s

    $grafanaSecretName = kubectl -n food-ordering get secret grafana-admin --ignore-not-found -o name
    if (-not $grafanaSecretName) {
        $grafanaPassword = [guid]::NewGuid().ToString('N')
        kubectl -n food-ordering create secret generic grafana-admin "--from-literal=password=$grafanaPassword"
    }

    kubectl apply -k prometheus
    foreach ($deployment in 'mysql','backend','frontend','prometheus','grafana','kube-state-metrics') {
        kubectl -n food-ordering rollout status "deployment/$deployment" "--timeout=$RolloutTimeout"
    }
}
finally {
    Pop-Location
}
