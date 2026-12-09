// Mechanically embed maintained UI sources into the standalone prototype.
import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
const css=await fs.readFile(new URL('./immersive-study.css',import.meta.url),'utf8'),js=await fs.readFile(new URL('./immersive-study.js',import.meta.url),'utf8');
const readable=await fs.readFile(new URL('./readable-photo.mjs',import.meta.url),'utf8');
const readableBlock='// READABILITY_START\n'+readable.replace(/^export /gm,'')+'\n// READABILITY_END';
html=html.includes('// READABILITY_START')?html.replace(/\/\/ READABILITY_START[\s\S]*?\/\/ READABILITY_END/,()=>readableBlock):html.replace('function photoViewBox',()=>readableBlock+'\nfunction photoViewBox');
const cssBlock='/* IMMERSIVE_START */\n'+css+'\n/* IMMERSIVE_END */';
html=html.includes('/* IMMERSIVE_START */')?html.replace(/\/\* IMMERSIVE_START \*\/[\s\S]*?\/\* IMMERSIVE_END \*\//,()=>cssBlock):html.replace('</style>',()=>cssBlock+'\n</style>');
const view=js.slice(0,js.indexOf('function fitStudyPhoto()')).trim();const swipe=js.slice(js.indexOf('function fitStudyPhoto()')).trim();
html=html.replace(/function photoStudyView\(\)[\s\S]*?(?=\nfunction studyView)/,()=>view);
html=html.replace(/(?:function fitStudyPhoto\(\)[\s\S]*?)?function attachSwipe\(\)[\s\S]*?(?=\ndocument.addEventListener\('visibilitychange')/,()=>swipe);
// New photo-card layout starts with the complete original photograph.
html=html.replace('let photoFocus=true,sheetHidden=true;', 'let photoFocus=false,sheetHidden=true;').replace('stopAudio();photoFocus=true;sheetHidden=true;', 'stopAudio();photoFocus=false;sheetHidden=true;');
html=html.replace("stopAudio();photoFocus=false;sheetHidden=true;", "stopAudio();photoFocus=false;sheetHidden=face!=='back';");
html=html.replaceAll('blue rectangle','outlined rectangle');
html=html.replaceAll('The blue rectangle marks','The outlined rectangle marks').replaceAll('read the blue rectangle','read the marked word');
html=html.replace("case 'photoMode':photoFocus=!photoFocus;", "case 'photoMode':autoPhotoFocus=false;photoFocus=!photoFocus;");
if(!html.includes('let autoPhotoFocus='))html=html.replace('let photoFocus=false,sheetHidden=true;', 'let photoFocus=false,sheetHidden=true;let autoPhotoFocus=true;');
html=html.replace('stopAudio();photoFocus=false;sheetHidden=', 'stopAudio();photoFocus=false;autoPhotoFocus=true;sheetHidden=');
html=html.replace('H=c.photo.height,[x,y,w,h]=c.box,rect=', 'H=c.photo.height,[x,y,w,h]=paddedPhotoBox(c),rect=');
html=html.replace("case 'closeModal':modal=null;", "case 'closeModal':stopAudio();modal=null;");
// Learning answers are disclosed by the left-swipe dialog; preview remains inspectable.
html=html.replace("if(e.target.closest('#flashcard')&&!suppressClick)handle('flip')", "if(screen==='preview'&&e.target.closest('#flashcard')&&!suppressClick)handle('flip')");
html=html.replaceAll("case 'practice':judge('practice');break;", "case 'practice':requestStudyAnswer();break;");
html=html.replaceAll("e.preventDefault();judge('practice')", "e.preventDefault();requestStudyAnswer()");
if(!html.includes("case 'confirmStudyAnswer':"))html=html.replace("case 'known':", "case 'confirmStudyAnswer':confirmStudyAnswer();break;\ncase 'known':");
html=html.replace("case 'flip':{sheetHidden=false;", "case 'flip':{if(screen==='study'){requestStudyAnswer();break}sheetHidden=false;");
await fs.writeFile('design.html',html);
