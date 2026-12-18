$ErrorActionPreference = "Stop"

Write-Host "=== 1. Docker Images & Registry Verification ===" -ForegroundColor Cyan
docker images rishu2304/food-ordering-*
docker manifest inspect rishu2304/food-ordering-frontend:1.0.0 | Out-Null
Write-Host "Docker Hub manifest verified: rishu2304/food-ordering-frontend:1.0.0" -ForegroundColor Green
docker manifest inspect rishu2304/food-ordering-backend:1.0.0 | Out-Null
Write-Host "Docker Hub manifest verified: rishu2304/food-ordering-backend:1.0.0" -ForegroundColor Green

Write-Host "`n=== 2. Kubernetes Resources Verification ===" -ForegroundColor Cyan
kubectl get namespace food-ordering
kubectl get deployments,pods,svc,cm,secret,pvc -n food-ordering

$notReady = kubectl get pods -n food-ordering -o json | ConvertFrom-Json |
  Select-Object -ExpandProperty items |
  Where-Object { $_.status.phase -ne "Running" -or ($_.status.containerStatuses | Where-Object { -not $_.ready }) }
if ($notReady) {
  throw "Some Pods in food-ordering are not Running/Ready."
}
Write-Host "All Pods in food-ordering are Running and Ready." -ForegroundColor Green

$pvcStatus = (kubectl get pvc mysql-pvc -n food-ordering -o jsonpath="{.status.phase}")
if ($pvcStatus -ne "Bound") {
  throw "PVC mysql-pvc is $pvcStatus (expected Bound)."
}
Write-Host "PVC mysql-pvc is Bound." -ForegroundColor Green

Write-Host "`n=== 3. Application & Metrics Endpoint Verification ===" -ForegroundColor Cyan
$fePort = 8081
$promPort = 9090
$grafPort = 3000

$health = Invoke-RestMethod "http://127.0.0.1:$fePort/api/health"
Write-Host ("Backend /api/health: " + ($health | ConvertTo-Json -Compress))

$menu = Invoke-RestMethod "http://127.0.0.1:$fePort/api/menu"
Write-Host ("Menu items retrieved: " + $menu.Count)

$order = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:$fePort/api/orders" -ContentType "application/json" -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}'
Write-Host ("Demo order response: " + ($order | ConvertTo-Json -Compress))

$promText = (Invoke-WebRequest -UseBasicParsing "http://127.0.0.1:$fePort/actuator/prometheus").Content
if ($promText -notmatch "http_server_requests_seconds_bucket") {
  throw "http_server_requests_seconds_bucket missing from /actuator/prometheus"
}
Write-Host "Actuator Prometheus histogram buckets verified." -ForegroundColor Green

Write-Host "`n=== 4. Prometheus Targets & PromQL Verification ===" -ForegroundColor Cyan
$targets = (Invoke-RestMethod "http://127.0.0.1:$promPort/api/v1/targets").data.activeTargets
$targets | Select-Object @{N='job';E={$_.labels.job}}, health, scrapeUrl | Format-Table -AutoSize

$queries = @(
  'sum(rate(http_server_requests_seconds_count[5m]))',
  'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))',
  'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))',
  'kube_pod_status_ready{namespace="food-ordering", pod=~"backend-.*", condition="true"}'
)
foreach ($q in $queries) {
  $esc = [uri]::EscapeDataString($q)
  $res = (Invoke-RestMethod "http://127.0.0.1:$promPort/api/v1/query?query=$esc").data.result
  Write-Host ("PromQL: $q -> " + ($res | ConvertTo-Json -Compress))
}

Write-Host "`n=== 5. Grafana Datasource, Dashboard & Alert Rule Verification ===" -ForegroundColor Cyan
$b64 = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("admin:admin"))
$hdr = @{ Authorization = "Basic $b64" }

$ds = Invoke-RestMethod -Headers $hdr "http://127.0.0.1:$grafPort/api/datasources/uid/prometheus/health"
Write-Host ("Grafana datasource health: " + ($ds | ConvertTo-Json -Compress))

$dash = Invoke-RestMethod -Headers $hdr "http://127.0.0.1:$grafPort/api/dashboards/uid/food-ordering-perf"
Write-Host ("Grafana dashboard: " + $dash.dashboard.title + " (" + $dash.dashboard.panels.Count + " panels)")

$rules = (Invoke-RestMethod -Headers $hdr "http://127.0.0.1:$grafPort/api/prometheus/grafana/api/v1/rules").data.groups
Write-Host ("Grafana alert rules: " + ($rules | ConvertTo-Json -Depth 6 -Compress))

Write-Host "`nALL VERIFICATION CHECKS PASSED." -ForegroundColor Green
