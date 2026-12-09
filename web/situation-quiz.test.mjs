import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
import {validateQuizContent,quizInitial,validateQuizState,createQuizSession,answerQuiz,nextQuizQuestion,quizResult,QUIZ_KEY,quizPool} from './situation-quiz-core.mjs';
const data=JSON.parse(fs.readFileSync('assets/quiz/situation-quiz.json','utf8'));
const cards=JSON.parse(fs.readFileSync('assets/photos/cards.json','utf8'));
const photos=JSON.parse(fs.readFileSync('assets/photos/sources.json','utf8'));
const rng=seed=>()=>{seed=(seed*1664525+1013904223)>>>0;return seed/4294967296};
const sessionWith=ids=>({contentVersion:data.contentVersion,questionIds:ids,choiceOrders:Object.fromEntries(ids.map(id=>[id,data.questions.find(q=>q.id===id).choices.map(c=>c.id)])),index:0,answers:{}});
test('기존 26개와 신규 24개 사진의 4지선다·정답·무료·사진 해시·음성 참조를 확인한다',()=>{
 assert.equal(validateQuizContent(data),data);assert.equal(data.questions.length,50);
 assert.deepEqual(data.questions.map(q=>q.cardId),[1,8,20,109,128,28,117,121,32,101,134,147,150,167,2,107,127,160,216,135,154,132,188,217,224,227,12,23,24,29,30,31,34,35,36,102,108,118,142,151,156,182,193,199,208,213,234,244,248,207].map(n=>'verified_'+n));
 for(const q of data.questions){assert.equal(q.access,'free');assert.equal(q.status,'published');const c=cards.find(c=>c.id===q.cardId);assert.equal(q.category,c.cat);assert.equal(q.audioText,c.korean);assert.equal(q.evidence.photoSha256,photos.find(p=>p.file===c.photo).sha256);assert.ok(fs.existsSync(c.photo));assert.ok(q.audioText.trim())}
});
test('추가 전 26문항과 진행 중 저장의 호환성을 유지한다',()=>{
 const previous=JSON.parse(fs.readFileSync(new URL('./fixtures/legacy-quiz-26.json',import.meta.url)));
 const withoutImage=({evidence:{photoSha256,region,...evidence},...question})=>({...question,evidence});
 assert.deepEqual(data.questions.slice(0,26).map(withoutImage),previous.questions.map(withoutImage));assert.equal(data.contentVersion,previous.contentVersion);
 const oldSession=createQuizSession(previous,10,rng(73));
 assert.deepEqual(validateQuizState({schemaVersion:1,count:10,session:oldSession},data).session,oldSession);
});
test('전체 풀에서 5·10문제를 중복 없이 뽑고 다른 세션의 재출제를 허용한다',()=>{
 const seen=new Set();
 for(let seed=1;seed<=100;seed++){for(const count of [5,10]){const s=createQuizSession(data,count,rng(seed));assert.equal(s.questionIds.length,count);assert.equal(new Set(s.questionIds).size,count);s.questionIds.forEach(id=>seen.add(id));assert.equal(validateQuizState({schemaVersion:1,count,session:s},data).session,s)}}
 assert.equal(seen.size,50);assert.throws(()=>createQuizSession(data,7));assert.throws(()=>createQuizSession({...data,questions:data.questions.slice(0,4)},5));
 assert.deepEqual(createQuizSession(data,5,rng(42)),createQuizSession(data,5,rng(42)));
});
test('선택지 순서와 무관하게 ID로 채점하고 중복 답변·미답변 이동을 막는다',()=>{
 const positions=new Set();
 for(let seed=1;seed<=50;seed++){
  let s=createQuizSession(data,10,rng(seed));assert.equal(nextQuizQuestion(s),s);
  for(const id of s.questionIds){const q=data.questions.find(q=>q.id===id);positions.add(s.choiceOrders[id].indexOf(q.correctChoiceId));assert.equal(answerQuiz(s,data,id,'unknown'),s);s=answerQuiz(s,data,id,q.correctChoiceId);assert.equal(answerQuiz(s,data,id,q.choices.find(c=>c.id!==q.correctChoiceId).id),s);s=nextQuizQuestion(s)}
  assert.deepEqual(quizResult(s,data),{total:10,answered:10,correct:10,wrong:[]});assert.equal(nextQuizQuestion(s),s);
 }
 assert.deepEqual([...positions].sort(),[0,1,2,3]);
});
test('정오답과 결과를 계산하고 문제·선택지·해설 상태를 복원한다',()=>{
 let s=createQuizSession(data,5,rng(8));const id=s.questionIds[0],q=data.questions.find(q=>q.id===id);s=answerQuiz(s,data,id,q.choices.find(c=>c.id!==q.correctChoiceId).id);
 const state={schemaVersion:1,count:5,session:s},restored=validateQuizState(JSON.parse(JSON.stringify(state)),data);assert.deepEqual(restored,state);assert.deepEqual(quizResult(s,data),{total:5,answered:1,correct:0,wrong:[id]});assert.equal(nextQuizQuestion(restored.session).index,1);
});
test('저장 손상·버전 불일치·미래 답변·무효 선택지를 거부한다',()=>{
 const state={schemaVersion:1,count:5,session:createQuizSession(data,5,rng(1))};
 for(const change of [s=>s.session.questionIds[1]=s.session.questionIds[0],s=>s.session.choiceOrders[s.session.questionIds[0]]=['x','x','x','x'],s=>s.session.contentVersion='old',s=>s.session.answers[s.session.questionIds[2]]={selectedChoiceId:'choice_1'},s=>s.session.index=2]){const bad=structuredClone(state);change(bad);assert.throws(()=>validateQuizState(bad,data))}
 assert.deepEqual(validateQuizState(quizInitial(),data),quizInitial());
});
test('향후 premium·draft는 무료 출제 풀에서 제외한다',()=>{
 assert.equal(quizPool(data).length,50);const future=structuredClone(data);future.questions[0].access='premium';future.questions[1].status='draft';assert.equal(quizPool(future).length,48);
 const bad=structuredClone(data);bad.questions[0].correctChoiceId='unknown';assert.throws(()=>validateQuizContent(bad));
});
test('두 HTML의 퀴즈 내장이 원본 JSON·로직·화면·스타일과 일치한다',()=>{
 const core=fs.readFileSync(new URL('./situation-quiz-core.mjs',import.meta.url),'utf8').replace(/^export /gm,'');
 const ui=fs.readFileSync(new URL('./situation-quiz-ui.js',import.meta.url),'utf8'),css=fs.readFileSync(new URL('./situation-quiz.css',import.meta.url),'utf8');
 for(const file of ['design.html','design-mobile.html']){
  const page=fs.readFileSync(file,'utf8');
  assert.deepEqual(JSON.parse(page.match(/<script id="situation-quiz-data" type="application\/json">([\s\S]*?)<\/script>/)[1]),data);
  assert.ok(page.includes(core));assert.ok(page.includes(ui));assert.ok(page.includes(css));
  assert.ok(Buffer.byteLength(JSON.stringify(data)+core+ui+css)<70000,'Quiz source budget: 70 KB');
 }
});
const html=fs.readFileSync('design-mobile.html','utf8');
function browserModel(store=new Map()){
 const nodes=new Map(),events={};let fail=false;
 const element=()=>({innerHTML:'',textContent:'',style:{setProperty(){}},className:'',inert:false,hidden:false,scrollTop:0,clientWidth:360,clientHeight:520,offsetHeight:340,focus(){},setAttribute(){},querySelector(){return element()},querySelectorAll(){return []},addEventListener(){},scrollIntoView(){}});
 const document={hidden:false,addEventListener(name,fn){(events[name]??=[]).push(fn)},querySelector(selector){if(!nodes.has(selector)){const el=element();if(['#photo-data','#extra-card-data','#audio-data','#situation-quiz-data','#i18n-data'].includes(selector))el.textContent=html.match(new RegExp('<script id="'+selector.slice(1)+'" type="application/json">([\\s\\S]*?)<\\/script>'))[1];nodes.set(selector,el)}return nodes.get(selector)}};
 const context=vm.createContext({console,Date,Math,JSON,String,Number,Object,Array,Set,Map,Error,encodeURIComponent,structuredClone,performance:{now:()=>100},document,window:{addEventListener(){}},setTimeout(){return 1},clearTimeout(){},Audio:class{constructor(src){this.src=src;this.paused=false}play(){return {catch(){}}}pause(){this.paused=true}},localStorage:{getItem:k=>store.get(k)||null,setItem(k,v){if(fail&&k===QUIZ_KEY)throw Error('full');store.set(k,v)}}});
 vm.runInContext(html.match(/<script>([\s\S]*?)<\/script>/)[1],context);
 return {run:s=>vm.runInContext(s,context),json:s=>JSON.parse(vm.runInContext('JSON.stringify('+s+')',context)),store,fail:v=>fail=v,events};
}
const learningStore=()=>new Map([['sign-korean-design-v1',JSON.stringify({onboard:true,interests:['shopping'],roman:false,progress:{verified_1:{status:'learned',streak:2,known:3,practice:1}},session:{ids:['verified_1'],index:0,actions:[],source:'home',status:'active',face:'front'},hints:[],lastResult:null,entitlement:null})]]);
test('홈 독립 진입과 모든 퀴즈 사진 접근이 기존 권한·학습 저장을 바꾸지 않는다',()=>{
 const env=browserModel(learningStore()),before=env.store.get('sign-korean-design-v1'),state=env.json('state');assert.match(env.run("$('#view').innerHTML"),/Situation Quiz/);env.run("handle('situationQuiz')");assert.equal(env.run('screen'),'situationQuiz');assert.doesNotMatch(env.run('situationQuizView()'),/data-quiz-action="category"/);assert.equal(env.run("canAccess('verified_147')"),true);
 for(const q of data.questions){assert.match(env.run(`quizPhoto(quizData.questions.find(q=>q.id===${JSON.stringify(q.id)}))`),/<image /)}
 env.run("handleQuiz('count','10');handleQuiz('start')");assert.equal(env.run('quizState.session.questionIds.length'),10);assert.deepEqual(env.json('state'),state);assert.equal(env.store.get('sign-korean-design-v1'),before);assert.equal(env.run("canAccess('verified_147')"),true);
});
test('즉시 해설·답변 잠금·오답 검토·결과·재도전을 실제 앱 함수로 검사한다',()=>{
 const env=browserModel(learningStore());env.run("handle('situationQuiz');handleQuiz('start')");
 for(let i=0;i<5;i++){
  const id=env.run('quizState.session.questionIds[quizState.session.index]'),q=data.questions.find(q=>q.id===id);const choice=i===0?q.choices.find(c=>c.id!==q.correctChoiceId).id:q.correctChoiceId;
  env.run(`handleQuiz('answer',${JSON.stringify(choice)},${JSON.stringify(id)})`);assert.match(env.run('situationQuizView()'),/Correct answer:/);assert.ok(env.run('situationQuizView()').includes(q.explanation.replaceAll('&','&amp;').replaceAll("'",'&#39;')));const saved=env.store.get(QUIZ_KEY);env.run(`handleQuiz('answer',${JSON.stringify(q.correctChoiceId)},${JSON.stringify(id)})`);assert.equal(env.store.get(QUIZ_KEY),saved);env.run("handleQuiz('next')");
 }
 assert.equal(env.run('quizMode'),'result');assert.match(env.run('situationQuizView()'),/4 correct out of 5/);assert.match(env.run('situationQuizView()'),/Your answer:/);env.run("handleQuiz('retry')");assert.equal(env.run('quizMode'),'run');assert.equal(env.run('Object.keys(quizState.session.answers).length'),0);
});
test('종료·새로고침 후 해설·순서를 복원하고 미완료 교체를 확인한다',()=>{
 let env=browserModel(learningStore());env.run("handle('situationQuiz');handleQuiz('start')");const id=env.run('quizState.session.questionIds[0]');env.run(`handleQuiz('answer','choice_1',${JSON.stringify(id)});handleQuiz('home')`);const saved=env.store.get(QUIZ_KEY);
 env=browserModel(env.store);env.run("handle('situationQuiz');handleQuiz('continue')");assert.equal(env.store.get(QUIZ_KEY),saved);assert.match(env.run('situationQuizView()'),/Correct answer:/);env.run("handleQuiz('setup');handleQuiz('start')");assert.equal(env.run('quizConfirmNew'),true);env.run("handleQuiz('cancel')");assert.equal(env.store.get(QUIZ_KEY),saved);env.run("handleQuiz('start');handleQuiz('confirm')");assert.equal(env.run('Object.keys(quizState.session.answers).length'),0);
});
test('저장 실패 시 답변·이동을 확정하지 않고 기존 기록을 보존한다',()=>{
 const env=browserModel(learningStore()),before=env.store.get('sign-korean-design-v1');env.run("handle('situationQuiz');handleQuiz('start')");const saved=env.store.get(QUIZ_KEY);env.fail(true);const id=env.run('quizState.session.questionIds[0]');env.run(`handleQuiz('answer','choice_1',${JSON.stringify(id)})`);assert.match(env.run('quizError'),/Could not save/);assert.equal(env.store.get(QUIZ_KEY),saved);assert.equal(env.run('Object.keys(quizState.session.answers).length'),0);env.run("handleQuiz('next')");assert.equal(env.run('quizState.session.index'),0);assert.equal(env.store.get('sign-korean-design-v1'),before);
 env.fail(false);env.run(`handleQuiz('answer','choice_1',${JSON.stringify(id)})`);const answered=env.store.get(QUIZ_KEY);env.fail(true);env.run("handleQuiz('next')");assert.equal(env.store.get(QUIZ_KEY),answered);assert.equal(env.run('quizState.session.index'),0);
});
test('손상된 저장은 자동 덮어쓰지 않고 확인 후 새로 시작한다',()=>{
 const store=learningStore();store.set(QUIZ_KEY,'{broken');const env=browserModel(store);assert.ok(env.run('quizLoadError'));assert.equal(store.get(QUIZ_KEY),'{broken');env.run("handle('situationQuiz');handleQuiz('start')");assert.equal(store.get(QUIZ_KEY),'{broken');assert.equal(env.run('quizConfirmNew'),true);env.run("handleQuiz('confirm')");assert.equal(env.run('quizLoadError'),'');assert.equal(env.run('quizMode'),'run');
});
test('퀴즈 음성은 답변 후 기존 MP3만 쓰고 이동 시 정지한다',()=>{
 const env=browserModel(learningStore());env.run("handle('situationQuiz');handleQuiz('start');handleQuiz('audio')");assert.equal(env.run('quizAudio'),null);const id=env.run('quizState.session.questionIds[0]');env.run(`handleQuiz('answer','choice_1',${JSON.stringify(id)});audioByText[quizData.questions.find(q=>q.id===${JSON.stringify(id)}).audioText]='data:audio/mpeg;base64,TEST_FIXTURE';handleQuiz('audio')`);assert.match(env.run('quizAudio.src'),/^data:audio\/mpeg;base64,/);env.run('globalThis.played=quizAudio;handleQuiz("next")');assert.equal(env.run('played.paused'),true);assert.equal(env.run('quizAudio'),null);
 assert.doesNotMatch(fs.readFileSync(new URL('./situation-quiz-ui.js',import.meta.url),'utf8'),/fetch\(|TYPECAST_API_KEY|textToSpeech|localStorage\.setItem\(KEY/);
});
