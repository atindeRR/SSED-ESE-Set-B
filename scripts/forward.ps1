param([ValidateSet("frontend","backend","prometheus","grafana")][string[]]$Service = @("frontend","backend","prometheus","grafana"))
$ErrorActionPreference = "Stop"
$ports = @{frontend='18080:80'; backend='18081:8080'; prometheus='19090:9090'; grafana='13000:3000'}
$work = Join-Path $PSScriptRoot "../.work"
New-Item -ItemType Directory -Force -Path $work | Out-Null
foreach ($name in $Service) {
    $port = [int]($ports[$name].Split(':')[0])
    # After a rollout, kubectl may still listen until its first request to the deleted Pod.
    if ($name -eq 'backend' -and $Service.Count -eq 1) {
        $listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
        if ($listeners.Port -contains $port) {
            try {
                $health = Invoke-RestMethod "http://127.0.0.1:$port/health" -TimeoutSec 4
                if ($health.status -eq 'ok') { Write-Output "Backend is already online at port $port"; continue }
            } catch { Start-Sleep -Seconds 2 }
        }
    }
    $taken = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners() |
        Where-Object Port -eq $port
    if ($taken) { Write-Warning "Port $port is already in use. Skipping $name."; continue }
    $process = Start-Process -FilePath kubectl -ArgumentList @('-n','food-ordering','port-forward','--address=127.0.0.1',"svc/$name",$ports[$name]) -WindowStyle Hidden -PassThru -RedirectStandardError "$work/$name.err" -RedirectStandardOutput "$work/$name.out"
    Write-Output "$name http://127.0.0.1:$port (kubectl PID $($process.Id))"
}
