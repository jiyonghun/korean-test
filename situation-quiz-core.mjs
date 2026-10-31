// Pure quiz domain logic: no DOM, localStorage, learning state, or network access.
export const QUIZ_KEY='sign-korean-situation-quiz-v1';
export const quizInitial=()=>({schemaVersion:1,count:5,session:null});
export function validateQuizContent(data){
 if(data.schemaVersion!==1||typeof data.contentVersion!=='string'||!Array.isArray(data.questions))throw Error('Invalid quiz content.');
 const ids=new Set(),cards=new Set();
 for(const q of data.questions){
  if(!q.id||ids.has(q.id)||!q.cardId||cards.has(q.cardId)||!['free','premium'].includes(q.access)||!['draft','published'].includes(q.status)||!q.prompt?.trim()||!q.explanation?.trim()||!q.evidence?.text?.trim()||!q.audioText?.trim())throw Error('Invalid quiz question.');
  ids.add(q.id);cards.add(q.cardId);
  if(q.choices?.length!==4||new Set(q.choices.map(c=>c.id)).size!==4||new Set(q.choices.map(c=>c.text.trim())).size!==4||q.choices.some(c=>!c.id||!c.text.trim())||!q.choices.some(c=>c.id===q.correctChoiceId))throw Error('Invalid quiz choices.');
  const r=q.evidence.region;if(!Array.isArray(r)||r.length!==4||!r.every(Number.isFinite)||r[0]<0||r[1]<0||r[2]<=0||r[3]<=0||r[0]+r[2]>1.000001||r[1]+r[3]>1.000001)throw Error('Invalid evidence region.');
 }
 return data;
}
export function quizPool(data){return data.questions.filter(q=>q.status==='published'&&q.access==='free')}
export function quizShuffle(items,rng=Math.random){
 const copy=[...items];for(let i=copy.length-1;i>0;i--){const value=rng();if(value<0||value>=1||!Number.isFinite(value))throw Error('Invalid randomness.');const j=Math.floor(value*(i+1));[copy[i],copy[j]]=[copy[j],copy[i]];}return copy;
}
export function createQuizSession(data,count,rng=Math.random){
 if(![5,10].includes(count))throw Error('Choose 5 or 10 questions.');
 const pool=quizPool(data);if(pool.length<count)throw Error(`Only ${pool.length} questions are available.`);
 const selected=quizShuffle(pool,rng).slice(0,count);
 return {contentVersion:data.contentVersion,questionIds:selected.map(q=>q.id),choiceOrders:Object.fromEntries(selected.map(q=>[q.id,quizShuffle(q.choices.map(c=>c.id),rng)])),index:0,answers:{}};
}
export function validateQuizState(value,data){
 if(!value||value.schemaVersion!==1||![5,10].includes(value.count))throw Error('Invalid saved quiz.');
 const s=value.session;if(s===null)return value;
 const pool=new Map(quizPool(data).map(q=>[q.id,q]));
 if(s.contentVersion!==data.contentVersion)throw Error('Quiz content has changed. Start a new quiz.');
 if(![5,10].includes(s.questionIds?.length)||new Set(s.questionIds).size!==s.questionIds.length||!Number.isInteger(s.index)||s.index<0||s.index>s.questionIds.length||!s.answers||!s.choiceOrders)throw Error('Invalid saved session.');
 for(let i=0;i<s.questionIds.length;i++){
  const id=s.questionIds[i],q=pool.get(id),order=s.choiceOrders[id];
  if(!q||!Array.isArray(order)||order.length!==4||new Set(order).size!==4||!order.every(c=>q.choices.some(x=>x.id===c)))throw Error('Invalid saved choices.');
  const answer=s.answers[id];
  if(i<s.index&&!answer||i>s.index&&answer||answer&&!q.choices.some(c=>c.id===answer.selectedChoiceId))throw Error('Invalid saved answers.');
 }
 if(Object.keys(s.answers).some(id=>!s.questionIds.includes(id)))throw Error('Unknown saved question.');
 return value;
}
export function answerQuiz(session,data,questionId,choiceId){
 const q=data.questions.find(q=>q.id===questionId);
 if(session.questionIds[session.index]!==questionId||session.answers[questionId]||!q?.choices.some(c=>c.id===choiceId))return session;
 return {...session,answers:{...session.answers,[questionId]:{selectedChoiceId:choiceId}}};
}
export function nextQuizQuestion(session){
 const id=session.questionIds[session.index];if(!id||!session.answers[id])return session;
 return {...session,index:session.index+1};
}
export function quizResult(session,data){
 const byId=new Map(data.questions.map(q=>[q.id,q]));
 const answered=session.questionIds.filter(id=>session.answers[id]);
 const wrong=answered.filter(id=>session.answers[id].selectedChoiceId!==byId.get(id).correctChoiceId);
 return {total:session.questionIds.length,answered:answered.length,correct:answered.length-wrong.length,wrong};
}
