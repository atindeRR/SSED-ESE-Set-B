param(
    [string]$DockerHubUsername = $env:DOCKERHUB_USERNAME,
    [string]$Tag = "1.0.0"
)

if ([string]::IsNullOrWhiteSpace($DockerHubUsername)) {
    Write-Error "Usage: .\scripts\set-image.ps1 -DockerHubUsername <username> [-Tag 1.0.0]"
    exit 1
}

(Get-Content k8s\05-backend.yaml) -replace 'image: .*/food-ordering-backend:.*', "image: $DockerHubUsername/food-ordering-backend:$Tag" | Set-Content k8s\05-backend.yaml
(Get-Content k8s\06-frontend.yaml) -replace 'image: .*/food-ordering-frontend:.*', "image: $DockerHubUsername/food-ordering-frontend:$Tag" | Set-Content k8s\06-frontend.yaml

Write-Host "Updated manifests to $DockerHubUsername/food-ordering-{backend,frontend}:$Tag"
