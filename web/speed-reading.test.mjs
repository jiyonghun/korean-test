import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import {createSpeedReadingSession,validateSpeedReadingState,answerSpeedReading,nextSpeedReading,speedReadingResult,speedReadingInitial} from './speed-reading-core.mjs';

const cards=[...Array(12)].map((_,i)=>({id:'card_'+i,korean:'단어'+i,meaning:'Meaning '+i,cat:i%2?'food':'transport'}));
const rng=seed=>()=>((seed=Math.imul(seed,1664525)+1013904223>>>0)/4294967296);

test('5개·10개 간판과 서로 다른 네 선택지를 생성한다',()=>{
 for(const count of [5,10]){const s=createSpeedReadingSession(cards,count,rng(7));assert.equal(s.cardIds.length,count);assert.equal(new Set(s.cardIds).size,count);for(const id of s.cardIds){assert.equal(s.choiceOrders[id].length,4);assert.equal(new Set(s.choiceOrders[id]).size,4);assert.ok(s.choiceOrders[id].includes(id))}}
 assert.throws(()=>createSpeedReadingSession(cards,7));
});

test('현재 문제만 한 번 답하고 답변 후에만 다음 문제로 이동한다',()=>{
 let s=createSpeedReadingSession(cards,5,rng(3)),id=s.cardIds[0];assert.equal(nextSpeedReading(s),s);assert.equal(answerSpeedReading(s,'wrong',id,100),s);s=answerSpeedReading(s,id,id,1240);assert.equal(s.answers[id].responseMs,1240);assert.equal(answerSpeedReading(s,id,s.choiceOrders[id][1],2000),s);s=nextSpeedReading(s);assert.equal(s.index,1);
});

test('정확도·오답·평균 응답 시간을 계산하고 저장 상태를 검증한다',()=>{
 let s=createSpeedReadingSession(cards,5,rng(11));const first=s.cardIds[0],second=s.cardIds[1];s=answerSpeedReading(s,first,first,1000);s=nextSpeedReading(s);s=answerSpeedReading(s,second,s.choiceOrders[second].find(id=>id!==second),3000);assert.deepEqual(speedReadingResult(s),{total:5,answered:2,correct:1,averageMs:2000,wrong:[second]});const state={...speedReadingInitial(),session:s};assert.deepEqual(validateSpeedReadingState(structuredClone(state),cards),state);const bad=structuredClone(state);bad.exposureMs=2000;assert.throws(()=>validateSpeedReadingState(bad,cards));
});

test('두 HTML에 훈련 화면과 스타일이 같은 소스로 포함된다',()=>{
 const core=fs.readFileSync(new URL('./speed-reading-core.mjs',import.meta.url),'utf8').replace(/^export /gm,''),ui=fs.readFileSync(new URL('./speed-reading-ui.js',import.meta.url),'utf8'),css=fs.readFileSync(new URL('./speed-reading.css',import.meta.url),'utf8');
 for(const file of ['design.html','design-mobile.html']){const html=fs.readFileSync(file,'utf8');assert.ok(html.includes(core));assert.ok(html.includes(ui));assert.ok(html.includes(css));assert.match(html,/3-Second Sign Reading/);assert.match(html,/speedRead:speedReadView/)}
 assert.match(ui,/speedPhase=completed\?'ready':'exposure'/,'다음 문제는 준비 화면을 거치지 않고 사진 노출로 이동해야 한다');
 assert.match(css,/\.speed-home\{[^}]*background:#f5f0e8[^}]*border-radius:24px[^}]*padding:20px[^}]*margin:18px 0/,'홈의 3초 판독 카드는 상황 퀴즈 카드와 같은 규격을 사용해야 한다');
 assert.match(css,/\.speed-home \.btn:not\(\.light\):not\(\.outline\):not\(\.danger\)\{[^}]*background:#a9c957[^}]*border-radius:16px/,'홈의 3초 판독 버튼은 상황 퀴즈 버튼과 같아야 한다');
});
