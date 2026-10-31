// Embedded after the application helpers. Quiz state never writes the learning key.
const quizData=validateQuizContent(JSON.parse($('#situation-quiz-data').textContent));
let quizState=quizInitial(),quizLoadError='',quizError='',quizMode='setup',quizConfirmNew=false,quizCount=5,quizWhole=false,quizEnlarged=false,quizAudio=null;
try{const raw=localStorage.getItem(QUIZ_KEY);if(raw)quizState=validateQuizState(JSON.parse(raw),quizData)}catch(e){quizLoadError='Your saved quiz could not be resumed. Start a new quiz to continue.'}
quizCount=quizState.count;
function quizHomeCard(){const s=quizState.session,active=s&&s.index<s.questionIds.length;return `<section class="sq-home"><span class="eyebrow">EVERYDAY SITUATIONS</span><h2>Situation Quiz</h2><p>Understand signs in everyday situations.</p><button class="btn" data-action="situationQuiz">${active?'Continue quiz · '+quizResult(s,quizData).answered+'/'+s.questionIds.length+' answered':'Start a quiz'}</button><span class="tiny">${quizPool(quizData).length} questions · Free · Choose 5 or 10</span></section>`}
function stopQuizAudio(){if(quizAudio){quizAudio.pause();quizAudio.currentTime=0;quizAudio=null;const status=$('#quiz-audio-status');if(status)status.textContent=uiText('Word pronunciation · AI-generated Typecast Soye · Non-commercial test audio')}}
function openSituationQuiz(){quizMode='setup';quizError='';quizConfirmNew=false;quizCount=quizState.count;go('situationQuiz')}
function quizSave(next){try{localStorage.setItem(QUIZ_KEY,JSON.stringify(next));quizState=next;quizError='';quizLoadError='';return true}catch(e){quizError='Could not save this quiz. Your previous progress is unchanged. Check browser storage and try again.';return false}}
function quizButton(text,action,extra=''){return `<button class="sq-button" data-quiz-action="${action}" ${extra}>${esc(text)}</button>`}
function quizRender(focus){render();if(quizMode==='run')$('#quiz-picture')?.addEventListener('error',()=>{const error=$('#quiz-photo-error');if(error)error.hidden=false});if(focus)$('#'+focus)?.focus()}
function quizPhoto(q,tag='main'){
 const c=byId[q.cardId],p=c.photo,[x,y,w,h]=quizWhole?[0,0,1,1]:q.evidence.region;
 const box=[x*p.width,y*p.height,w*p.width,h*p.height].join(' ');
 return `<div class="sq-photo ${quizEnlarged?'sq-enlarged':''}" tabindex="0" aria-label="Photograph. Use Enlarge photo for small text."><svg viewBox="${box}" role="img" aria-labelledby="sq-photo-title-${tag}"><title id="sq-photo-title-${tag}">Sign text: ${esc(q.evidence.text)}</title><image ${tag==='main'?'id="quiz-picture"':''} href="${esc(signImage(c))}" width="${p.width}" height="${p.height}"/></svg></div><p id="quiz-photo-error" class="sq-error" role="alert" hidden>Photo unavailable. Reload the page with its assets folder to try again.</p><div class="sq-photo-tools">${quizButton(quizWhole?'Focus on notice':'View full photo','photo')}${quizButton(quizEnlarged?'Reduce photo':'Enlarge photo','enlarge')}</div><details class="sq-credits"><summary>Photo source and license</summary>${p.contentOrigin==='ai-generated'?`<p>Fictional Korean street scene created for learning.</p><p>These images do not document actual shops, current opening hours, schedules or visitor ratings.</p><p class="tiny">Created with OpenAI image generation.</p>`:`<p>${esc(p.title)} · ${esc(p.author)} · ${esc(p.license)}</p><p>${esc(p.changes||'Original photograph; focused view shown.')}</p><a href="${esc(p.source)}" target="_blank" rel="noopener noreferrer">Original photograph</a>`}</details>`;
}
function quizFeedback(q,answer){const correct=answer.selectedChoiceId===q.correctChoiceId;return `<section id="quiz-feedback" class="sq-feedback" tabindex="-1" aria-live="polite"><h2>${correct?'✓ Correct':'× Not quite'}</h2><p><strong>Correct answer:</strong> ${esc(q.choices.find(c=>c.id===q.correctChoiceId).text)}</p><p>${esc(q.explanation)}</p>${audioByText[q.audioText]?quizButton('Listen to word: '+q.audioText,'audio'):''}<p class="tiny" id="quiz-audio-status" role="status">${audioByText[q.audioText]?'Word pronunciation · AI-generated Typecast Soye · Non-commercial test audio':''}</p></section>`}
function situationQuizView(){
 const s=quizState.session;
 let body='';
 if(quizMode==='setup'){
  const active=s&&s.index<s.questionIds.length,pool=quizPool(quizData).length;
  body=`<h1 id="quiz-heading" tabindex="-1">Situation Quiz</h1><p class="sub">Read a real sign. Choose what it means for your situation.</p><p class="sq-note">All ${pool} questions are free. No earlier card learning is needed.</p>${active?`<section class="sq-resume"><p>${quizResult(s,quizData).answered} of ${s.questionIds.length} answered · Saved in this browser</p>${quizButton('Continue quiz','continue')}</section>`:s?quizButton('View last result','result'):''}<fieldset class="sq-count"><legend>How many questions?</legend>${[5,10].map(n=>`<button data-quiz-action="count" data-value="${n}" aria-pressed="${quizCount===n}">${n} questions</button>`).join('')}</fieldset><p>Random questions from the full collection. Questions can appear again in another quiz.</p>${pool<quizCount?`<p role="status">Only ${pool} questions are available. Choose 5 questions if available.</p>`:''}${quizButton('Start quiz','start',pool<quizCount?'disabled':'')}${quizConfirmNew?`<section class="sq-confirm" role="alert"><h2>Start a new quiz?</h2><p>${quizLoadError?'This replaces the saved quiz that could not be resumed.':'Your unfinished quiz will be replaced. Your card learning stays unchanged.'}</p>${quizButton('Start new quiz','confirm')}${quizButton('Keep current quiz','cancel')}</section>`:''}`;
 }else if(quizMode==='run'&&s&&s.index<s.questionIds.length){
  const q=quizData.questions.find(q=>q.id===s.questionIds[s.index]),a=s.answers[q.id];
  body=`<p class="eyebrow">QUESTION ${s.index+1} OF ${s.questionIds.length}</p><h1 id="quiz-heading" class="sq-question" tabindex="-1">${esc(q.prompt)}</h1>${quizPhoto(q)}<div class="sq-choices" role="group" aria-label="Answer choices">${s.choiceOrders[q.id].map((id,i)=>{const c=q.choices.find(c=>c.id===id),selected=a?.selectedChoiceId===id,right=a&&id===q.correctChoiceId;return `<button data-quiz-action="answer" data-question="${q.id}" data-value="${id}" ${a?'disabled':''} class="${right?'sq-right':selected?'sq-wrong':''}"><span class="sq-letter" aria-hidden="true">${String.fromCharCode(65+i)}</span><span>${esc(c.text)}${a&&(right||selected)?`<small>${right?'✓ Correct answer':'× Your answer'}</small>`:''}</span></button>`}).join('')}</div>${a?quizFeedback(q,a)+quizButton(s.index===s.questionIds.length-1?'See results':'Next question','next'):''}`;
 }else if(s){
  const result=quizResult(s,quizData);
  body=`<h1 id="quiz-heading" tabindex="-1">Quiz results</h1><p class="sq-score">${result.correct} correct out of ${result.total}</p><p>Your quiz answers are separate from your card learning progress.</p><h2>Review missed questions</h2>${result.wrong.length?result.wrong.map(id=>{const q=quizData.questions.find(q=>q.id===id),a=s.answers[id],c=byId[q.cardId];return `<details class="sq-missed"><summary>${esc(q.prompt)}</summary><img src="${esc(signImage(c))}" alt="Sign text: ${esc(q.evidence.text)}" loading="lazy"><p><strong>Your answer:</strong> ${esc(q.choices.find(c=>c.id===a.selectedChoiceId).text)}</p><p><strong>Correct answer:</strong> ${esc(q.choices.find(c=>c.id===q.correctChoiceId).text)}</p><p>${esc(q.explanation)}</p></details>`}).join(''):'<p>No missed questions. You answered every question correctly.</p>'}${quizButton('Try again','retry')}${quizButton('Choose quiz length','setup')}${appBackButton('home','quiz')}`;
 }
 return `<section class="sq"><div class="sq-top">${appBackButton('home','quiz')}<span class="tiny">SITUATION QUIZ</span>${languageToggle()}</div>${quizError?`<p class="sq-error" role="alert">${esc(quizError)}</p>`:''}${quizLoadError?`<p class="sq-error" role="alert">${esc(quizLoadError)}</p>`:''}${body}</section>`;
}
function startSituationQuiz(){
 try{const session=createQuizSession(quizData,quizCount);if(quizSave({schemaVersion:1,count:quizCount,session})){quizConfirmNew=false;quizMode='run';quizWhole=quizEnlarged=false}}catch(e){quizError=e.message}
 quizRender('quiz-heading');
}
function handleQuiz(action,value,questionId){
 if(screen!=='situationQuiz')return;
 if(action!=='audio')stopQuizAudio();
 const s=quizState.session;
 switch(action){
 case 'home':quizMode='setup';go('home');return;
 case 'count':if([5,10].includes(Number(value)))quizCount=Number(value);break;
 case 'start':if(quizLoadError||s&&s.index<s.questionIds.length)quizConfirmNew=true;else{startSituationQuiz();return}break;
 case 'confirm':if(!quizConfirmNew)return;startSituationQuiz();return;
 case 'cancel':quizConfirmNew=false;break;
 case 'continue':if(s&&s.index<s.questionIds.length){quizMode='run';quizWhole=quizEnlarged=false}break;
 case 'result':if(s?.index===s?.questionIds.length)quizMode='result';break;
 case 'setup':quizMode='setup';quizConfirmNew=false;break;
 case 'retry':if(s?.index!==s?.questionIds.length)return;quizCount=quizState.count;startSituationQuiz();return;
 case 'answer':if(quizMode!=='run'||!s)return;{const next=answerQuiz(s,quizData,questionId,value);if(next===s)return;if(quizSave({...quizState,session:next})){const q=quizData.questions.find(x=>x.id===questionId);if(q)recordActivity({type:'quiz',questionId:q.id,cardId:q.cardId,selectedChoiceId:value,correct:value===q.correctChoiceId});quizRender('quiz-feedback');return}}break;
 case 'next':if(quizMode!=='run'||!s)return;{const next=nextQuizQuestion(s);if(next===s)return;if(quizSave({...quizState,session:next})){quizMode=next.index===next.questionIds.length?'result':'run';quizWhole=quizEnlarged=false;quizRender('quiz-heading');$('#view').scrollTop=0;return}}break;
 case 'photo':quizWhole=!quizWhole;break;
 case 'enlarge':quizEnlarged=!quizEnlarged;break;
 case 'audio':{
  if(quizMode!=='run'||!s)return;const q=quizData.questions.find(q=>q.id===s.questionIds[s.index]);if(!q||!s.answers[q.id]||!audioByText[q.audioText])return;
  if(quizAudio){stopQuizAudio();return}
  const audio=new Audio(audioByText[q.audioText]);quizAudio=audio;
  const status=$('#quiz-audio-status');if(status)status.textContent=uiText('Playing word pronunciation…');
  const done=()=>{if(quizAudio!==audio)return;quizAudio=null;if(status)status.textContent=uiText('Word pronunciation · AI-generated Typecast Soye · Non-commercial test audio')};
  const failed=()=>{if(quizAudio!==audio)return;done();if(status)status.textContent=uiText('Could not play audio. Tap Listen to try again.')};
  audio.onended=done;audio.onerror=failed;audio.play().catch(failed);return;
 }
 }
 quizRender();
}
document.addEventListener('click',e=>{const button=e.target.closest('[data-quiz-action]');if(button&&!button.disabled)handleQuiz(button.dataset.quizAction,button.dataset.value,button.dataset.question)});
document.addEventListener('keydown',e=>{if(screen==='situationQuiz'&&e.key==='Escape'){e.preventDefault();handleQuiz('home')}});
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopQuizAudio()});
