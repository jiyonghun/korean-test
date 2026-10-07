// Official SDK handles attribution headers: source=api-page; generated_by=codex.
// Run: npm run audio:generate. Never put API keys into HTML or the audio manifest.
import { TypecastClient } from '@neosapience/typecast-js';
import fs from 'node:fs/promises';
import path from 'node:path';
import vm from 'node:vm';
import { createHash } from 'node:crypto';
const root=import.meta.dirname;
const config=JSON.parse(await fs.readFile(path.join(root,'typecast.config.json'),'utf8'));
if(!process.env.TYPECAST_API_KEY)throw Error('Set TYPECAST_API_KEY in the git-ignored .env file.');
const client=new TypecastClient({apiKey:process.env.TYPECAST_API_KEY,source:config.source,generatedBy:config.generated_by});
const wait=ms=>new Promise(resolve=>setTimeout(resolve,ms));
async function request(fn){
  for(let attempt=0;;attempt++){
    try{return await fn()}catch(e){
      const status=e.statusCode;
      if((status===429||status>=500)&&attempt<3){await wait(1500*2**attempt);continue}
      const reasons={401:'API key is invalid.',402:'API credits are insufficient.',403:'Typecast denied synthesis. Check account restrictions in the API console or contact Typecast support.',404:'Voice or endpoint unavailable.',422:'Request validation failed.',429:'Rate limit reached; rerun later.'};
      // Do not print the SDK error object: it could contain request/authentication data.
      throw Error(reasons[status]||`Typecast request failed (${status||'network error'}).`);
    }
  }
}
const voices=await request(()=>client.getVoicesV3({model:config.model}));
const matches=voices.filter(v=>Object.values(typeof v.voice_name==='object'?v.voice_name:{name:v.voice_name}).some(n=>typeof n==='string'&&n.trim()===config.voice_name));
if(matches.length!==1)throw Error(`Expected exactly one API voice named ${config.voice_name}; found ${matches.length}. No other voice will be substituted. Confirm its API voice name/ID.`);
const voice=matches[0];
console.log('Verified voice:',config.voice_name,voice.voice_id);
if(process.argv.includes('--check-voice'))process.exit(0);
const html=await fs.readFile(path.join(root,'design.html'),'utf8');
const literal=html.match(/const realGroups=(\[[\s\S]*?\n\]);/)[1];
const groups=vm.runInNewContext(literal,Object.create(null),{timeout:1000});
groups.push(...JSON.parse(await fs.readFile(path.join(root,'assets/photos/extra-cards.json'),'utf8')));
const words=[...new Set(groups.flatMap(g=>g[3].split(';').map(w=>w.split('|')[0])))];
const folder=path.join(root,'assets/audio');await fs.mkdir(folder,{recursive:true});
const manifestFile=path.join(folder,'manifest.json');
let previous=[];try{previous=JSON.parse(await fs.readFile(manifestFile,'utf8')).entries}catch(e){if(e.code!=='ENOENT')throw e}
const entries=[];
for(const [index,text] of words.entries()){
  const signature=JSON.stringify({text,voice_id:voice.voice_id,...config});
  const hash=createHash('sha256').update(signature).digest('hex');
  const file=`assets/audio/${hash.slice(0,24)}.mp3`;
  const cached=previous.find(e=>e.hash===hash&&e.file===file);
  let exists=false;try{exists=(await fs.stat(path.join(root,file))).size>0}catch{}
  if(!cached||!exists){
    const audio=await request(()=>client.textToSpeech({text,voice_id:voice.voice_id,model:config.model,language:config.language,output:config.output,prompt:config.prompt}));
    const bytes=Buffer.from(audio.audioData);
    if(bytes.length<100||!(bytes.subarray(0,3).toString()==='ID3'||(bytes[0]===255&&(bytes[1]&224)===224)))throw Error('Response is not a valid MP3 header.');
    await fs.writeFile(path.join(root,file),bytes);
  }
  entries.push({text,file,hash,voice_id:voice.voice_id,voice_name:config.voice_name,generated_at:cached?.generated_at||new Date().toISOString()});
  // Checkpoint every completed word, so restarting does not rebill completed assets.
  await fs.writeFile(manifestFile,JSON.stringify({...config,entries:[...entries,...previous.filter(e=>!entries.some(n=>n.hash===e.hash))]},null,2)+'\n');
  console.log(`${index+1}/${words.length}: ${text}${cached&&exists?' (cached)':''}`);
}
await fs.writeFile(manifestFile,JSON.stringify({...config,entries},null,2)+'\n');
await import('./embed-audio-data.mjs');
await import('./build-mobile-preview.mjs');
