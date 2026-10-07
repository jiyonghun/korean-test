// Mechanically embed maintained UI sources into the standalone prototype.
import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
const css=await fs.readFile('immersive-study.css','utf8'),js=await fs.readFile('immersive-study.js','utf8');
const cssBlock='/* IMMERSIVE_START */\n'+css+'\n/* IMMERSIVE_END */';
html=html.includes('/* IMMERSIVE_START */')?html.replace(/\/\* IMMERSIVE_START \*\/[\s\S]*?\/\* IMMERSIVE_END \*\//,()=>cssBlock):html.replace('</style>',()=>cssBlock+'\n</style>');
const view=js.slice(0,js.indexOf('function fitStudyPhoto()')).trim();const swipe=js.slice(js.indexOf('function fitStudyPhoto()')).trim();
html=html.replace(/function photoStudyView\(\)[\s\S]*?(?=\nfunction studyView)/,()=>view);
html=html.replace(/(?:function fitStudyPhoto\(\)[\s\S]*?)?function attachSwipe\(\)[\s\S]*?(?=\ndocument.addEventListener\('visibilitychange')/,()=>swipe);
await fs.writeFile('design.html',html);
