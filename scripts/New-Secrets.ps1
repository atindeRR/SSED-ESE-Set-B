param([string]$Kubeconfig = ".runtime/kubeconfig")
$ErrorActionPreference = "Stop"
# Keep existing credentials: changing them would not update an initialized MySQL volume.
$existing = kubectl --kubeconfig $Kubeconfig -n food-ordering get secret food-secrets --ignore-not-found -o name
if ($LASTEXITCODE -ne 0) { throw "Cannot inspect namespace secrets" }
if ($existing) { Write-Host "Using existing food-secrets"; exit 0 }
New-Item -ItemType Directory -Force .runtime | Out-Null
function New-Password {
    $bytes = New-Object byte[] 24
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    [Convert]::ToBase64String($bytes)
}
$values = "MYSQL_PASSWORD=$(New-Password)`nMYSQL_ROOT_PASSWORD=$(New-Password)`nGRAFANA_ADMIN_PASSWORD=$(New-Password)`n"
$secretFile = Join-Path $PWD ".runtime/secrets.env"
[IO.File]::WriteAllText($secretFile, $values, (New-Object Text.UTF8Encoding($false)))
kubectl --kubeconfig $Kubeconfig -n food-ordering create secret generic food-secrets --from-env-file=$secretFile
if ($LASTEXITCODE -ne 0) { throw "Secret creation failed" }
Write-Host "Private credentials saved under ignored .runtime/secrets.env. Do not submit this file."
