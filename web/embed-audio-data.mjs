import fs from 'node:fs/promises';
import path from 'node:path';
import { extractWords, cachedEntry, audioIdentity, validateConfig, atomicWrite } from './typecast-audio.mjs';
const root=path.dirname(import.meta.dirname);
const config=JSON.parse(await fs.readFile(new URL('./typecast.config.json',import.meta.url),'utf8'));
validateConfig(config);
const manifest=JSON.parse(await fs.readFile(path.join(root,'assets/audio/manifest.json'),'utf8'));
const words=extractWords(JSON.parse(await fs.readFile(path.join(root,'assets/photos/cards.json'),'utf8')));
const entries=[];
for (const word of words) {
  const entry=await cachedEntry(root,word,config,manifest.entries);
  if (!entry) {
    if (manifest.entries.some(e=>e.text===word.text&&e.hash===audioIdentity(word.text,config).hash)) throw Error('음성 파일 누락 또는 무결성 오류: '+word.text);
    continue;
  }
  const { text,file,hash,sha256,voice_id,voice_name,generated_at,generation_plan,commercial_use,characters,bytes }=entry;
  entries.push({text,file,hash,sha256,voice_id,voice_name,generated_at,generation_plan,commercial_use,characters,bytes,
    data:'data:audio/mpeg;base64,'+(await fs.readFile(path.join(root,file))).toString('base64')});
}
const ready=new Set(entries.map(e=>e.text));
const bundle={ source:config.source,generated_by:config.generated_by,voice_name:config.voice_name,voice_id:config.voice_id,
  model:config.model,status:ready.size===words.length?'complete':'partial',
  coverage:{words:words.length,ready_words:ready.size,cards:words.reduce((n,w)=>n+w.card_ids.length,0),
    ready_cards:words.reduce((n,w)=>n+(ready.has(w.text)?w.card_ids.length:0),0)},entries };
const target=path.join(root,'design.html'),html=await fs.readFile(target,'utf8');
const block='<!-- AUDIO_DATA_START -->\n<script id="audio-data" type="application/json">'+JSON.stringify(bundle).replaceAll('<','\\u003c')+'</script>\n<!-- AUDIO_DATA_END -->';
const marker=/<!-- AUDIO_DATA_START -->[\s\S]*?<!-- AUDIO_DATA_END -->/;
if (!marker.test(html)) throw Error('음성 payload marker가 없습니다.');
await atomicWrite(target,html.replace(marker,()=>block));
console.log(`소예 음성 ${entries.length}/${words.length}단어를 내장했습니다. API 호출 없음.`);
