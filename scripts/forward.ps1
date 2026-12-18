param([string[]]$Services=@('frontend','backend','prometheus','grafana'))
$env:TEMP='D:\ese\tmp'
$env:TMP=$env:TEMP
$env:KUBECONFIG='D:\ese\.kube\config'
$ports=@{frontend='8081:80';backend='18080:8080';prometheus='9090:9090';grafana='3000:3000'}
foreach($svc in $Services){
 if(!$ports.ContainsKey($svc)){throw "Unknown service $svc"}
 $ns=if($svc -in 'backend','frontend'){'food-ordering'}else{'monitoring'}
 $log="D:\ese\logs\setb-$svc"
 if(![IO.Path]::GetFullPath($log).StartsWith('D:\ese\logs\')){throw 'Unexpected log path'}
 $process=Start-Process -FilePath (Get-Command kubectl.exe).Source -ArgumentList @('--cache-dir=D:\ese\.kube\cache','--context=kind-ssed-ese','-n',$ns,'port-forward',"svc/$svc",$ports[$svc]) -WindowStyle Hidden -RedirectStandardOutput "$log.out" -RedirectStandardError "$log.err" -PassThru
 "$svc $($process.Id) $($ports[$svc])"
}
