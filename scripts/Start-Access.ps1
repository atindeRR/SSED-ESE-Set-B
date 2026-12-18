param([string]$Kubeconfig = ".runtime/kubeconfig")
$ErrorActionPreference = "Stop"
$resolvedConfig = (Resolve-Path $Kubeconfig).Path
foreach ($entry in @(@("backend","18081:8080"),@("prometheus","19090:9090"),@("grafana","13000:3000"))) {
    $service = $entry[0]
    $localPort = [int]($entry[1].Split(":")[0])
    if (Get-NetTCPConnection -LocalPort $localPort -State Listen -ErrorAction SilentlyContinue) { Write-Host "$localPort already listening; verify endpoint before reuse"; continue }
    $process = Start-Process kubectl -ArgumentList @("--kubeconfig", $resolvedConfig, "-n", "food-ordering", "port-forward", "service/$service", $entry[1]) -PassThru -WindowStyle Hidden -RedirectStandardOutput ".runtime/$service-forward.out.log" -RedirectStandardError ".runtime/$service-forward.err.log"
    Write-Host "$service port-forward PID $($process.Id)"
}
Write-Host "App: http://localhost:30080 | Prometheus: http://localhost:19090 | Grafana: http://localhost:13000"
