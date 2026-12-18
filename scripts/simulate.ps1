param([switch]$Cleanup)
$ErrorActionPreference="Stop"
$pass=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String((kubectl -n food-ordering get secret ssed-ese-sneha-secret -o jsonpath='{.data.ADMIN_PASSWORD}')))
$h=@{Authorization='Basic '+[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("admin:$pass"))}
$g='http://127.0.0.1:3000/api'
$r=Invoke-RestMethod "$g/v1/provisioning/alert-rules/food-p95" -Headers $h
if ($Cleanup) {
  Invoke-RestMethod "$g/v1/provisioning/folder/$($r.folderUID)/rule-groups/Simulation" -Method Delete -Headers $h
  (Invoke-RestMethod "$g/v1/provisioning/alert-rules" -Headers $h).title
  return
}
$r.uid='food-simulation'
$r.id=0
$r.title='SIMULATION - High Backend P95 Latency'
$r.ruleGroup='Simulation'
$r.data[0].model.expr='vector(1.5)'
$r.data[1].model.expr='vector(3)'
$body=@{title='Simulation';folderUid=$r.folderUID;interval=30;rules=@($r)} | ConvertTo-Json -Depth 30
Invoke-RestMethod "$g/v1/provisioning/folder/$($r.folderUID)/rule-groups/Simulation" -Method Put -Headers $h -ContentType application/json -Body $body | Select-Object title,interval
