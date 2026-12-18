param([string]$Context='food-lab',[string]$Base='http://127.0.0.1:8081')
$ErrorActionPreference='Stop'
if ($Base -notmatch '^http://(localhost|127\.0\.0\.1):\d+$') { throw 'Use loopback port forwarding' }
function Invoke-DatabaseCluster {
  kubectl --context $Context -n food-ordering @args
  if ($LASTEXITCODE) { throw "Failed $args" }
}
$item=(Invoke-RestMethod "$Base/api/menu" -TimeoutSec 10)[0]
$body=@{items=@($item)} | ConvertTo-Json -Depth 4
$id=(Invoke-RestMethod "$Base/api/orders" -Body $body -Method Post -ContentType application/json -TimeoutSec 10).orderId
if ($id -cnotmatch '^FOOD-[0-9a-f-]+$') {throw 'Unexpected order ID'}
function Confirm-Order {
  Invoke-DatabaseCluster get pod -l app=mysql
  Invoke-DatabaseCluster get pvc mysql-data
  $row="SELECT order_id,items FROM orders WHERE order_id='$id';" |
    kubectl --context $Context -n food-ordering exec -i deploy/mysql -- sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -h127.0.0.1 -u$MYSQL_USER $MYSQL_DATABASE -N'
  if ($LASTEXITCODE -or $row -notmatch $id) {throw "Missing $id"}
  $row
}
Confirm-Order
Invoke-DatabaseCluster rollout restart deploy/mysql
Invoke-DatabaseCluster rollout status deploy/mysql --timeout=300s
Invoke-DatabaseCluster rollout status deploy/backend --timeout=120s
Confirm-Order
node "$PSScriptRoot/check.mjs" smoke $Base
if($LASTEXITCODE){throw 'Recovery check failed'}
