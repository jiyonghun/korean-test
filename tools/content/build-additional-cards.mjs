import fs from 'node:fs/promises';
const proposals=JSON.parse(await fs.readFile('assets/candidates/proposals.json','utf8'));
const selection=(await fs.readFile(new URL('./reviewed-sign-selection.tsv',import.meta.url),'utf8')).trim().split('\n').map(s=>s.split('\t'));
if(new Set(selection.map(s=>s[0])).size!==selection.length)throw Error('Duplicate photograph selected');
const old=JSON.parse(await fs.readFile('assets/photos/sources.json','utf8')).filter(s=>!/^assets\/photos\/photo-(1\d\d|2[0-4]\d)\.jpg$/.test(s.file));
const extra=[];
for(const [index,[id,word]] of selection.entries()){
 const p=proposals.find(p=>p.file.endsWith(id+'.jpg'));const choice=p?.choices.find(c=>c.korean===word);if(!choice)throw Error('No OCR candidate: '+id+' '+word);
 const {choices,...source}=p,num=100+index,file=`assets/photos/photo-${num}.jpg`;
 await fs.copyFile(p.file,file);old.push({...source,file,title:source.title.replace(/^File:/,''),licenseUrl:source.licenseUrl||'https://creativecommons.org/publicdomain/mark/1.0/'});
 const location=/Wonju|20200806|2020-07-0[57]/.test(p.title)?'Wonju, South Korea':/Seoul|서울|홍대|신촌/.test(p.title)?'Seoul, South Korea':/Busan|부산/.test(p.title)?'Busan, South Korea':'South Korea';
 extra.push([num,choice.cat,location,[word,choice.meaning,choice.roman].join('|'),choice.box,choice.signText,choice.level]);
}
await fs.writeFile('assets/photos/extra-cards.json',JSON.stringify(extra,null,2)+'\n');await fs.writeFile('assets/photos/sources.json',JSON.stringify(old,null,2)+'\n');
console.log('Additional photos:',extra.length,'difficulty:',Object.fromEntries(['low','medium','high'].map(l=>[l,extra.filter(c=>c[6]===l).length])));
