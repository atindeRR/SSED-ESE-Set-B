param([string]$Context='kind-food-ordering', [int]$Seconds=420, [string]$BaseUrl='http://localhost:8080')
$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
function K { & kubectl --context $Context @args; if($LASTEXITCODE -ne 0){throw 'kubectl failed'} }
Write-Output 'Capture the Normal alert state before continuing. This script does not change the alert threshold or duration.'
try {
    K -n food-ordering set env deployment/backend DEMO_SLOW_ENABLED=true
    K -n food-ordering rollout status deployment/backend --timeout=300s
    & "$PSScriptRoot/traffic.ps1" -BaseUrl $BaseUrl -Seconds $Seconds -Slow
    if ($LASTEXITCODE -ne 0) { throw 'Controlled slow traffic failed' }
}
finally {
    K -n food-ordering set env deployment/backend DEMO_SLOW_ENABLED=false
    K -n food-ordering rollout status deployment/backend --timeout=300s
}
Write-Output 'Slow endpoint disabled. Generate normal traffic for at least 6 minutes to replace the 5-minute query window and observe recovery.'
& "$PSScriptRoot/traffic.ps1" -BaseUrl $BaseUrl -Seconds 360
