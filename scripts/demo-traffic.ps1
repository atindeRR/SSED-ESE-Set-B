param(
    [string] $BackendUrl = 'http://127.0.0.1:8081',
    [int] $Minutes = 4
)

$ErrorActionPreference = 'Stop'
$until = [DateTimeOffset]::Now.AddMinutes($Minutes)
while ([DateTimeOffset]::Now -lt $until) {
    $slow = Invoke-WebRequest "$BackendUrl/demo/slow" -TimeoutSec 10
    if ($slow.Content -ne 'Controlled latency sample') {
        throw 'Expected the demo endpoint to return the controlled latency sample.'
    }

    $errorSample = Invoke-WebRequest "$BackendUrl/demo/error" -SkipHttpErrorCheck -TimeoutSec 10
    if ($errorSample.StatusCode -ne 503) {
        throw "Expected demo HTTP 503 but received $($errorSample.StatusCode)."
    }
}
