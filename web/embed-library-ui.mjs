// First release: the complete library is free; retain legacy saved state untouched.
import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
const css=await fs.readFile(new URL('./library-ui.css',import.meta.url),'utf8');
html=html.replace(/\/\* LIBRARY_START \*\/[\s\S]*?\/\* LIBRARY_END \*\//,()=> '/* LIBRARY_START */\n'+css+'\n/* LIBRARY_END */');
function update(name,value){const re=new RegExp('^function '+name+'\\([^\\n]*','m');if(!re.test(html))throw Error('Missing '+name);html=html.replace(re,()=>value)}
update('canAccess',"function canAccess(id){return !!byId[id]}");
update('libraryBanner','function libraryBanner(){return `<section class="library-banner"><div><span class="eyebrow">FREE COLLECTION</span><h3>${cards.length} signs, free to learn.</h3><p>All photographs and pronunciation · Unlimited practice</p></div></section>`}');
html=html.replaceAll('purchaseSettings','librarySettings');
update('librarySettings','function librarySettings(){return `<h3>Your collection</h3><div class="settings-group"><div class="setting"><span>All signs are free</span><span class="tiny">${cards.length} photo questions</span></div></div>`}');
update('cardList','function cardList(arr){return `<div class="list">${arr.map(c=>`<button class="list-item" data-action="preview" data-id="${c.id}" aria-label="${esc(c.korean)}"><span class="thumb"><img src="${signImage(c)}" alt="" loading="lazy"></span><span class="grow"><h3>${esc(c.korean)}</h3><span class="tiny">${esc(catOf(c.cat).name)} · ${levels[c.level].name}</span></span>${label(c)}<span class="chev">›</span></button>`).join(\'\')}</div>`}');
html=html.replace(/^function (?:hasFullLibrary|purchaseOverlay|confirmDemoPurchase)\([^\n]*\n/gm,'');
html=html.replace(/^const FREE_CARD_IDS=[^\n]*\n|^const freeIds=[^\n]*\n|^let purchaseIntent=[^\n]*\n/gm,'');
html=html.replace(/^function requestUpgrade\([^\n]*/m,"function reportUnavailableCard(){toast('This card is unavailable.');}").replaceAll('requestUpgrade(', 'reportUnavailableCard(');
html=html.replace("if(['upgrade','confirmPurchase','restorePurchase'].includes(modal)){layer.innerHTML=purchaseOverlay();setTimeout(()=>layer.querySelector('button')?.focus(),0);return}",'');
html=html.replace(/^case '(?:unlock|demoPurchase|confirmDemoPurchase|backToOffer|restorePurchase)':[^\n]*\n/gm,'');
html=html.replaceAll('${st.available} available · ${st.locked} locked','${st.available} signs · All free');
html=html.replace(/<p class="access-summary">[^\n]*?\$\{!hasFullLibrary\(\)\?[^\n]*?:""\}/,'<p class="access-summary">${cards.length} free signs · Unlimited practice</p>');
html=html.replace(/<h3>Demo purchases<\/h3><p>[\s\S]*?<\/p>/,'<h3>Free learning</h3><p>All ${cards.length} photo questions and all Situation Quiz questions are free. No purchase or subscription is required.</p>');
html=html.replaceAll('Read only the blue rectangle.','Read the outlined word.');
if(/hasFullLibrary|purchaseOverlay|confirmDemoPurchase|\$0\.99|data-action="unlock"/.test(html))throw Error('A paid-library path remains.');
await fs.writeFile('design.html',html);
console.log('All 180 photo cards are free. Purchase UI and actions removed.');
