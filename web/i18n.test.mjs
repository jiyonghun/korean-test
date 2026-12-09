import fs from 'node:fs';
import vm from 'node:vm';
import test from 'node:test';
import assert from 'node:assert/strict';
import {translateUiText,localizeMarkup} from './i18n-core.mjs';
const html=fs.readFileSync('design-mobile.html','utf8');
const catalog=JSON.parse(html.match(/<script id="i18n-data" type="application\/json">([\s\S]*?)<\/script>/)[1]).ja;
function browserModel(store=new Map()){
 const nodes=new Map(),events={};let fail=false;
 const element=()=>({innerHTML:'',textContent:'',style:{setProperty(){}},className:'',inert:false,hidden:false,scrollTop:0,clientWidth:360,clientHeight:520,offsetHeight:340,focus(){},setAttribute(){},querySelector(){return element()},querySelectorAll(){return []},addEventListener(){},scrollIntoView(){}});
 const document={hidden:false,addEventListener(name,fn){(events[name]??=[]).push(fn)},querySelector(selector){if(!nodes.has(selector)){const el=element();if(['#photo-data','#extra-card-data','#audio-data','#situation-quiz-data','#i18n-data'].includes(selector))el.textContent=html.match(new RegExp('<script id="'+selector.slice(1)+'" type="application/json">([\\s\\S]*?)<\\/script>'))[1];nodes.set(selector,el)}return nodes.get(selector)}};
 const context=vm.createContext({console,Date,Math,JSON,String,Number,Object,Array,Set,Map,Error,encodeURIComponent,structuredClone,performance:{now:()=>100},document,window:{addEventListener(){}},setTimeout(){return 1},clearTimeout(){},Audio:class{constructor(src){this.src=src;this.paused=false}play(){return {catch(){}}}pause(){this.paused=true}},localStorage:{getItem:k=>store.get(k)||null,setItem(k,v){if(fail)throw Error('full');store.set(k,v)}}});
 vm.runInContext(html.match(/<script>([\s\S]*?)<\/script>/)[1],context);
 return {run:s=>vm.runInContext(s,context),json:s=>JSON.parse(vm.runInContext('JSON.stringify('+s+')',context)),store,fail:v=>fail=v,events};
}
test('영어·일본어 전환은 별도 설정만 저장하고 새로고침 후 복원한다',()=>{
 const e=browserModel();e.run("handle('skip');handle('daily');handle('launchSession')");
 const before=e.json('state'),keys=new Map(e.store);
 e.run("handle('language')");assert.equal(e.run('uiLanguage'),'ja');assert.match(e.run("$('#view').innerHTML"),/この看板は/);assert.deepEqual(e.json('state'),before);
 for(const [key,value] of keys)assert.equal(e.store.get(key),value);
 assert.equal(e.store.get('sign-korean-ui-language-v1'),'ja');assert.equal(browserModel(e.store).run('uiLanguage'),'ja');
 e.run("handle('language')");assert.equal(e.run('uiLanguage'),'en');assert.deepEqual(e.json('state'),before);
 const invalid=browserModel(new Map([['sign-korean-ui-language-v1','ko']]));assert.equal(invalid.run('uiLanguage'),'en');
});
test('언어 저장 실패는 화면과 기존 저장을 보존한다',()=>{
 const e=browserModel(),before=new Map(e.store);e.fail(true);e.run("handle('language')");assert.equal(e.run('uiLanguage'),'en');assert.deepEqual(e.store,before);assert.match(e.run("$('#feedback').innerHTML"),/Could not save language/);
});
test('50문항 질문·보기·해설 전체 번역과 ID 채점을 유지한다',()=>{
 const data=JSON.parse(fs.readFileSync('assets/quiz/situation-quiz.json'));
 for(const q of data.questions)for(const source of [q.prompt,q.explanation,...q.choices.map(c=>c.text)]){assert.ok(catalog[source],q.id+': '+source);assert.match(catalog[source],/[ぁ-んァ-ン一-龯]/)}
 const e=browserModel();e.run("handle('situationQuiz');handleQuiz('start');const testQ=quizData.questions.find(q=>q.id===quizState.session.questionIds[0]);handleQuiz('answer',testQ.correctChoiceId,testQ.id)");
 const before=e.json('quizState'),saved=new Map(e.store);e.run("handle('language')");assert.deepEqual(e.json('quizState'),before);assert.equal(e.run('quizResult(quizState.session,quizData).correct'),1);assert.match(e.run("$('#view').innerHTML"),/正解/);
 assert.ok(e.run("$('#view').innerHTML.includes(uiCatalog.ja[testQ.explanation])"));for(const [key,value] of saved)assert.equal(e.store.get(key),value);
 e.run("handle('language')");assert.match(e.run("$('#view').innerHTML"),/✓ Correct/);assert.deepEqual(e.json('quizState'),before);
});
test('HTML 속성·학습 뜻·로마자·자산 경로를 안전하게 보존한다',()=>{
 const source='<h2 class="meaning">Safety</h2><p class="roman">annyeong</p><button data-action="listen" aria-label="Listen to 약국">Listen</button><img src="assets/photos/Listen.jpg" alt="Photo unavailable."><p>Food &amp; cafés</p>';
 const ja=localizeMarkup(source,'ja',catalog);assert.match(ja,/<h2 class="meaning">Safety<\/h2>/);assert.match(ja,/>annyeong<\/p>/);assert.match(ja,/src="assets\/photos\/Listen.jpg"/);assert.match(ja,/aria-label="약국を聞く"/);assert.match(ja,/食事・カフェ/);assert.equal(localizeMarkup(source,'en',catalog),source);
 assert.equal(translateUiText('3 signs','ja',catalog),'3枚の看板');
 assert.equal(localizeMarkup('<p>Test</p>','ja',{Test:'<script>"&'}),'<p>&lt;script&gt;&quot;&amp;</p>');
});
test('두 HTML의 번역 내장이 원본 데이터와 일치하고 언어 전환기를 제공한다',()=>{
 for(const path of ['design.html','design-mobile.html']){const page=fs.readFileSync(path,'utf8');assert.deepEqual(JSON.parse(page.match(/<script id="i18n-data" type="application\/json">([\s\S]*?)<\/script>/)[1]),{ja:catalog});assert.match(page,/function languageToggle/)}
 assert.ok(Buffer.byteLength(JSON.stringify(catalog)+fs.readFileSync(new URL('./i18n-core.mjs',import.meta.url))+fs.readFileSync(new URL('./i18n-ui.js',import.meta.url))+fs.readFileSync(new URL('./i18n.css',import.meta.url)))<100*1024,'i18n source budget: 100 KiB');
});
test('학습·퀴즈·순간 판독은 같은 아이콘형 뒤로가기 버튼을 사용한다',()=>{
 for(const path of ['design.html','design-mobile.html']){
  const page=fs.readFileSync(path,'utf8');
  assert.match(page,/function appBackButton/);assert.match(page,/class=\"circle app-back\"/);
  assert.match(page,/appBackButton\('home','quiz'\)/);assert.match(page,/appBackButton\('home','speed'\)/);
  assert.doesNotMatch(page,/quizButton\('Back to home','home'\)/);assert.doesNotMatch(page,/speedButton\('Back to home','home'\)/);
 }
});
test('180개 카드의 일본어 화면에서 사진·단어·뜻·발음 참조를 유지한다',()=>{
 const e=browserModel();e.run("uiLanguage='ja';state.roman=true");
 for(const c of e.json('cards.map(c=>({id:c.id,korean:c.korean,meaning:c.meaning}))')){
  e.run(`preview={id:${JSON.stringify(c.id)},from:'home'};face='back';screen='preview';render()`);
  const view=e.run("$('#view').innerHTML");assert.match(view,/発音を聞く/);assert.ok(view.includes('data-action="listen"'));assert.ok(view.includes(c.korean));
  assert.equal(e.run('currentCard().meaning'),c.meaning);assert.match(e.run('uiText(currentCard().tip)'),/[ぁ-んァ-ン一-龯]/);
 }
});
test('난이도와 설정 화면은 한글 UI 없이 영어·일본어로 표시한다',()=>{
 for(const language of ['en','ja']){
  const e=browserModel();e.run(`uiLanguage='${language}';handle('skip');handle('daily')`);
  assert.doesNotMatch(e.run("$('#view').innerHTML"),/[가-힣]/,language+' difficulty setup');
  e.run("screen='settings';render()");assert.doesNotMatch(e.run("$('#view').innerHTML"),/[가-힣]/,language+' settings');
 }
});
test('카드 더미는 실제 다음 카드만 표시하고 마지막 카드에서는 사라진다',()=>{
 const e=browserModel();e.run("handle('skip');startSession(cards.slice(0,3).map(c=>c.id),'Recall','home',true,{count:3,level:'low',categories:cats.map(c=>c.id)})");
 assert.equal((e.run('studyDeckStart(false)').match(/class="deck-layer /g)||[]).length,2);
 assert.ok(e.run('studyDeckStart(false).includes(signImage(byId[state.session.ids[1]]))'));
 e.run('state.session.index=1');assert.equal((e.run('studyDeckStart(false)').match(/class="deck-layer /g)||[]).length,1);
 e.run('state.session.index=2');assert.equal((e.run('studyDeckStart(false)').match(/class="deck-layer /g)||[]).length,0);
});
test('모르겠어요는 먼저 뜻을 공개하고 다음 카드에서만 복습을 기록한다',()=>{
 const e=browserModel();e.run("handle('skip');startSession(['verified_1','verified_8'],'Recall','home',true,{count:2,level:'low',categories:cats.map(c=>c.id)})");
 assert.doesNotMatch(e.run("$('#view').innerHTML"),/class="meaning"|class="hangul"/);
 const before=e.json('state');e.run("handle('practice')");assert.equal(e.run('modal'),'studyAnswer');assert.deepEqual(e.json('state'),before);assert.match(e.run("$('#overlay').innerHTML"),/Pharmacy/);
 e.run("handle('closeModal')");assert.deepEqual(e.json('state'),before);assert.equal(e.run('modal'),null);
 e.run("handle('practice')");e.fail(true);e.run("handle('confirmStudyAnswer')");assert.deepEqual(e.json('state'),before);assert.equal(e.run('modal'),'studyAnswer');
 e.fail(false);e.run("handle('confirmStudyAnswer');handle('confirmStudyAnswer')");assert.equal(e.run('state.session.index'),1);assert.equal(e.run('state.session.actions.length'),1);assert.equal(e.run("progress('verified_1').status"),'practice');
});

test('학습 사진을 가볍게 눌러도 답이 열리지 않고 왼쪽 방향키로 뜻을 확인한다',()=>{
 const e=browserModel();e.run("handle('skip');startSession(['verified_1'],'Recall','home',true)");
 const before=e.json('state'),target={closest:s=>s==='#flashcard'?{}:null};
 for(const handler of e.events.click)handler({target});assert.equal(e.run('modal'),null);assert.deepEqual(e.json('state'),before);
 for(const handler of e.events.keydown)handler({key:'ArrowLeft',target,preventDefault(){}});assert.equal(e.run('modal'),'studyAnswer');assert.deepEqual(e.json('state'),before);
 e.run("handle('closeModal');handle('preview','verified_1')");for(const handler of e.events.click)handler({target});assert.match(e.run("$('#view').innerHTML"),/class="meaning">Pharmacy/);
});

test('생성 장면 출처 표시는 이미지 URL·내장 바이트를 바꾸지 않는다',()=>{
 const e=browserModel();const output=e.run(`generatedSceneDisclosure('<img src="data:image/jpeg;base64,License" alt="Real photograph"><p>License</p>')`);
 assert.match(output,/src="data:image\/jpeg;base64,License"/);assert.match(output,/alt="AI-generated street scene"/);assert.match(output,/<p>Generation details<\/p>/);
});
