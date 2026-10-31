// UI translation only: never change card IDs, answers, assets or stored learning data.
export function translateUiText(text,language,catalog){
 if(language!=='ja'||!text)return text;
 const trimmed=text.trim();
 if(Object.hasOwn(catalog,trimmed))return text.replace(trimmed,catalog[trimmed]);
 const attribution='Free-plan recordings are for non-commercial testing only. Created using Typecast.';
 if(trimmed.endsWith(attribution)&&trimmed!==attribution)return text.replace(trimmed,translateUiText(trimmed.slice(0,-attribution.length).trim(),language,catalog)+' '+(catalog[attribution]||attribution));
 const rules=[
  [/^(\d+) signs, free to learn\.$/,'$1枚の看板を無料で学べます。'],[/^(\d+) available \/ (\d+)$/,'$2件中$1件利用可能'],
  [/^(\d+) questions$/,'$1問'],[/^(\d+) questions · Free · Choose 5 or 10$/,'$1問 · 無料 · 5問または10問を選択'],[/^(\d+) photo questions$/,'写真問題 $1問'],[/^(\d+) free signs$/,'無料の看板 $1枚'],[/^(\d+) new$/,'未学習 $1件'],[/^(\d+) practice$/,'練習 $1件'],[/^(\d+) learned$/,'学習済み $1件'],
  [/^(\d+) categor(?:y|ies)$/,'$1カテゴリー'],[/^(\d+) signs$/,'$1枚の看板'],[/^(\d+) collections$/,'$1コレクション'],[/^(\d+) categories( ›)?$/,'$1カテゴリー$2'],
  [/^(\d+) seconds?$/,'$1秒'],[/^(\d+) of (\d+) completed$/,'$2件中$1件完了'],[/^Continue · (\d+)\/(\d+)$/,'続きから · $1/$2'],
  [/^Last result · (\d+)\/(\d+) correct$/,'前回の結果 · $1/$2問正解'],[/^(\d+) of (\d+) correct$/,'$2問中$1問正解'],
  [/^Answered in ([\d.]+) seconds$/,'回答時間：$1秒'],[/^Average answer time after the photo disappeared: ([\d.]+) seconds\.$/,'写真が消えた後の平均回答時間：$1秒。'],
  [/^The full scene will appear for (\d+) seconds?, then disappear automatically\.$/,'シーン全体が$1秒間表示された後、自動的に消えます。'],
  [/^(\d+) words to revisit$/,'復習する単語：$1'],[/^(\d+) SIGNS$/,'$1枚の看板'],[/^ONE EVERYDAY ADVENTURE$/,'日常の小さな発見'],[/^All free$/,'すべて無料'],
  [/^(\d+)\/(\d+) answered$/,'$1/$2問回答済み'],[/^(\d+) of (\d+) answered$/,'$2問中$1問回答済み'],[/^(\d+) correct out of (\d+)$/,'$2問中$1問正解'],
  [/^QUESTION (\d+) OF (\d+)$/,'問題 $1/$2'],[/^All (\d+) questions are free\. No earlier card learning is needed\.$/,'全$1問を無料で利用できます。事前のカード学習は必要ありません。'],
  [/^Only (\d+) questions are available\. Choose 5 questions if available\.$/,'利用可能な問題は$1問です。可能であれば5問を選んでください。'],[/^(\d+)\/(\d+) ready$/,'$1/$2件準備完了'],
  [/^(.+) real-photo cards$/,'$1枚の実写カード'],[/^Start (\d+) signs$/,'$1枚の看板を始める'],[/^Practice these (\d+) again$/,'この$1件をもう一度練習'],
  [/^You practiced (\d+) signs\.$/,'$1枚の看板を学習しました。'],[/^(\d+) min$/,'$1分'],[/^Set up review$/,'復習を設定'],[/^(\d+) available$/,'$1件利用可能'],
  [/^Listen to word: (.+)$/,'単語の発音を聞く：$1'],[/^Listen to (.+)$/,'$1を聞く'],[/^Sign text: (.+)$/,'写真内の文言：$1'],[/^Photo: (.+)$/,'写真：$1'],
  [/^(.+) — read the marked word$/,'$1 — 枠で囲まれた単語を読んでください'],[/^AI-generated scene\. The outlined rectangle marks (.+)\.$/,'AI生成の街並みです。枠線は$1を示します。'],
  [/^Street scene showing (.+)\. (.+)$/,'$1がある街並み。$2'],[/^Korean street scene in (.+)$/,'$1の韓国の街並み'],[/^(\d+) street-scene cards$/,'街並みカード $1枚'],
  [/^Real photograph\. The outlined rectangle marks (.+)\.$/,'実写です。枠線は$1を示します。'],[/^Photograph of (.+)\. (.+)$/,'$1の写真。$2'],[/^Real Korean photograph in (.+)$/,'$1の韓国の実写'],
  [/^Next review: (.+)$/,'次の復習：$1'],[/^(\d+) signs match your choices\. This session uses all (\d+), with no repeats\. Select more categories to find more signs\.$/,'条件に合う看板は$1件です。このセッションでは重複なく$2件すべてを使います。カテゴリーを増やすと、さらに多くの看板が見つかります。'],
  [/^Read the outlined rectangle, not the whole sign\. “(.+)” means “(.+)”\.$/,'看板全体ではなく、枠で囲まれた部分を読んでください。「$1」は「$2」という意味です。']
 ];
 for(const [pattern,replacement] of rules)if(pattern.test(trimmed))return text.replace(trimmed,trimmed.replace(pattern,replacement));
 const arrow=trimmed.match(/^(.+?) ([↗→›])$/);if(arrow)return translateUiText(arrow[1],language,catalog)+' '+arrow[2];
 const conflict=trimmed.match(/^(.+?) · (\d+)\/(\d+) answered\. Starting a new session keeps your saved answers\.$/);
 if(conflict)return `${translateUiText(conflict[1],language,catalog)} · ${conflict[2]}/${conflict[3]}問回答済み。新しいセッションを始めても、保存した回答は残ります。`;
 if(trimmed.includes(' · '))return text.replace(trimmed,trimmed.split(' · ').map(s=>translateUiText(s,language,catalog)).join(' · '));
 return text;
}
export function localizeMarkup(markup,language,catalog){
 if(language!=='ja')return markup;
 const saved=[];
 // Korean sign text, English meanings, and romanization are learning content, not interface text.
 markup=markup.replace(/<(h2|p) class="(meaning|roman)">[\s\S]*?<\/\1>/g,s=>{saved.push(s);return `<i18n-preserve-${saved.length-1}></i18n-preserve-${saved.length-1}>`});
 const decode=s=>s.replaceAll('&amp;','&').replaceAll('&#39;',"'").replaceAll('&quot;','"').replaceAll('&lt;','<').replaceAll('&gt;','>');
 const encode=s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;');
 markup=markup.replace(/<[^>]*>|[^<]+/g,part=>{
  if(part.startsWith('<'))return part.replace(/\b(aria-label|title|alt)="([^"]*)"/g,(whole,key,value)=>`${key}="${encode(translateUiText(decode(value),language,catalog))}"`);
  return encode(translateUiText(decode(part),language,catalog));
 });
 return markup.replace(/<i18n-preserve-(\d+)><\/i18n-preserve-\d+>/g,(_,n)=>saved[Number(n)]);
}
