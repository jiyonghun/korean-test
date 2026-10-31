const UI_LANGUAGE_KEY='sign-korean-ui-language-v1';
const uiCatalog=JSON.parse($('#i18n-data').textContent);
let uiLanguage='en';
try{const saved=localStorage.getItem(UI_LANGUAGE_KEY);if(saved==='ja'||saved==='en')uiLanguage=saved}catch(e){}
function uiText(text){return translateUiText(text,uiLanguage,uiCatalog[uiLanguage]||{})}
function localizeUI(markup){
 if(photoSources.every(p=>p.contentOrigin==='ai-generated'))markup=generatedSceneDisclosure(markup);
 return localizeMarkup(markup,uiLanguage,uiCatalog[uiLanguage]||{});
}
function generatedSceneDisclosure(markup){
 const pairs=[
 ['FOUND IN WONJU','AI-GENERATED STREET'],['WONJU, SOUTH KOREA / 2020','KOREAN STREET SCENES'],
 ['Real laundry shop sign in Wonju, South Korea','AI-generated Korean laundry storefront'],['세탁소 sign on a real Korean street','AI-generated Korean laundry storefront'],
 ['Photographed in Korea. Learned wherever you are.','AI-generated Korean street scenes for learning.'],
 ['All photographs and pronunciation','All street scenes and pronunciation'],['Real photographs','Korean street scenes'],
 ['Learn everyday Korean from real signs.','Learn everyday Korean through street scenes.'],
 ['Read a real sign. Choose what it means for your situation.','Read the sign in this street scene. Choose what it means for your situation.'],
 ['Real photograph. The outlined rectangle marks','AI-generated scene. The outlined rectangle marks'],
 ['Real Korean photograph in','Korean street scene in'],['Photograph of','Street scene showing'],
 ['Real photograph','AI-generated street scene'],['Original photograph','Generated image'],
 ['Original &amp; author','Image &amp; generation details'],['Original & author','Image & generation details'],['Photo source and license','Image generation details'],['License','Generation details'],['Photograph credits','Image generation details'],
 ['real-photo cards','street-scene cards'],
 ['Real Korean sign photographs. Typecast Soye MP3 playback; unavailable recordings are labeled, never replaced with another voice. Content is pending educational review.','AI-generated Korean street scenes. Existing Typecast Soye MP3 recordings are reused. These are fictional scenes, not verified travel recommendations.']
 ];
 markup=markup.replace(/<p>\d+ cards use real Korean photographs[\s\S]*?<\/p>/,()=>'<p>All street scenes were generated for learning. They show fictional Korean streets and signs inspired by travel areas. They do not document actual businesses, opening hours, schedules, or visitor ratings. Sign text and quiz evidence were checked before use.</p>');
 markup=markup.replace(/<h3>(?:Photograph credits|Image generation details)<\/h3>[\s\S]*?<\/div>$/,()=>'<h3>Image generation details</h3><p>Created with OpenAI image generation. Fictional scenes and sign text were prepared for learning.</p></div>');
 const replaceText=text=>{for(const [from,to] of pairs)text=text.replaceAll(from,to);return text};
 // Asset URLs and embedded image bytes are never rewritten as interface text.
 return markup.replace(/<[^>]*>|[^<]+/g,part=>part.startsWith('<')?part.replace(/\b(aria-label|title|alt)="([^"]*)"/g,(_,key,value)=>`${key}="${replaceText(value)}"`):replaceText(part));
}
function languageToggle(){return `<button class="language-toggle" data-action="language" aria-label="${uiLanguage==='en'?'日本語で見る':'View in English'}"><span lang="en" ${uiLanguage==='en'?'class="chosen"':''}>EN</span><span aria-hidden="true">/</span><span lang="ja" ${uiLanguage==='ja'?'class="chosen"':''}>日本語</span></button>`}
function setDocumentLanguage(){if(document.documentElement)document.documentElement.setAttribute('lang',uiLanguage)}
function toggleInterfaceLanguage(){
 const next=uiLanguage==='en'?'ja':'en';
 try{localStorage.setItem(UI_LANGUAGE_KEY,next)}catch(e){toast('Could not save language. Check browser storage and try again.',true);return}
 const scroll=$('#view').scrollTop;
 stopAudio();stopQuizAudio();uiLanguage=next;setDocumentLanguage();
 if(screen==='situationQuiz')quizRender();else render();
 $('#view').scrollTop=scroll;
 $('#view .language-toggle')?.focus();
}
function renderOverlay(){const layer=$('#overlay');if(modal==='credits'&&currentCard()?.photo.contentOrigin==='ai-generated'){$('#view').inert=true;$('#nav').inert=true;layer.innerHTML=generatedCreditsView(currentCard());setTimeout(()=>layer.querySelector('button')?.focus(),0)}else if(modal==='studyAnswer'){$('#view').inert=true;$('#nav').inert=true;layer.innerHTML=studyAnswerView()}else renderOverlayContent();layer.innerHTML=localizeUI(layer.innerHTML)}
setDocumentLanguage();

function generatedCreditsView(c){return `<div class="modal-layer"><section class="modal" role="dialog" aria-modal="true" aria-labelledby="dialog-title"><h2 id="dialog-title">Image generation details</h2><p lang="ko">${esc(c.korean)}</p><p>Fictional Korean street scene created for learning.</p><p>These images do not document actual shops, current opening hours, schedules or visitor ratings.</p><p class="tiny">Created with OpenAI image generation.</p>${actionButton('Close','closeModal')}</section></div>`}
