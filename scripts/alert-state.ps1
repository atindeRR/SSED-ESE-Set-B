param([string]$Context='kind-food-ordering', [string]$GrafanaUrl='http://localhost:3000', [string]$Label='observed')
$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
$secret=& kubectl --context $Context -n food-ordering get secret food-secrets -o json | ConvertFrom-Json
if($LASTEXITCODE -ne 0){throw 'Secret lookup failed'}
$password=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($secret.data.GF_SECURITY_ADMIN_PASSWORD))
$headers=@{Authorization='Basic '+[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("admin:$password"))}
$response=Invoke-RestMethod "$GrafanaUrl/api/prometheus/grafana/api/v1/rules" -Headers $headers
$record=@{observedAt=(Get-Date -Format o);response=$response}
$record | ConvertTo-Json -Depth 50 | Set-Content "docs/evidence/alert-state-$Label.json"
$response.data.groups.rules | Select-Object name,state,health,lastEvaluation | Format-Table
Remove-Variable secret,password,headers
