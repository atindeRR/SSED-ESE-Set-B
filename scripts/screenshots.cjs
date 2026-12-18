const { chromium } = require('playwright');
(async()=>{
 const browser=await chromium.launch({headless:true});
 try{
 const page=await browser.newPage({viewport:{width:1440,height:1000}});
 const shot=async(url,name)=>{await page.goto(url,{waitUntil:'domcontentloaded'});await page.waitForTimeout(3500);await page.screenshot({path:'evidence/'+name+'.png',fullPage:true});};
 await page.goto('http://127.0.0.1:8088');
 await page.getByRole('button',{name:'Place demo order'}).first().click();
 await page.getByText(/Demo order received/).waitFor();
 await page.screenshot({path:'evidence/application-order.png',fullPage:true});
 await shot('http://127.0.0.1:9090/targets','prometheus-targets');
 const queries=require('fs').readFileSync('prometheus/queries.promql','utf8').trim().split('\n');
 for(let i=0;i<3;i++)await shot('http://127.0.0.1:9090/graph?g0.expr='+encodeURIComponent(queries[i])+'&g0.tab=1','promql-'+(i+1));
 await page.goto('http://127.0.0.1:3000/login');
 await page.locator('input[name="user"]').fill('admin');
 await page.locator('input[name="password"]').fill(process.env.GRAFANA_PASSWORD);
 await page.getByRole('button',{name:'Log in'}).click();
 await page.waitForTimeout(2500);
 await shot('http://127.0.0.1:3000/d/food-performance/food-ordering-application-performance','grafana-dashboard');
 await shot('http://127.0.0.1:3000/alerting/list','grafana-alert');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
