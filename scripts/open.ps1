$ErrorActionPreference = 'Stop'
$processes = @()
try {
  foreach ($entry in @('frontend:80','backend:8080','prometheus:9090','grafana:3000')) {
    $service,$port = $entry.Split(':')
    $file = [IO.Path]::GetTempFileName()
    $proc = Start-Process kubectl -ArgumentList @('-n','food-ordering','port-forward','--address','127.0.0.1',"svc/$service",":$port") -NoNewWindow -PassThru -RedirectStandardOutput $file
    $processes += $proc
    $address = $null
    for ($i=0; $i -lt 60; $i++) {
      if ($proc.HasExited) { throw "Port forward failed for $service" }
      if ((Get-Content $file -Raw) -match 'Forwarding from (127\.0\.0\.1:\d+)') { $address=$Matches[1]; break }
      Start-Sleep -Milliseconds 300
    }
    if (!$address) { throw "No URL returned for $service" }
    $url = "http://$address"
    if ($service -eq 'backend') { $url += '/health' }
    Write-Host "$service  $url"
    if ($service -eq 'frontend') { Start-Process $url }
  }
  Read-Host 'Press Enter to stop these port forwards'
} finally {
  foreach ($p in $processes) { if (!$p.HasExited) { $p.Kill() } }
}
