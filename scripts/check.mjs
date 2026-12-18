import assert from 'node:assert/strict';
import {setTimeout as pause} from 'node:timers/promises';
const [mode='smoke',base='http://127.0.0.1:8081',seconds='60',workers='1',count='2000']=process.argv.slice(2);
const api=process.env.BACKEND_URL || 'http://127.0.0.1:18080';
const prom=process.env.PROM_URL || 'http://127.0.0.1:19090';
async function request(url,options={},status=200) {
  assert.match(url,/^http:\/\/(localhost|127\.0\.0\.1):\d+\//);
  const response=await fetch(url,{redirect:'error',signal:AbortSignal.timeout(10000),...options});
  assert.equal(response.status,status,url);
  return response.text();
}
const menu=base+'/api/menu';
if(mode==='smoke'){
  assert.match(await request(base+'/'),/app-root/);
  const items=JSON.parse(await request(menu));
  assert.ok(items.length && items[0].name && items[0].price>0);
  console.log('Menu',items);
  const post=(body,status=200,type='application/json')=>request(base+'/api/orders',
    {method:'POST',body,headers:{'Content-Type':type}},status);
  const order=JSON.parse(await post(JSON.stringify({items:[items[0]]})));
  assert.match(order.orderId,/^FOOD-[a-f0-9-]+$/);
  assert.deepEqual(order.items,[items[0]]);
  assert.equal(order.message,'Demo order received');
  console.log('Order',order);
  for(const body of ['{}','{"items":[]}','{"items":[{}]}','{"items":[{"id":99}]}','{"items":[{"id":1,"quantity":0}]}','{"items":[{"id":1,"quantity":-1}]}','{']){
    await post(body,400);
    console.log(400,body);
  }
  await post('{}',415,'text/plain');
  console.log('415 text/plain');
  const health=JSON.parse(await request(api+'/health'));
  assert.equal(health.status,'ok');
  console.log('Health',health);
  const metrics=await request(api+'/actuator/prometheus');
  for(const suffix of ['count','sum','bucket']){
    const line=metrics.split('\n').find(l=>l.startsWith('http_server_requests_seconds_'+suffix+'{') && l.includes('uri="/api/menu"'));
    assert.ok(line,suffix);
    console.log(line);
  }
} else if(mode==='queries'){
  const targets=JSON.parse(await request(prom+'/api/v1/targets')).data.activeTargets;
  const target=targets.find(t=>t.labels.job==='food-ordering-backend');
  console.log(target);
  assert.equal(target.health,'up');
  const dashboard=JSON.parse(await (await import('node:fs/promises')).readFile(new URL('../monitoring/food-ordering-performance.json',import.meta.url)));
  for(const query of ['sum(rate(http_server_requests_seconds_count[5m]))','histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))','sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))',...dashboard.panels.map(p=>p.targets[0].expr)]){
    const result=JSON.parse(await request(prom+'/api/v1/query?query='+encodeURIComponent(query)));
    console.log(query,JSON.stringify(result.data.result));
  }
} else {
  assert.ok(['traffic','slow'].includes(mode));
  for(const [n,max] of [[seconds,900],[workers,4],[count,10000]]) assert.ok(Number.isInteger(+n)&&n>0&&n<=max);
  const end=Date.now()+1000*seconds;
  let sent=0,ok=0,failed=0;
  await Promise.all(Array.from({length:+workers},async()=>{
    while(Date.now()<end && sent<count){
      sent++;
      try{await request(mode==='slow'?api+'/api/demo/slow':menu);ok++}
      catch(e){if(!failed) console.error(e.message);failed++}
      await pause(500);
    }
  }));
  console.log({sent,ok,failed});
  if(failed) process.exitCode=1;
}
