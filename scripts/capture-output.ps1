param([string]$Context='kind-food-ordering')
$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
$commands=@(
    @('get','nodes','-o','wide'),
    @('get','pods','-n','food-ordering','-o','wide'),
    @('get','deployments','-n','food-ordering'),
    @('get','svc','-n','food-ordering'),
    @('get','pvc','-n','food-ordering'),
    @('get','configmap,secret','-n','food-ordering'),
    @('get','ingress','-n','food-ordering'),
    @('get','endpoints','-n','food-ordering')
)
foreach($commandArgs in $commands) {
    $name=$commandArgs[1] -replace ',','-'
    $output=& kubectl --context $Context @commandArgs 2>&1
    $output | Set-Content "docs/evidence/kubectl-$name.txt"
    if($LASTEXITCODE -ne 0){ throw "kubectl $commandArgs failed" }
    $output
}
