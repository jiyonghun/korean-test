import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
function block(pattern,value,anchor){if(pattern.test(html))html=html.replace(pattern,()=>value);else{if(!html.includes(anchor))throw Error('Missing i18n anchor: '+anchor);html=html.replace(anchor,()=>value+'\n'+anchor)}}
const ui=JSON.parse(await fs.readFile('assets/i18n/ui-ko.json','utf8')),quiz=JSON.parse(await fs.readFile('assets/i18n/quiz-ko.json','utf8'));
block(/<!-- I18N_DATA_START -->[\s\S]*?<!-- I18N_DATA_END -->/,'<!-- I18N_DATA_START -->\n<script id="i18n-data" type="application/json">'+JSON.stringify({...ui,...quiz}).replaceAll('<','\\u003c')+'</script>\n<!-- I18N_DATA_END -->',"<script>\n'use strict';");
block(/\/\* I18N_CSS_START \*\/[\s\S]*?\/\* I18N_CSS_END \*\//,'/* I18N_CSS_START */\n'+await fs.readFile('i18n.css','utf8')+'\n/* I18N_CSS_END */','</style>');
block(/\/\/ I18N_JS_START[\s\S]*?\/\/ I18N_JS_END/,'// I18N_JS_START\n'+(await fs.readFile('i18n-core.mjs','utf8')).replace(/^export /gm,'')+'\n'+await fs.readFile('i18n-ui.js','utf8')+'\n// I18N_JS_END',"render();if(!storageOK)");
html=html.replace("$('#view').innerHTML=(fns[screen]||homeView)();","$('#view').innerHTML=localizeUI((fns[screen]||homeView)());");
// Navigation and overlays have their own render paths.
if(!html.includes("$('#nav').innerHTML=localizeUI(tabs?"))html=html.replace(/(\$\('#nav'\)\.innerHTML=)(tabs\?[^\n]+):'';/,(_,a,b)=>a+'localizeUI('+b+":'');");
if(!html.includes('function renderOverlayContent(){const layer='))html=html.replace('function renderOverlay(){const layer=', 'function renderOverlayContent(){const layer=');
html=html.replace('${esc(msg)}</div>`;toastTimer=', '${esc(uiText(msg))}</div>`;toastTimer=');
html=html.replace("${on?'Playing…':'Listen'}", "${uiText(on?'Playing…':'Listen')}");
html=html.replace("stamp.textContent=dx<0?'Practice again':'I know this'", "stamp.textContent=uiText(dx<0?'Practice again':'I know this')");
if(!html.includes("case 'language':"))html=html.replace("case 'situationQuiz':", "case 'language':toggleInterfaceLanguage();break;\ncase 'situationQuiz':");
function update(name,change){const re=new RegExp('^function '+name+'\\([^\\n]*','m'),old=html.match(re)?.[0];if(!old)throw Error(name);html=html.replace(re,()=>change(old))}
update('photoHomeView',s=>s.includes('languageToggle()')?s:s.replace('<button class="circle" data-action="settings"','<div class="header-tools">${languageToggle()}<button class="circle" data-action="settings"').replace('</button></header>','</button></div></header>'));
update('photoWelcomeView',s=>s.includes('languageToggle()')?s:s.replace('<section class="welcome photo-welcome">','<section class="welcome photo-welcome"><div class="welcome-language">${languageToggle()}</div>'));
update('settingsView',s=>s.replace('<div class="setting"><span>App language</span><span class="tiny">English</span></div>','<div class="setting"><span>App language</span>${languageToggle()}</div>'));
html=html.replaceAll("toLocaleDateString('en',","toLocaleDateString(uiLanguage==='ko'?'ko-KR':'en',");
await fs.writeFile('design.html',html);
console.log('Korean / English UI catalog embedded; learning and quiz records unchanged.');
