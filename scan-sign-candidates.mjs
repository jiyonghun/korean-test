import fs from 'node:fs/promises';
import {spawnSync} from 'node:child_process';
const dir='assets/candidates',out=dir+'/ocr.jsonl';
let done=new Set();try{done=new Set((await fs.readFile(out,'utf8')).trim().split('\n').map(s=>JSON.parse(s).file))}catch{}
for(const file of (await fs.readdir(dir)).filter(s=>s.endsWith('.jpg'))){const p=dir+'/'+file;if(done.has(p))continue;const r=spawnSync('/tmp/korean-sign-ocr',[p],{encoding:'utf8'});if(r.stdout.trim()){await fs.appendFile(out,r.stdout);done.add(p);}else console.log('Failed',p,r.stderr.trim());}
console.log('OCR complete:',done.size);
