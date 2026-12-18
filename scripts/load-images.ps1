param(
    [string]$Cluster='food-ordering',
    [string]$KindExe='',
    [string[]]$Images=@('food-frontend:1.0.0','food-backend:1.0.0','mysql:8.4','prom/prometheus:v3.5.0','grafana/grafana:12.1.1','registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.16.0')
)
$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (-not $KindExe) { $KindExe=Join-Path (Get-Location) '.tools/kind.exe' }
New-Item -ItemType Directory -Force .local | Out-Null
foreach($image in $Images) {
    $archive=Join-Path (Get-Location) '.local/image-amd64.tar'
    docker image save --platform linux/amd64 --output $archive $image
    if($LASTEXITCODE -ne 0){throw "Image export failed: $image"}
    & $KindExe load image-archive $archive --name $Cluster
    if($LASTEXITCODE -ne 0){throw "Image import failed: $image"}
    Remove-Item -LiteralPath $archive
    Write-Output "Imported linux/amd64 image: $image"
}
