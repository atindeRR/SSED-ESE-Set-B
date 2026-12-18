const { chromium } = require('./.local/node_modules/playwright-core');
const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

const command = ['exec','setb-k3s','kubectl','-n','food-ordering','get','deploy,pods,svc,pvc'];
const output = execFileSync('docker',command,{encoding:'utf8'});
const report = [new Date().toISOString(), 'docker '+command.join(' '), '', output].join('\n');
if ((output.match(/^pod\/.*1\/1\s+Running/gm)||[]).length !== 5 ||
    !/mysql-data\s+Bound/.test(output)) throw Error('Check workloads before recording evidence');
fs.writeFileSync('evidence/cluster.txt',report);

(async()=>{
  const browser = await chromium.launch({executablePath:'/usr/bin/chromium',args:['--disable-dev-shm-usage']});
  try {
    const page = await browser.newPage({viewport:{width:1600,height:780}});
    await page.goto(pathToFileURL(path.resolve('evidence/cluster.txt')).href);
    await page.addStyleTag({content:'body{background:#102235;color:#f0f6fc;padding:24px}pre{font:16px/1.55 monospace}'});
    await page.screenshot({path:'evidence/cluster.png',fullPage:true});
  } finally { await browser.close(); }
})();
