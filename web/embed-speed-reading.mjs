// Integrate the maintained quick-reading sources into both generated HTML variants.
import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
function block(pattern,value,anchor){if(pattern.test(html))html=html.replace(pattern,()=>value);else{if(!html.includes(anchor))throw Error('Missing quick-reading integration anchor.');html=html.replace(anchor,()=>value+'\n'+anchor)}}
const css=await fs.readFile(new URL('./speed-reading.css',import.meta.url),'utf8');
const core=(await fs.readFile(new URL('./speed-reading-core.mjs',import.meta.url),'utf8')).replace(/^export /gm,'');
const ui=await fs.readFile(new URL('./speed-reading-ui.js',import.meta.url),'utf8');
block(/\/\* SPEED_READING_CSS_START \*\/[\s\S]*?\/\* SPEED_READING_CSS_END \*\//,'/* SPEED_READING_CSS_START */\n'+css+'\n/* SPEED_READING_CSS_END */','</style>');
block(/\/\/ SPEED_READING_JS_START[\s\S]*?\/\/ SPEED_READING_JS_END/,'// SPEED_READING_JS_START\n'+core+'\n'+ui+'\n// SPEED_READING_JS_END','// I18N_JS_START');
html=html.replace('const fns={situationQuiz:situationQuizView,','const fns={speedRead:speedReadView,situationQuiz:situationQuizView,');
if(!html.includes("if(screen==='speedRead')$('#view').className='view speed-reading-view';"))html=html.replace("if(screen==='situationQuiz')$('#view').className='view situation-quiz';","if(screen==='situationQuiz')$('#view').className='view situation-quiz';\n if(screen==='speedRead')$('#view').className='view speed-reading-view';");
if(!html.includes('if(screen===\'speedRead\')speedReadingAfterRender();'))html=html.replace('renderOverlay();if(study)attachSwipe();','renderOverlay();if(study)attachSwipe();if(screen===\'speedRead\')speedReadingAfterRender();');
if(!html.includes('${quizHomeCard()}${speedReadingHomeCard()}'))html=html.replace('${quizHomeCard()}<div class="section row" id="explore">','${quizHomeCard()}${speedReadingHomeCard()}<div class="section row" id="explore">');
if(!html.includes("case 'speedRead':openSpeedReading();break;"))html=html.replace("case 'situationQuiz':openSituationQuiz();break;","case 'speedRead':openSpeedReading();break;\ncase 'situationQuiz':openSituationQuiz();break;");
if(!html.includes('saveActivityEvents([]);resetSpeedReadState();'))html=html.replace('saveActivityEvents([]);go(\'settings\')','saveActivityEvents([]);resetSpeedReadState();go(\'settings\')');
await fs.writeFile('design.html',html);
console.log('Quick sign reading UI embedded; card learning and Situation Quiz storage remain separate.');
