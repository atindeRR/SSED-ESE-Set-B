import fs from 'node:fs'
import path from 'node:path'
import {setTimeout as delay} from 'node:timers/promises'
const base=path.resolve('evidence')
if (!base.toLowerCase().startsWith('d:\\ese\\')) throw Error(base)
const tabs=await (await fetch('http://127.0.0.1:19231/json/list')).json()
const ws=new WebSocket(tabs.find(t=>t.type==='page').webSocketDebuggerUrl)
await new Promise(r=>ws.onopen=r)
let seq=0
const callbacks=new Map()
ws.onmessage=({data})=>{
  const {id,result,error}=JSON.parse(data)
  if(callbacks.has(id)){callbacks.get(id)(result??error);callbacks.delete(id)}
}
const call=(method,params={})=>new Promise(resolve=>{
  callbacks.set(++seq,resolve)
  ws.send(JSON.stringify({id:seq,method,params}))
})
const run=async expression=>(await call('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true})).result?.value
await call('Emulation.setDeviceMetricsOverride',{width:1520,height:1050,deviceScaleFactor:1,mobile:false})
async function visit(url,wait=3700){
  await call('Page.navigate',{url})
  await delay(wait)
}
async function shot(name){
  const text=await run('document.body.innerText')
  console.log(name,text?.slice(0,390))
  if(!text || text.includes('ERR_CONNECTION_REFUSED')) throw Error(name)
  const {data}=await call('Page.captureScreenshot',{format:'png'})
  fs.writeFileSync(path.join(base,name+'.png'),Buffer.from(data,'base64'))
}
const g='http://127.0.0.1:3000',p='http://127.0.0.1:9090'
await visit(g+'/login',4500)
const password=fs.readFileSync('.env','utf8').match(/^GRAFANA_PASSWORD=(.+)$/m)[1].trim()
if((await run("location.pathname"))==='/login'){
  const ok=await run("fetch('/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify("+JSON.stringify({user:'admin',password})+")}).then(r=>r.ok)")
  if(!ok) throw Error('Grafana sign-in failed')
}
await visit(g+'/alerting/grafana/food-p95/view',6500)
await shot('q2-alert-'+(process.argv[2]||'rule'))
if(!['alertonly','firing'].includes(process.argv[2])){
  await visit(g+'/d/food-ordering/food-ordering-application-performance?from=now-10m&to=now&kiosk',7500)
  await shot('q2-dashboard')
  await visit(p+'/targets')
  await shot('q2-targets')
  for(const panel of JSON.parse(fs.readFileSync('monitoring/grafana-dashboard.json')).panels.slice(0,3)){
    await visit(p+'/graph?g0.expr='+encodeURIComponent(panel.targets[0].expr)+'&g0.tab=1&g0.range_input=5m')
    await shot('q2-query-'+panel.id)
  }
  await visit('http://127.0.0.1:8081/')
  await shot('q1-app')
}
await call('Page.navigate',{url:'about:blank'})
ws.close()
