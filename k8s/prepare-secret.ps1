$ErrorActionPreference = 'Stop'

$envFile = Join-Path $PSScriptRoot '..\.env'
$templateFile = Join-Path $PSScriptRoot '02-secret.yaml'
$outputFile = Join-Path $PSScriptRoot '02-secret.local.yaml'

if (-not (Test-Path -LiteralPath $envFile)) {
    throw 'Missing repository .env. Copy .env.example to .env and set local database passwords first.'
}

$values = @{}
foreach ($line in Get-Content -LiteralPath $envFile) {
    if ($line -match '^\s*([^#=]+)=(.*)$') {
        $values[$matches[1].Trim()] = $matches[2].Trim()
    }
}

foreach ($name in @('MYSQL_USER', 'MYSQL_PASSWORD', 'MYSQL_ROOT_PASSWORD')) {
    if (-not $values.ContainsKey($name) -or [string]::IsNullOrWhiteSpace($values[$name])) {
        throw "Missing required variable $name in .env."
    }
}

$manifest = Get-Content -LiteralPath $templateFile -Raw
foreach ($name in @('MYSQL_USER', 'MYSQL_PASSWORD', 'MYSQL_ROOT_PASSWORD')) {
    $quoted = ConvertTo-Json -InputObject $values[$name] -Compress
    $manifest = $manifest.Replace("__${name}__", $quoted)
}

Set-Content -LiteralPath $outputFile -Value $manifest -Encoding utf8
Write-Output 'Generated ignored Kubernetes Secret manifest from .env.'
