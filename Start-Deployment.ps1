$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    wsl.exe -d Ubuntu -- bash scripts/deploy.sh
    if ($LASTEXITCODE) { throw 'Check reports/deploy.log' }
} finally { Pop-Location }
