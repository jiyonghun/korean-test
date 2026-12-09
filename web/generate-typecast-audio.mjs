// Official SDK attribution remains source=api-page; generated_by=codex.
import fs from 'node:fs/promises';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import { TypecastClient } from '@neosapience/typecast-js';
import { extractWords, SAMPLE_WORDS, validateConfig, cachedEntry, preflight, generateWords, safeError } from './typecast-audio.mjs';

export function parseArgs(args) {
  const options={ mode:'plan', approvedCredits:null, samplesReviewed:false, nonCommercial:false };
  let modeChosen=false;
  for (let i=0; i<args.length; i++) {
    const arg=args[i];
    if (['--plan','--check','--sample','--all'].includes(arg)) {
      if (modeChosen) throw Error('실행 모드는 하나만 지정하세요.');
      options.mode=arg.slice(2);modeChosen=true;
    } else if (arg==='--approve-credits') {
      const value=args[++i];
      if (!/^[1-9]\d*$/.test(value || '') || !Number.isSafeInteger(Number(value))) throw Error('승인 크레딧은 양의 정수여야 합니다.');
      options.approvedCredits=Number(value);
    } else if (arg==='--samples-reviewed') options.samplesReviewed=true;
    else if (arg==='--non-commercial') options.nonCommercial=true;
    else throw Error('알 수 없는 실행 옵션입니다. --plan, --check, --sample, --all을 사용하세요.');
  }
  if (['sample','all'].includes(options.mode) && !options.approvedCredits) throw Error('생성 전에 사용자의 승인을 받고 --approve-credits <상한>을 지정하세요.');
  if (options.mode==='all' && !options.samplesReviewed) throw Error('시험 음성의 발음·재생 검수 후 --samples-reviewed를 지정하세요.');
  return options;
}

export async function main(args=process.argv.slice(2)) {
  const options=parseArgs(args),root=path.dirname(import.meta.dirname);
  const config=JSON.parse(await fs.readFile(new URL('./typecast.config.json',import.meta.url),'utf8'));
  validateConfig(config);
  const cards=JSON.parse(await fs.readFile(path.join(root,'assets/photos/cards.json'),'utf8'));
  const words=extractWords(cards);
  const manifest=JSON.parse(await fs.readFile(path.join(root,'assets/audio/manifest.json'),'utf8'));
  const cached=await Promise.all(words.map(w=>cachedEntry(root,w,config,manifest.entries)));
  const sample=words.filter(w=>SAMPLE_WORDS.includes(w.text));
  if (options.mode==='plan') {
    console.log(JSON.stringify({cards:cards.length,unique_words:words.length,total_characters:words.reduce((n,w)=>n+w.characters,0),
      cached_words:cached.filter(Boolean).length,estimated_new_credits:words.reduce((n,w,i)=>n+(cached[i]?0:w.characters),0),
      sample_words:sample.map(w=>w.text),sample_credits:sample.reduce((n,w)=>n+w.characters,0),
      metering:'공식 요금표: 1자당 1크레딧. 재시도·재생성은 추가 사용 가능.',words},null,2));
    return;
  }
  const apiKey=process.env.TYPECAST_API_KEY;
  if (!apiKey?.trim() || /replace_with|your_api_key/i.test(apiKey)) throw Error('TYPECAST_API_KEY 환경변수를 설정하세요. 키를 HTML이나 Git에 넣지 마세요.');
  const client=new TypecastClient({ apiKey, baseHost:'https://api.typecast.ai',source:config.source,generatedBy:config.generated_by });
  // SDK에는 요청 timeout 옵션이 없어 전송 계층에만 제한을 추가한다. 키/응답 원문은 출력하지 않는다.
  const originalFetch=globalThis.fetch;
  globalThis.fetch=(url,init={})=>originalFetch(url,{...init,signal:AbortSignal.timeout(30000)});
  try {
    if (options.mode==='check') {
      console.log(JSON.stringify(await preflight(client,config),null,2));
      console.log('인증·음성 메타데이터 조회 성공. 실제 합성 가능 여부는 승인된 시험 생성으로 확인합니다.');
      return;
    }
    const result=await generateWords({root,config,words:options.mode==='sample'?sample:words,client,
      approvedCredits:options.approvedCredits,commercial:options.mode==='all'&&!options.nonCommercial});
    await import('./embed-audio-data.mjs');
    await import('./build-mobile-preview.mjs');
    console.log(JSON.stringify(result,null,2));
  } finally { globalThis.fetch=originalFetch; }
}

if (process.argv[1] && import.meta.url===pathToFileURL(process.argv[1]).href) {
  main().catch(error=>{console.error(error.statusCode || error.name==='TypeError' || error.name==='TimeoutError' ? safeError(error) : error.message);process.exitCode=1;});
}
