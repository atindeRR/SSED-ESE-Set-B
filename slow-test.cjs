// Run only on the isolated demo database. Writes pause for six seconds.
const {spawn}=require('node:child_process');
const lock=spawn('kubectl',['exec','-i','-n','food-ordering','deploy/mysql','--','sh','-c','MYSQL_PWD=$MYSQL_PASSWORD mysql -ufood food'],{stdio:['pipe','inherit','inherit']});
lock.stdin.end('LOCK TABLES demo_orders READ; SELECT SLEEP(6); UNLOCK TABLES;\n');
setTimeout(async()=>{
  const start=Date.now();
  const responses=await Promise.all(Array.from({length:16},()=>fetch('http://127.0.0.1:30185/api/orders',{
    method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({items:[{id:2,test:true}]})
  })));
  console.log(responses.map(r=>r.status),Date.now()-start,'ms');
},1500);
