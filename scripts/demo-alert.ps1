param(
    [string]$Kubeconfig = '.tools/kubeconfig',
    [ValidateRange(180, 600)] [int]$Seconds = 240
)

$ErrorActionPreference = 'Stop'
$api = 'http://127.0.0.1:8080/api/orders'
$kubectl = @('--kubeconfig', $Kubeconfig, '-n', 'food-ordering')

function Invoke-DemoSql([string]$Sql) {
    $Sql | kubectl @kubectl exec -i deployment/mysql -- sh -ec 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql -uroot $MYSQL_DATABASE'
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not execute the MySQL demo SQL.'
    }
}

# The trigger uses a dedicated name and is scoped to this assignment's database.
Invoke-DemoSql @'
DELIMITER //
CREATE TRIGGER ssed_latency_drill BEFORE INSERT ON demo_orders FOR EACH ROW
BEGIN
    IF JSON_CONTAINS(NEW.items, '{"id": -1}') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Controlled Set B demo error';
    ELSE
        DO SLEEP(2);
    END IF;
END//
DELIMITER ;
'@

try {
    $deadline = (Get-Date).AddSeconds($Seconds)
    $count = 0
    while ((Get-Date) -lt $deadline) {
        if ($count % 15 -eq 0) {
            $errorResponse = Invoke-WebRequest -Uri $api -Method Post -ContentType 'application/json' `
                -Body '{"items":[{"id":-1}]}' -SkipHttpErrorCheck -TimeoutSec 15
            if ($errorResponse.StatusCode -ne 500) {
                throw "Expected HTTP 500 for the drill order, received $($errorResponse.StatusCode)."
            }
            Write-Output 'Injected a controlled HTTP 500.'
        }
        $response = Invoke-RestMethod -Uri $api -Method Post -ContentType 'application/json' `
            -Body '{"items":[{"id":1,"name":"Latency drill"}]}' -TimeoutSec 15
        if ($response.orderId -notmatch '^FOOD-') {
            throw 'The delayed order returned an unexpected response.'
        }
        $count++
        if ($count % 15 -eq 0) {
            Write-Output "Delayed orders accepted: $count"
        }
    }
    Write-Output "Total delayed orders accepted: $count"
} finally {
    Invoke-DemoSql 'DROP TRIGGER ssed_latency_drill;'
}
