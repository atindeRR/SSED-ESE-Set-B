const {chromium}=require('./.local/node_modules/playwright-core');
const fs=require('fs'), assert=require('assert/strict');
async function application(page) {
  const url='http://127.0.0.1:18081';
  const request=page.waitForResponse(url+'/api/menu');
  await page.goto(url);
  const menu=await (await request).json();
  assert.equal(menu.length,3);
  await page.getByText(menu[0].name).waitFor();
  await page.screenshot({path:'evidence/menu.png'});
  const result=page.waitForResponse(url+'/api/orders');
  await page.getByRole('button',{name:'Place demo order'}).first().click();
  const response=await result, order=await response.json();
  assert.equal(response.status(),200);
  assert.deepEqual(order.items,[menu[0]]);
  await page.getByText(order.orderId,{exact:false}).waitFor();
  await page.screenshot({path:'evidence/order.png'});
  fs.writeFileSync('evidence/order.json',JSON.stringify({url,menu,status:response.status(),order},null,2));
  console.log(order.orderId);
}
(async()=>{
  const browser=await chromium.launch({
    ...(process.platform==='linux'?{executablePath:'/usr/bin/chromium'}:{channel:'chrome'}),
    args:['--disable-gpu','--disable-background-networking','--disable-dev-shm-usage']
  });
  try {
    const page=await browser.newPage({viewport:{width:1440,height:900}});
    if(process.argv[2]==='monitor') await require('./monitor.cjs')(page);
    else await application(page);
  } finally {await browser.close()}
})();
