param($App='http://127.0.0.1:18080',$Prom='http://127.0.0.1:19090')
$ErrorActionPreference='Stop'
if ((Invoke-WebRequest $App -UseBasicParsing).Content -notmatch 'app-root') {throw 'Missing Angular shell'}
$menu=Invoke-RestMethod "$App/api/menu"
$menu | ConvertTo-Json
$order=Invoke-RestMethod "$App/api/orders" -Method Post -ContentType application/json -Body (@{items=@($menu[0])}|ConvertTo-Json -Depth 5)
if (!$order.orderId) {throw 'Missing order ID'}
$order | ConvertTo-Json -Depth 5
1..45 | ForEach-Object { Invoke-RestMethod "$App/api/menu" | Out-Null; Start-Sleep 1 }
$metrics=(Invoke-WebRequest "$App/actuator/prometheus" -UseBasicParsing).Content
foreach ($suffix in 'count','bucket') {
  if (!$metrics.Contains("http_server_requests_seconds_$suffix")) {throw "Missing $suffix"}
}
$target=(Invoke-RestMethod "$Prom/api/v1/targets").data.activeTargets | Where-Object {$_.labels.job -eq 'food-ordering-spring'}
$target | Select-Object scrapeUrl,health,lastError | ConvertTo-Json
if ($target.health -ne 'up') {throw 'Target down'}
foreach($query in @(
'sum(rate(http_server_requests_seconds_count[5m]))'
'histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))'
'sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))'
'up{job="food-ordering-spring"}'
)) {
  $query
  $result=(Invoke-RestMethod "$Prom/api/v1/query?query=$([uri]::EscapeDataString($query))").data.result
  if ($result.Count) { $result | ConvertTo-Json -Depth 4 } else { 'No series' }
}
