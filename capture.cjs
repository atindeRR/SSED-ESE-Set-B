const {chromium}=require('playwright-core');
const fs=require('node:fs');
const prom='http://127.0.0.1:19090',graf='http://127.0.0.1:13001';
const queries=require('./grafana/dashboard.json').panels.map(p=>p.targets[0].expr);
async function save(name,url){
 const json=await (await fetch(url)).json();
 fs.writeFileSync('evidence/'+name+'.json',JSON.stringify(json,null,2));
 return json;
}
(async()=>{
 const browser=await chromium.launch({channel:'chrome'});
 try{
 const page=await browser.newPage({viewport:{width:1440,height:1000}});
 async function snap(name,url){
   if(url) await page.goto(url);
   await page.waitForTimeout(2400);
   console.log(name,(await page.locator('body').innerText()).slice(-330));
   await page.screenshot({path:'evidence/'+name+'.png',fullPage:true});
 }
 if(!process.argv[2]){
 await page.goto('http://127.0.0.1:30185');
 await page.locator('button').first().click();
 await page.getByText(/FOOD-/).waitFor();
 await snap('order');
 await save('targets',prom+'/api/v1/targets');
 await snap('targets',prom+'/targets');
 for(const [i,q] of queries.slice(0,3).entries()){
  const expr=encodeURIComponent(q);
  console.log((await save('query'+(i+1),prom+'/api/v1/query?query='+expr)).data.result);
  await snap('query'+(i+1),prom+'/query?g0.expr='+expr+'&g0.tab=1&g0.range_input=15m');
 }
 }
 const rule=await save('alert-'+(process.argv[2]||'initial'),graf+'/api/prometheus/grafana/api/v1/rules');
 console.log(rule.data.groups[0].rules[0].state);
 await snap('dashboard',graf+'/d/foodperf/food-ordering-application-performance?from=now-10m&to=now&kiosk');
 await snap('alert',graf+'/alerting/grafana/foodslow/view');
 }finally{await browser.close()}
})();
