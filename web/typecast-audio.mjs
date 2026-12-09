import fs from 'node:fs/promises';
import path from 'node:path';
import { createHash } from 'node:crypto';

export const SAMPLE_WORDS = ['약국', '화장실', '제육볶음'];
const paidPlans = new Set(['lite', 'plus', 'custom']);
export const characters = text => [...text].length;
export const sha256 = bytes => createHash('sha256').update(bytes).digest('hex');

export function extractWords(cards) {
  const words = new Map();
  for (const card of cards) {
    if (typeof card.korean !== 'string' || !card.korean.trim() || characters(card.korean) > 2000) {
      throw Error('유효하지 않은 학습 단어입니다.');
    }
    const text = card.korean; // 화면의 띄어쓰기와 표기를 그대로 합성한다.
    if (!words.has(text)) words.set(text, { text, characters: characters(text), card_ids: [] });
    words.get(text).card_ids.push(card.id);
  }
  return [...words.values()];
}

export function validateConfig(config) {
  if (config.source !== 'api-page' || config.generated_by !== 'codex' ||
      config.voice_name !== '소예' || !/^tc_[a-z0-9]+$/.test(config.voice_id || '') ||
      config.model !== 'ssfm-v30' || config.language !== 'kor' || config.output?.audio_format !== 'mp3') {
    throw Error('소예·한국어·MP3 설정 또는 attribution을 확인하세요.');
  }
}

export function audioIdentity(text, config) {
  const request = { text, voice_id: config.voice_id, model: config.model, language: config.language,
    output: config.output, prompt: config.prompt };
  const hash = sha256(JSON.stringify(request));
  return { request, hash, file: `assets/audio/${hash.slice(0,24)}.mp3` };
}

export function isMp3(bytes) {
  if (bytes.length < 100) return false;
  let offset = 0;
  if (bytes.subarray(0,3).toString() === 'ID3') {
    if (bytes.length < 10 || [...bytes.subarray(6,10)].some(b => b > 127)) return false;
    offset = 10 + ((bytes[6] << 21) | (bytes[7] << 14) | (bytes[8] << 7) | bytes[9]);
    if (bytes[5] & 0x10) offset += 10;
  }
  // ID3 헤더만 있는 파일은 성공으로 처리하지 않는다. MPEG Layer III 프레임이 필요하다.
  return offset + 4 <= bytes.length && bytes[offset] === 255 &&
    (bytes[offset+1] & 0xe0) === 0xe0 && (bytes[offset+1] & 6) === 2 &&
    (bytes[offset+1] & 0x18) !== 8 && (bytes[offset+2] >> 4) > 0 &&
    (bytes[offset+2] >> 4) < 15 && (bytes[offset+2] & 12) !== 12;
}

export async function atomicWrite(file, bytes) {
  const temporary = `${file}.${process.pid}.tmp`;
  try { await fs.writeFile(temporary, bytes); await fs.rename(temporary, file); }
  finally { await fs.rm(temporary, { force: true }); }
}
export const saveManifest = (root, manifest) => atomicWrite(path.join(root, 'assets/audio/manifest.json'), JSON.stringify(manifest,null,2)+'\n');

export async function cachedEntry(root, word, config, entries) {
  const { hash, file } = audioIdentity(word.text, config);
  const entry = entries.find(e => e.text === word.text && e.hash === hash && e.file === file);
  if (!entry) return null;
  try {
    const bytes = await fs.readFile(path.join(root, file));
    return isMp3(bytes) && entry.sha256 === sha256(bytes) ? entry : null;
  } catch (e) { if (e.code === 'ENOENT') return null; throw e; }
}

export function safeError(error) {
  const status = error.statusCode;
  const reasons = { 400:'요청 형식 오류', 401:'API 키 인증 실패', 402:'크레딧 부족',
    403:'계정·키·권한 제한: API 콘솔에서 확인 필요', 404:'음성 또는 모델 없음',
    422:'요청 값 검증 실패', 429:'호출 한도 초과' };
  return status ? `Typecast HTTP ${status}: ${reasons[status] || '서버 오류'}` :
    'Typecast 연결 실패 또는 시간 초과. 합성 요청이었다면 과금 여부 확인 후 재시도하세요.';
}

export async function apiRequest(call, { synthesis = false, reserve = () => {}, wait = ms => new Promise(r => setTimeout(r,ms)), retries = 2 } = {}) {
  for (let attempt = 0; ; attempt++) {
    reserve(); // 합성은 모든 시도에 승인 예산을 예약한다.
    try { return await call(); }
    catch (error) {
      const retry = error.statusCode === 429 || (!synthesis && error.statusCode >= 500);
      if (!retry || attempt >= retries) throw error;
      await wait(1000 * 2 ** attempt);
    }
  }
}

export async function preflight(client, config) {
  const subscription = await apiRequest(() => client.getMySubscription());
  const voice = await apiRequest(() => client.getVoiceV3(config.voice_id));
  const model = voice.models?.find(m => m.version === config.model);
  if (voice.voice_id !== config.voice_id || voice.voice_name?.kor !== config.voice_name || !model ||
      (config.prompt?.emotion_type === 'preset' && !model.emotions.includes(config.prompt.emotion_preset))) {
    throw Error('소예의 이름·지원 모델·감정 설정이 일치하지 않습니다.');
  }
  const { plan_credits, used_credits } = subscription.credits || {};
  if (!Number.isFinite(plan_credits) || !Number.isFinite(used_credits)) throw Error('크레딧 잔액을 확인할 수 없습니다.');
  return { plan: subscription.plan, remaining_credits: Math.max(0,plan_credits-used_credits),
    used_credits, voice_id: voice.voice_id, voice_name: voice.voice_name.kor, model: config.model };
}

export async function generateWords({ root, config, words, client, approvedCredits, commercial = false, wait, now = () => new Date().toISOString() }) {
  if (!Number.isSafeInteger(approvedCredits) || approvedCredits < 1) throw Error('승인받은 최대 크레딧을 지정하세요.');
  await fs.mkdir(path.join(root,'assets/audio'), { recursive: true });
  const lockFile = path.join(root,'assets/audio/.generation.lock');
  let lock;
  try { lock = await fs.open(lockFile,'wx'); }
  catch (e) { if (e.code === 'EEXIST') throw Error('다른 음성 생성 작업 또는 종료된 작업의 잠금이 있습니다. 실행 여부를 확인하세요.'); throw e; }
  try {
    await lock.writeFile(String(process.pid));
    const manifest = JSON.parse(await fs.readFile(path.join(root,'assets/audio/manifest.json'),'utf8'));
    if (!Array.isArray(manifest.entries)) throw Error('음성 manifest 형식이 잘못되었습니다.');
    if (manifest.pending_request) throw Error('이전 합성 결과가 불확실합니다. 크레딧과 파일을 확인한 뒤 pending_request를 해소하세요. 자동 재과금하지 않습니다.');
    const account = await preflight(client,config);
    const cached = await Promise.all(words.map(w => cachedEntry(root,w,config,manifest.entries)));
    const allWords=extractWords(JSON.parse(await fs.readFile(path.join(root,'assets/photos/cards.json'),'utf8')));
    const allCached=await Promise.all(allWords.map(w=>cachedEntry(root,w,config,manifest.entries)));
    const readyWords=new Set(allWords.filter((w,i)=>allCached[i]).map(w=>w.text));
    const updateCoverage=()=>{
      manifest.coverage={cards:allWords.reduce((n,w)=>n+w.card_ids.length,0),words:allWords.length,
        ready_words:readyWords.size,ready_cards:allWords.reduce((n,w)=>n+(readyWords.has(w.text)?w.card_ids.length:0),0)};
    };
    if (commercial && (!paidPlans.has(account.plan) || cached.some(e => e && !paidPlans.has(e.generation_plan)))) {
      throw Error('상업용 전체 생성에는 유료 API 플랜과 유료 플랜에서 생성한 파일이 필요합니다. Free 시험 파일은 별도 보관 후 유료로 재생성하세요.');
    }
    const needed = words.reduce((n,w,i) => n + (cached[i] ? 0 : w.characters),0);
    if (needed > approvedCredits || needed > account.remaining_credits) throw Error('필요 크레딧이 승인 한도 또는 포함 잔액을 초과합니다. 초과 자동 결제는 진행하지 않습니다.');
    let reserved = 0;
    Object.assign(manifest,config,{ schema_version:2, status:'partial', last_error:null });
    updateCoverage();
    for (let i=0; i<words.length; i++) {
      if (cached[i]) continue;
      const word=words[i], identity=audioIdentity(word.text,config);
      try {
        await fs.access(path.join(root,identity.file));
        throw Error('manifest로 검증되지 않은 기존 음성 파일이 있습니다. 덮어쓰기·재과금 전 확인하세요.');
      } catch (e) { if (e.code !== 'ENOENT') throw e; }
      const reserve = () => {
        if (reserved+word.characters > approvedCredits || reserved+word.characters > account.remaining_credits) {
          const error=Error('재시도를 포함한 승인 크레딧 한도에 도달했습니다.'); error.requestNotSent=true; throw error;
        }
        reserved += word.characters;
      };
      manifest.pending_request={ text:word.text, hash:identity.hash, file:identity.file, started_at:now() };
      await saveManifest(root,manifest);
      let audio;
      try { audio = await apiRequest(() => client.textToSpeech(identity.request),{ synthesis:true,reserve,wait }); }
      catch (error) {
        // 명시적인 4xx는 거부된 요청이다. 네트워크/5xx는 성공 여부가 불확실하므로 자동 재전송하지 않는다.
        if (error.requestNotSent || (error.statusCode >= 400 && error.statusCode < 500)) delete manifest.pending_request;
        manifest.status='failed'; manifest.last_error={ text:word.text, status:error.statusCode || null };
        await saveManifest(root,manifest); throw error;
      }
      const bytes=Buffer.from(audio.audioData);
      if (!isMp3(bytes)) {
        manifest.status='failed';manifest.last_error={text:word.text,status:null};
        await saveManifest(root,manifest);
        throw Error('응답에 유효한 MP3 프레임이 없습니다. 재과금 전 응답을 확인하세요.');
      }
      await atomicWrite(path.join(root,identity.file),bytes);
      const entry={ text:word.text, file:identity.file, hash:identity.hash, sha256:sha256(bytes),
        voice_id:config.voice_id, voice_name:config.voice_name, generated_at:now(), generation_plan:account.plan,
        commercial_use:paidPlans.has(account.plan), characters:word.characters, bytes:bytes.length };
      manifest.entries=manifest.entries.filter(e => e.text !== word.text).concat(entry);
      readyWords.add(word.text);updateCoverage();
      delete manifest.pending_request;
      await saveManifest(root,manifest);
    }
    manifest.status=readyWords.size===allWords.length?'complete':'partial';
    await saveManifest(root,manifest);
    return { account, reserved_credits:reserved, coverage:manifest.coverage };
  } finally { await lock.close(); await fs.rm(lockFile,{ force:true }); }
}
