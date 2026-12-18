$ErrorActionPreference = 'Stop'

$helper = Get-Command docker-credential-desktop -ErrorAction SilentlyContinue
if (-not $helper) {
    throw 'Docker Desktop credential helper is unavailable. Sign in to Docker Desktop before retrying.'
}

$startInfo = New-Object System.Diagnostics.ProcessStartInfo
$startInfo.FileName = $helper.Source
$startInfo.Arguments = 'get'
$startInfo.UseShellExecute = $false
$startInfo.RedirectStandardInput = $true
$startInfo.RedirectStandardOutput = $true
$startInfo.RedirectStandardError = $true
$startInfo.CreateNoWindow = $true
$process = New-Object System.Diagnostics.Process
$process.StartInfo = $startInfo
[void]$process.Start()
$process.StandardInput.WriteLine('https://index.docker.io/v1/')
$process.StandardInput.Close()
$credentialJson = $process.StandardOutput.ReadToEnd()
$null = $process.StandardError.ReadToEnd()
$process.WaitForExit()

if ($process.ExitCode -ne 0) {
    throw 'Docker Hub credentials were not available from Docker Desktop. Sign in and retry.'
}

$credential = $credentialJson | ConvertFrom-Json
if ([string]::IsNullOrWhiteSpace($credential.Username) -or [string]::IsNullOrWhiteSpace($credential.Secret)) {
    throw 'Docker Desktop returned no usable Docker Hub credential. Sign in and retry.'
}

$authBytes = [Text.Encoding]::UTF8.GetBytes("$($credential.Username):$($credential.Secret)")
$dockerConfig = @{
    auths = @{
        'https://index.docker.io/v1/' = @{
            username = $credential.Username
            password = $credential.Secret
            auth = [Convert]::ToBase64String($authBytes)
        }
    }
} | ConvertTo-Json -Depth 5 -Compress
$configBase64 = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($dockerConfig))
$manifest = @"
apiVersion: v1
kind: Secret
metadata:
  name: dockerhub-auth
  namespace: food-ordering
type: kubernetes.io/dockerconfigjson
data:
  .dockerconfigjson: $configBase64
"@

$outputFile = Join-Path $PSScriptRoot 'registry-secret.local.yaml'
Set-Content -LiteralPath $outputFile -Value $manifest -Encoding utf8
kubectl apply -f $outputFile
if ($LASTEXITCODE -ne 0) {
    throw 'Failed to apply the generated registry Secret.'
}
Write-Output 'Applied namespace-scoped Docker Hub image pull Secret. Credential values were not printed.'
