// Run: node koreanTest/design-check.cjs
// Tests the standalone prototype's state/render logic without browser dependencies.
// This is not a substitute for visual or native touch-device testing.
const fs = require('node:fs');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const path = require('node:path');
const html = fs.readFileSync(path.join(__dirname, 'design.html'), 'utf8');
const source = html.match(/<script>([\s\S]*?)<\/script>/)[1];
const stored = new Map();
let failStorage = false;
function environment() {
  const nodes = new Map();
  const timers = new Map();
  let timerId = 0;
  const element = () => ({ innerHTML: '', textContent: '', style: {setProperty(){}}, className: '', inert: false,offsetHeight:340,
    scrollTop: 0, clientWidth: 360, clientHeight:520,setAttribute(){}, handlers:{}, addEventListener(name,fn) {this.handlers[name]=fn}, focus() {},
    scrollIntoView() {}, setPointerCapture() {}, querySelector() { return element(); } });
  const context = vm.createContext({
    console, Date, Math, JSON, String, Number, Object, Array, Error, encodeURIComponent,
    structuredClone, performance: { now: () => 100 },
    Audio: class { constructor(src){this.src=src;this.currentTime=0;this.paused=false;} play(){return {catch:fn=>{this.reject=fn;}};} pause(){this.paused=true;} },
    setTimeout(fn) { const id = ++timerId; timers.set(id, fn); return id; },
    clearTimeout(id) { timers.delete(id); },
    document: { hidden: false, addEventListener() {}, querySelector(s) {
      if (!nodes.has(s)) {const el=element();if(['#photo-data','#audio-data','#extra-card-data','#situation-quiz-data'].includes(s))el.textContent=html.match(new RegExp('<script id="'+s.slice(1)+'" type="application/json">([\\s\\S]*?)<\\/script>'))[1];nodes.set(s,el);} return nodes.get(s);
    } },
    window: { addEventListener() {} },
    localStorage: { getItem: key => stored.get(key) || null, setItem(key, value) {
      if (failStorage) throw new Error('Quota exceeded'); stored.set(key, value);
    } }
  });
  vm.runInContext(source, context);
  return {
    run: code => vm.runInContext(code, context),
    data: code => JSON.parse(vm.runInContext(`JSON.stringify(${code})`, context)),
    flush() { const jobs = [...timers.values()]; timers.clear(); jobs.forEach(fn => fn()); },
    view: () => nodes.get('#view').innerHTML,
  };
}
let t = environment();
assert.equal(t.run('cards.length'), 180);
assert.equal(t.run('additionalGroups.length'),150);
assert.equal(t.run('new Set(cards.map(c=>c.photo.file)).size'),180);
assert.equal(t.run('new Set(cards.map(c=>c.photo.sha256)).size'),180);
assert.equal(t.run('cards.every(c=>c.box.length===4&&c.box.every(Number.isFinite))'),true);
assert.equal(t.run('cards.every(c=>c.signText.replaceAll(" ","").includes(c.korean.replaceAll(" ","")))'),true);
assert.equal(t.run('cats.every(c => cards.some(x=>x.cat===c.id))'), true);
assert.equal(t.run('cards.every(c=>c.photo?.data&&c.photo.source&&c.photo.license)'),true);
assert.equal(t.run('screen'), 'welcome');
t.run("handle('setup')");
assert.match(t.view(), /Choose at least one category/);
t.run("handle('pick','shopping');handle('saveInterests')");
assert.equal(t.run('screen'), 'home');
assert.deepEqual(t.data('state.interests'), ['shopping']);
t.run("handle('daily')");
assert.equal(t.run('screen'), 'sessionSetup');
assert.match(t.view(), /Difficulty/);
assert.match(t.view(), /Number of signs/);
const firstCount=t.run('Math.min(10,eligibleCards().length)');
t.run("handle('launchSession')");
assert.equal(t.run('state.session.ids.length'), firstCount);
assert.match(t.view(),/class="target-rectangle"/);
assert.match(t.view(),/Read the blue rectangle/);
assert.equal(t.run('face'), 'front');
assert.doesNotMatch(t.view(), /class="meaning"/);
t.run("handle('flip')");
assert.match(t.view(), /class="meaning">Pharmacy/);
t.run("judge('practice')"); t.flush();
assert.equal(t.run('state.session.index'), 1);
assert.equal(t.run('dueCards().length'), 1);
t.run("judge('known')"); t.flush();
assert.equal(t.run('state.session.index'), 2);
t.run('undo()');
assert.equal(t.run('state.session.index'), 1);
assert.equal(t.run('progress(state.session.ids[1]).status'), 'new');
assert.equal(t.run('state.session.undo'), false);
t.run("judge('known')"); t.flush();
t.run("handle('pause');handle('leave')");
assert.equal(t.run('screen'), 'home');
assert.match(t.view(), new RegExp('2/'+firstCount+' answered'));
t = environment();
t.run("handle('continue')");
assert.equal(t.run('state.session.index'), 2);
t.run("startSession(['verified_6'],'Food & cafés')");
assert.equal(t.run('modal'), 'conflict');
t.run("handle('closeModal')");
assert.equal(t.run('state.session.index'), 2);
const beforeFailure = t.data('state');
failStorage = true;
t.run("judge('known')");
assert.deepEqual(t.data('state'), beforeFailure);
failStorage = false;
for (let i = 2; i < firstCount; i++) { t.run("judge('known')"); t.flush(); }
assert.equal(t.run('screen'), 'result');
assert.match(t.view(), new RegExp('You practiced '+firstCount+' signs'));
assert.equal(t.run('state.session.actions.length'), firstCount);
t.run('undo()');
assert.equal(t.run('screen'), 'study');
assert.equal(t.run('state.session.index'), firstCount-1);
t.run("judge('known')"); t.flush();
t.run("handle('repeat')");
assert.equal(t.run('screen'), 'sessionSetup');
t.run("handle('launchSession')");
assert.deepEqual(t.data('state.session.ids'), ['verified_1']);
t.run("judge('known')"); t.flush();
assert.equal(t.run("progress('verified_1').streak"), 1);
assert.equal(t.run("progress('verified_1').date===dateAfter(1)"), true);
t.run("handle('finish');startSession(['verified_1'],'Review');judge('known')"); t.flush();
assert.equal(t.run("progress('verified_1').date===dateAfter(3)"), true);
t.run("handle('finish');startSession(['verified_1'],'Review');judge('known')"); t.flush();
assert.equal(t.run("progress('verified_1').date===dateAfter(7)"), true);
t.run("handle('finish');startSession(['verified_1'],'Review');judge('practice')"); t.flush();
assert.equal(t.run("progress('verified_1').streak"), 0);
assert.equal(t.run('dueCards().length'), 1);
t.run("handle('finish');category='shopping';go('category');handle('preview','verified_8');handle('flip')");
const previewProgress = t.data('state.progress');
t.run("judge('known');handle('closePreview')");
assert.deepEqual(t.data('state.progress'), previewProgress);
assert.equal(t.run('screen'), 'category');
t.run("handle('settings');handle('roman');handle('reset');handle('confirmReset')");
assert.equal(t.run('Object.keys(state.progress).length'), 0);
assert.equal(t.run('state.roman'), true);
assert.deepEqual(t.data('state.interests'), ['shopping']);
assert.equal(t.run('state.onboard'), true);
t.run("handle('review')");
assert.match(t.view(), /Your reviews will appear here/);
assert.equal(t.run('cards.every(c=>signImage(c).startsWith("data:image/jpeg;base64,"))'), true);
// Session options: all three levels, 10/20/30 counts, category filtering and shortage.
t.run("go('home');handle('daily');handle('sessionAll');handle('sessionCount','30')");
assert.equal(t.run('sessionDraft.categories.length'), 6);
const lowCount=t.run('Math.min(30,eligibleCards().length)');
t.run("handle('launchSession')");
assert.equal(t.run('state.session.ids.length'), lowCount);
assert.equal(t.run('state.session.ids.every(id=>byId[id].level==="low")'), true);
assert.equal(t.run('new Set(state.session.ids).size'), lowCount);
t.run("handle('pause');handle('leave')");
t = environment();
t.run("handle('continue')");
assert.equal(t.run('state.session.ids.length'), lowCount);
assert.equal(t.run('state.session.options.count'), 30);
t.run("handle('home');handle('daily');handle('sessionCount','20');handle('launchSession')");
assert.equal(t.run('modal'), 'conflict');
t.run("handle('forceStart')");
assert.equal(t.run('state.session.ids.length'), Math.min(20,lowCount));
assert.equal(t.run('state.session.options.count'), 20);
t.run("handle('home');handle('daily');handle('sessionLevel','medium')");
assert.equal(t.run('sessionDraft.level'), 'medium');
assert.equal(t.run('eligibleCards().every(c=>c.level==="medium")'), true);
t.run("handle('sessionLevel','high');handle('sessionAll')");
assert.equal(t.run('sessionDraft.categories.length'), 0);
assert.match(t.view(), /Choose at least one category/);
assert.match(t.view(), /data-action="launchSession" disabled/);
t.run("handle('sessionCategory','stays');handle('sessionCount','30')");
assert.equal(t.run('eligibleCards().every(c=>c.level==="high"&&c.cat==="stays")'), true);
assert.match(t.view(), /with no repeats/);
const available = t.run('eligibleCards().length');
t.run("handle('launchSession');handle('forceStart')");
assert.equal(t.run('state.session.ids.length'), available);
const liveSession = t.data('state.session');
t.run("handle('home');handle('daily');handle('sessionCount','10');handle('cancelSessionSetup')");
assert.equal(t.run('screen'), 'home');
assert.deepEqual(t.data('state.session'), liveSession);
assert.equal(t.run('state.sessionOptions.count'), 30);
t.run("handle('daily');handle('sessionAll');handle('sessionLevel','low');handle('sessionCount','10');handle('launchSession');handle('forceStart')");
assert.equal(t.run('state.session.ids.length'), 10);
// Failed new-session persistence must leave the live session and defaults intact.
t.run("handle('home');handle('daily');handle('sessionCount','20');handle('launchSession')");
const beforeStartFailure = t.data('state');
failStorage = true;
t.run("handle('forceStart')");
assert.deepEqual(t.data('state'), beforeStartFailure);
assert.equal(t.run('modal'), null);
failStorage = false;
// Review eligibility remains separate from ordinary practice eligibility.
t.run("handle('continue');judge('practice')"); t.flush();
t.run("handle('home');handle('review');handle('startReview')");
assert.equal(t.run('screen'), 'sessionSetup');
assert.equal(t.run('sessionDraft.mode'), 'review');
assert.equal(t.run('eligibleCards().length'), 1);
t.run("handle('sessionLevel','high')");
assert.equal(t.run('eligibleCards().length'), 0);
assert.match(t.view(), /No signs match these choices/);
// Missing recordings are explicit, not silently synthesized by another voice.
t.run("delete audioByText['약국'];handle('preview','verified_1');handle('listen')");
assert.equal(t.run('speaking'),false);
assert.match(t.run("$('#feedback').innerHTML"),/Soye audio is not available/);
t.run("handle('credits')");
assert.match(t.run("$('#overlay').innerHTML"),/Rickinasia/);
assert.match(t.run("$('#overlay').innerHTML"),/CC BY-SA 4.0/);
t.run("handle('closeModal');audioByText['약국']='data:audio/mpeg;base64,TEST_FIXTURE';handle('listen')");
assert.equal(t.run('speaking'),true);
t.run('globalThis.finishedAudio=activeAudio;handle("listen")');
assert.equal(t.run('finishedAudio.paused'),true);
assert.equal(t.run('speaking'),false);
t.run('finishedAudio.onended()'); // stale completion may not affect a later recording.
t.run('handle("listen");globalThis.newAudio=activeAudio;finishedAudio.onerror()');
assert.equal(t.run('speaking'),true);
t.run('newAudio.onended()');
assert.equal(t.run('speaking'),false);
t.run('handle("listen");activeAudio.reject();');
assert.equal(t.run('speaking'),false);
assert.match(t.run("$('#feedback').innerHTML"),/Could not play Soye audio/);
t.run('handle("listen");globalThis.leavingAudio=activeAudio;handle("home")');
assert.equal(t.run('leavingAudio.paused'),true);
assert.equal(t.run('speaking'),false);
assert.equal(t.run('audioBundle.source'), 'api-page');
assert.equal(t.run('audioBundle.generated_by'), 'codex');
assert.doesNotMatch(source,/speechSynthesis|SpeechSynthesisUtterance/);
// Source integrity and dimensions: catches aliases or changed files behind reviewed bounds.
const crypto=require('node:crypto');
const photoPayload=JSON.parse(html.match(/<script id="photo-data" type="application\/json">([\s\S]*?)<\/script>/)[1]);
function jpegSize(bytes){
  for(let i=2;i<bytes.length;){
    assert.equal(bytes[i++],255);while(bytes[i]===255)i++;
    const marker=bytes[i++];if(marker===217||marker===218)break;
    const size=bytes.readUInt16BE(i);
    if([192,193,194,195,197,198,199,201,202,203,205,206,207].includes(marker))return[bytes.readUInt16BE(i+5),bytes.readUInt16BE(i+3)];
    i+=size;
  }
  throw Error('JPEG frame dimensions missing');
}
for(const p of photoPayload){const bytes=fs.readFileSync(path.join(__dirname,p.file));assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'),p.sha256);assert.deepEqual(jpegSize(bytes),[p.width,p.height]);assert.equal(bytes.toString('base64'),p.data.split(',')[1]);}
assert.equal(photoPayload.length,180);
const reviewed=JSON.parse(fs.readFileSync(path.join(__dirname,'assets/photos/cards.json'),'utf8'));
assert.deepEqual(reviewed.map(c=>[c.id,c.korean,c.box,c.signText]),t.data('cards.map(c=>[c.id,c.korean,c.box,c.signText])'));
assert.deepEqual(reviewed.map(c=>c.level),t.data('cards.map(c=>c.level)'));
assert.deepEqual(t.data("['low','medium','high'].map(l=>additionalGroups.filter(g=>g[6]===l).length)"),[48,73,29]);
assert.deepEqual(t.data("['low','medium','high'].map(l=>additionalGroups.slice(100).filter(g=>g[6]===l).length)"),[13,25,12]);
const mobileHtml=fs.readFileSync(path.join(__dirname,'design-mobile.html'),'utf8');
const mobilePhotos=JSON.parse(mobileHtml.match(/<script id="photo-data" type="application\/json">([\s\S]*?)<\/script>/)[1]);
assert.equal(mobilePhotos.length,180);assert.equal(mobilePhotos.every(p=>p.data===p.file&&fs.existsSync(path.join(__dirname,p.file))),true);
// 음성은 오프라인 재생용으로 내장하므로 화면 자체의 크기와 별도로 검증한다.
assert.ok(Buffer.byteLength(mobileHtml.replace(/<!-- AUDIO_DATA_START -->[\s\S]*?<!-- AUDIO_DATA_END -->/,'').replace(/<!-- SITUATION_QUIZ_DATA_START -->[\s\S]*?<!-- SITUATION_QUIZ_DATA_END -->/,'').replace(/\/\/ SITUATION_QUIZ_JS_START[\s\S]*?\/\/ SITUATION_QUIZ_JS_END/,'').replace(/\/\* SITUATION_QUIZ_CSS_START \*\/[\s\S]*?\/\* SITUATION_QUIZ_CSS_END \*\//,''))<300000);
const audioManifest=JSON.parse(fs.readFileSync(path.join(__dirname,'assets/audio/manifest.json'),'utf8'));
for(const page of [html,mobileHtml]){
  const bundle=JSON.parse(page.match(/<script id="audio-data" type="application\/json">([\s\S]*?)<\/script>/)[1]);
  assert.equal(bundle.entries.length,audioManifest.entries.length);
  for(const entry of bundle.entries){
    const bytes=fs.readFileSync(path.join(__dirname,entry.file));
    assert.equal(entry.data,'data:audio/mpeg;base64,'+bytes.toString('base64'));
    assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'),entry.sha256);
    assert.ok(reviewed.some(c=>c.korean===entry.text));
  }
  assert.equal(bundle.coverage.ready_cards,reviewed.filter(c=>bundle.entries.some(e=>e.text===c.korean)).length);
}
t.run("handle('preview','verified_6')");
const focusedBox=t.data('photoViewBox(currentCard(),true)');
assert.equal(t.run('currentCard().signText'),'스타벅스커피');
assert.match(t.view(),/data-target="커피"/);
t.run("handle('photoMode')");
assert.equal(t.run('photoFocus'),false);
assert.notDeepEqual(t.data('photoViewBox(currentCard(),photoFocus)'),focusedBox);
assert.match(t.view(),/Focus on word/);
assert.match(t.view(),/data-target="커피"/);
t.run("handle('zoom')");
assert.match(t.run("$('#overlay').innerHTML"),/class="target-rectangle"/);
t.run("handle('photoMode')");
assert.equal(t.run('photoFocus'),true);
assert.match(t.run("$('#overlay').innerHTML"),/Show whole photo/);
t.run("handle('closeModal');handle('flip')");
assert.match(t.view(),/class="meaning">Coffee/);
assert.match(t.view(),/data-target="커피"/);
for(const count of [10,20,30]){
  t.run(`preview=null;startSession(cards.map(c=>c.id),'All verified signs','home',true,{count:${count},level:'low',categories:cats.map(c=>c.id)})`);
  assert.equal(t.run('state.session.ids.length'),count);
  assert.equal(t.run('new Set(state.session.ids.map(id=>byId[id].photo.sha256)).size'),count);
}
// Pointer gestures: horizontal answers, vertical reveals, cancellations never answer.
t.run(`preview=null;startSession(cards.map(c=>c.id),'Gesture test','home',true,{count:10,level:'low',categories:cats.map(c=>c.id)});
function gesture(node,points,cancel=false){const el=$(node);const target={closest:s=>node==='#info-sheet'&&s==='.sheet-grip'?{}:null};for(const [type,x,y] of points){el.handlers[type]({button:0,isPrimary:true,pointerId:7,clientX:x,clientY:y,currentTarget:el,target})}if(cancel)el.handlers.pointercancel({});}
`);
assert.equal(t.run('sheetHidden'),true);
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',180,260],['pointerup',180,260]])`);
assert.equal(t.run('sheetHidden'),false);assert.equal(t.run('face'),'back');assert.equal(t.run('state.session.index'),0);
t.run(`gesture('#info-sheet',[['pointerdown',180,450],['pointermove',180,560],['pointerup',180,560]])`);
assert.equal(t.run('sheetHidden'),true);assert.equal(t.run('state.session.index'),0);
t.run(`gesture('#info-sheet',[['pointerdown',200,700],['pointermove',50,700],['pointerup',50,700]])`);
assert.equal(t.run('state.session.index'),0);
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',140,350],['pointerup',140,350]])`);
assert.equal(t.run('state.session.index'),0);
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',280,450],['pointerup',280,450]])`);
assert.equal(t.run('state.session.index'),0);
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',310,350]],true)`);
assert.equal(t.run('state.session.index'),0);
t.run(`{
 const el=$('#flashcard'),target={closest:()=>null},e={button:0,pointerId:7,isPrimary:true,clientX:180,clientY:350,currentTarget:el,target};
 el.handlers.pointerdown(e);el.handlers.pointerdown({...e,pointerId:8,isPrimary:false});el.handlers.pointermove({...e,clientX:310});el.handlers.pointerup({...e,clientX:310});
}`);assert.equal(t.run('state.session.index'),0);
t.run(`{
 const el=$('#info-sheet'),target={closest:()=>null},e={button:0,pointerId:7,isPrimary:true,clientX:180,clientY:450,currentTarget:el,target};
 el.handlers.pointerdown(e);el.handlers.pointermove({...e,clientY:350});el.handlers.pointerup({...e,clientY:350});
}`);assert.equal(t.run('sheetHidden'),true);assert.equal(t.run('state.session.index'),0);
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',50,350],['pointerup',50,350]])`);
assert.equal(t.run('state.session.index'),1);assert.equal(t.run('state.session.actions[0].j'),'practice');
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',310,350],['pointerup',310,350]])`);
assert.equal(t.run('state.session.index'),1);t.flush();
t.run(`gesture('#flashcard',[['pointerdown',180,350],['pointermove',310,350],['pointerup',310,350]])`);
assert.equal(t.run('state.session.index'),2);assert.equal(t.run('state.session.actions[1].j'),'known');t.flush();
t.run("handle('undo')");assert.equal(t.run('state.session.index'),1);
console.log('PASS: horizontal swipe/answer; vertical sheet; short/diagonal/cancelled gestures; rapid-swipe lock; undo.');
// A resumed pre-review session must not show retired, unverified cards.
t.run("state.session.ids=['real_1_0'];save()");
t=environment();
assert.equal(t.run('state.session'),null);
assert.doesNotMatch(html, /<script[^>]+src=|<link[^>]+href=|<img[^>]+src="https?:/);
// Free membership is fixed across filters, new sessions, progress resets and reloads.
stored.clear();t=environment();
assert.equal(t.run('hasFullLibrary()'),false);
assert.equal(t.run('FREE_CARD_IDS.length'),50);
assert.equal(t.run('freeIds.size'),50);
assert.equal(t.run('accessibleCards().length'),50);
assert.equal(t.run('FREE_CARD_IDS.every(canAccess)'),true);
assert.equal(t.run('cats.every(cat=>accessibleCards().some(c=>c.cat===cat.id))'),true);
assert.deepEqual(t.data("['low','medium','high'].map(l=>accessibleCards().filter(c=>c.level===l).length)"),[18,17,15]);
t.run("handle('skip')");assert.match(t.view(),/50 signs, yours to learn/);
assert.match(t.view(),/50 available \/ 180/);
const originalFree=t.data('accessibleCards().map(c=>c.id)');
const lockedIds=t.data('cards.filter(c=>!canAccess(c.id)).map(c=>c.id)');
assert.equal(lockedIds.length,130);
assert.doesNotMatch(t.run("cardList([byId['verified_200']])"),/<img|data:image|photo-200|도장/);
assert.match(t.run("cardList([byId['verified_200']])"),/Locked/);
for(const level of ['low','medium','high'])for(const count of [10,20,30]){
  t.run(`state.session=null;openSessionSetup('learn',cats.map(c=>c.id));sessionDraft.level='${level}';sessionDraft.count=${count};handle('launchSession')`);
  assert.equal(t.run('state.session.ids.every(canAccess)'),true);
  assert.equal(t.run('state.session.ids.length'),Math.min(count,originalFree.filter(id=>t.run(`byId['${id}'].level==='${level}'`)).length));
}
t.run("state.session=null;preview=null;go('home')");
for(const id of lockedIds){
  const before=t.data('state');t.run(`handle('preview','${id}')`);
  assert.equal(t.run('modal'),'upgrade');assert.equal(t.run('screen'),'home');
  assert.deepEqual(t.data('state'),before);assert.equal(t.run('preview'),null);
  assert.match(t.run("$('#overlay').innerHTML"),/\$0\.99/);
  assert.match(t.run("$('#overlay').innerHTML"),/No charge/);
  t.run("handle('closeModal')");
}
t.run("startSession(['verified_200'],'Locked only')");assert.equal(t.run('state.session'),null);assert.equal(t.run('modal'),'upgrade');
t.run("handle('closeModal');startSession(['verified_200','verified_1'],'Mixed request')");
assert.deepEqual(t.data('state.session.ids'),['verified_1']);
// Historical paid progress stays saved, but cannot enter free reviews or repeat decks.
t.run("state.progress.verified_200={status:'practice',streak:0,known:0,practice:1,date:today(),last:1};state.session=null;openSessionSetup('repeat',cats.map(c=>c.id),'home',['verified_200']);sessionDraft.level='medium'");
assert.equal(t.run('dueCards().length'),0);assert.equal(t.run('eligibleCards().length'),0);
assert.equal(t.run("progress('verified_200').practice"),1);
// Old unrestricted sessions must not render, judge, enlarge or undo a paid question.
t.run("state.session={ids:['verified_200'],index:0,face:'front',actions:[],undo:false,name:'Old session',source:'home'};preview=null;go('home');handle('continue')");
assert.equal(t.run('screen'),'home');assert.equal(t.run('modal'),'upgrade');assert.equal(t.run('currentCard()'),null);
const legacy=t.data('state');t.run("judge('known');handle('zoom');handle('flip');handle('listen')");assert.deepEqual(t.data('state'),legacy);
assert.doesNotMatch(t.view(),/photo-stage/);
t.run("handle('closeModal');state.session.index=1;state.session.undo=true;state.session.actions=[{id:'verified_200',j:'practice',before:{status:'new'},face:'front'}];undo()");
assert.equal(t.run('state.session.index'),1);assert.equal(t.run('state.session.actions.length'),1);assert.equal(t.run('modal'),'upgrade');
// Cancellation and storage failures do not unlock or destroy learning progress.
t.run("handle('closeModal');go('home');handle('unlock');handle('demoPurchase')");
assert.equal(t.run('modal'),'confirmPurchase');const beforePurchase=t.data('state');
t.run("handle('closeModal')");assert.equal(t.run('hasFullLibrary()'),false);assert.deepEqual(t.data('state'),beforePurchase);
t.run("handle('confirmDemoPurchase')");assert.equal(t.run('hasFullLibrary()'),false); // no confirmation, no unlock
t.run("handle('unlock');handle('demoPurchase')");failStorage=true;t.run("handle('confirmDemoPurchase')");
assert.deepEqual(t.data('state'),beforePurchase);assert.equal(t.run('modal'),'confirmPurchase');failStorage=false;
t.run("handle('confirmDemoPurchase')");assert.equal(t.run('hasFullLibrary()'),true);assert.equal(t.run('accessibleCards().length'),180);
assert.deepEqual(t.data('state.progress'),beforePurchase.progress);assert.deepEqual(t.data('state.session'),beforePurchase.session);
assert.equal(t.run('dueCards().length'),1);
const purchasedState=t.data('state');t.run("handle('confirmDemoPurchase')");assert.deepEqual(t.data('state'),purchasedState);
t=environment();assert.equal(t.run('hasFullLibrary()'),true);assert.equal(t.run('accessibleCards().length'),180);
t.run("handle('preview','verified_200')");assert.equal(t.run('screen'),'preview');assert.equal(t.run('currentCard().id'),'verified_200');assert.match(t.view(),/photo-stage/);
for(const level of ['low','medium','high'])for(const count of [10,20,30]){
 t.run(`state.session=null;preview=null;openSessionSetup('learn',cats.map(c=>c.id));sessionDraft.level='${level}';sessionDraft.count=${count};handle('launchSession')`);
 assert.equal(t.run('state.session.ids.length'),count);assert.equal(t.run('new Set(state.session.ids).size'),count);
}
t.run("handle('settings');handle('reset');handle('confirmReset')");assert.equal(t.run('hasFullLibrary()'),true);assert.equal(t.run('Object.keys(state.progress).length'),0);
t.run("handle('restorePurchase')");assert.match(t.run("$('#overlay').innerHTML"),/already saved/);assert.equal(t.run('hasFullLibrary()'),true);
// Clearing local demo data is not a real cross-device purchase restoration.
stored.clear();t=environment();t.run("handle('skip');handle('restorePurchase')");
assert.equal(t.run('hasFullLibrary()'),false);assert.match(t.run("$('#overlay').innerHTML"),/No demo purchase/);
t.run("handle('closeModal');handle('reset');handle('confirmReset')");assert.deepEqual(t.data('accessibleCards().map(c=>c.id)'),originalFree);
// A locked preview returns to the requested photograph only after confirmation.
t.run("handle('preview','verified_249');handle('demoPurchase');handle('confirmDemoPurchase')");
assert.equal(t.run('screen'),'preview');assert.equal(t.run('currentCard().id'),'verified_249');
// 실제 내장 음성으로 모든 준비된 카드의 Listen 경로를 검사한다. Audio는 모의 객체다.
const audioCheck=environment();
audioCheck.run("modal=null;state.entitlement={mode:'demo',product:'full-library-v1',unlocked:true}");
for(const card of reviewed.filter(c=>audioManifest.entries.some(e=>e.text===c.korean))){
  audioCheck.run(`handle('preview',${JSON.stringify(card.id)});handle('listen')`);
  assert.equal(audioCheck.run('speaking'),true,card.id+' Listen');
  assert.equal(audioCheck.run('activeAudio.src'),audioCheck.run(`audioByText[${JSON.stringify(card.korean)}]`));
  audioCheck.run('activeAudio.onended()');
  assert.equal(audioCheck.run('speaking'),false);
}
if(audioManifest.status==='complete'){
  assert.equal(audioManifest.entries.length,new Set(reviewed.map(c=>c.korean)).size);
  assert.equal(audioManifest.coverage.ready_cards,reviewed.length);
}
console.log('PASS: every audio-ready card invokes its bundled MP3 through Listen (mocked Audio).');
console.log('PASS: fixed free 50 / premium 130; filters, sessions, preview, historical reviews, resume, undo;');
console.log('      demo confirmation, cancel, idempotence, failed persistence rollback, reload, reset, restore.');
console.log('PASS: real photograph cards; onboarding; meaning; judgments; undo; resume; conflict;');
console.log('      save failure rollback; results; repeat; 1/3/7-day review; preview; reset.');
console.log('PASS: images embedded; no external library, font or image dependencies.');
console.log('PASS: difficulty/category filtering; 10/20/30 sessions; no duplicates;');
console.log('      short/empty pools; option persistence; resume; conflict; setup cancel.');
console.log('PASS: photo credits; missing audio; bundled audio playback lifecycle (mocked); attribution.');
console.log('PASS: 180 unique JPEGs; actual dimensions/hash; reviewed target bounds; coffee-only box;');
console.log('      detail/whole photo; zoom; meaning side; 10/20/30 unique-photo decks; migration.');
