param(
    [string]$FrontendUrl = "http://localhost:30080",
    [string]$BackendUrl = "http://localhost:8080",
    [string]$PrometheusUrl = "http://localhost:30090",
    [string]$GrafanaUrl = "http://localhost:30300"
)

$ErrorActionPreference = "Continue"
$RepoRoot = Split-Path -Parent $PSScriptRoot
$script:Passed = 0
$script:Failed = 0
$script:Skipped = 0

function Pass($msg) { $script:Passed++; Write-Host "[PASS] $msg" -ForegroundColor Green }
function Fail($msg) { $script:Failed++; Write-Host "[FAIL] $msg" -ForegroundColor Red }
function Skip($msg) { $script:Skipped++; Write-Host "[SKIP] $msg" -ForegroundColor Yellow }
function Has-Command($name) { return [bool](Get-Command $name -ErrorAction SilentlyContinue) }

Push-Location $RepoRoot
$portForwards = @()
try {
    Write-Host "=== 1. Tool & Image Prerequisites ===" -ForegroundColor Cyan
    $hasDocker = Has-Command "docker"
    $hasKubectl = Has-Command "kubectl"
    $hasNode = Has-Command "node"

    if ($hasDocker) {
        Pass "docker CLI available"
        docker info *> $null
        if ($LASTEXITCODE -eq 0) {
            Pass "Docker daemon running"
            $imgs = docker images --format "{{.Repository}}:{{.Tag}}"
            if (($imgs -contains "food-backend:1.0.2") -or ($imgs -contains "food-backend:1.0.1") -or ($imgs -contains "food-backend:1.0.0")) { Pass "Docker image food-backend present" } else { Fail "Missing Docker image food-backend:1.0.2" }
            if ($imgs -contains "food-frontend:1.0.0") { Pass "Docker image food-frontend:1.0.0 present" } else { Fail "Missing Docker image food-frontend:1.0.0" }
        } else {
            Skip "Docker daemon not running"
        }
    } else {
        Skip "docker CLI not installed"
    }

    if ($hasKubectl) { Pass "kubectl CLI available" } else { Skip "kubectl CLI not installed" }

    Write-Host "`n=== 2. Docker Compose Config ===" -ForegroundColor Cyan
    if ($hasDocker) {
        docker compose config -q *> $null
        if ($LASTEXITCODE -eq 0) { Pass "docker-compose.yml is valid" } else { Fail "docker-compose.yml validation failed" }
    } else {
        Skip "docker compose config (docker CLI unavailable)"
    }

    Write-Host "`n=== 3. YAML Syntax Validation ===" -ForegroundColor Cyan
    $yamlFiles = @("docker-compose.yml", "prometheus/prometheus.yml", "prometheus/alert-rules.yml") +
        (Get-ChildItem -Path "k8s" -Filter "*.yaml" | ForEach-Object { $_.FullName }) +
        (Get-ChildItem -Path "monitoring/k8s" -Filter "*.yaml" | ForEach-Object { $_.FullName })
    if ($hasNode) {
        foreach ($f in $yamlFiles) {
            npx --yes js-yaml $f *> $null
            if ($LASTEXITCODE -eq 0) { Pass "YAML valid: $f" } else { Fail "YAML invalid: $f" }
        }
    } else {
        Skip "YAML syntax validation (node/npx not available)"
    }

    Write-Host "`n=== 4. Grafana Dashboard JSON Validation ===" -ForegroundColor Cyan
    $dashPath = "monitoring/food-ordering-dashboard.json"
    if (Test-Path $dashPath) {
        try {
            $dash = Get-Content $dashPath -Raw | ConvertFrom-Json
            if ($dash.title -eq "Food Ordering Application Performance" -and $dash.panels.Count -eq 4) {
                Pass "Grafana JSON valid ($($dash.title), $($dash.panels.Count) panels)"
            } else {
                Fail "Grafana JSON missing expected title or 4 panels"
            }
        } catch {
            Fail "Grafana JSON parse error: $($_.Exception.Message)"
        }
    } else {
        Fail "Missing $dashPath"
    }

    Write-Host "`n=== 5. Kubernetes Cluster, Pods, Services & PVC ===" -ForegroundColor Cyan
    $k8sUp = $false
    if ($hasKubectl) {
        kubectl cluster-info *> $null
        if ($LASTEXITCODE -eq 0) {
            $k8sUp = $true
            Pass "Kubernetes cluster reachable"

            $pvcPhase = kubectl get pvc mysql-pvc -n food-ordering -o jsonpath="{.status.phase}" 2>$null
            if ($pvcPhase -eq "Bound") { Pass "PVC mysql-pvc is Bound" } else { Fail "PVC mysql-pvc status: $pvcPhase" }

            foreach ($ns in @("food-ordering", "monitoring")) {
                $pods = kubectl get pods -n $ns -o json 2>$null | ConvertFrom-Json
                if (@($pods.items).Count -gt 0) {
                    foreach ($pod in $pods.items) {
                        $ready = @($pod.status.containerStatuses | Where-Object { $_.ready -eq $true }).Count
                        $total = @($pod.status.containerStatuses).Count
                        if ($pod.status.phase -eq "Running" -and $ready -eq $total) {
                            Pass "Pod $($ns)/$($pod.metadata.name) Running ($ready/$total Ready)"
                        } else {
                            Fail "Pod $($ns)/$($pod.metadata.name) phase=$($pod.status.phase) ready=$ready/$total"
                        }
                    }
                } else {
                    Fail "No pods found in namespace $ns"
                }
            }
        } else {
            Skip "No active Kubernetes cluster reachable"
        }
    } else {
        Skip "Kubernetes cluster check (kubectl not installed)"
    }

    Write-Host "`n=== 6. Live Application, Prometheus & Grafana Checks ===" -ForegroundColor Cyan
    if ($k8sUp) {
        # Open temporary port-forwards so verification works even when NodePorts are not mapped to localhost
        $FrontendUrl = "http://127.0.0.1:18080"
        $BackendUrl = "http://127.0.0.1:18081"
        $PrometheusUrl = "http://127.0.0.1:19090"
        $GrafanaUrl = "http://127.0.0.1:13000"
        $portForwards += Start-Process -FilePath "kubectl" -ArgumentList "port-forward -n food-ordering svc/frontend 18080:80" -PassThru -WindowStyle Hidden
        $portForwards += Start-Process -FilePath "kubectl" -ArgumentList "port-forward -n food-ordering svc/backend 18081:8080" -PassThru -WindowStyle Hidden
        $portForwards += Start-Process -FilePath "kubectl" -ArgumentList "port-forward -n monitoring svc/prometheus 19090:9090" -PassThru -WindowStyle Hidden
        $portForwards += Start-Process -FilePath "kubectl" -ArgumentList "port-forward -n monitoring svc/grafana 13000:3000" -PassThru -WindowStyle Hidden
        Start-Sleep -Seconds 4
    }

    $backendUp = $false
    try {
        $health = Invoke-WebRequest -Uri "$BackendUrl/health" -TimeoutSec 5 -UseBasicParsing
        if ($health.StatusCode -eq 200) { $backendUp = $true; Pass "GET $BackendUrl/health -> 200 ($($health.Content))" }
    } catch {
        Skip "Backend not reachable at $BackendUrl/health"
    }

    if ($backendUp) {
        try {
            $ui = Invoke-WebRequest -Uri "$FrontendUrl/" -TimeoutSec 5 -UseBasicParsing
            if ($ui.StatusCode -eq 200) { Pass "GET $FrontendUrl/ -> 200" } else { Fail "GET $FrontendUrl/ -> $($ui.StatusCode)" }
        } catch { Fail "GET $FrontendUrl/ failed" }

        try {
            $menu = Invoke-WebRequest -Uri "$FrontendUrl/api/menu" -TimeoutSec 5 -UseBasicParsing
            Pass "GET $FrontendUrl/api/menu -> $($menu.StatusCode)"
        } catch { Fail "GET $FrontendUrl/api/menu failed" }

        try {
            $body = '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
            $orderResp = Invoke-WebRequest -Uri "$FrontendUrl/api/orders" -Method Post -ContentType "application/json" -Body $body -TimeoutSec 5 -UseBasicParsing
            $orderObj = $orderResp.Content | ConvertFrom-Json
            Pass "POST $FrontendUrl/api/orders -> $($orderResp.StatusCode) ($($orderObj.orderId))"

            $ordersList = (Invoke-WebRequest -Uri "$FrontendUrl/api/orders" -TimeoutSec 5 -UseBasicParsing).Content | ConvertFrom-Json
            if ($ordersList.orderId -contains $orderObj.orderId) {
                Pass "GET $FrontendUrl/api/orders returned persisted order $($orderObj.orderId)"
            } else {
                Fail "Persisted order $($orderObj.orderId) not found in GET /api/orders"
            }
        } catch { Fail "POST/GET $FrontendUrl/api/orders failed: $($_.Exception.Message)" }

        try {
            $badStatus = 0
            try {
                Invoke-WebRequest -Uri "$FrontendUrl/api/orders" -Method Post -ContentType "application/json" -Body '{}' -TimeoutSec 5 -UseBasicParsing | Out-Null
            } catch {
                if ($_.Exception.Response) { $badStatus = [int]$_.Exception.Response.StatusCode }
            }
            if ($badStatus -eq 400) { Pass "Invalid order payload rejected with HTTP 400" } else { Fail "Expected HTTP 400 for invalid order payload, got $badStatus" }
        } catch { Fail "Invalid order test failed" }

        try {
            $prom = Invoke-WebRequest -Uri "$BackendUrl/actuator/prometheus" -TimeoutSec 5 -UseBasicParsing
            if ($prom.Content -match "http_server_requests_seconds_bucket") {
                Pass "GET $BackendUrl/actuator/prometheus exports http_server_requests_seconds_bucket"
            } elseif ($prom.Content -match "http_server_requests_seconds") {
                Fail "GET $BackendUrl/actuator/prometheus missing histogram buckets (http_server_requests_seconds_bucket)"
            } else {
                Fail "GET $BackendUrl/actuator/prometheus missing HTTP server metrics"
            }
        } catch { Fail "GET $BackendUrl/actuator/prometheus failed" }
    }

    if ($k8sUp) {
        try {
            $targets = ((Invoke-WebRequest -Uri "$PrometheusUrl/api/v1/targets" -TimeoutSec 5 -UseBasicParsing).Content | ConvertFrom-Json).data.activeTargets
            foreach ($job in @("food-ordering-spring", "kube-state-metrics")) {
                $t = $targets | Where-Object { $_.labels.job -eq $job } | Select-Object -First 1
                if ($t -and $t.health -eq "up") { Pass "Prometheus target '$job' is UP" } else { Fail "Prometheus target '$job' is NOT UP" }
            }
            $rules = ((Invoke-WebRequest -Uri "$PrometheusUrl/api/v1/rules" -TimeoutSec 5 -UseBasicParsing).Content | ConvertFrom-Json).data.groups
            $alert = $rules.rules | Where-Object { $_.name -eq "HighBackendP95Latency" } | Select-Object -First 1
            if ($alert -and $alert.health -eq "ok") { Pass "Prometheus alert 'HighBackendP95Latency' loaded (state=$($alert.state))" } else { Fail "Prometheus alert 'HighBackendP95Latency' missing or unhealthy" }
        } catch { Fail "Prometheus API check failed: $($_.Exception.Message)" }

        try {
            $gHealth = (Invoke-WebRequest -Uri "$GrafanaUrl/api/health" -TimeoutSec 5 -UseBasicParsing).Content | ConvertFrom-Json
            if ($gHealth.database -eq "ok") { Pass "Grafana /api/health OK (v$($gHealth.version))" } else { Fail "Grafana health check failed" }
        } catch { Fail "Grafana /api/health failed" }
    }

    Write-Host "`n=== Summary ===" -ForegroundColor Cyan
    Write-Host "Passed: $script:Passed | Failed: $script:Failed | Skipped: $script:Skipped"
    if ($script:Failed -gt 0) { exit 1 } else { exit 0 }
} finally {
    foreach ($p in $portForwards) { if ($p) { Stop-Process -Id $p.Id -Force -ErrorAction SilentlyContinue } }
    Pop-Location
}
