export const SPEED_READ_KEY='sign-korean-speed-reading-v1';

export function speedShuffle(items,rng=Math.random){
 const result=[...items];
 for(let i=result.length-1;i>0;i--){const j=Math.floor(rng()*(i+1));[result[i],result[j]]=[result[j],result[i]]}
 return result;
}

export function speedReadingInitial(){return{schemaVersion:1,count:5,exposureMs:3000,session:null}}

function uniqueWords(cards){
 const seen=new Set();
 return cards.filter(c=>c?.id&&c.korean&&!seen.has(c.korean)&&(seen.add(c.korean),true));
}

export function createSpeedReadingSession(cards,count=5,rng=Math.random){
 if(![5,10].includes(count))throw Error('Choose 5 or 10 signs.');
 const pool=uniqueWords(cards);
 if(pool.length<count||pool.length<4)throw Error('Not enough different signs are available.');
 const selected=speedShuffle(pool,rng).slice(0,count);
 const choiceOrders={};
 for(const target of selected){
  const candidates=speedShuffle(pool.filter(c=>c.korean!==target.korean),rng)
   .sort((a,b)=>Number(b.cat===target.cat)-Number(a.cat===target.cat)||Math.abs(a.korean.length-target.korean.length)-Math.abs(b.korean.length-target.korean.length));
  choiceOrders[target.id]=speedShuffle([target.id,...candidates.slice(0,3).map(c=>c.id)],rng);
 }
 return{cardIds:selected.map(c=>c.id),choiceOrders,index:0,answers:{},startedAt:Date.now(),completedAt:null};
}

export function validateSpeedReadingState(value,cards){
 if(!value||value.schemaVersion!==1||![5,10].includes(value.count)||![1000,3000,5000].includes(value.exposureMs))throw Error('Invalid saved quick reading session.');
 const byId=new Map(cards.map(c=>[c.id,c])),s=value.session;
 if(!s)return value;
 if(!Array.isArray(s.cardIds)||s.cardIds.length!==value.count||new Set(s.cardIds).size!==s.cardIds.length||s.cardIds.some(id=>!byId.has(id))||!Number.isInteger(s.index)||s.index<0||s.index>s.cardIds.length||!s.choiceOrders||!s.answers)throw Error('Invalid saved quick reading session.');
 for(const id of s.cardIds){
  const choices=s.choiceOrders[id];
  if(!Array.isArray(choices)||choices.length!==4||new Set(choices).size!==4||!choices.includes(id)||choices.some(choice=>!byId.has(choice))||new Set(choices.map(choice=>byId.get(choice).korean)).size!==4)throw Error('Invalid saved quick reading choices.');
 }
 for(const [id,answer] of Object.entries(s.answers)){
  const position=s.cardIds.indexOf(id);
  if(position<0||position>s.index||!s.choiceOrders[id].includes(answer.selectedId)||typeof answer.responseMs!=='number'||answer.responseMs<0)throw Error('Invalid saved quick reading answer.');
 }
 if(s.index<s.cardIds.length){
  for(let i=s.index+1;i<s.cardIds.length;i++)if(s.answers[s.cardIds[i]])throw Error('Invalid future quick reading answer.');
 }
 return value;
}

export function answerSpeedReading(session,cardId,selectedId,responseMs=0){
 if(!session||session.index>=session.cardIds.length||session.cardIds[session.index]!==cardId||session.answers[cardId]||!session.choiceOrders[cardId]?.includes(selectedId))return session;
 return{...session,answers:{...session.answers,[cardId]:{selectedId,responseMs:Math.max(0,Math.round(responseMs))}}};
}

export function nextSpeedReading(session){
 if(!session||session.index>=session.cardIds.length)return session;
 const id=session.cardIds[session.index];
 if(!session.answers[id])return session;
 const index=session.index+1;
 return{...session,index,completedAt:index===session.cardIds.length?(session.completedAt||Date.now()):null};
}

export function speedReadingResult(session){
 if(!session)return{total:0,answered:0,correct:0,averageMs:0,wrong:[]};
 const entries=Object.entries(session.answers),wrong=entries.filter(([id,a])=>a.selectedId!==id).map(([id])=>id);
 return{total:session.cardIds.length,answered:entries.length,correct:entries.length-wrong.length,averageMs:entries.length?Math.round(entries.reduce((sum,[,a])=>sum+a.responseMs,0)/entries.length):0,wrong};
}
