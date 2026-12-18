<#
.SYNOPSIS
Generates strong random MySQL and Grafana credentials locally and applies Kubernetes Secrets
without committing real passwords to Git.
#>
$ErrorActionPreference = "Stop"

function New-RandomPassword([int]$Length = 20) {
  $chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
  $bytes = New-Object byte[] $Length
  [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })
}

$mysqlUser = "food"
$mysqlPassword = New-RandomPassword 20
$mysqlRootPassword = New-RandomPassword 24
$grafanaPassword = New-RandomPassword 16

kubectl create namespace food-ordering --dry-run=client -o yaml | kubectl apply -f -
kubectl create namespace monitoring --dry-run=client -o yaml | kubectl apply -f -

kubectl create secret generic food-ordering-secret `
  --namespace food-ordering `
  --from-literal=MYSQL_USER="$mysqlUser" `
  --from-literal=MYSQL_PASSWORD="$mysqlPassword" `
  --from-literal=MYSQL_ROOT_PASSWORD="$mysqlRootPassword" `
  --from-literal=SPRING_DATASOURCE_USERNAME="$mysqlUser" `
  --from-literal=SPRING_DATASOURCE_PASSWORD="$mysqlPassword" `
  --dry-run=client -o yaml | kubectl apply -f -

kubectl create secret generic grafana-admin-secret `
  --namespace monitoring `
  --from-literal=GF_SECURITY_ADMIN_USER="admin" `
  --from-literal=GF_SECURITY_ADMIN_PASSWORD="$grafanaPassword" `
  --dry-run=client -o yaml | kubectl apply -f -

Write-Host "Applied 'food-ordering-secret' in 'food-ordering' and 'grafana-admin-secret' in 'monitoring'."
