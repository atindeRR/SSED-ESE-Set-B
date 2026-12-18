<#
.SYNOPSIS
Generates controlled HTTP traffic against the Food Ordering application for
Prometheus PromQL verification and Grafana latency alert demonstration.

.PARAMETER BaseUrl
Reachable application base URL (default: http://localhost:8085).

.PARAMETER Mode
Traffic profile: normal | errors | latency

.PARAMETER DurationSeconds
Duration in seconds for 'latency' mode (default: 165).

.PARAMETER Count
Number of requests for 'normal' or 'errors' mode (default: 30).
#>
param(
  [string]$BaseUrl = "http://localhost:8085",
  [ValidateSet("normal", "errors", "latency")]
  [string]$Mode = "normal",
  [int]$DurationSeconds = 165,
  [int]$Count = 30
)

$ErrorActionPreference = "Continue"

Write-Host "Running traffic mode '$Mode' against $BaseUrl ..."

if ($Mode -eq "normal") {
  for ($i = 1; $i -le $Count; $i++) {
    try {
      $null = Invoke-RestMethod -Uri "$BaseUrl/health" -Method Get -TimeoutSec 5
      $menu = Invoke-RestMethod -Uri "$BaseUrl/api/menu" -Method Get -TimeoutSec 5
      if ($i % 5 -eq 0 -and $menu.Count -gt 0) {
        $item = $menu[$i % $menu.Count]
        $payload = @{
          customerName = "LoadTestUser-$i"
          items = @(@{ id = $item.id; name = $item.name; price = $item.price; quantity = 1 })
        } | ConvertTo-Json -Depth 4
        $null = Invoke-RestMethod -Uri "$BaseUrl/api/orders" -Method Post -ContentType "application/json" -Body $payload -TimeoutSec 5
      }
      $null = Invoke-RestMethod -Uri "$BaseUrl/api/orders" -Method Get -TimeoutSec 5
    } catch {
      Write-Warning "Request $i failed: $_"
    }
    Start-Sleep -Milliseconds 150
  }
  Write-Host "Completed $Count normal traffic iterations."
}
elseif ($Mode -eq "errors") {
  for ($i = 1; $i -le $Count; $i++) {
    try {
      $resp = Invoke-WebRequest -Uri "$BaseUrl/api/error-test" -Method Get -UseBasicParsing -TimeoutSec 5
      Write-Host "[$i] Status: $($resp.StatusCode)"
    } catch {
      if ($_.Exception.Response) {
        $code = [int]$_.Exception.Response.StatusCode
        Write-Host "[$i] Controlled 5xx Status: $code"
      } else {
        Write-Warning "[$i] Error: $_"
      }
    }
    Start-Sleep -Milliseconds 150
  }
  Write-Host "Completed $Count controlled 5xx error requests."
}
elseif ($Mode -eq "latency") {
  $end = (Get-Date).AddSeconds($DurationSeconds)
  $n = 0
  while ((Get-Date) -lt $end) {
    $n++
    try {
      $sw = [System.Diagnostics.Stopwatch]::StartNew()
      $null = Invoke-RestMethod -Uri "$BaseUrl/api/menu?delayMs=1600" -Method Get -TimeoutSec 10
      $sw.Stop()
      if ($n % 5 -eq 0) {
        Write-Host "[$(Get-Date -Format 'HH:mm:ss')] Slow request #$n took $($sw.ElapsedMilliseconds) ms"
      }
    } catch {
      Write-Warning "Slow request #$n failed: $_"
    }
    Start-Sleep -Milliseconds 200
  }
  Write-Host "Completed latency test ($n slow requests over $DurationSeconds seconds)."
}
