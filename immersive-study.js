function photoStudyView(){
 const c=currentCard();if(!c)return '<p>Card unavailable.</p>';
 const s=state.session,isPreview=!!preview,backFace=isPreview&&face==='back',total=isPreview?0:s.ids.length;
 return `<header class="immersive-top"><div class="study-brand"><span class="study-mark" lang="ko">한</span><div><strong>Korean Word Master</strong><small>Korean street signs</small></div></div><div class="header-tools">${languageToggle()}<button class="circle" data-action="${isPreview?'closePreview':'pause'}" aria-label="${isPreview?'Close preview':'Pause learning'}">${icon('close')}</button></div></header>
 <div class="study-progress" aria-label="${isPreview?'Card preview':s.index+' of '+total+' answered'}">${!isPreview?`<div class="study-segments" aria-hidden="true">${s.ids.map((id,i)=>`<span class="${i<s.index?'done':i===s.index?'current':''}"></span>`).join('')}</div>`:'<span class="study-preview-label">CARD PREVIEW</span>'}<span class="immersive-position">${isPreview?'EXPLORE':String(s.index+1).padStart(2,'0')+' / '+String(total).padStart(2,'0')}</span></div>
 ${studyDeckStart(isPreview)}<article id="flashcard" class="photo-stage" tabindex="0" aria-label="Photograph of ${esc(c.korean)}. ${isPreview?'Preview does not change your progress.':'Swipe left to practice again, right if you know it.'}"><div data-photo-frame>${annotatedPhoto(c,photoFocus)}<div class="photo-error" hidden>Photo unavailable.<button data-action="retryPhoto">Try again</button></div></div><div class="study-photo-meta"><span>${esc(c.location)}</span><button class="photo-info" data-action="credits" aria-label="Photo source and license">i</button></div></article></div>
 <div class="photo-tools"><span class="target-caption">${photoFocus?'Read the marked word':'Whole photograph'}</span><button data-action="photoMode">${photoFocus?'Whole photo':'Focus on word'}</button><button data-action="zoom" aria-label="Enlarge photograph">${icon('zoom')}</button></div><div class="stamp" id="stamp" aria-hidden="true"></div>
 ${isPreview?`<section id="info-sheet" class="info-sheet ${sheetHidden?'photo-only':''}" aria-label="Word information"><button class="sheet-grip" data-action="sheet" aria-expanded="${!sheetHidden}" aria-controls="sheet-content"><span>${sheetHidden?'Show details':'Hide details'}</span></button><div class="sheet-meta"><span>READ THE SIGN</span><span>${levels[c.level].name}</span></div><div class="sheet-word"><h1 class="hangul" lang="ko">${esc(c.korean)}</h1><button class="listen" id="listen" data-action="listen" aria-label="Listen to ${esc(c.korean)}">${icon('audio')}<span>Listen</span></button></div><div id="sheet-content" ${sheetHidden?'inert':''}>${backFace?`<h2 class="meaning">${esc(c.meaning)}</h2>${state.roman?`<p class="roman">${esc(c.roman)}</p>`:''}<p class="context">${esc(c.tip)}</p>`:`<p class="context">${esc(catOf(c.cat).name)} · ${esc(c.location)}</p>`}</div><button class="flip" data-action="${backFace&&sheetHidden?'sheet':'flip'}">${backFace&&!sheetHidden?'Hide meaning':'Show meaning'}</button></section>`:`<section id="info-sheet" class="info-sheet recall-question" aria-label="Recall the sign"><span class="eyebrow">READ THE SIGN</span><h2>What does this sign mean?</h2><p>Swipe left if you are unsure. The meaning will appear before you continue.</p></section>`}
 <footer class="study-actions">${isPreview?actionButton('Back to collection','closePreview','btn light'):`<div class="study-action-row"><button class="judge no" data-action="practice"><span class="study-action-icon">${icon('close')}</span><span>I don’t know</span></button><button class="undo" data-action="undo" ${s.undo?'':'disabled'}><span class="study-action-icon">${icon('review')}</span><span>Undo</span></button><button class="judge yes" data-action="known"><span class="study-action-icon">${icon('check')}</span><span>I know this</span></button></div><p class="study-swipe-hint">← I don’t know · Swipe to answer · I know this →</p>`}</footer>`;
}
let studyAnswerCardId=null;
function studyDeckStart(isPreview){
 const upcoming=isPreview?[]:state.session.ids.slice(state.session.index+1,state.session.index+3).map(id=>byId[id]).filter(Boolean);
 return `<div class="study-deck">${upcoming.map((c,i)=>`<div class="deck-layer deck-layer-${i+1}" aria-hidden="true"><img src="${esc(signImage(c))}" alt="" draggable="false" loading="eager"></div>`).reverse().join('')}`;
}
function requestStudyAnswer(){
 if(locked||preview||screen!=='study'||modal||!currentCard())return;
 stopAudio();studyAnswerCardId=currentCard().id;modal='studyAnswer';renderOverlay();
 setTimeout(()=>$('#study-answer-title')?.focus(),0);
}
function studyAnswerView(){
 const c=currentCard();if(!c||c.id!==studyAnswerCardId)return '';
 return `<div class="modal-layer study-answer-layer"><section class="modal study-answer" role="dialog" aria-modal="true" aria-labelledby="study-answer-title"><div class="row"><span class="eyebrow">LET’S LEARN THIS SIGN</span><button class="circle" data-action="closeModal" aria-label="Back to question">${icon('close')}</button></div><h2 id="study-answer-title" tabindex="-1" lang="ko">${esc(c.korean)}</h2><h2 class="meaning">${esc(c.meaning)}</h2>${state.roman?`<p class="roman">${esc(c.roman)}</p>`:''}<p>${esc(c.tip)}</p><button class="listen" id="listen" data-action="listen" aria-label="Listen to ${esc(c.korean)}">${icon('audio')}<span>Listen</span></button><p class="tiny">This sign will be added to your practice list when you continue.</p>${actionButton(state.session.index===state.session.ids.length-1?'Finish session':'Next card','confirmStudyAnswer')}</section></div>`;
}
function confirmStudyAnswer(){
 if(modal!=='studyAnswer'||locked||!currentCard()||currentCard().id!==studyAnswerCardId)return;
 stopAudio();modal=null;renderOverlay();judge('practice');
 if(!locked){modal='studyAnswer';renderOverlay()}else studyAnswerCardId=null;
}
function fitStudyPhoto(){
 const sheet=$('#info-sheet');if(!sheet)return;
 $('#view').style.setProperty('--sheet-size',sheet.offsetHeight+'px');
 const svg=$('#flashcard .annotated-photo'),c=currentCard();
 if(svg&&c){const viewport={width:svg.clientWidth||360,height:svg.clientHeight||520};
  if(autoPhotoFocus&&!photoFocus&&shouldFocusPhoto(c,viewport,c.photo.contentOrigin==='ai-generated'?24:44)){photoFocus=true;render();return}
  svg.setAttribute('viewBox',photoViewBox(c,photoFocus,viewport).join(' '));
 }
}
function attachSwipe(){
 const el=$('#flashcard'),sheet=$('#info-sheet');if(!el||!sheet)return;
 fitStudyPhoto();
 let start=null,dx=0,dy=0,axis=null;
 function reset(){el.style.transform='';sheet.style.transform='';$('#stamp').style.opacity=0;start=null;axis=null;setTimeout(()=>suppressClick=false,250)}
 function down(e){if(locked||modal||e.button!==0||e.target.closest('button:not(.sheet-grip)'))return;const onSheet=e.currentTarget===sheet;if(onSheet&&!e.target.closest('.sheet-grip'))return;if(start||e.isPrimary===false){reset();suppressClick=true;return}start={x:e.clientX,y:e.clientY,t:performance.now(),id:e.pointerId,sheet:onSheet};dx=dy=0;axis=null;}
 function move(e){if(!start||e.pointerId!==start.id)return;dx=e.clientX-start.x;dy=e.clientY-start.y;if(!axis&&Math.hypot(dx,dy)>=12){if(Math.abs(dx)>Math.abs(dy)*1.25&&!start.sheet&&!preview)axis='x';else if(Math.abs(dy)>Math.abs(dx)*1.25)axis='y';else return;e.currentTarget.setPointerCapture(e.pointerId);suppressClick=true}if(axis==='x'){el.style.transform=`translateX(${dx*.55}px)`;const stamp=$('#stamp');stamp.textContent=uiText(dx<0?'Show meaning':'I know this');stamp.style.opacity=Math.min(Math.abs(dx)/110,1)}else if(axis==='y'&&start.sheet&&!sheetHidden){sheet.style.transform=`translateY(${Math.max(-30,dy)}px)`}}
 function end(e){if(!start||e.pointerId!==start.id)return;const elapsed=Math.max(1,performance.now()-start.t),accepted=axis==='x'&&(Math.abs(dx)>=el.clientWidth*.25||(Math.abs(dx)>=55&&Math.abs(dx)/elapsed*1000>=800));const vertical=axis==='y'&&Math.abs(dy)>=45;const direction=dy;const judgment=dx<0?'practice':'known';reset();if(accepted){if(judgment==='practice')requestStudyAnswer();else judge('known')}else if(vertical&&preview){if(direction>0){sheetHidden=true;render()}else{sheetHidden=false;if(face==='front')handle('flip');else render()}}}
 for(const node of [el,sheet]){node.addEventListener('pointerdown',down);node.addEventListener('pointermove',move);node.addEventListener('pointerup',end);node.addEventListener('pointercancel',()=>{suppressClick=true;reset()});node.addEventListener('lostpointercapture',()=>{if(start){suppressClick=true;reset()}})}
}
