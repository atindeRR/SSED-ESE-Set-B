# Automated API Verification & Traffic Generation Script for SSED ESE Set B
param(
    [string]$FrontendUrl = "http://localhost:30180",
    [int]$TrafficRequests = 30
)

$ErrorActionPreference = "Stop"

Write-Host "=== 1. Verifying Frontend Homepage ==="
$homeResp = Invoke-WebRequest -Uri "$FrontendUrl/" -UseBasicParsing
Write-Host "Frontend Status: $($homeResp.StatusCode)"

Write-Host "`n=== 2. Verifying Menu API (/api/menu) ==="
$menu = Invoke-RestMethod -Uri "$FrontendUrl/api/menu" -Method Get
$menu | ConvertTo-Json -Depth 3

Write-Host "`n=== 3. Verifying Demo Order Submission (/api/orders) ==="
$orderBody = @{ items = @($menu[0]) } | ConvertTo-Json -Depth 3
$orderResp = Invoke-RestMethod -Uri "$FrontendUrl/api/orders" -Method Post -ContentType "application/json" -Body $orderBody
$orderResp | ConvertTo-Json -Depth 3

Write-Host "`n=== 4. Generating $TrafficRequests API requests for Prometheus & Grafana ==="
for ($i = 1; $i -le $TrafficRequests; $i++) {
    $null = Invoke-RestMethod -Uri "$FrontendUrl/api/menu" -Method Get
    if ($i % 5 -eq 0) {
        $null = Invoke-RestMethod -Uri "$FrontendUrl/api/orders" -Method Post -ContentType "application/json" -Body $orderBody
    }
}
Write-Host "Traffic generation complete."
