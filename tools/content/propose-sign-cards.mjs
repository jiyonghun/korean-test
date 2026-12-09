// OCR proposes candidates; accept only after visual review, never from filenames alone.
import fs from 'node:fs/promises';
const dir='assets/candidates';
const sources=JSON.parse(await fs.readFile(dir+'/sources.json','utf8'));
const scans=(await fs.readFile(dir+'/ocr.jsonl','utf8')).trim().split('\n').map(s=>JSON.parse(s));
const words=(await fs.readFile(new URL('./sign-vocabulary.tsv',import.meta.url),'utf8')).trim().split('\n').map(s=>s.split('\t'));
const proposals=[];
for(const p of sources){const scan=scans.find(s=>s.file===p.file);if(!scan)continue;const choices=[];for(const line of scan.lines){for(const [korean,cat,level,meaning,roman] of words){const compact=line.chars.filter(c=>c.text.trim()),str=compact.map(c=>c.text).join(''),word=korean.replaceAll(' ','');const i=str.indexOf(word);if(i<0)continue;const chars=compact.slice(i,i+word.length),boxes=chars.map(c=>c.box);if(boxes.some(b=>!b[2]||!b[3]))continue;const x=Math.min(...boxes.map(b=>b[0])),y=Math.min(...boxes.map(b=>b[1])),right=Math.max(...boxes.map(b=>b[0]+b[2])),bottom=Math.max(...boxes.map(b=>b[1]+b[3]));const box=[Math.max(0,x-.003),Math.max(0,y-.004),Math.min(1,right+.003)-Math.max(0,x-.003),Math.min(1,bottom+.004)-Math.max(0,y-.004)];const score=(right-x)*(bottom-y)*Math.min(word.length,6);if(score<.0006||bottom-y<.015)continue;choices.push({korean,cat,level,meaning,roman,box,signText:line.text,score});}}
choices.sort((a,b)=>b.score-a.score);if(choices.length)proposals.push({...p,choices});}
await fs.writeFile(dir+'/proposals.json',JSON.stringify(proposals,null,2));
console.log('Photographs with legible vocabulary candidates:',proposals.length);console.log(proposals.map((p,i)=>`${i} ${p.file.split('/').pop()} ${p.title} => ${p.choices.slice(0,4).map(c=>c.korean).join(', ')}`).join('\n'));
