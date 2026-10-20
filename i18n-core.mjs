// UI translation only: never change card IDs, answers, assets or stored learning data.
export function translateUiText(text,language,catalog){
 if(language!=='ko'||!text)return text;
 const trimmed=text.trim();
 if(Object.hasOwn(catalog,trimmed))return text.replace(trimmed,catalog[trimmed]);
 // A pronunciation paragraph includes a separate attribution sentence; translate both.
 const attribution='Free-plan recordings are for non-commercial testing only. Created using Typecast.';
 if(trimmed.endsWith(attribution)&&trimmed!==attribution)return text.replace(trimmed,translateUiText(trimmed.slice(0,-attribution.length).trim(),language,catalog)+' '+catalog[attribution]);
 const rules=[
 [/^(\d+) signs, free to learn\.$/,'간판 $1개, 모두 무료로 배워보세요.'],
 [/^(\d+) available \/ (\d+)$/,'$2개 중 $1개 학습 가능'],
 [/^(\d+) questions$/,'$1문제'],[/^(\d+) photo questions$/,'사진 문제 $1개'],
 [/^(\d+) free signs$/,'무료 간판 $1개'],[/^(\d+) categor(?:y|ies)$/,'$1개 카테고리'],
 [/^(\d+) signs$/,'간판 $1개'],[/^(\d+) collections$/,'$1개 컬렉션'],[/^(\d+) categories( ›)?$/,'$1개 카테고리$2'],
 [/^(\d+) words to revisit$/,'복습할 단어 $1개'],[/^(\d+) SIGNS$/,'간판 $1개'],
 [/^ONE EVERYDAY ADVENTURE$/,'일상 속 새로운 발견'],[/^All free$/,'모두 무료'],
 [/^(\d+)\/(\d+) answered$/,'$2개 중 $1개 완료'],[/^(\d+) of (\d+) answered$/,'$2개 중 $1개 완료'],
 [/^(\d+) correct out of (\d+)$/,'총 $2문제 중 $1문제 정답'],[/^QUESTION (\d+) OF (\d+)$/,'$2문제 중 $1번째'],
 [/^All (\d+) questions are free\. No earlier card learning is needed\.$/,'$1문제 모두 무료입니다. 카드를 미리 학습하지 않아도 참여할 수 있어요.'],
 [/^Only (\d+) questions are available\. Choose 5 questions if available\.$/,'출제 가능한 문제가 $1개입니다. 가능하다면 5문제를 선택하세요.'],
 [/^(\d+)\/(\d+) ready$/,'$2개 중 $1개 준비됨'],[/^(.+) real-photo cards$/,'$1개 실제 사진 카드'],
 [/^Start (\d+) signs$/,'간판 $1개 학습 시작'],[/^Practice these (\d+) again$/,'$1개 다시 연습'],
 [/^You practiced (\d+) signs\.$/,'간판 $1개를 학습했어요.'],[/^(\d+) min$/,'$1분'],
 [/^Set up review$/,'복습 설정'],[/^(\d+) available$/,'$1개 가능'],
 [/^Listen to word: (.+)$/,'단어 발음 듣기: $1'],[/^Listen to (.+)$/,'$1 발음 듣기'],
 [/^Sign text: (.+)$/,'사진 속 문구: $1'],[/^Photo: (.+)$/,'사진: $1'],
 [/^(.+) — read the marked word$/,'$1 — 표시된 단어를 읽어보세요'],
 [/^AI-generated scene\. The outlined rectangle marks (.+)\.$/,'AI로 생성한 거리 장면입니다. 테두리는 $1 부분을 표시합니다.'],
 [/^Street scene showing (.+)\. (.+)$/,'$1 거리 장면. $2'],
 [/^Korean street scene in (.+)$/,'$1 카테고리의 한국 거리 장면'],
 [/^(\d+) street-scene cards$/,'거리 장면 카드 $1개'],
 [/^Real photograph\. The outlined rectangle marks (.+)\.$/,'실제 사진입니다. 테두리는 $1 부분을 표시합니다.'],
 [/^Photograph of (.+)\. (.+)$/,'$1 사진. $2'],
 [/^Real Korean photograph in (.+)$/,'$1 카테고리의 실제 한국 사진'],
 [/^Next review: (.+)$/,'다음 복습: $1'],
 [/^(\d+) signs match your choices\. This session uses all (\d+), with no repeats\. Select more categories to find more signs\.$/,'조건에 맞는 간판이 $1개입니다. 이번에는 중복 없이 $2개 모두 학습합니다. 카테고리를 더 선택하면 학습할 간판이 늘어납니다.'],
 [/^Read the outlined rectangle, not the whole sign\. “(.+)” means “(.+)”\.$/,'테두리 안의 단어를 읽어보세요. “$1”의 뜻은 “$2”입니다.']
 ];
 for(const [pattern,replacement] of rules)if(pattern.test(trimmed)){
  let result=trimmed.replace(pattern,replacement);
  if(trimmed.startsWith('Photograph of ')||trimmed.startsWith('Street scene showing ')){const marker=trimmed.startsWith('Street scene showing ')?' 거리 장면. ':' 사진. ';const split=result.indexOf(marker)+marker.length;result=result.slice(0,split)+translateUiText(result.slice(split),language,catalog)}
  return text.replace(trimmed,result);
 }
 const arrow=trimmed.match(/^(.+?) ([↗→›])$/);
 if(arrow)return translateUiText(arrow[1],language,catalog)+' '+arrow[2];
 const conflict=trimmed.match(/^(.+?) · (\d+)\/(\d+) answered\. Starting a new session keeps your saved answers\.$/);
 if(conflict)return `${translateUiText(conflict[1],language,catalog)} · ${conflict[3]}개 중 ${conflict[2]}개 완료. 새 학습을 시작해도 기존 답안 기록은 유지됩니다.`;
 if(trimmed.includes(' · '))return text.replace(trimmed,trimmed.split(' · ').map(s=>translateUiText(s,language,catalog)).join(' · '));
 return text;
}
export function localizeMarkup(markup,language,catalog){
 if(language!=='ko')return markup;
 const saved=[];
 // These are learning content, not interface text. Keep the English meaning and romanization.
 markup=markup.replace(/<(h2|p) class="(meaning|roman)">[\s\S]*?<\/\1>/g,s=>{saved.push(s);return `<i18n-preserve-${saved.length-1}></i18n-preserve-${saved.length-1}>`});
 const decode=s=>s.replaceAll('&amp;','&').replaceAll('&#39;',"'").replaceAll('&quot;','"').replaceAll('&lt;','<').replaceAll('&gt;','>');
 const encode=s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;');
 markup=markup.replace(/<[^>]*>|[^<]+/g,part=>{
  if(part.startsWith('<'))return part.replace(/\b(aria-label|title|alt)="([^"]*)"/g,(whole,key,value)=>`${key}="${encode(translateUiText(decode(value),language,catalog))}"`);
  return encode(translateUiText(decode(part),language,catalog));
 });
 return markup.replace(/<i18n-preserve-(\d+)><\/i18n-preserve-\d+>/g,(_,n)=>saved[Number(n)]);
}
