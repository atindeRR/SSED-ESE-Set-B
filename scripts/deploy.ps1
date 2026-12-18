$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$ns = 'food-ordering'
kubectl apply -f k8s/00-namespace.yaml
function Install-FoodSecret($name,$keys) {
    $found = kubectl get secret $name -n $ns --ignore-not-found -o name
    if (!$found) {
        $lines = foreach ($key in $keys) {
            $value = if ($key -eq 'MYSQL_USER') { 'foodapp' } else {
                [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(24))
            }
            "$key=$value"
        }
        $data = @{}
        foreach ($line in $lines) {
            $key,$value = $line.Split('=',2)
            $data[$key] = $value
        }
        @{apiVersion='v1';kind='Secret';metadata=@{name=$name;namespace=$ns};stringData=$data} |
            ConvertTo-Json -Depth 5 -Compress | kubectl create -f -
    }
}
Install-FoodSecret db-login @('MYSQL_USER','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD')
Install-FoodSecret grafana-login @('GRAFANA_PASSWORD')
$maps = @{
 'prom-config'='prometheus/prometheus.yml'
 'datasources'='grafana/provisioning/datasource.yaml'
 'dashboards'='grafana/provisioning/provider.yaml'
 'alerting'='grafana/provisioning/alert.yaml'
 'food-dashboard'='grafana/dashboards/food-ordering-performance.json'
}
foreach ($entry in $maps.GetEnumerator()) {
 kubectl create configmap $entry.Key -n $ns --from-file=$($entry.Value) --dry-run=client -o yaml | kubectl apply -f -
}
kubectl apply -f k8s
