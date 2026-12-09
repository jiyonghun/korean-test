import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import os from 'node:os';
import path from 'node:path';
import { extractWords, characters, audioIdentity, isMp3, sha256, cachedEntry, apiRequest, preflight, generateWords, safeError } from './typecast-audio.mjs';
import { parseArgs } from './generate-typecast-audio.mjs';
const config=JSON.parse(await fs.readFile(new URL('./typecast.config.json',import.meta.url),'utf8'));
const actualCards=JSON.parse(await fs.readFile(new URL('../assets/photos/cards.json',import.meta.url),'utf8'));
const cards=[{id:'one',korean:'약국'},{id:'two',korean:'화장실'},{id:'three',korean:'약국'}];
const fakeMp3=Buffer.alloc(512);fakeMp3.set([0xff,0xfb,0x90,0]); // 전송·캐시 테스트 전용. 실제 음성 품질 증거가 아니다.
const httpError=status=>Object.assign(Error('SECRET_DO_NOT_LOG'),{statusCode:status});
async function fixture(t,{plan='free',remaining=100}={}) {
  const root=await fs.mkdtemp(path.join(os.tmpdir(),'sign-audio-test-'));
  t.after(()=>fs.rm(root,{recursive:true,force:true}));
  await fs.mkdir(path.join(root,'assets/photos'),{recursive:true});await fs.mkdir(path.join(root,'assets/audio'),{recursive:true});
  await fs.writeFile(path.join(root,'assets/photos/cards.json'),JSON.stringify(cards));
  await fs.writeFile(path.join(root,'assets/audio/manifest.json'),JSON.stringify({entries:[]}));
  const calls=[];
  const client={getMySubscription:async()=>({plan,credits:{plan_credits:remaining,used_credits:0}}),
    getVoiceV3:async()=>({voice_id:config.voice_id,voice_name:{kor:'소예'},models:[{version:'ssfm-v30',emotions:['normal']}]}),
    textToSpeech:async request=>{calls.push(request);return{audioData:fakeMp3}}};
  const run=(options={})=>generateWords({root,config,words:extractWords(cards),client,approvedCredits:5,wait:async()=>{},...options});
  const manifest=async()=>JSON.parse(await fs.readFile(path.join(root,'assets/audio/manifest.json'),'utf8'));
  return{root,client,calls,run,manifest};
}

test('180문제를 고유 123단어·322자로 추출하고 중복 카드 연결을 보존한다',async()=>{
 const words=extractWords(actualCards);assert.equal(actualCards.length,180);assert.equal(words.length,123);
 assert.equal(words.reduce((n,w)=>n+w.characters,0),322);assert.equal(words.reduce((n,w)=>n+w.card_ids.length,0),180);
 assert.deepEqual(extractWords(cards)[0].card_ids,['one','three']);assert.equal(characters('나가는 곳'),5);
 assert.throws(()=>extractWords([{id:'x',korean:''}]));
 const plan=JSON.parse(await fs.readFile(new URL('../assets/audio/words.json',import.meta.url),'utf8'));
 assert.deepEqual(plan.words,words);
});
test('합성은 승인 한도·시험 검수 옵션 없이는 시작할 수 없다',()=>{
 assert.equal(parseArgs([]).mode,'plan');assert.throws(()=>parseArgs(['--sample']));
 assert.throws(()=>parseArgs(['--all','--approve-credits','322']));assert.throws(()=>parseArgs(['--sample','--approve-credits','NaN']));
 assert.equal(parseArgs(['--all','--samples-reviewed','--approve-credits','322']).approvedCredits,322);
 assert.throws(()=>parseArgs(['--sample','--all']));
});
test('MP3 프레임·요청 설정·파일 해시를 검증한다',async t=>{
 assert.equal(isMp3(fakeMp3),true);const id3=Buffer.alloc(512);id3.write('ID3');assert.equal(isMp3(id3),false);
 const f=await fixture(t),word=extractWords(cards)[0],identity=audioIdentity(word.text,config);
 assert.notEqual(identity.hash,audioIdentity(word.text,{...config,output:{audio_format:'mp3',audio_tempo:1}}).hash);
 const entry={...identity,text:word.text,sha256:sha256(fakeMp3)};
 await fs.writeFile(path.join(f.root,identity.file),fakeMp3);assert.ok(await cachedEntry(f.root,word,config,[entry]));
 await fs.writeFile(path.join(f.root,identity.file),Buffer.from('broken'));assert.equal(await cachedEntry(f.root,word,config,[entry]),null);
});
test('동일 단어를 한 번만 합성하고 재실행은 파일을 재사용한다',async t=>{
 const f=await fixture(t);const result=await f.run();assert.equal(f.calls.length,2);assert.equal(result.reserved_credits,5);
 assert.equal(result.coverage.ready_cards,3);assert.equal((await f.manifest()).status,'complete');
 assert.equal((await f.manifest()).entries[0].commercial_use,false);
 const again=await f.run();assert.equal(f.calls.length,2);assert.equal(again.reserved_credits,0);
});
test('잔액·승인 한도 부족과 Free 상업용 생성은 합성 전에 차단한다',async t=>{
 const f=await fixture(t,{remaining:4});await assert.rejects(f.run(),/잔액/);assert.equal(f.calls.length,0);
 const g=await fixture(t);await assert.rejects(g.run({approvedCredits:4}),/승인/);
 await assert.rejects(g.run({commercial:true}),/유료 API/);assert.equal(g.calls.length,0);
});
test('인증 실패·잘못된 음성은 합성하지 않으며 키·응답을 오류에 노출하지 않는다',async t=>{
 const f=await fixture(t);f.client.getMySubscription=async()=>{throw httpError(401)};
 await assert.rejects(f.run());assert.equal(f.calls.length,0);assert.doesNotMatch(safeError(httpError(401)),/SECRET/);
 f.client.getMySubscription=async()=>({plan:'free',credits:{plan_credits:10,used_credits:0}});
 f.client.getVoiceV3=async()=>({voice_name:{kor:'다른음성'},models:[]});await assert.rejects(preflight(f.client,config),/일치/);
});
test('4xx는 즉시 중단하고 완료 파일을 보존한다',async t=>{
 const f=await fixture(t);f.client.textToSpeech=async req=>{f.calls.push(req);if(req.text==='화장실')throw httpError(403);return{audioData:fakeMp3}};
 await assert.rejects(f.run());const m=await f.manifest();assert.equal(m.entries.length,1);assert.equal(m.last_error.status,403);
 assert.equal(m.pending_request,undefined);assert.equal(f.calls.length,2);
 f.client.textToSpeech=async req=>{f.calls.push(req);return{audioData:fakeMp3}};
 await f.run();assert.equal(f.calls.filter(c=>c.text==='약국').length,1);
});
test('429 재시도도 예산을 예약하고 승인 한도를 넘겨 전송하지 않는다',async t=>{
 const f=await fixture(t);f.client.textToSpeech=async req=>{f.calls.push(req);throw httpError(429)};
 await assert.rejects(f.run({words:extractWords(cards).slice(0,1),approvedCredits:3}),/한도/);
 assert.equal(f.calls.length,1);assert.equal((await f.manifest()).pending_request,undefined);
 let attempts=0;const v=await apiRequest(async()=>{if(++attempts<3)throw httpError(429);return 'ok'},{synthesis:true,wait:async()=>{}});
 assert.equal(v,'ok');assert.equal(attempts,3);
});
test('합성 5xx·네트워크 오류는 자동 재과금하지 않고 불확실 상태를 남긴다',async t=>{
 const f=await fixture(t);f.client.textToSpeech=async req=>{f.calls.push(req);throw httpError(503)};
 await assert.rejects(f.run());assert.equal(f.calls.length,1);assert.ok((await f.manifest()).pending_request);
 await assert.rejects(f.run(),/불확실/);assert.equal(f.calls.length,1);
 let tries=0;await assert.rejects(apiRequest(async()=>{tries++;throw new TypeError('SECRET')},{synthesis:true,wait:async()=>{}}));assert.equal(tries,1);
});
test('읽기 요청의 5xx만 제한 재시도한다',async()=>{
 let tries=0;assert.equal(await apiRequest(async()=>{if(++tries<2)throw httpError(503);return 1},{wait:async()=>{}}),1);
});
test('중복 실행·검증되지 않은 기존 파일은 덮어쓰거나 재과금하지 않는다',async t=>{
 const f=await fixture(t);await fs.writeFile(path.join(f.root,'assets/audio/.generation.lock'),'test');
 await assert.rejects(f.run(),/잠금/);await fs.rm(path.join(f.root,'assets/audio/.generation.lock'));
 await fs.writeFile(path.join(f.root,audioIdentity('약국',config).file),fakeMp3);
 await assert.rejects(f.run(),/기존 음성/);assert.equal(f.calls.length,0);
});
test('정상 MP3가 아닌 합성 응답은 성공으로 표시하지 않는다',async t=>{
 const f=await fixture(t);f.client.textToSpeech=async()=>({audioData:Buffer.alloc(512)});
 await assert.rejects(f.run(),/MP3/);const m=await f.manifest();assert.equal(m.entries.length,0);assert.ok(m.pending_request);
});
