import test from 'node:test';
import assert from 'node:assert/strict';
import {exportWebProgress} from './progress-transfer.mjs';
test('기록 내보내기는 세 저장 키를 보존하고 허용한 데이터만 담는다',()=>{
 const values=new Map([['sign-korean-design-v1',JSON.stringify({onboard:true,interests:['public'],roman:true,progress:{},session:null,hints:[],lastResult:null,entitlement:null,secret:'must-not-export'})],['sign-korean-ui-language-v1','ko']]);
 const before=JSON.stringify([...values]);const raw=exportWebProgress(k=>values.get(k)??null);
 const data=JSON.parse(raw);assert.equal(data.uiLanguage,'ko');assert.equal(data.format,'sign-korean-progress-export');assert.equal(data.learning.secret,undefined);assert.equal(JSON.stringify([...values]),before);
});
test('손상된 저장 또는 내보내는 동안 바뀐 기록은 조용히 누락하지 않는다',()=>{
 assert.throws(()=>exportWebProgress(()=>'{'));
 let n=0;assert.throws(()=>exportWebProgress(k=>k==='sign-korean-design-v1'?JSON.stringify({progress:{},counter:n++}):null));
});
