$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true

# Run after building the two application images and creating the Kind cluster.
$registry = 'food-ordering-registry'
if (-not (docker ps -a --filter "name=^/$registry$" --format '{{.Names}}')) {
    docker run -d --name $registry -p 127.0.0.1:5001:5000 registry:2
} else {
    docker start $registry | Out-Null
}
$networks = docker inspect --format '{{json .NetworkSettings.Networks}}' $registry | ConvertFrom-Json
if (-not $networks.kind) {
    docker network connect kind $registry
}
$images = [ordered]@{
    'ronak0987/food-ordering-frontend:v1' = 'food-ordering-frontend:v1'
    'ronak0987/food-ordering-backend:v1' = 'food-ordering-backend:v1'
    'mysql:8.4' = 'mysql:8.4'
    'prom/prometheus:latest' = 'prometheus:latest'
    'grafana/grafana:latest' = 'grafana:latest'
}
foreach ($image in $images.Keys) {
    if (-not (docker images --format '{{.Repository}}:{{.Tag}}' | Where-Object { $_ -eq $image })) {
        docker pull $image
    }
    $tag = $images[$image]
    docker tag $image "localhost:5001/$tag"
    docker push "localhost:5001/$tag"
    $remote = "food-ordering-registry:5000/$tag"
    $canonical = if ($image -eq 'mysql:8.4') { "docker.io/library/$image" } else { "docker.io/$image" }
    foreach ($node in (kind get nodes --name food-ordering)) {
        docker exec $node ctr -n k8s.io images pull --plain-http --platform linux/amd64 $remote
        docker exec $node ctr -n k8s.io images tag --force $remote $canonical
    }
}
Invoke-RestMethod http://localhost:5001/v2/_catalog
