// Local port-forward only. Bounded requests for the Grafana demonstration.
const sleep=ms=>new Promise(resolve=>setTimeout(resolve,ms));
const end=Date.now()+185000;
async function drive(path, code, interval){
  let n=0;
  while(Date.now()<end){
    const res=await fetch('http://127.0.0.1:18080'+path,{signal:AbortSignal.timeout(6000)});
    await res.text();
    if(res.status!==code)throw Error(path+' responded '+res.status);
    n++;
    if(n%10===1)console.log(new Date().toISOString(),path,code,n);
    await sleep(interval);
  }
}
Promise.all([drive('/exercise/slow',200,100),drive('/api/menu',200,800),drive('/exercise/error',503,8000)]).catch(e=>{console.error(e);process.exit(1)});
