param(
    [Parameter(Mandatory=$true)][ValidatePattern('^[a-z0-9][a-z0-9_-]+$')][string]$RegistryUser,
    [string]$Tag = "exam"
)
$ErrorActionPreference = "Stop"
foreach ($component in @("frontend", "backend")) {
    $image = "$RegistryUser/food-ordering-${component}:$Tag"
    docker tag "food-ordering-${component}:exam" $image
    if ($LASTEXITCODE -ne 0) { throw "Tag failed" }
    docker push $image
    if ($LASTEXITCODE -ne 0) { throw "Push failed: sign in with docker login first" }
    Write-Host "Published $image"
}
# Use the published images in a separate overlay; preserve the local Kind workflow.
New-Item -ItemType Directory -Force registry | Out-Null
@"
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
resources:
  - ../k8s
images:
  - name: food-ordering-frontend
    newName: $RegistryUser/food-ordering-frontend
    newTag: $Tag
  - name: food-ordering-backend
    newName: $RegistryUser/food-ordering-backend
    newTag: $Tag
"@ | Set-Content -Encoding UTF8 registry/kustomization.yaml
