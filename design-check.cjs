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
  const element = () => ({ innerHTML: '', textContent: '', style: {}, className: '', inert: false,
    scrollTop: 0, clientWidth: 360, addEventListener() {}, focus() {},
    scrollIntoView() {}, setPointerCapture() {}, querySelector() { return element(); } });
  const context = vm.createContext({
    console, Date, Math, JSON, String, Number, Object, Array, Error, encodeURIComponent,
    structuredClone, performance: { now: () => 100 },
    Audio: class { constructor(src){this.src=src;this.currentTime=0;this.paused=false;} play(){return {catch:fn=>{this.reject=fn;}};} pause(){this.paused=true;} },
    setTimeout(fn) { const id = ++timerId; timers.set(id, fn); return id; },
    clearTimeout(id) { timers.delete(id); },
    document: { hidden: false, addEventListener() {}, querySelector(s) {
      if (!nodes.has(s)) {const el=element();if(s==='#photo-data'||s==='#audio-data')el.textContent=html.match(new RegExp('<script id="'+s.slice(1)+'" type="application/json">([\\s\\S]*?)<\\/script>'))[1];nodes.set(s,el);} return nodes.get(s);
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
assert.equal(t.run('cards.length'), 65);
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
t.run("handle('launchSession')");
assert.equal(t.run('state.session.ids.length'), 10);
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
assert.match(t.view(), /2\/10 answered/);
t = environment();
t.run("handle('continue')");
assert.equal(t.run('state.session.index'), 2);
t.run("startSession(['real_6_0'],'Food & cafés')");
assert.equal(t.run('modal'), 'conflict');
t.run("handle('closeModal')");
assert.equal(t.run('state.session.index'), 2);
const beforeFailure = t.data('state');
failStorage = true;
t.run("judge('known')");
assert.deepEqual(t.data('state'), beforeFailure);
failStorage = false;
for (let i = 2; i < 10; i++) { t.run("judge('known')"); t.flush(); }
assert.equal(t.run('screen'), 'result');
assert.match(t.view(), /You practiced 10 signs/);
assert.equal(t.run('state.session.actions.length'), 10);
t.run('undo()');
assert.equal(t.run('screen'), 'study');
assert.equal(t.run('state.session.index'), 9);
t.run("judge('known')"); t.flush();
t.run("handle('repeat')");
assert.equal(t.run('screen'), 'sessionSetup');
t.run("handle('launchSession')");
assert.deepEqual(t.data('state.session.ids'), ['real_1_0']);
t.run("judge('known')"); t.flush();
assert.equal(t.run("progress('real_1_0').streak"), 1);
assert.equal(t.run("progress('real_1_0').date===dateAfter(1)"), true);
t.run("handle('finish');startSession(['real_1_0'],'Review');judge('known')"); t.flush();
assert.equal(t.run("progress('real_1_0').date===dateAfter(3)"), true);
t.run("handle('finish');startSession(['real_1_0'],'Review');judge('known')"); t.flush();
assert.equal(t.run("progress('real_1_0').date===dateAfter(7)"), true);
t.run("handle('finish');startSession(['real_1_0'],'Review');judge('practice')"); t.flush();
assert.equal(t.run("progress('real_1_0').streak"), 0);
assert.equal(t.run('dueCards().length'), 1);
t.run("handle('finish');category='shopping';go('category');handle('preview','real_8_0');handle('flip')");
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
t.run("handle('launchSession')");
assert.equal(t.run('state.session.ids.length'), 30);
assert.equal(t.run('state.session.ids.every(id=>byId[id].level==="low")'), true);
assert.equal(t.run('new Set(state.session.ids).size'), 30);
t.run("handle('pause');handle('leave')");
t = environment();
t.run("handle('continue')");
assert.equal(t.run('state.session.ids.length'), 30);
assert.equal(t.run('state.session.options.count'), 30);
t.run("handle('home');handle('daily');handle('sessionCount','20');handle('launchSession')");
assert.equal(t.run('modal'), 'conflict');
t.run("handle('forceStart')");
assert.equal(t.run('state.session.ids.length'), 20);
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
t.run("handle('preview','real_1_0');handle('listen')");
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
assert.doesNotMatch(html, /<script[^>]+src=|<link[^>]+href=|<img[^>]+src="https?:/);
console.log('PASS: real photograph cards; onboarding; meaning; judgments; undo; resume; conflict;');
console.log('      save failure rollback; results; repeat; 1/3/7-day review; preview; reset.');
console.log('PASS: images embedded; no external library, font or image dependencies.');
console.log('PASS: difficulty/category filtering; 10/20/30 sessions; no duplicates;');
console.log('      short/empty pools; option persistence; resume; conflict; setup cancel.');
console.log('PASS: photo credits; missing audio; bundled audio playback lifecycle (mocked); attribution.');
