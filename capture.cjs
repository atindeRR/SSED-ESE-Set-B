const {chromium}=require("playwright");
(async()=>{
const b=await chromium.launch({channel:"chrome",headless:true,args:["--disable-gpu"]});
try {
const p=await b.newPage({viewport:{width:1500,height:1000}});
const snap=async name=>{await p.waitForTimeout(3000);await p.screenshot({path:"evidence/"+name+".png",timeout:90000})};
const app='http://127.0.0.1:18080',g='http://127.0.0.1:13000';
await p.goto(app);
await p.getByText('Veg Burger').waitFor();
await snap('frontend');
await p.getByRole('button').first().click();
await p.getByText(/Demo order received/).waitFor();
await snap('order');
await p.goto(app+'/api/menu');await snap('menu');
await p.goto('http://127.0.0.1:19090/targets');await snap('targets');
let pw=require('fs').readFileSync('.env','utf8').match(/^GF_SECURITY_ADMIN_PASSWORD=(.+)$/m)[1].trim();
const r=await p.request.post(g+'/login',{data:{user:'admin',password:pw}});
if(!r.ok())throw Error('Login failed');
await p.goto(g+'/d/campus-eats/food-ordering-application-performance?from=now-15m&to=now&kiosk');
await p.getByText('Backend Pod Availability').first().waitFor();await snap('dashboard');
await p.goto(g+'/alerting/list');await snap('alert');
console.log((await p.locator('body').innerText()).slice(-350))
}finally{await b.close()}
})()

