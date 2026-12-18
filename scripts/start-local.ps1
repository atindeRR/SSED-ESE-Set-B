# Run with PowerShell after Docker Desktop is running (Linux containers).
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
function Run($exe, [string[]]$argv) {
    & $exe @argv
    if ($LASTEXITCODE -ne 0) { throw "$exe failed (exit $LASTEXITCODE): $argv" }
}
if (!(Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Install Docker Desktop, then start it.' }
Run docker @('info','--format','{{.OSType}}')
if ((docker info --format '{{.OSType}}') -ne 'linux') { throw 'Switch Docker Desktop to Linux containers.' }
$tools = Join-Path $env:LOCALAPPDATA 'food-ordering-tools'
New-Item -ItemType Directory -Force $tools | Out-Null
if (!(Get-Command kind -ErrorAction SilentlyContinue)) {
    $kind = Join-Path $tools 'kind.exe'
    if (!(Test-Path $kind)) {
        Invoke-WebRequest -UseBasicParsing 'https://kind.sigs.k8s.io/dl/v0.27.0/kind-windows-amd64' -OutFile $kind
    }
} else { $kind = (Get-Command kind).Source }
if (!(Get-Command kubectl -ErrorAction SilentlyContinue)) {
    $kubectl = Join-Path $tools 'kubectl.exe'
    if (!(Test-Path $kubectl)) {
        Invoke-WebRequest -UseBasicParsing 'https://dl.k8s.io/release/v1.32.2/bin/windows/amd64/kubectl.exe' -OutFile $kubectl
        $hash = (Invoke-WebRequest -UseBasicParsing 'https://dl.k8s.io/release/v1.32.2/bin/windows/amd64/kubectl.exe.sha256').Content.Trim()
        if ((Get-FileHash $kubectl -Algorithm SHA256).Hash -ne $hash) { Remove-Item $kubectl; throw 'kubectl checksum mismatch' }
    }
} else { $kubectl = (Get-Command kubectl).Source }
$cluster = 'food-lab'
$ctx = "kind-$cluster"
$ns = 'food-ordering'
function K { Run $kubectl (@('--context',$ctx) + $args) }
function KN { Run $kubectl (@('--context',$ctx,'-n',$ns) + $args) }
$clusters = & $kind get clusters
if ($LASTEXITCODE -ne 0) { throw 'Cannot list Kind clusters.' }
if ($clusters -notcontains $cluster) { Run $kind @('create','cluster','--name',$cluster,'--wait','180s') }
$tag = Get-Date -Format 'yyyyMMddHHmmss'
$back = "food-backend:$tag"
$front = "food-frontend:$tag"
Run docker @('build','-t',$back,'backend')
Run docker @('build','-t',$front,'frontend')
Run $kind @('load','docker-image','--name',$cluster,$back,$front)
K apply -f k8s/00-namespace.yaml -f k8s/01-configmap.yaml
function SecretExists($name) {
    $found = & $kubectl --context $ctx -n $ns get secret $name --ignore-not-found -o name
    if ($LASTEXITCODE -ne 0) { throw 'Could not check secret.' }
    return [bool]$found
}
if (!(SecretExists 'food-db-secret')) {
    KN create secret generic food-db-secret --from-literal=MYSQL_USER=food "--from-literal=MYSQL_PASSWORD=$([guid]::NewGuid().ToString('N'))" "--from-literal=MYSQL_ROOT_PASSWORD=$([guid]::NewGuid().ToString('N'))"
}
if (!(SecretExists 'grafana-auth')) {
    KN create secret generic grafana-auth "--from-literal=password=$([guid]::NewGuid().ToString('N'))"
}
K apply -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
KN rollout status deployment/mysql --timeout=420s
(Get-Content -Raw k8s/05-backend.yaml).Replace('food-backend:local',$back) | & $kubectl --context $ctx apply -f -
if ($LASTEXITCODE -ne 0) { throw 'Backend apply failed.' }
KN rollout status deployment/backend --timeout=420s
(Get-Content -Raw k8s/06-frontend.yaml).Replace('food-frontend:local',$front) | & $kubectl --context $ctx apply -f -
if ($LASTEXITCODE -ne 0) { throw 'Frontend apply failed.' }
K apply -f k8s/08-monitoring.yaml
foreach ($d in @('frontend','prometheus','grafana')) { KN rollout status "deployment/$d" --timeout=420s }
KN get pods,svc,pvc
function FreePort($preferred) {
    for ($port = $preferred; $port -lt ($preferred+100); $port++) {
        $listener = New-Object System.Net.Sockets.TcpListener([System.Net.IPAddress]::Loopback,$port)
        try { $listener.Start(); return $port } catch {} finally { $listener.Stop() }
    }
    throw "No free port near $preferred"
}
$processes = @()
$urls = @{}
try {
    foreach ($entry in @('frontend:8088:80','backend:18080:8080','prometheus:9090:9090','grafana:3000:3000')) {
        $svc,$preferred,$remote = $entry.Split(':')
        $local = FreePort ([int]$preferred)
        $processes += Start-Process -FilePath $kubectl -ArgumentList @('--context',$ctx,'-n',$ns,'port-forward',"svc/$svc","$($local):$remote",'--address','127.0.0.1') -PassThru -WindowStyle Hidden
        $urls[$svc] = "http://127.0.0.1:$local"
    }
    function WaitUrl($url) {
        for ($i=0; $i -lt 60; $i++) {
            try { return Invoke-RestMethod -Uri $url -TimeoutSec 5 } catch { Start-Sleep 2 }
        }
        throw "Endpoint did not respond: $url"
    }
    $menu = WaitUrl ($urls.frontend + '/api/menu')
    $health = WaitUrl ($urls.backend + '/health')
    $null = WaitUrl ($urls.prometheus + '/-/ready')
    $null = WaitUrl ($urls.grafana + '/api/health')
    $metrics = (Invoke-WebRequest -UseBasicParsing ($urls.backend + '/actuator/prometheus')).Content
    if ($metrics -notmatch 'http_server_requests_seconds_bucket') { throw 'Request histogram missing.' }
    $targets = $null
    for ($i=0; $i -lt 30; $i++) {
        $targets = Invoke-RestMethod ($urls.prometheus + '/api/v1/targets')
        if ($targets.data.activeTargets | Where-Object { $_.labels.job -eq 'food-ordering-spring' -and $_.health -eq 'up' }) { break }
        Start-Sleep 2
    }
    if (!($targets.data.activeTargets | Where-Object { $_.labels.job -eq 'food-ordering-spring' -and $_.health -eq 'up' })) { throw 'Prometheus scrape target is not UP.' }
    $encoded = & $kubectl --context $ctx -n $ns get secret grafana-auth -o 'jsonpath={.data.password}'
    $password = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($encoded))
    Write-Host "App: $($urls.frontend)" -ForegroundColor Green
    Write-Host "Health: $($urls.backend)/health"
    Write-Host "Metrics: $($urls.backend)/actuator/prometheus"
    Write-Host "Prometheus: $($urls.prometheus)/targets"
    Write-Host "Grafana: $($urls.grafana)/d/food-performance/food-ordering-application-performance"
    Write-Host "Grafana user: admin; local password: $password"
    Start-Process $urls.frontend
    Write-Host 'Keep this PowerShell window open. Press Enter to stop port forwarding (cluster remains running).'
    Read-Host | Out-Null
} finally {
    foreach ($proc in $processes) { if (!$proc.HasExited) { Stop-Process -Id $proc.Id -ErrorAction SilentlyContinue } }
}
