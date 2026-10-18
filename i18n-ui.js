const UI_LANGUAGE_KEY='sign-korean-ui-language-v1';
const uiCatalog=JSON.parse($('#i18n-data').textContent);
let uiLanguage='en';
try{const saved=localStorage.getItem(UI_LANGUAGE_KEY);if(saved==='ko'||saved==='en')uiLanguage=saved}catch(e){}
function uiText(text){return translateUiText(text,uiLanguage,uiCatalog)}
function localizeUI(markup){return localizeMarkup(markup,uiLanguage,uiCatalog)}
function languageToggle(){return `<button class="language-toggle" data-action="language" aria-label="${uiLanguage==='en'?'한국어로 보기':'View in English'}"><span lang="ko" ${uiLanguage==='ko'?'class="chosen"':''}>한국어</span><span aria-hidden="true">/</span><span lang="en" ${uiLanguage==='en'?'class="chosen"':''}>EN</span></button>`}
function setDocumentLanguage(){if(document.documentElement)document.documentElement.setAttribute('lang',uiLanguage)}
function toggleInterfaceLanguage(){
 const next=uiLanguage==='en'?'ko':'en';
 try{localStorage.setItem(UI_LANGUAGE_KEY,next)}catch(e){toast('Could not save language. Check browser storage and try again.',true);return}
 const scroll=$('#view').scrollTop;
 stopAudio();stopQuizAudio();uiLanguage=next;setDocumentLanguage();
 if(screen==='situationQuiz')quizRender();else render();
 $('#view').scrollTop=scroll;
 $('#view .language-toggle')?.focus();
}
function renderOverlay(){renderOverlayContent();const layer=$('#overlay');layer.innerHTML=localizeUI(layer.innerHTML)}
setDocumentLanguage();
