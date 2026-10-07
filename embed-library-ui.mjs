// Repeatable UI integration; the access checks live in design.html's main script.
import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
const css=await fs.readFile('library-ui.css','utf8');
const block='/* LIBRARY_START */\n'+css+'\n/* LIBRARY_END */';
html=html.includes('/* LIBRARY_START */')?html.replace(/\/\* LIBRARY_START \*\/[\s\S]*?\/\* LIBRARY_END \*\//,()=>block):html.replace('</style>',()=>block+'\n</style>');
function update(name,fn){const re=new RegExp('function '+name+'\\([^\\n]*');const old=html.match(re)?.[0];if(!old)throw Error('Missing UI function '+name);html=html.replace(re,()=>fn(old))}
update('renderOverlay',s=>s.includes('purchaseOverlay()')?s:s.replace("if(modal==='zoom')", "if(['upgrade','confirmPurchase','restorePurchase'].includes(modal)){layer.innerHTML=purchaseOverlay();setTimeout(()=>layer.querySelector('button')?.focus(),0);return}if(modal==='zoom')"));
update('photoHomeView',s=>s.replace(/\$\{libraryBanner\(\)\}/g,'').replace('<section class="photo-feature">','${libraryBanner()}<section class="photo-feature">').replace('${cards.length} photo questions','${accessibleCards().length} available / ${cards.length}').replace('${st.all} signs · ${st.new} new','${st.available} available · ${st.locked} locked'));
update('categoryView',s=>s.replace(/\$\{libraryBanner\(\)\}/g,'').replace('<div class="stats">','${libraryBanner()}<div class="stats">').replace('Tap to preview','${st.available} available · ${st.locked} locked'));
update('settingsView',s=>s.replace(/\$\{purchaseSettings\(\)\}/g,'').replace('<h3>Learning</h3>','${purchaseSettings()}<h3>Learning</h3>').replace('1.6 ·','1.7 ·'));
update('reviewView',s=>s.replace('stats().new<cards.length','stats().new<accessibleCards().length').replace('next=cards.map','next=accessibleCards().map'));
update('privacyView',s=>s.includes('Demo purchases')?s:s.replace('<h3>Pronunciation</h3>','<h3>Demo purchases</h3><p>50 fixed photo questions are free. A simulated $0.99 one-time purchase unlocks the current ${cards.length}-question library. No money is collected. Demo access is local to this browser, is not a secure paywall, and cannot be restored across devices. Production requires verified receipts and protected content delivery.</p><h3>Pronunciation</h3>'));
if(!html.includes('class="access-summary"'))html=html.replace('Choose your level, your places, your pace.</p>','Choose your level, your places, your pace.</p><p class="access-summary">${hasFullLibrary()?cards.length+" signs unlocked · Demo": "50 fixed free signs · Unlimited practice"}</p>${!hasFullLibrary()?actionButton("Unlock full collection · $0.99 once","unlock","text-btn"):""}');
await fs.writeFile('design.html',html);
