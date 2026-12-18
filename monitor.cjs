const fs=require('fs');
const {execFileSync}=require('child_process');
const queries=["sum(rate(http_server_requests_seconds_count[5m]))","histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))","sum(rate(http_server_requests_seconds_count{status=~\"5..\"}[5m]))","up{job=\"food-ordering-spring\"}"];
module.exports=async page=>{
  page.setDefaultTimeout(60000);
  const prom='http://127.0.0.1:19090', graf='http://127.0.0.1:13000';
  const save=(name,data)=>fs.writeFileSync('evidence/'+name+'.json',JSON.stringify(data,null,2));
  const shot=async name=>{
    await page.waitForTimeout(2500);
    await page.screenshot({path:'evidence/'+name+'.png',fullPage:true});
    console.log(name,(await page.locator('body').innerText()).slice(-300));
  };
  const password=Buffer.from(execFileSync('docker',['exec','setb-k3s','kubectl','-n','food-ordering','get','secret','grafana-auth','-o','jsonpath={.data.password}']).toString(),'base64').toString();
  const login=await page.request.post(graf+'/login',{data:{user:'admin',password}});
  if(!login.ok()) throw Error('Grafana login '+login.status());
  const api=async path=>{const res=await page.request.get(graf+path);if(!res.ok())throw Error(path+' '+res.status());return res.json()};
  const rules=async()=>await api('/api/prometheus/grafana/api/v1/rules');
  const status=async()=>{
    const result=await rules();
    const rule=result.data.groups.flatMap(g=>g.rules).find(r=>r.name.includes('Food API'));
    console.log(rule?.state,rule?.health,rule?.lastError);
    save('alert-'+rule?.state,result);
    return rule?.state;
  };
  await status();
  save('dashboard-export',(await api('/api/dashboards/uid/food-performance')).dashboard);
  save('rule',await api('/api/v1/provisioning/alert-rules/food-p95'));
  if(!process.argv[3]){
    await page.goto(prom+'/targets');
    await page.getByText('UP',{exact:true}).first().waitFor({timeout:12000}).catch(()=>{});
    await shot('targets');
    for(const [i,query] of queries.slice(0,3).entries()){
      const result=await (await page.request.get(prom+'/api/v1/query',{params:{query}})).json();
      save('query-'+(i+1),{query,result});
      await page.goto(prom+'/graph?g0.expr='+encodeURIComponent(query)+'&g0.tab=1&g0.range_input=15m');
      await page.waitForTimeout(1300);
      await shot('query-'+(i+1));
    }
  }
  await page.goto(graf+'/d/food-performance/food-ordering-application-performance?from=now-10m&to=now&kiosk');
  await page.getByText('HTTP request rate',{exact:true}).first().waitFor();
  await page.waitForTimeout(5000);
  await shot('dashboard');
  for(let n=0;n<25;n++){
    if(await status()==='firing') break;
    await page.waitForTimeout(8000);
  }
  await page.goto(graf+'/alerting/grafana/food-p95/view');
  await page.waitForTimeout(6000);
  await shot('alert');
  await status();
};
