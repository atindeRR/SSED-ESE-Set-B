param([string]$Context='food-lab')
$options=@{}; if($env:OS -eq 'Windows_NT'){$options.WindowStyle='Hidden'}
$ErrorActionPreference='Stop'
if ($Context -notin 'food-lab','kind-food-set-b') {throw 'Local lab profiles only'}
function Invoke-Lab {
  kubectl --context $Context -n food-ordering @args
  if ($LASTEXITCODE) { throw "Failed $args" }
}
function Read-PanelApi($path){
  Invoke-RestMethod "http://127.0.0.1:13000/api/$path" -Headers $headers -TimeoutSec 10 -MaximumRedirection 0
}
function Show-Rule {
  $groups=(Read-PanelApi 'prometheus/grafana/api/v1/rules').data.groups
  $rule=$groups.rules | Where-Object name -eq 'Food Ordering - High P95 API Latency'
  if(!$rule){throw 'Rule not loaded'}
  "$(Get-Date -Format o) $($rule.name) state=$($rule.state) health=$($rule.health) evaluated=$($rule.lastEvaluation)"
}
$secret=Invoke-Lab get secret grafana-admin -o jsonpath='{.data.password}'
$password=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($secret))
$headers=@{Authorization='Basic '+[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("admin:$password"))}
Read-PanelApi 'datasources/uid/food-prom/health' | Select-Object status,message | Format-List
$board=(Read-PanelApi 'dashboards/uid/food-performance').dashboard
$board.title
$board.panels.title
Read-PanelApi 'v1/provisioning/alert-rules/food-p95' | Select-Object title,condition,for,noDataState,execErrState | Format-List
try {
  Invoke-Lab set env deploy/backend DEMO_SLOW=true
  Invoke-Lab rollout status deploy/backend --timeout=240s
  $forward=Start-Process kubectl @options -PassThru -ArgumentList "--context $Context -n food-ordering port-forward svc/backend 18082:8080"
  Start-Sleep 4
  $menu='http://127.0.0.1:8081/api/menu'
  foreach ($phase in 'baseline','delay','recovery'){
    $phase
    $duration=@{baseline=65;delay=330;recovery=350}[$phase]
    $end=(Get-Date).AddSeconds($duration)
    $next=Get-Date
    $requests=0
    while((Get-Date) -lt $end){
      if($phase -eq 'delay'){
        Invoke-RestMethod http://127.0.0.1:18082/api/demo/slow -TimeoutSec 6 | Out-Null
      } else {
        Invoke-RestMethod $menu -TimeoutSec 6 | Out-Null
      }
      $requests++
      if((Get-Date) -ge $next){Show-Rule; $next=(Get-Date).AddSeconds(15)}
      Start-Sleep -Milliseconds 500
    }
    "$requests successful requests"
  }
} finally {
  if($forward -and !$forward.HasExited){$forward.Kill()}
  Invoke-Lab set env deploy/backend DEMO_SLOW-
  Invoke-Lab rollout status deploy/backend --timeout=240s
}
