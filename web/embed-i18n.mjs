import fs from 'node:fs/promises';
const [english,japanese]=await Promise.all(['content/locales/en.json','content/locales/ja.json'].map(path=>fs.readFile(path,'utf8').then(JSON.parse)));
function pairStrings(source,target,result={}){
 if(typeof source==='string'&&typeof target==='string'){if(source!==target)result[source]=target;return result}
 if(source&&target&&typeof source==='object'&&typeof target==='object')for(const key of Object.keys(source))if(Object.hasOwn(target,key))pairStrings(source[key],target[key],result);
 return result;
}
const quiz=JSON.parse(await fs.readFile('assets/quiz/situation-quiz.json','utf8'));
const quizCatalog={};
for(const {id,prompt,explanation,choices} of quiz.questions){
 const source={prompt,explanation,choices:Object.fromEntries(choices.map(choice=>[choice.id,choice.text]))};
 pairStrings(source,japanese.quiz[id],quizCatalog);
}
const japaneseCatalog={...pairStrings(english.ui,japanese.ui),...quizCatalog,...pairStrings(english.cards,japanese.cards),
 'THE EVERYDAY KOREAN COLLECTION':'街で見つける韓国語','It’s all around you.':'街には、学べる韓国語がいっぱい。','Get to know the words hiding in plain sight.':'いつも目に入る看板から、言葉の意味を見つけましょう。',
 'Continue learning':'学習を再開','Study log':'学習記録','See your daily study and review missed questions.':'日ごとの学習量と間違えた問題を確認できます。','A sign worth knowing.':'知っておきたい看板です。',
 'Learn Korean from the signs around you.':'街で見かける看板から韓国語を学びましょう。','Start learning':'学習を始める','FOUND IN WONJU':'街で見つけた看板','QUICK SIGN READING':'瞬間看板リーディング','Back to home':'ホームへ戻る',
 'Review · 50':'復習 · 50','Review':'復習','Home':'ホーム','Learning record':'学習記録','Settings':'設定','Could not save language. Check browser storage and try again.':'言語設定を保存できませんでした。ブラウザのストレージを確認して、もう一度お試しください。',
 'SITUATION QUIZ':'場面クイズ','Photograph. Use Enlarge photo for small text.':'写真です。小さい文字は写真を拡大して確認してください。','Photo unavailable. Reload the page with its assets folder to try again.':'写真を表示できません。アセットフォルダを含めてページを再読み込みしてください。',
 'View full photo':'写真全体を見る','Answer choices':'回答の選択肢','✓ Correct':'✓ 正解','✓ Correct answer':'✓ 正解','Correct answer:':'正解：','Next question':'次の問題へ','Word pronunciation · AI-generated Typecast Soye · Non-commercial test audio':'単語の発音 · AI生成 Typecast Soye · 非商用テスト音声',
 'Fictional Korean street scene created for learning.':'学習用に作成した架空の韓国の街並みです。','These images do not document actual shops, current opening hours, schedules or visitor ratings.':'実在のお店、現在の営業時間、時刻表、評価を示すものではありません。',
 'It\'s all around you.':'街には、学べる韓国語がいっぱい。','Hello, explorer.':'こんにちは。','Your next adventure starts with a sign.':'次の発見は、一枚の看板から始まります。','Your next review':'次の復習','EVERYDAY SITUATIONS':'日常の場面から学ぶ','Understand signs in everyday situations.':'日常の場面にある看板の意味を学びましょう。','Start a quiz':'クイズを始める','Free · Choose 5 or 10':'無料 · 5問または10問を選択',
 'See a street sign briefly, then identify the Korean word you saw.':'街の看板を少しだけ見て、見えた韓国語を選びましょう。','Start quick reading':'瞬間判読を始める','No rankings or streaks · Focused reading practice':'順位や連続記録なし · 読むことに集中する練習',
 'A LITTLE EVERY DAY':'毎日少しずつ','Hello, explorer. Your next adventure starts with a sign.':'こんにちは。次の発見は、一枚の看板から始まります。','Explore categories':'カテゴリーを見る','new':'未学習','practice':'練習','learned':'学習済み','Small steps. Real-world confidence.':'小さな一歩で、街での自信につながります。',
 'Practice signs that are ready to revisit.':'復習する看板を練習しましょう。','READY NOW':'今すぐ復習','sign':'枚','signs':'枚','You’re all caught up for now.':'今の復習は完了です。','Your reviews will appear here':'ここに復習する看板が表示されます。','Learn a few signs today. We’ll keep the ones you want to practice here.':'今日いくつかの看板を学びましょう。練習したい看板をここに保存します。',
 'YOUR LEARNING':'あなたの学習記録','See what you studied and revisit mistakes by date.':'学習内容と、日ごとの間違いを確認しましょう。','Daily activity':'毎日の学習量','What you studied':'学習した内容','No cards studied on this date.':'この日に学習した看板はありません。','No mistakes recorded on this date.':'この日に記録された間違いはありません。',
 'Settings.':'設定','Interests':'興味のある分野','JA':'日本語','Pronunciation voice':'発音音声','Progress is stored in this browser. Export a copy to keep it safe.':'学習記録はこのブラウザに保存されます。控えを出力して保管できます。','Reset learning progress':'学習記録をリセット',
 'Read the sign in this street scene. Choose what it means for your situation.':'街並みにある看板を読み、場面に合う意味を選びましょう。','Random questions from the full collection. Questions can appear again in another quiz.':'全コレクションからランダムに出題します。別のクイズで同じ問題が出ることがあります。',
 'Read a real sign. Choose what it means for your situation.':'実際の看板を読み、場面に合う意味を選びましょう。','Saved in this browser':'このブラウザに保存済み','Continue quiz':'クイズを続ける','View last result':'前回の結果を見る','Start quiz':'クイズを始める','Start a new quiz?':'新しいクイズを始めますか？','This replaces the saved quiz that could not be resumed.':'再開できなかった保存済みクイズを置き換えます。','Your unfinished quiz will be replaced. Your card learning stays unchanged.':'途中のクイズは置き換わります。看板学習の記録は変わりません。','Start new quiz':'新しいクイズを始める','Keep current quiz':'現在のクイズを続ける','Quiz results':'クイズ結果','Your quiz answers are separate from your card learning progress.':'クイズの回答は、看板学習の進捗とは別に保存されます。','No missed questions. You answered every question correctly.':'間違えた問題はありません。すべて正解です。','Choose quiz length':'問題数を選ぶ',
 'READ AT A GLANCE':'瞬間判読','Quick Sign Reading':'瞬間看板リーディング','A full street scene appears briefly without an answer box. After it disappears, choose the Korean word you saw.':'回答欄なしで街並み全体が短時間表示されます。消えた後、見えた韓国語を選びましょう。','Look at the whole scene':'街並み全体を見る','Remember the main sign':'主な看板を覚える','Check the answer and meaning':'答えと意味を確認する','Continue practice':'練習を続ける','Exposure time':'表示時間','seconds · Recommended':'秒 · おすすめ','Start over':'最初から始める','Start practice':'練習を始める','Start a new practice?':'新しい練習を始めますか？','Your unfinished quick reading session will be replaced. Card learning progress stays unchanged.':'途中の瞬間判読セッションは置き換わります。看板学習の記録は変わりません。','Start new practice':'新しい練習を始める','Keep current practice':'現在の練習を続ける','GET READY':'準備しましょう','Find the Korean word.':'韓国語を見つけましょう。','Show the sign':'看板を表示','Korean street scene':'韓国の街並み','Look for the main Korean word.':'主な韓国語を探してください。','PHOTO HIDDEN':'写真を非表示','Which word did you see?':'どの単語が見えましたか？','Choose from memory. You can check the photo after answering.':'記憶をたよりに選びましょう。回答後に写真を確認できます。','ANSWER CHECK':'回答を確認','To review':'復習が必要','PRACTICE COMPLETE':'練習完了','You recognized every sign.':'すべての看板を正しく判読できました。','Practice with new signs':'別の看板で練習する'
};
const catalogs={ja:japaneseCatalog};
const core=(await fs.readFile(new URL('./i18n-core.mjs',import.meta.url),'utf8')).replace(/^export /gm,'');
const ui=await fs.readFile(new URL('./i18n-ui.js',import.meta.url),'utf8');
const css=await fs.readFile(new URL('./i18n.css',import.meta.url),'utf8');
const quizCore=(await fs.readFile(new URL('./situation-quiz-core.mjs',import.meta.url),'utf8')).replace(/^export /gm,'');
const quizUi=await fs.readFile(new URL('./situation-quiz-ui.js',import.meta.url),'utf8');
const quizCss=await fs.readFile(new URL('./situation-quiz.css',import.meta.url),'utf8');
const speedCore=(await fs.readFile(new URL('./speed-reading-core.mjs',import.meta.url),'utf8')).replace(/^export /gm,'');
const speedUi=await fs.readFile(new URL('./speed-reading-ui.js',import.meta.url),'utf8');
const speedCss=await fs.readFile(new URL('./speed-reading.css',import.meta.url),'utf8');
function updateBlock(html,pattern,value,anchor){
 if(pattern.test(html))return html.replace(pattern,()=>value);
 if(!html.includes(anchor))throw Error('Missing i18n anchor: '+anchor);
 return html.replace(anchor,()=>value+'\n'+anchor);
}
function applyI18n(html){
 html=updateBlock(html,/<!-- I18N_DATA_START -->[\s\S]*?<!-- I18N_DATA_END -->/,'<!-- I18N_DATA_START -->\n<script id="i18n-data" type="application/json">'+JSON.stringify(catalogs).replaceAll('<','\\u003c')+'</script>\n<!-- I18N_DATA_END -->',"<script>\n'use strict';");
 html=updateBlock(html,/\/\* I18N_CSS_START \*\/[\s\S]*?\/\* I18N_CSS_END \*\//,'/* I18N_CSS_START */\n'+css+'\n/* I18N_CSS_END */','</style>');
 html=updateBlock(html,/\/\* SITUATION_QUIZ_CSS_START \*\/[\s\S]*?\/\* SITUATION_QUIZ_CSS_END \*\//,'/* SITUATION_QUIZ_CSS_START */\n'+quizCss+'\n/* SITUATION_QUIZ_CSS_END */','</style>');
 html=updateBlock(html,/\/\* SPEED_READING_CSS_START \*\/[\s\S]*?\/\* SPEED_READING_CSS_END \*\//,'/* SPEED_READING_CSS_START */\n'+speedCss+'\n/* SPEED_READING_CSS_END */','</style>');
 html=updateBlock(html,/\/\/ SITUATION_QUIZ_JS_START[\s\S]*?\/\/ SITUATION_QUIZ_JS_END/,'// SITUATION_QUIZ_JS_START\n'+quizCore+'\n'+quizUi+'\n// SITUATION_QUIZ_JS_END','render();if(!storageOK)');
 html=updateBlock(html,/\/\/ SPEED_READING_JS_START[\s\S]*?\/\/ SPEED_READING_JS_END/,'// SPEED_READING_JS_START\n'+speedCore+'\n'+speedUi+'\n// SPEED_READING_JS_END','// I18N_JS_START');
 html=updateBlock(html,/\/\/ I18N_JS_START[\s\S]*?\/\/ I18N_JS_END/,'// I18N_JS_START\n'+core+'\n'+ui+'\n// I18N_JS_END','render();if(!storageOK)');
 html=html.replace("$('#view').innerHTML=(fns[screen]||homeView)();","$('#view').innerHTML=localizeUI((fns[screen]||homeView)());");
 if(!html.includes("$('#nav').innerHTML=localizeUI(tabs?"))html=html.replace(/(\$\('#nav'\)\.innerHTML=)(tabs?[^\n]+):'';/,(_,a,b)=>a+'localizeUI('+b+":'');");
 if(!html.includes('function renderOverlayContent(){const layer='))html=html.replace('function renderOverlay(){const layer=', 'function renderOverlayContent(){const layer=');
 html=html.replace('${esc(msg)}</div>`;toastTimer=', '${esc(uiText(msg))}</div>`;toastTimer=');
 html=html.replace("${on?'Playing…':'Listen'}", "${uiText(on?'Playing…':'Listen')}");
 html=html.replace("stamp.textContent=dx<0?'Practice again':'I know this'", "stamp.textContent=uiText(dx<0?'Practice again':'I know this')");
 if(!html.includes("case 'language':"))html=html.replace("case 'situationQuiz':", "case 'language':toggleInterfaceLanguage();break;\ncase 'situationQuiz':");
 const update=(name,change)=>{const re=new RegExp('^function '+name+'\\([^\\n]*','m'),old=html.match(re)?.[0];if(!old)throw Error(name);html=html.replace(re,()=>change(old))};
 update('photoHomeView',s=>s.includes('languageToggle()')?s:s.replace('<button class="circle" data-action="settings"','<div class="header-tools">${languageToggle()}<button class="circle" data-action="settings"').replace('</button></header>','</button></div></header>'));
 update('photoWelcomeView',s=>s.includes('languageToggle()')?s:s.replace('<section class="welcome photo-welcome">','<section class="welcome photo-welcome"><div class="welcome-language">${languageToggle()}</div>'));
 update('settingsView',s=>s.replace('<div class="setting"><span>App language</span><span class="tiny">English</span></div>','<div class="setting"><span>App language</span>${languageToggle()}</div>'));
 html=html.replaceAll("toLocaleDateString('en',","toLocaleDateString(uiLanguage==='ja'?'ja-JP':'en',");
 html=html.replaceAll("uiLanguage==='ko'?'ko-KR':'en'","uiLanguage==='ja'?'ja-JP':'en'");
 html=html.replaceAll("['en','ko','ja']","['en','ja']");
 html=html.replaceAll("uiLanguage==='ko'?'웹 학습 기록 내보내기':'Export learning progress'","uiLanguage==='ja'?'Web版の学習記録を書き出す':'Export learning progress'");
 html=html.replaceAll("uiLanguage==='ko'?'기록을 내보내지 못했습니다. 원본 기록은 유지됩니다.':'Could not export. Original records are unchanged.'","uiLanguage==='ja'?'記録を書き出せませんでした。元の記録は保持されています。':'Could not export. Original records are unchanged.'");
 return html;
}
for(const path of ['design.html','design-mobile.html']){
 const html=applyI18n(await fs.readFile(path,'utf8'));
 await fs.writeFile(path,html);
}
console.log('English / Japanese UI catalog embedded; learning and quiz records unchanged.');
