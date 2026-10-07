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
assert.equal(t.run('state.session.ids.length'), 10);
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
assert.match(t.view(), /2\/10 answered/);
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
for (let i = 2; i < 10; i++) { t.run("judge('known')"); t.flush(); }
assert.equal(t.run('screen'), 'result');
assert.match(t.view(), /You practiced 10 signs/);
assert.equal(t.run('state.session.actions.length'), 10);
t.run('undo()');
assert.equal(t.run('screen'), 'study');
assert.equal(t.run('state.session.index'), 9);
t.run("judge('known')"); t.flush();
t.run("handle('repeat')");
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
assert.doesNotMatch(html, /<script[^>]+src=|<link[^>]+href=|<img[^>]+src="https?:/);
console.log('PASS: 120 cards; onboarding; meaning; judgments; undo; resume; conflict;');
console.log('      save failure rollback; results; repeat; 1/3/7-day review; preview; reset.');
console.log('PASS: images embedded; no external library, font or image dependencies.');
