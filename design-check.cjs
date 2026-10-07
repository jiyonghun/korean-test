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
  const element = () => ({ innerHTML: '', style: {}, className: '', inert: false,
    scrollTop: 0, clientWidth: 360, addEventListener() {}, focus() {},
    scrollIntoView() {}, setPointerCapture() {}, querySelector() { return element(); } });
  const context = vm.createContext({
    console, Date, Math, JSON, String, Number, Object, Array, Error, encodeURIComponent,
    structuredClone, performance: { now: () => 100 },
    setTimeout(fn) { const id = ++timerId; timers.set(id, fn); return id; },
    clearTimeout(id) { timers.delete(id); },
    document: { hidden: false, addEventListener() {}, querySelector(s) {
      if (!nodes.has(s)) nodes.set(s, element()); return nodes.get(s);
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
assert.equal(t.run('cards.length'), 120);
assert.equal(t.run('cats.every(c => cards.filter(x=>x.cat===c.id).length===20)'), true);
assert.equal(t.run('screen'), 'welcome');
t.run("handle('setup')");
assert.match(t.view(), /Choose at least one category/);
t.run("handle('pick','transport');handle('saveInterests')");
assert.equal(t.run('screen'), 'home');
assert.deepEqual(t.data('state.interests'), ['transport']);
t.run("handle('daily')");
assert.equal(t.run('screen'), 'sessionSetup');
assert.match(t.view(), /Difficulty/);
assert.match(t.view(), /Number of signs/);
t.run("handle('launchSession')");
assert.equal(t.run('state.session.ids.length'), 9); // Transport has 9 Easy cards.
assert.equal(t.run('face'), 'front');
assert.doesNotMatch(t.view(), /class="meaning"/);
t.run("handle('flip')");
assert.match(t.view(), /class="meaning">Exit/);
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
assert.match(t.view(), /2\/9 answered/);
t = environment();
t.run("handle('continue')");
assert.equal(t.run('state.session.index'), 2);
t.run("startSession(['food_0'],'Food & cafés')");
assert.equal(t.run('modal'), 'conflict');
t.run("handle('closeModal')");
assert.equal(t.run('state.session.index'), 2);
const beforeFailure = t.data('state');
failStorage = true;
t.run("judge('known')");
assert.deepEqual(t.data('state'), beforeFailure);
failStorage = false;
for (let i = 2; i < 9; i++) { t.run("judge('known')"); t.flush(); }
assert.equal(t.run('screen'), 'result');
assert.match(t.view(), /You practiced 9 signs/);
assert.equal(t.run('state.session.actions.length'), 9);
t.run('undo()');
assert.equal(t.run('screen'), 'study');
assert.equal(t.run('state.session.index'), 8);
t.run("judge('known')"); t.flush();
t.run("handle('repeat')");
assert.equal(t.run('screen'), 'sessionSetup');
t.run("handle('launchSession')");
assert.deepEqual(t.data('state.session.ids'), ['transport_0']);
t.run("judge('known')"); t.flush();
assert.equal(t.run("progress('transport_0').streak"), 1);
assert.equal(t.run("progress('transport_0').date===dateAfter(1)"), true);
t.run("handle('finish');startSession(['transport_0'],'Review');judge('known')"); t.flush();
assert.equal(t.run("progress('transport_0').date===dateAfter(3)"), true);
t.run("handle('finish');startSession(['transport_0'],'Review');judge('known')"); t.flush();
assert.equal(t.run("progress('transport_0').date===dateAfter(7)"), true);
t.run("handle('finish');startSession(['transport_0'],'Review');judge('practice')"); t.flush();
assert.equal(t.run("progress('transport_0').streak"), 0);
assert.equal(t.run('dueCards().length'), 1);
t.run("handle('finish');category='transport';go('category');handle('preview','transport_2');handle('flip')");
const previewProgress = t.data('state.progress');
t.run("judge('known');handle('closePreview')");
assert.deepEqual(t.data('state.progress'), previewProgress);
assert.equal(t.run('screen'), 'category');
t.run("handle('settings');handle('roman');handle('reset');handle('confirmReset')");
assert.equal(t.run('Object.keys(state.progress).length'), 0);
assert.equal(t.run('state.roman'), true);
assert.deepEqual(t.data('state.interests'), ['transport']);
assert.equal(t.run('state.onboard'), true);
t.run("handle('review')");
assert.match(t.view(), /Your reviews will appear here/);
assert.equal(t.run('cards.every(c=>signImage(c).startsWith("data:image/svg+xml"))'), true);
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
t.run("handle('sessionCategory','transport');handle('sessionCount','30')");
assert.equal(t.run('eligibleCards().every(c=>c.level==="high"&&c.cat==="transport")'), true);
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
assert.doesNotMatch(html, /<script[^>]+src=|<link[^>]+href=|<img[^>]+src="https?:/);
console.log('PASS: 120 cards; onboarding; meaning; judgments; undo; resume; conflict;');
console.log('      save failure rollback; results; repeat; 1/3/7-day review; preview; reset.');
console.log('PASS: images embedded; no external library, font or image dependencies.');
console.log('PASS: difficulty/category filtering; 10/20/30 sessions; no duplicates;');
console.log('      short/empty pools; option persistence; resume; conflict; setup cancel.');
