// Quick sign reading UI. It owns a separate storage key and never changes card-learning progress.
let speedState=speedReadingInitial(),speedMode='setup',speedPhase='ready',speedConfirmNew=false,speedError='',speedTimer=null,speedQuestionStartedAt=0;
try{const saved=localStorage.getItem(SPEED_READ_KEY);if(saved)speedState=validateSpeedReadingState(JSON.parse(saved),cards)}catch(e){speedError='Your saved quick reading session could not be resumed.'}

function speedSessionActive(){const s=speedState.session;return !!(s&&s.index<s.cardIds.length)}
function speedReadingHomeCard(){
 const active=speedSessionActive(),last=speedState.session&&!active?speedReadingResult(speedState.session):null;
 return `<section class="speed-home"><div><span class="eyebrow">QUICK SIGN READING</span><h2>3-Second Sign Reading</h2><p>See a street sign briefly, then identify the Korean word you saw.</p></div><button class="btn" data-action="speedRead">${active?'Continue · '+speedState.session.index+'/'+speedState.session.cardIds.length:last?'Practice again':'Start quick reading'}</button>${last?`<span class="tiny">Last result · ${last.correct}/${last.total} correct</span>`:'<span class="tiny">No rankings or streaks · Focused reading practice</span>'}</section>`;
}
function stopSpeedTimer(){if(speedTimer){clearTimeout(speedTimer);speedTimer=null}}
function resetSpeedReadState(){stopSpeedTimer();speedState=speedReadingInitial();speedMode='setup';speedPhase='ready';speedConfirmNew=false;speedError='';try{localStorage.removeItem(SPEED_READ_KEY)}catch(e){}}
function speedSave(next){try{localStorage.setItem(SPEED_READ_KEY,JSON.stringify(next));speedState=next;speedError='';return true}catch(e){speedError='Could not save quick reading progress. Check browser storage and try again.';return false}}
function openSpeedReading(){stopSpeedTimer();speedMode='setup';speedPhase='ready';speedConfirmNew=false;speedError='';go('speedRead')}
function speedButton(label,action,extra=''){return `<button class="speed-button" data-speed-action="${action}" ${extra}>${label}</button>`}
function speedTop(){return `<div class="speed-top">${appBackButton('home','speed')}<span class="tiny">QUICK SIGN READING</span>${speedPhase==='exposure'?'':languageToggle()}</div>`}
function speedSetupView(){
 const active=speedSessionActive(),completed=speedState.session&&!active;
 return `${speedTop()}<span class="eyebrow">READ AT A GLANCE</span><h1 id="speed-heading" tabindex="-1">Quick Sign Reading</h1><p class="sub">A full street scene appears briefly without an answer box. After it disappears, choose the Korean word you saw.</p><section class="speed-how"><div><strong>1</strong><span>Look at the whole scene</span></div><div><strong>2</strong><span>Remember the main sign</span></div><div><strong>3</strong><span>Check the answer and meaning</span></div></section>${active?`<section class="speed-resume"><p>${speedState.session.index} of ${speedState.session.cardIds.length} completed · Saved in this browser</p>${speedButton('Continue practice','continue')}</section>`:completed?speedButton('View last result','result'):''}<fieldset class="speed-options"><legend>Exposure time</legend>${[5000,3000,1000].map(ms=>`<button data-speed-action="exposure" data-value="${ms}" aria-pressed="${speedState.exposureMs===ms}"><strong>${ms/1000}</strong><span>seconds${ms===3000?' · Recommended':''}</span></button>`).join('')}</fieldset><fieldset class="speed-options"><legend>Number of signs</legend>${[5,10].map(n=>`<button data-speed-action="count" data-value="${n}" aria-pressed="${speedState.count===n}"><strong>${n}</strong><span>signs</span></button>`).join('')}</fieldset>${speedButton(active?'Start over':'Start practice','start')}${speedConfirmNew?`<section class="speed-confirm" role="alert"><h2>Start a new practice?</h2><p>Your unfinished quick reading session will be replaced. Card learning progress stays unchanged.</p>${speedButton('Start new practice','confirm')}${speedButton('Keep current practice','cancel')}</section>`:''}`;
}
function speedRunView(){
 const s=speedState.session;if(!s||s.index>=s.cardIds.length)return speedResultView();
 const c=byId[s.cardIds[s.index]],answer=s.answers[c.id],position=`${s.index+1} / ${s.cardIds.length}`;
 if(speedPhase==='ready')return `${speedTop()}<div class="speed-position">${position}</div><section class="speed-ready"><span class="eyebrow">GET READY</span><h1 id="speed-heading" tabindex="-1">Find the Korean word.</h1><p>The full scene will appear for ${speedState.exposureMs/1000} ${speedState.exposureMs===1000?'second':'seconds'}, then disappear automatically.</p>${speedButton('Show the sign','show')}</section>`;
 if(speedPhase==='exposure')return `${speedTop()}<div class="speed-position">${position}</div><section class="speed-exposure" aria-live="polite"><div class="speed-photo"><img src="${esc(signImage(c))}" alt="Korean street scene" draggable="false"></div><div class="speed-timer" style="--speed-duration:${speedState.exposureMs}ms"><span></span></div><p>Look for the main Korean word.</p></section>`;
 const choices=s.choiceOrders[c.id];
 if(!answer)return `${speedTop()}<div class="speed-position">${position}</div><section class="speed-question"><span class="eyebrow">PHOTO HIDDEN</span><h1 id="speed-heading" tabindex="-1">Which word did you see?</h1><p class="sub">Choose from memory. You can check the photo after answering.</p><div class="speed-choices" role="group" aria-label="Answer choices">${choices.map(id=>`<button data-speed-action="answer" data-value="${esc(id)}"><span lang="ko">${esc(byId[id].korean)}</span></button>`).join('')}</div></section>`;
 const correct=answer.selectedId===c.id;
 return `${speedTop()}<div class="speed-position">${position}</div><section class="speed-feedback" id="speed-feedback" tabindex="-1"><span class="eyebrow">ANSWER CHECK</span><h1>${correct?'✓ Correct':'× Not quite'}</h1><div class="speed-answer-photo">${annotatedPhoto(c,false)}</div><div class="speed-answer-copy"><h2 lang="ko">${esc(c.korean)}</h2><strong>${esc(c.meaning)}</strong><p>${esc(c.tip)}</p><span class="tiny">Answered in ${(answer.responseMs/1000).toFixed(1)} seconds</span></div>${speedButton(s.index===s.cardIds.length-1?'See results':'Next sign','next')}</section>`;
}
function speedResultView(){
 const s=speedState.session,r=speedReadingResult(s);if(!s)return speedSetupView();
 return `${speedTop()}<section class="speed-result"><span class="eyebrow">PRACTICE COMPLETE</span><h1 id="speed-heading" tabindex="-1">${r.correct} of ${r.total} correct</h1><p class="sub">Average answer time after the photo disappeared: ${(r.averageMs/1000).toFixed(1)} seconds.</p><div class="speed-result-grid"><div><strong>${r.correct}</strong><span>Correct</span></div><div><strong>${r.wrong.length}</strong><span>To review</span></div></div><h2>Review missed signs</h2>${r.wrong.length?r.wrong.map(id=>{const c=byId[id];return `<article class="speed-missed"><img src="${esc(signImage(c))}" alt=""><div><strong lang="ko">${esc(c.korean)}</strong><span>${esc(c.meaning)}</span></div></article>`}).join(''):'<p class="speed-empty">You recognized every sign.</p>'}${speedButton('Practice with new signs','retry')}${appBackButton('home','speed')}</section>`;
}
function speedReadView(){
 let body=speedMode==='setup'?speedSetupView():speedMode==='result'?speedResultView():speedRunView();
 return `<section class="speed-reading">${speedError?`<p class="speed-error" role="alert">${esc(speedError)}</p>`:''}${body}</section>`;
}
function speedReadingAfterRender(){
 if(screen!=='speedRead'||speedMode!=='run'||speedPhase!=='exposure'||speedTimer)return;
 speedTimer=setTimeout(()=>{speedTimer=null;if(screen!=='speedRead'||speedMode!=='run'||speedPhase!=='exposure')return;speedPhase='question';speedQuestionStartedAt=Date.now();render();setTimeout(()=>$('#speed-heading')?.focus(),0)},speedState.exposureMs);
}
function startSpeedReading(){
 try{const session=createSpeedReadingSession(accessibleCards(),speedState.count);if(speedSave({...speedState,session})){speedMode='run';speedPhase='ready';speedConfirmNew=false}}catch(e){speedError=e.message}
 render();
}
function handleSpeedReading(action,value){
 if(screen!=='speedRead')return;
 const s=speedState.session;
 switch(action){
 case 'home':stopSpeedTimer();speedMode='setup';speedPhase='ready';go('home');return;
 case 'count':if([5,10].includes(Number(value)))speedSave({...speedState,count:Number(value)});break;
 case 'exposure':if([1000,3000,5000].includes(Number(value)))speedSave({...speedState,exposureMs:Number(value)});break;
 case 'start':if(speedSessionActive())speedConfirmNew=true;else{startSpeedReading();return}break;
 case 'confirm':startSpeedReading();return;
 case 'cancel':speedConfirmNew=false;break;
 case 'continue':if(speedSessionActive()){speedMode='run';speedPhase=s.answers[s.cardIds[s.index]]?'question':'ready'}break;
 case 'result':if(s&&!speedSessionActive())speedMode='result';break;
 case 'retry':startSpeedReading();return;
 case 'show':if(speedMode==='run'&&speedPhase==='ready'){speedPhase='exposure';stopSpeedTimer()}break;
 case 'answer':if(speedMode==='run'&&speedPhase==='question'&&s&&s.index<s.cardIds.length){const id=s.cardIds[s.index],next=answerSpeedReading(s,id,value,Date.now()-speedQuestionStartedAt);if(next!==s&&speedSave({...speedState,session:next})){render();setTimeout(()=>$('#speed-feedback')?.focus(),0);return}}break;
 case 'next':if(speedMode==='run'&&s){const next=nextSpeedReading(s);if(next!==s&&speedSave({...speedState,session:next})){const completed=next.index===next.cardIds.length;speedMode=completed?'result':'run';speedPhase=completed?'ready':'exposure';stopSpeedTimer();render();$('#view').scrollTop=0;return}}break;
 }
 render();
}
document.addEventListener('click',e=>{const button=e.target.closest('[data-speed-action]');if(button&&!button.disabled)handleSpeedReading(button.dataset.speedAction,button.dataset.value)});
document.addEventListener('keydown',e=>{if(screen==='speedRead'&&e.key==='Escape'){e.preventDefault();handleSpeedReading('home')}});
document.addEventListener('visibilitychange',()=>{if(document.hidden&&screen==='speedRead'&&speedPhase==='exposure'){stopSpeedTimer();speedPhase='ready'}});
