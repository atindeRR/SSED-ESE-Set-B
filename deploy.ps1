param([string]$Kind = 'kind', [int]$WaitMinutes = 0)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Invoke-CheckedCommand {
    $program = $args[0]
    $parameters = $args[1..($args.Length - 1)]
    & $program @parameters
    if ($LASTEXITCODE -ne 0) { throw "$program failed with exit code $LASTEXITCODE" }
}
$deadline = (Get-Date).AddMinutes($WaitMinutes)
do {
    $images = docker image ls --format '{{.Repository}}:{{.Tag}}'
    if (($images -contains 'food-api:v1') -and ($images -contains 'food-ui:v1') -and (Test-Path $env:KUBECONFIG)) { break }
    if ((Get-Date) -ge $deadline) { throw 'Build both images and create the campus cluster first.' }
    Start-Sleep -Seconds 30
} while ($true)
if ((kubectl config current-context) -ne 'kind-campus') { throw 'Expected kind-campus' }
Invoke-CheckedCommand $Kind load docker-image food-ui:v1 food-api:v1 --name campus
Invoke-CheckedCommand kubectl apply -k .
Invoke-CheckedCommand kubectl -n food-ordering wait --for=condition=Available deployment --all --timeout=1800s
Invoke-CheckedCommand kubectl -n food-ordering get pods,svc,pvc -o wide

