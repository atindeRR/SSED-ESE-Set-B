$ErrorActionPreference = 'Stop'
$path = Join-Path $PSScriptRoot '../k8s/credentials.env'
if (Test-Path -LiteralPath $path) { Write-Output 'Keeping existing credentials.'; return }
function New-FoodPassword {
    $bytes = New-Object byte[] 24
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [Convert]::ToBase64String($bytes)
}
@("MYSQL_USER=food", "MYSQL_PASSWORD=$(New-FoodPassword)", "MYSQL_ROOT_PASSWORD=$(New-FoodPassword)") |
    Set-Content -Encoding ascii -LiteralPath $path
Write-Output 'Generated local MySQL credentials. Keep this file with the PVC and out of Git.'
