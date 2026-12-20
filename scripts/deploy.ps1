param(
    [string]$RegistryUser = "",
    [string]$BackendTag = "1.0.2",
    [string]$FrontendTag = "1.0.0",
    [switch]$Push,
    [switch]$SkipDockerBuild,
    [switch]$IncludeMonitoring
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
$Namespace = "food-ordering"

function Write-Section($msg) {
    Write-Host "`n=== $msg ===" -ForegroundColor Cyan
}

function Has-Command($name) {
    return [bool](Get-Command $name -ErrorAction SilentlyContinue)
}

Write-Section "Checking Prerequisites"
$hasDocker = Has-Command "docker"
$hasKubectl = Has-Command "kubectl"
Write-Host "docker  : $(if ($hasDocker) { 'FOUND' } else { 'NOT FOUND' })"
Write-Host "kubectl : $(if ($hasKubectl) { 'FOUND' } else { 'NOT FOUND' })"

if (-not $SkipDockerBuild) {
    Write-Section "Building Docker Images"
    if (-not $hasDocker) {
        Write-Warning "Docker CLI not found in PATH. Skipping image build. Install Docker Desktop or pass -SkipDockerBuild."
    } else {
        Push-Location $RepoRoot
        try {
            $backendImage = if ($RegistryUser) { "$RegistryUser/food-backend:$BackendTag" } else { "food-backend:$BackendTag" }
            $frontendImage = if ($RegistryUser) { "$RegistryUser/food-frontend:$FrontendTag" } else { "food-frontend:$FrontendTag" }

            Write-Host "Building $backendImage ..."
            docker build -t $backendImage ./backend
            if ($LASTEXITCODE -ne 0) { throw "Backend Docker build failed." }

            Write-Host "Building $frontendImage ..."
            docker build -t $frontendImage ./frontend
            if ($LASTEXITCODE -ne 0) { throw "Frontend Docker build failed." }

            if ($Push) {
                if (-not $RegistryUser) {
                    throw "-Push requires -RegistryUser <dockerhub-username>."
                }
                docker push $backendImage
                docker push $frontendImage
            }
        } finally {
            Pop-Location
        }
    }
}

Write-Section "Deploying to Kubernetes ($Namespace)"
if (-not $hasKubectl) {
    Write-Warning "kubectl not found in PATH. Manifests are ready in '$RepoRoot\k8s', but cluster deployment was skipped."
    Write-Host "Run on a Kubernetes machine: kubectl apply -f k8s/"
    exit 0
}

kubectl cluster-info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Warning "No reachable Kubernetes cluster detected. Start Minikube/Kind/Docker Desktop K8s and re-run."
    exit 1
}

Push-Location $RepoRoot
try {
    kubectl apply -f k8s/00-namespace.yaml
    kubectl apply -f k8s/01-configmap.yaml
    kubectl apply -f k8s/02-secret.yaml
    kubectl apply -f k8s/03-mysql-pvc.yaml
    kubectl apply -f k8s/04-mysql-deployment.yaml
    kubectl apply -f k8s/05-backend-deployment.yaml
    kubectl apply -f k8s/06-frontend-deployment.yaml
    kubectl apply -f k8s/07-ingress.yaml

    Write-Section "Checking Rollout & Pod Status"
    kubectl rollout status deployment/mysql -n $Namespace --timeout=180s
    kubectl rollout status deployment/backend -n $Namespace --timeout=180s
    kubectl rollout status deployment/frontend -n $Namespace --timeout=120s

    Write-Section "Cluster Resource Summary"
    kubectl get pods,svc,pvc,ingress -n $Namespace -o wide

    if ($IncludeMonitoring) {
        Write-Section "Deploying Monitoring Stack (monitoring)"
        kubectl apply -f monitoring/k8s/
        kubectl rollout status deployment/kube-state-metrics -n monitoring --timeout=120s
        kubectl rollout status deployment/prometheus -n monitoring --timeout=120s
        kubectl rollout status deployment/grafana -n monitoring --timeout=120s
        kubectl get pods,svc -n monitoring -o wide
    }
} catch {
    Write-Warning "Deployment encountered an issue: $($_.Exception.Message)"
    Write-Section "Troubleshooting Output"
    kubectl get pods,events -n $Namespace --sort-by=.lastTimestamp
    exit 1
} finally {
    Pop-Location
}
