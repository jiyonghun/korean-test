import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import {createHash} from 'node:crypto';
import {execFileSync} from 'node:child_process';

const cards=JSON.parse(fs.readFileSync('assets/photos/cards.json'));
const sources=JSON.parse(fs.readFileSync('assets/photos/sources.json'));
const reviews=JSON.parse(fs.readFileSync('assets/generated-signs/review.json'));
const prompts=JSON.parse(fs.readFileSync('assets/generated-signs/prompts.json'));
const quiz=JSON.parse(fs.readFileSync('assets/quiz/situation-quiz.json'));
const baseline=path=>JSON.parse(execFileSync('git',['show','5c91aae:'+path],{encoding:'utf8'}));
const bounded=([x,y,w,h])=>[x,y,w,h].every(Number.isFinite)&&x>=0&&y>=0&&w>0&&h>0&&x+w<=1.000001&&y+h<=1.000001;

test('180개 활성 이미지를 서로 다른 생성 거리 장면으로 교체하고 검수·해시·박스를 일치시킨다',()=>{
 assert.equal(cards.length,180);assert.equal(prompts.length,180);
 const hashes=new Set();
 for(const c of cards){
  const p=sources.find(p=>p.file===c.photo),r=reviews.find(r=>r.id===c.id),prompt=prompts.find(p=>p.id===c.id);
  assert.equal(p.contentOrigin,'ai-generated',c.id);assert.equal(r.status,'approved',c.id);assert.ok(bounded(r.box),c.id);assert.deepEqual(c.box,r.box);
  const hash=createHash('sha256').update(fs.readFileSync(c.photo)).digest('hex');assert.equal(hash,p.sha256,c.id);hashes.add(hash);
  assert.equal(prompt.word,c.korean);assert.equal(prompt.file,c.photo);assert.ok(prompt.prompt.includes(c.korean));
  assert.equal(p.author,'Sign Korean · OpenAI image generation');assert.equal(p.license,'AI-generated educational scene');
  assert.ok(p.source.startsWith('assets/generated-signs/prompts.json#'));assert.ok(p.width>=800&&p.height>=800);
 }
 assert.equal(hashes.size,180);
});

test('기존 카드 ID·단어·뜻·분류·난이도를 보존하고 모든 사용 이미지의 바이트를 교체한다',()=>{
 const old=baseline('assets/photos/cards.json'),oldSources=baseline('assets/photos/sources.json');
 for(const c of cards){const before=old.find(b=>b.id===c.id);for(const field of ['id','cat','korean','meaning','roman','level'])assert.equal(c[field],before[field]);assert.notEqual(sources.find(p=>p.file===c.photo).sha256,oldSources.find(p=>p.file===before.photo).sha256)}
});

test('퀴즈 50개 정답·선택지·출제 의미를 보존하면서 새 이미지의 근거 영역을 연결한다',()=>{
 const old=baseline('assets/quiz/situation-quiz.json');
 assert.equal(quiz.contentVersion,old.contentVersion);
 for(const q of quiz.questions){
  const before=old.questions.find(b=>b.id===q.id),c=cards.find(c=>c.id===q.cardId),p=sources.find(p=>p.file===c.photo),review=reviews.find(r=>r.id===c.id);
  const stripEvidence=({evidence,...rest})=>rest;assert.deepEqual(stripEvidence(q),stripEvidence(before));assert.equal(q.evidence.text,before.evidence.text);
  assert.equal(q.evidence.photoSha256,p.sha256);assert.equal(review.quizEvidenceVerified,true);assert.ok(bounded(q.evidence.region));assert.deepEqual(q.evidence.region,review.signRegion);
  const [x,y,w,h]=q.evidence.region,[tx,ty,tw,th]=c.box;assert.ok(x<=tx+.001&&y<=ty+.001&&x+w>=tx+tw-.001&&y+h>=ty+th-.001,q.id+': target must remain visible');
 }
});

test('기존 음성 manifest와 MP3를 그대로 재사용한다',()=>{
 const manifest=JSON.parse(fs.readFileSync('assets/audio/manifest.json'));assert.deepEqual(manifest,baseline('assets/audio/manifest.json'));
 for(const c of cards)assert.ok(manifest.entries.some(e=>e.text===c.korean),c.id);
 for(const e of manifest.entries)assert.equal(createHash('sha256').update(fs.readFileSync(e.file)).digest('hex'),e.sha256,e.text);
});
