// Integrate maintained quiz sources; never generate audio or modify learning content.
import fs from 'node:fs/promises';
import {validateQuizContent} from './situation-quiz-core.mjs';
const data=validateQuizContent(JSON.parse(await fs.readFile('assets/quiz/situation-quiz.json','utf8')));
const cards=JSON.parse(await fs.readFile('assets/photos/cards.json','utf8'));
const photos=JSON.parse(await fs.readFile('assets/photos/sources.json','utf8'));
if(data.questions.length!==50||data.questions.some(q=>q.access!=='free'||q.status!=='published'))throw Error('Expected 50 free published questions.');
for(const q of data.questions){const c=cards.find(c=>c.id===q.cardId),p=c&&photos.find(p=>p.file===c.photo);if(!p||p.sha256!==q.evidence.photoSha256||q.category!==c.cat||q.audioText!==c.korean)throw Error('Quiz photo/card reference changed: '+q.id)}
let html=await fs.readFile('design.html','utf8');
function block(pattern,value,anchor){if(pattern.test(html))html=html.replace(pattern,()=>value);else{if(!html.includes(anchor))throw Error('Missing integration anchor.');html=html.replace(anchor,()=>value+'\n'+anchor)}}
const css=await fs.readFile(new URL('./situation-quiz.css',import.meta.url),'utf8');
block(/\/\* SITUATION_QUIZ_CSS_START \*\/[\s\S]*?\/\* SITUATION_QUIZ_CSS_END \*\//,'/* SITUATION_QUIZ_CSS_START */\n'+css+'\n/* SITUATION_QUIZ_CSS_END */','</style>');
block(/<!-- SITUATION_QUIZ_DATA_START -->[\s\S]*?<!-- SITUATION_QUIZ_DATA_END -->/,'<!-- SITUATION_QUIZ_DATA_START -->\n<script id="situation-quiz-data" type="application/json">'+JSON.stringify(data).replaceAll('<','\\u003c')+'</script>\n<!-- SITUATION_QUIZ_DATA_END -->',"<script>\n'use strict';");
const core=(await fs.readFile(new URL('./situation-quiz-core.mjs',import.meta.url),'utf8')).replace(/^export /gm,'');
const ui=await fs.readFile(new URL('./situation-quiz-ui.js',import.meta.url),'utf8');
block(/\/\/ SITUATION_QUIZ_JS_START[\s\S]*?\/\/ SITUATION_QUIZ_JS_END/,'// SITUATION_QUIZ_JS_START\n'+core+'\n'+ui+'\n// SITUATION_QUIZ_JS_END',"render();if(!storageOK)");
function update(name,change){const re=new RegExp('^function '+name+'\\([^\\n]*','m'),old=html.match(re)?.[0];if(!old)throw Error('Missing '+name);html=html.replace(re,()=>change(old))}
update('photoHomeView',s=>{
 const clean=s.replace(/\$\{quizHomeCard\(\)\}/g,'');
 if(clean.includes('${speedReadingHomeCard()}'))return clean.replace('${speedReadingHomeCard()}','${quizHomeCard()}${speedReadingHomeCard()}');
 if(clean.includes('<div class="section row" id="explore">'))return clean.replace('<div class="section row" id="explore">','${quizHomeCard()}<div class="section row" id="explore">');
 if(clean.includes('<button class="photo-review"'))return clean.replace('<button class="photo-review"','${quizHomeCard()}<button class="photo-review"');
 throw Error('Missing Situation Quiz home-card anchor.');
});
if(!html.includes('situationQuiz:situationQuizView'))html=html.replace('const fns={welcome:', 'const fns={situationQuiz:situationQuizView,welcome:');
if(!html.includes("if(screen==='situationQuiz')$('#view').className="))html=html.replace("if(screen==='sessionSetup')$('#view').className='view session-config';",()=>"if(screen==='sessionSetup')$('#view').className='view session-config';\n if(screen==='situationQuiz')$('#view').className='view situation-quiz';");
if(!html.includes("case 'situationQuiz':"))html=html.replace("case 'unlock':",()=>"case 'situationQuiz':openSituationQuiz();break;\ncase 'unlock':");
await fs.writeFile('design.html',html);
console.log('Situation Quiz: 50 free questions embedded. No API calls.');
