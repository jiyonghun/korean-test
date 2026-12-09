// Pure export contract. Reads only the three explicit progress keys, never writes storage.
export function exportWebProgress(read,exportedAt=new Date().toISOString()) {
 const keys=['sign-korean-design-v1','sign-korean-situation-quiz-v1','sign-korean-ui-language-v1'];
 const snapshot=keys.map(read);
 const parse=(s,empty)=>s===null?empty:JSON.parse(s);
 const learning=parse(snapshot[0],{}),quiz=parse(snapshot[1],null),language=snapshot[2]||'en';
 if(!learning||typeof learning!=='object'||Array.isArray(learning)||!['en','ko','ja'].includes(language))throw Error('Invalid progress.');
 if(learning.progress!==undefined&&(!learning.progress||Array.isArray(learning.progress)||typeof learning.progress!=='object'))throw Error('Invalid progress.');
 if(quiz!==null&&(!quiz||typeof quiz!=='object'||quiz.schemaVersion!==1))throw Error('Invalid quiz.');
 if(keys.some((key,i)=>read(key)!==snapshot[i]))throw Error('Records changed. Try again.');
 const allowed=['onboard','interests','roman','progress','session','sessionOptions','hints','lastResult','entitlement'];
 const clean=Object.fromEntries(allowed.filter(k=>Object.hasOwn(learning,k)).map(k=>[k,learning[k]]));
 const data=JSON.stringify({format:'sign-korean-progress-export',schemaVersion:1,source:'web',exportedAt,catalogVersion:'street-2026-10-20',quizSemanticsVersion:'1.0.0',learning:clean,quiz,uiLanguage:language},null,2);
 if(new TextEncoder().encode(data).length>1048576)throw Error('Progress export is too large.');
 return data;
}
