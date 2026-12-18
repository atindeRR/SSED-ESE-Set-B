param([string]$Kubeconfig = '.tools/kubeconfig')

$ErrorActionPreference = 'Stop'
$cluster = @('--kubeconfig', $Kubeconfig)
$namespace = $cluster + @('-n', 'food-ordering')

function Invoke-LabKubectl {
    kubectl @args
    if ($LASTEXITCODE -ne 0) {
        throw "kubectl failed with exit code $LASTEXITCODE."
    }
}

function New-LabSecret([string]$Name, [hashtable]$Values) {
    $existing = Invoke-LabKubectl @namespace get secret $Name --ignore-not-found -o name
    if ($existing) {
        return
    }

    # Send the Secret through stdin so credential values are absent from command arguments.
    $secret = @{
        apiVersion = 'v1'
        kind = 'Secret'
        type = 'Opaque'
        metadata = @{ name = $Name; namespace = 'food-ordering' }
        stringData = $Values
    }
    $secret | ConvertTo-Json -Depth 6 -Compress | kubectl @namespace create -f -
    if ($LASTEXITCODE -ne 0) {
        throw "Could not create Secret $Name."
    }
}

Invoke-LabKubectl @cluster apply -f k8s/00-namespace.yaml
New-LabSecret 'food-ordering-db' @{
    MYSQL_USER = 'food'
    MYSQL_PASSWORD = [guid]::NewGuid().ToString('N')
    MYSQL_ROOT_PASSWORD = [guid]::NewGuid().ToString('N')
}
New-LabSecret 'grafana-admin' @{ password = [guid]::NewGuid().ToString('N') }

Invoke-LabKubectl @cluster apply -f k8s/01-configmap.yaml -f k8s/03-database-pvc.yaml -f k8s/04-database.yaml
Invoke-LabKubectl @cluster apply -k monitoring
Invoke-LabKubectl @namespace rollout status deployment/mysql --timeout=600s
Invoke-LabKubectl @cluster apply -k k8s

foreach ($deployment in @('backend', 'frontend', 'prometheus', 'grafana', 'kube-state-metrics')) {
    Invoke-LabKubectl @namespace rollout status "deployment/$deployment" --timeout=300s
}
Invoke-LabKubectl @namespace get 'pods,svc,pvc' -o wide
