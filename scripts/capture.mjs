// Windows Node 24 and Chrome. Pass the Grafana password only over stdin.
import fs from 'node:fs'
import {spawn} from 'node:child_process'
import os from 'node:os'
import path from 'node:path'
import {pathToFileURL} from 'node:url'
const dir=fs.mkdtempSync(path.join(os.tmpdir(),'food-browser-'))
const chrome=spawn('C:/Program Files/Google/Chrome/Application/chrome.exe',['--headless=new','--remote-debugging-pipe','--no-first-run','--user-data-dir='+dir],{stdio:['ignore','ignore','ignore','pipe','pipe']})
let buf='', id=0, sessionId
const calls=new Map()
chrome.stdio[4].setEncoding('utf8').on('data',chunk=>{
 buf+=chunk
 while(buf.includes('\0')){
  const end=buf.indexOf('\0'), msg=JSON.parse(buf.slice(0,end))
  buf=buf.slice(end+1)
  calls.get(msg.id)?.(msg.result)
  calls.delete(msg.id)
 }
})
const call=(method,params={})=>new Promise(resolve=>{
 calls.set(++id,resolve)
 chrome.stdio[3].write(JSON.stringify({id,method,params,sessionId})+'\0')
})
const sleep=ms=>new Promise(r=>setTimeout(r,ms))
const read=f=>fs.readFileSync(f,'utf8').trim()
const run=async expression=>(await call('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true}))?.result.value
async function go(url,ms=2500){
 await call('Page.navigate',{url})
 await sleep(ms)
}
async function snap(name){
 const body=await run('document.body.innerText')
 console.log(name,body?.slice(0,110))
 const shot=await call('Page.captureScreenshot',{format:'png'})
 fs.writeFileSync('screenshots/'+name+'.png',Buffer.from(shot.data,'base64'))
}
const timeout=setTimeout(()=>{chrome.kill();process.exit(1)},150000)
try {
 const {targetId}=await call('Target.createTarget',{url:'about:blank'})
 sessionId=(await call('Target.attachToTarget',{targetId,flatten:true})).sessionId
 await call('Emulation.setDeviceMetricsOverride',{width:1550,height:1050,deviceScaleFactor:1,mobile:false})
 if(process.argv.includes('public')){
  for(const [key,url] of Object.entries({ci:JSON.parse(read('reports/ci.json')).html_url,frontend:'https://hub.docker.com/r/ashutoshshukla9335/food-frontend/tags',backend:'https://hub.docker.com/r/ashutoshshukla9335/food-backend/tags'})){
   await go(url,7000);await snap(key)
  }
 }else{
 const {frontend,backend,prometheus,grafana}=Object.fromEntries(read('reports/ports').split('\n').map(l=>l.split('=')))
 for(const name of ['pods','services','pvc']){
  await go(pathToFileURL(path.resolve('reports/'+name+'.txt')).href,500);await snap(name)
 }
 await go(frontend);await snap('menu')
 await run('document.querySelector("button").click()');await sleep(1200)
 if(!await run('document.body.innerText.includes("FOOD-")'))throw Error('order missing')
 await snap('order')
 await go(backend+'/health',700);await snap('health')
 await go(prometheus+'/targets');await snap('targets')
 for(const [i,q] of JSON.parse(read('prometheus/queries.json')).slice(0,3).entries()){
  await go(prometheus+'/query?g0.expr='+encodeURIComponent(q)+'&g0.tab=1&g0.range_input=15m')
  await snap('query'+(i+1))
 }
 await go(grafana+'/login')
 const pw=read(0)
 const ok=await run('fetch("/login",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({user:"admin",password:'+JSON.stringify(pw)+'})}).then(r=>r.ok)')
 if(!ok)throw Error('login failed')
 await go(grafana+'/d/food/food-ordering-application-performance?from=now-5m&to=now&kiosk',6500);await snap('dashboard')
 await go(grafana+'/alerting/grafana/foodslow/view',4000);await snap('alert')
 }
}finally{
 clearTimeout(timeout)
 chrome.stdio[3].write(JSON.stringify({id:++id,method:'Browser.close'})+'\0')
}
