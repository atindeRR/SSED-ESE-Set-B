param([string]$Context='kind-food-ordering')
$ErrorActionPreference='Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
function K {
    $stdin = @($input)
    $output = if ($stdin.Count) { $stdin | & kubectl --context $Context @args } else { & kubectl --context $Context @args }
    if($LASTEXITCODE -ne 0){throw 'kubectl persistence command failed'}
    $output
}
$marker = [Guid]::NewGuid().ToString()
$sql = "CREATE TABLE IF NOT EXISTS verification_evidence (marker VARCHAR(36) PRIMARY KEY); INSERT INTO verification_evidence VALUES ('$marker');"
$sql | K -n food-ordering exec -i deployment/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE"'
$old = (K -n food-ordering get pods -l app=mysql -o json | ConvertFrom-Json).items[0].metadata.uid
K -n food-ordering delete pod -l app=mysql
K -n food-ordering wait --for=condition=Ready pod -l app=mysql --timeout=300s
K -n food-ordering rollout status deployment/mysql --timeout=300s
$new = (K -n food-ordering get pods -l app=mysql -o json | ConvertFrom-Json).items[0].metadata.uid
$result = "SELECT marker FROM verification_evidence WHERE marker='$marker';" | K -n food-ordering exec -i deployment/mysql -- sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -u "$MYSQL_USER" "$MYSQL_DATABASE"'
if ($old -eq $new -or ($result -join '') -notmatch $marker) { throw 'Persistence verification failed' }
$summary="PASS: Marker $marker survived MySQL pod replacement. Old UID=$old New UID=$new"
$summary | Set-Content docs/evidence/mysql-persistence.txt -Encoding UTF8
$summary
