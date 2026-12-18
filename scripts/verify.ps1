param([string]$Context = 'kind-food-ordering', [string]$BaseUrl = 'http://localhost:8080', [string]$PrometheusUrl = 'http://localhost:9090', [string]$GrafanaUrl = 'http://localhost:3000')
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
New-Item -ItemType Directory -Force docs/evidence | Out-Null
$checks = [Collections.Generic.List[object]]::new()
function Check($Name, [scriptblock]$Action) {
    try { $detail = & $Action; $checks.Add([pscustomobject]@{name=$Name;status='PASS';detail=($detail -join ' ')}) }
    catch { $checks.Add([pscustomobject]@{name=$Name;status='FAIL';detail=$_.Exception.Message}) }
}
function K { $result = & kubectl --context $Context @args; if ($LASTEXITCODE -ne 0) { throw "kubectl failed: $args" }; $result }
function Require($Condition, $Message) { if (-not $Condition) { throw $Message } }
Check 'Kubernetes nodes Ready' {
    $nodes = K get nodes -o json | ConvertFrom-Json
    Require (@($nodes.items).Count -gt 0) 'No nodes'
    foreach ($node in $nodes.items) { Require ($node.status.conditions | Where-Object { $_.type -eq 'Ready' -and $_.status -eq 'True' }) 'Node not Ready' }
    'All nodes Ready'
}
Check 'All deployments available' {
    $deployments = K -n food-ordering get deployments -o json | ConvertFrom-Json
    Require (@($deployments.items).Count -eq 6) 'Expected six deployments'
    foreach ($deployment in $deployments.items) { Require ($deployment.status.availableReplicas -eq $deployment.spec.replicas) "$($deployment.metadata.name) unavailable" }
    'Six deployments available'
}
Check 'MySQL PVC Bound' { $pvc = K -n food-ordering get pvc mysql-data -o json | ConvertFrom-Json; Require ($pvc.status.phase -eq 'Bound') 'PVC not Bound'; 'PVC Bound' }
Check 'Service topology' {
    $services = K -n food-ordering get svc -o json | ConvertFrom-Json
    foreach ($name in 'mysql','backend','frontend','prometheus','grafana','kube-state-metrics') { Require ($services.items | Where-Object { $_.metadata.name -eq $name }) "Missing $name" }
    'Six services present'
}
Check 'Menu retrieval through Nginx' {
    $menu = Invoke-RestMethod "$BaseUrl/api/menu"
    $menu | ConvertTo-Json -Depth 8 | Set-Content docs/evidence/menu-response.json
    Require ($menu.Count -eq 3) 'Expected three menu items'; 'Three menu items returned'
}
Check 'Demo order submission' {
    $menu = Invoke-RestMethod "$BaseUrl/api/menu"
    $body = @{items=@($menu[0],$menu[2])} | ConvertTo-Json -Depth 8
    $order = Invoke-RestMethod "$BaseUrl/api/orders" -Method Post -ContentType application/json -Body $body
    $order | ConvertTo-Json -Depth 8 | Set-Content docs/evidence/order-response.json
    Require ($order.orderId -like 'FOOD-*' -and $order.items.Count -eq 2 -and $order.message -eq 'Demo order received') 'Unexpected order response'
    "Order $($order.orderId) accepted with two selected items"
}
Check 'Database-aware health and Service DNS' { $health = Invoke-RestMethod "$BaseUrl/health"; Require ($health.status -eq 'ok') 'Health not ok'; 'Health SELECT 1 succeeds via mysql.food-ordering.svc.cluster.local' }
Check 'Prometheus HTTP histogram buckets' {
    $metrics = (Invoke-WebRequest "$BaseUrl/actuator/prometheus" -UseBasicParsing).Content
    $metrics | Set-Content docs/evidence/backend-metrics.txt
    Require ($metrics -match 'http_server_requests_seconds_bucket') 'No histogram buckets'
    Require ($metrics -match 'le="1.0"') 'No 1-second bucket'; 'Histogram and 1-second bucket exposed'
}
Check 'Demo endpoint disabled by default' {
    try { Invoke-WebRequest "$BaseUrl/api/demo/slow" -UseBasicParsing | Out-Null; throw 'Demo endpoint unexpectedly accessible' }
    catch { Require ($_.Exception.Response.StatusCode.value__ -eq 404) 'Expected 404 for disabled demo'; 'Demo endpoint returns 404' }
}
Check 'All Prometheus targets UP including both backend pods' {
    $targets = Invoke-RestMethod "$PrometheusUrl/api/v1/targets"
    $targets | ConvertTo-Json -Depth 20 | Set-Content docs/evidence/prometheus-targets.json
    $backend = @($targets.data.activeTargets | Where-Object { $_.labels.job -eq 'food-ordering-spring' })
    Require ($backend.Count -eq 2) 'Expected two per-pod backend targets'
    Require (@($targets.data.activeTargets | Where-Object { $_.health -ne 'up' }).Count -eq 0) 'A scrape target is not UP'
    'Both backend targets and kube-state-metrics UP'
}
$queries = [ordered]@{
    request_rate='sum(rate(http_server_requests_seconds_count[5m]))'
    p95_latency='histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))'
    error_rate='sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'
    readiness='sum(kube_pod_status_ready{namespace="food-ordering",pod=~"backend-.*",condition="true"})'
}
foreach ($entry in $queries.GetEnumerator()) {
    $queryName = $entry.Key; $query = $entry.Value
    Check "PromQL $queryName" {
        $result = Invoke-RestMethod "$PrometheusUrl/api/v1/query?query=$([Uri]::EscapeDataString($query))"
        $result | ConvertTo-Json -Depth 20 | Set-Content "docs/evidence/query-$queryName.json"
        Require ($result.status -eq 'success') 'PromQL failed'
        if ($queryName -eq 'error_rate' -and @($result.data.result).Count -eq 0) { 'Empty vector: no observed 5xx series; dashboard uses or vector(0)' }
        else { Require (@($result.data.result).Count -gt 0) 'No data'; Require ($result.data.result[0].value[1] -ne 'NaN') 'NaN result'; $result.data.result[0].value[1] }
    }
}
Check 'Grafana health' { $health=Invoke-RestMethod "$GrafanaUrl/api/health"; Require ($health.database -eq 'ok') 'Grafana database unavailable'; $health.version }
$secret = K -n food-ordering get secret food-secrets -o json | ConvertFrom-Json
$password = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($secret.data.GF_SECURITY_ADMIN_PASSWORD))
$headers = @{Authorization='Basic '+[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("admin:$password"))}
Check 'Grafana Prometheus data source health' { $health=Invoke-RestMethod "$GrafanaUrl/api/datasources/uid/prometheus/health" -Headers $headers; Require ($health.status -eq 'OK') 'Datasource unhealthy'; $health.message }
Check 'Grafana dashboard name and four panels' {
    $dashboard=Invoke-RestMethod "$GrafanaUrl/api/dashboards/uid/food-performance" -Headers $headers
    $dashboard | ConvertTo-Json -Depth 40 | Set-Content docs/evidence/grafana-dashboard-live.json
    Require ($dashboard.dashboard.title -eq 'Food Ordering Application Performance') 'Wrong dashboard title'
    Require ($dashboard.dashboard.panels.Count -eq 4) 'Expected four panels'; 'Required dashboard and four panels provisioned'
}
Check 'Grafana managed latency alert duration and traffic guard' {
    $alert=Invoke-RestMethod "$GrafanaUrl/api/v1/provisioning/alert-rules/food-api-high-latency" -Headers $headers
    $alert | ConvertTo-Json -Depth 40 | Set-Content docs/evidence/grafana-alert-live.json
    Require ($alert.title -eq 'High Food Ordering API Latency' -and $alert.for -eq '2m') 'Wrong alert name or duration'
    Require ($alert.data[0].model.expr -match '> bool 1\)' -and $alert.data[0].model.expr -match '> bool 0.1') 'Missing latency threshold or traffic guard'
    '1s threshold, 2m pending, 0.1 req/s minimum guard'
}
Remove-Variable secret,password,headers
$checks | ConvertTo-Json -Depth 8 | Set-Content docs/evidence/verification.json
$passed=@($checks | Where-Object status -eq PASS).Count
$failed=@($checks | Where-Object status -eq FAIL).Count
$lines=@('# Executed verification results', '', "Executed: $(Get-Date -Format o)", '', "Passed: $passed | Failed: $failed | Skipped: 0", '', '| Check | Result | Detail |','|---|---|---|')
foreach($check in $checks) { $lines += "| $($check.name) | $($check.status) | $($check.detail -replace '\|','/') |" }
$lines | Set-Content docs/verification-results.md
$checks | Format-Table -Wrap
if ($failed -gt 0) { exit 1 }
