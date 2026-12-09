// Apply only reviewed image assets. IDs, vocabulary, audio and grading choices stay stable.
// Usage: node tools/content/apply-generated-signs.mjs (requires a visual-review record for every card).
import fs from 'node:fs/promises';
import vm from 'node:vm';
import {createHash} from 'node:crypto';
import os from 'node:os';
import path from 'node:path';
const prompts=JSON.parse(await fs.readFile('assets/generated-signs/prompts.json','utf8'));
const reviews=JSON.parse(await fs.readFile('assets/generated-signs/review.json','utf8'));
let html=await fs.readFile('design.html','utf8');
const groups=vm.runInNewContext(html.match(/const realGroups=(\[[\s\S]*?\n\]);/)[1]);
const extra=JSON.parse(await fs.readFile('assets/photos/extra-cards.json','utf8'));
const sources=JSON.parse(await fs.readFile('assets/photos/sources.json','utf8'));
const quiz=JSON.parse(await fs.readFile('assets/quiz/situation-quiz.json','utf8'));
if(prompts.length!==180||reviews.length!==180)throw Error('All 180 scenes must be generated and reviewed before applying.');
const plans=[];
const bounded=box=>Array.isArray(box)&&box.length===4&&box.every(Number.isFinite)&&box[0]>=0&&box[1]>=0&&box[2]>0&&box[3]>0&&box[0]+box[2]<=1.000001&&box[1]+box[3]<=1.000001;
for(const row of prompts){
 const review=reviews.find(r=>r.id===row.id);
 if(review?.status!=='approved'||!bounded(review.box)||!bounded(review.signRegion))throw Error('Missing or invalid visual review: '+row.id);
 const qa=JSON.parse(await fs.readFile(`assets/generated-signs/${row.id}.json`,'utf8'));
 const bytes=await fs.readFile(qa.file);
 if(createHash('sha256').update(bytes).digest('hex')!==qa.sha256)throw Error('Image changed after review: '+row.id);
 const q=quiz.questions.find(q=>q.cardId===row.id);
 if(q&&review.quizEvidenceVerified!==true)throw Error('Quiz evidence not visually verified: '+row.id);
 const num=Number(row.id.replace('verified_','')),group=[...groups,...extra].find(g=>g[0]===num);
 if(!group)throw Error('Unknown card: '+row.id);
 group[2]=row.location||row.scene;group[4]=review.box;group[5]=row.evidence;
 const p=sources.find(p=>p.file===row.file);
 if(createHash('sha256').update(await fs.readFile(row.file)).digest('hex')!==p.sha256)throw Error('Active image changed unexpectedly: '+row.id);
 Object.assign(p,{title:row.word+' — AI-generated Korean street scene',source:'assets/generated-signs/prompts.json#'+row.id,original:row.file,width:qa.width,height:qa.height,sha256:qa.sha256,author:'Sign Korean · OpenAI image generation',license:'AI-generated educational scene',licenseUrl:'assets/generated-signs/prompts.json#'+row.id,description:row.scene,changes:'AI-generated fictional street scene. Not a photograph of an actual business or a verified travel recommendation.',contentOrigin:'ai-generated',reviewed_at:'2026-10-20',review_method:'Local OCR plus visual inspection of sign lettering and quiz evidence'});
 if(q){q.evidence.photoSha256=qa.sha256;q.evidence.region=review.signRegion;}
 plans.push({from:qa.file,to:row.file});
}
// Keep a recovery copy of active assets before replacing any file.
const backup=await fs.mkdtemp(path.join(os.tmpdir(),'sign-korean-images-'));
const protectedFiles=[...plans.map(p=>p.to),'design.html','assets/photos/cards.json','assets/photos/extra-cards.json','assets/photos/sources.json','assets/quiz/situation-quiz.json'];
for(const file of protectedFiles){const dest=path.join(backup,file);await fs.mkdir(path.dirname(dest),{recursive:true});await fs.copyFile(file,dest)}
console.log('Recovery backup:',backup);
try{
for(const {from,to} of plans)if(from!==to)await fs.copyFile(from,to);
html=html.replace(/const realGroups=(\[[\s\S]*?\n\]);/,()=> 'const realGroups='+JSON.stringify(groups,null,1)+';');
// Keep the marker expected by the embedding script (array closes on its own line).
html=html.replace(/const realGroups=([\s\S]*?)\n \];/,(_,s)=>'const realGroups='+s+'\n];');
await fs.writeFile('design.html',html);
await fs.writeFile('assets/photos/extra-cards.json',JSON.stringify(extra,null,2)+'\n');
await fs.writeFile('assets/photos/sources.json',JSON.stringify(sources,null,2)+'\n');
await fs.writeFile('assets/quiz/situation-quiz.json',JSON.stringify(quiz,null,2)+'\n');
console.log('180 reviewed generated street scenes applied. Run npm run assets:embed.');
}catch(error){
 for(const file of protectedFiles)await fs.copyFile(path.join(backup,file),file);
 throw error;
}
