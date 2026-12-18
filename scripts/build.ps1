param([string]$RegistryUser = '', [string]$Version = '1.0.0', [switch]$Push)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
foreach ($component in 'frontend','backend') {
    $image = if ($RegistryUser) { "${RegistryUser}/food-${component}:$Version" } else { "food-${component}:$Version" }
    docker build --progress plain -t $image $component
    if ($LASTEXITCODE -ne 0) { throw "Build failed: $component" }
    if ($Push) {
        if (-not $RegistryUser) { throw 'RegistryUser is required for push' }
        docker push $image
        if ($LASTEXITCODE -ne 0) { throw "Push failed: $image" }
    }
}
