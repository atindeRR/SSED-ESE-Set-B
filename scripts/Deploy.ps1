param([string]$Kubeconfig = ".runtime/kubeconfig")
$ErrorActionPreference = "Stop"
function Invoke-Kubectl {
    & kubectl --kubeconfig $Kubeconfig @args
    if ($LASTEXITCODE -ne 0) { throw "kubectl failed: $args" }
}
Invoke-Kubectl apply -f k8s/00-namespace.yaml
& powershell -NoProfile -ExecutionPolicy Bypass -File scripts/New-Secrets.ps1 -Kubeconfig $Kubeconfig
if ($LASTEXITCODE -ne 0) { throw "Secret initialization failed" }
Invoke-Kubectl apply -k k8s
Invoke-Kubectl apply -k .
foreach ($name in @("mysql", "backend", "frontend", "prometheus", "grafana", "kube-state-metrics")) {
    Invoke-Kubectl -n food-ordering rollout status deployment/$name --timeout=300s
}
