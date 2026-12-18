param([string]$Context='food-lab')
$options=@{}; if($env:OS -eq 'Windows_NT'){$options.WindowStyle='Hidden'}
foreach ($pair in 'frontend 8081:80','backend 18080:8080','prometheus 19090:9090','grafana 13000:3000') {
  $app,$ports=$pair.Split(' ')
  Start-Process kubectl @options -ArgumentList "--context $Context -n food-ordering port-forward svc/$app $ports" -RedirectStandardOutput "$app-forward.log" -RedirectStandardError "$app-errors.log" -PassThru |
    Select-Object Id,@{Name='Service';Expression={$app}}
}
