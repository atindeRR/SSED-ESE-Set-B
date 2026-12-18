param([string]$BaseUrl = 'http://localhost:8080', [int]$Seconds = 360, [switch]$Slow)
$ErrorActionPreference = 'Stop'
$until = (Get-Date).AddSeconds($Seconds)
$count = 0
while ((Get-Date) -lt $until) {
    $path = if ($Slow) { '/api/demo/slow' } else { '/api/menu' }
    Invoke-RestMethod "$BaseUrl$path" -TimeoutSec 10 | Out-Null
    if (-not $Slow -and $count % 10 -eq 0) {
        Invoke-RestMethod "$BaseUrl/api/orders" -Method Post -ContentType application/json -Body '{"items":[{"id":1,"name":"Margherita Pizza","price":249}]}' | Out-Null
    }
    $count++
    Start-Sleep -Milliseconds 200
}
Write-Output "Completed $count requests; Slow=$Slow"
