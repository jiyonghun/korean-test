import fs from 'node:fs/promises';
let html=await fs.readFile('design.html','utf8');
const pure=(await fs.readFile(new URL('./progress-transfer.mjs',import.meta.url),'utf8')).replace('export function','function');
const runtime=`
// PROGRESS_TRANSFER_BEGIN
${pure}
const renderBeforeProgressExport=render;
render=function(){renderBeforeProgressExport();if(screen!=='settings'||typeof document.createElement!=='function')return;
 const group=document.querySelector('#view .settings-group:last-of-type');if(!group)return;
 const button=document.createElement('button');button.className='setting';button.dataset.action='exportProgress';button.textContent=uiLanguage==='ko'?'웹 학습 기록 내보내기':'Export learning progress';group.append(button);
};
document.addEventListener('click',event=>{if(!event.target.closest('[data-action="exportProgress"]'))return;
 try{const raw=exportWebProgress(key=>localStorage.getItem(key));const url=URL.createObjectURL(new Blob([raw],{type:'application/json'}));const link=document.createElement('a');link.href=url;link.download='sign-korean-progress.json';link.click();setTimeout(()=>URL.revokeObjectURL(url),10000)}
 catch(_){toast(uiLanguage==='ko'?'기록을 내보내지 못했습니다. 원본 기록은 유지됩니다.':'Could not export. Original records are unchanged.',true)}
});
// PROGRESS_TRANSFER_END
`;
if(html.includes('// PROGRESS_TRANSFER_BEGIN'))html=html.replace(/\/\/ PROGRESS_TRANSFER_BEGIN[\s\S]*?\/\/ PROGRESS_TRANSFER_END/,()=>runtime.trim());
else html=html.replace('render();if(!storageOK)',()=>runtime+'\nrender();if(!storageOK)');
await fs.writeFile('design.html',html);
