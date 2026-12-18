const {chromium}=require("playwright");
(async()=>{
const b=await chromium.launch({channel:"chrome",headless:true,args:["--disable-gpu"]});
try {
const p=await b.newPage({viewport:{width:1500,height:1000}});
const snap=async name=>{await p.waitForTimeout(3000);await p.screenshot({path:"evidence/minikube-"+name+".png",timeout:90000})};
const app='http://127.0.0.1:18081',g='http://127.0.0.1:13001';
await p.goto(app);
await p.getByText('Veg Burger').waitFor();
await snap('frontend');
await p.getByRole('button').first().click();
await p.getByText(/Demo order received/).waitFor();
await snap('order');
await p.goto(app+'/api/menu');await snap('menu');
await p.goto('http://127.0.0.1:19091/targets');await snap('targets');
const queries=require('./grafana/dashboard.json').panels.slice(0,3).map(x=>x.targets[0].expr.replace(' or vector(0)',''));
for(const [i,q] of queries.entries()){
 await p.goto('http://127.0.0.1:19091/api/v1/query?query='+encodeURIComponent(q));await snap('query'+(i+1))
}
let pw=Buffer.from(require('child_process').execFileSync('kubectl',['--context','minikube','-n','monitoring','get','secret','grafana-login','-o','jsonpath={.data.password}']).toString(),'base64').toString();
const r=await p.request.post(g+'/login',{data:{user:'admin',password:pw}});
if(!r.ok())throw Error('Login failed');
await p.goto(g+'/d/campus-eats/food-ordering-application-performance?from=now-15m&to=now&kiosk');
await p.getByText('Backend Pod Availability').first().waitFor();await snap('dashboard');
await p.goto(g+'/alerting/list');await snap('alert');
console.log((await p.locator('body').innerText()).slice(-350))
}finally{await b.close()}
})()


