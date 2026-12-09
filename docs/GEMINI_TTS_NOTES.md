# Gemini TTS — 향후 음성 업데이트 참고

정리일: 2026-10-15. 사용자가 제공한 TTS / Voice design / Voice replication 문서 3개를 검토하고 Google 공식 개발자 문서와 대조했다. 이 문서는 참고 메모이며 구현·인증·음성 품질·비용 검증 완료를 의미하지 않는다. 현재 Typecast 123개 MP3와 180개 카드 연결은 유지한다. 사용자의 요청은 향후 Gemini TTS 활용 가능성을 숙지하는 것이며 현재 전환 또는 과금 실행 승인이 아니다.

## 출처

- [TTS](https://ai.google.dev/gemini-api/docs/speech-generation)
- [Voice design](https://ai.google.dev/gemini-api/docs/voice-design)
- [Voice replication](https://ai.google.dev/gemini-api/docs/voice-replication)
- 제공 문서의 AI Studio 경로: https://aistudio.google.com/docs/speech-generation, /docs/voice-design, /docs/voice-replication. 브라우징 도구에서는 본문을 얻지 못해 위 공식 개발자 문서로 대조했다.

## 1. API와 SDK

- 검토 시점 문서의 모델: `gemini-3.8-flash-tts`, `gemini-3.8-flash-lite-tts`. 한국어를 지원하며 입력 언어를 자동 감지한다. 모델·지원 범위는 구현 시 다시 확인한다.
- JavaScript는 `@google/genai` 2.24.0 이상, Python은 `google-genai` 2.25.0 이상 또는 REST가 문서 기준이다. 현재 저장소에 설치하거나 실행하지 않았다.
- 주 경로는 `client.interactions.create()` / `POST https://generativelanguage.googleapis.com/v1beta/interactions`.
- `input`의 `user_input.content`에 읽을 텍스트를 전달하고 `response_format: {type: 'audio'}`를 지정한다.
- 단일 화자: `generation_config.speech_config: [{voice: '선택한 음성 이름 또는 voice_...'}]`.
- SDK의 `interaction.output_audio.data`는 마지막 오디오 블록의 base64 데이터다. 원시 REST 응답은 `steps[].content[]`의 audio 블록에서 꺼낸다. 응답 존재·완료 상태·MIME·실제 디코딩 결과를 확인한 뒤 저장한다.
- 음성 라이브러리는 `voices.list()` / `GET /v1beta/voices`로 탐색한다. 언어·억양 등의 필터와 페이지네이션을 지원한다. 계정에서 실제 사용할 수 있는 목소리는 추후 확인한다.
- Live API의 대화형 음성 입출력과 사전 텍스트 낭독용 TTS를 혼동하지 않는다. 본 프로젝트에는 사전 생성 방식이 맞는다.

## 2. 읽을 텍스트와 스타일

- `text`에는 실제로 읽어야 할 한국어 단어/문장만 넣는다. “천천히 읽어줘” 같은 지시문을 단어 앞에 붙이지 않는다.
- 속도·감정·억양 등의 턴 단위 지시는 text의 annotation인 `speech_metadata.style`에 넣는다. 먼저 style 없이 시험하고 필요한 짧은 지시만 추가한다.
- `<short pause>` 등은 순간적인 쉼/발성 태그다. 한국어에도 영어 태그를 사용한다. 단어 발음에는 불필요한 웃음·호흡·효과음을 넣지 않는다.
- 기본 음색·연령·성별·지역 억양은 목소리 선택 또는 Voice design에서 정한다. style에 매번 긴 인물 설명을 넣어 고정하려 하지 않는다.
- 학습용 단어에는 원문의 어휘를 바꾸거나 대화용 군더더기를 추가하지 않는다. 같은 설정이라도 한국어 발음·목소리 일관성은 청취 검수가 필요하다.

## 3. 출력 형식 — 기존 MP3와 구분

- 3.8 모델의 기본 비스트리밍 응답은 RIFF 헤더를 포함한 WAV, 24 kHz/모노/16-bit PCM이다. base64 디코딩 후 실제 WAV인지 확인해 저장한다.
- `stream: true`는 기본적으로 헤더 없는 `audio/l16` PCM 청크다. WAV나 MP3 파일이라고 가정하지 않는다. 청크를 결합한 뒤 적절한 컨테이너를 만들거나 인코딩해야 한다.
- `response_format.mime_type`, `sample_rate`로 출력 형식을 명시할 수 있다. 문서에 WAV/L16/μ-law/A-law가 제시된다.
- 기존 프로젝트는 MP3 파일·해시·manifest 및 `audio/mpeg` 내장을 전제로 한다. WAV 바이트의 확장자만 `.mp3`로 바꾸면 안 된다. 기존 경로를 유지하려면 실제 MP3 변환 후 무결성을 검증하고 manifest를 갱신한다.
- 이전 preview 모델의 기본 raw PCM 처리 코드와 3.8의 기본 WAV 처리를 섞지 않는다. WAV 여러 개를 헤더까지 단순 연결하지 않는다.

## 4. Voice design

- 음성 샘플 없이 설명으로 새 음성 페르소나를 만드는 기능이다. `voices.create()` / `POST /v1beta/voices`에서 `store: true`, `voice.type: 'prompted'`, `voice.model`, `voice.prompted.input`을 사용한다. `language_code: 'ko-KR'` 등 관련 설정은 실행 시 최신 스키마로 확인한다.
- 반환된 `voice_...` ID를 이후 TTS의 voice로 재사용한다. 매 단어마다 목소리를 새로 만들지 않는다.
- prompted 유형의 create/get에는 base64 WAV `sample_audio`가 제공되며 list에는 생략된다. 다른 유형에서도 있다고 가정하지 않는다.
- 영구적 음색 특성은 짧고 모순 없는 설명으로 정의하고, 매 요청의 style은 필요한 발화 조정에만 사용한다.

## 5. Voice replication

- 실제 화자 목소리의 특성을 복제하는 별도 기능이며 일반 TTS에 필수가 아니다.
- 동일한 성인 화자의 실제 참고 녹음과 지정 문구를 읽은 동의 녹음이 필요하다. 참고 녹음은 10~30초, 조용한 환경·같은 마이크/음향 조건, 24 kHz 모노 16-bit WAV가 권장된다.
- `voice.type: 'replicated'`, `replicated.source_audio`, `replicated.consent_audio`를 사용한다. 합성 음성이나 기존 Typecast 파일로 사람의 동의를 대신하지 않는다.
- `store: true`는 프로젝트에 저장된 `voice_...` ID, `store: false`는 서버 프로필을 보관하지 않는 `voicekey_...`를 반환한다. 후자도 생성 요청에서 음성을 Google에 전달하는 것이므로 “외부 전송 없음”으로 설명하지 않는다.
- 저장된 prompted/replicated 음성은 합산 프로젝트당 200개, 마지막 사용부터 1년 TTL이다. stateless voicekey는 7일 TTL이다. TTL은 음성 프로필/키의 수명이며 이미 저장한 오디오 파일의 삭제 기한으로 해석하지 않는다. 실행 시 최신 제한을 재확인한다.
- 음성 복제·참고/동의 음성 업로드는 별도 사용자 요청과 필요한 당사자 동의가 있을 때만 진행한다.

## 6. 다중 화자

- 단일 화자의 speech_config 배열과 달리 다중 화자는 `{speakers: [...]}` 객체를 사용한다. 각 content 항목에 `speech_metadata.speaker`를 넣고 등록된 speaker 이름과 연결한다.
- 문서 제한상 한 요청의 다중 화자 생성은 기본 제공 음성 최대 2명이다. 사용자 설계/복제 목소리의 대화는 화자 턴별 개별 생성이 필요하다.
- Sign Korean의 단어 발음에는 단일 화자를 우선 적용하며 현재 대화 생성 기능을 추가하지 않는다.

## 7. 향후 Sign Korean 적용 절차

1. 사용자가 Gemini 전환 또는 시험 생성을 요청하면 최신 공식 문서·SDK·모델·계정 사용 가능 여부를 확인한다. 요금·한도·상업 배포 조건은 별도로 확인한다. 이번 문서들만으로 무료 또는 상업 이용 가능을 단정하지 않는다.
2. 기존 단어 추출·캐시·카드 연결 구조를 재사용하되 공급자/모델/음성 ID/스타일/원문/출력 설정을 캐시 식별에 포함한다. Typecast 캐시를 Gemini 생성물로 오인하지 않는다.
3. `GEMINI_API_KEY`는 로컬 생성 환경변수로 관리한다. HTML/브라우저 JS/APK/Git에 키를 넣지 않는다. voicekey와 개인 녹음도 공개 번들에 넣지 않는다.
4. 비용 예상과 승인 범위를 확인한 뒤 적은 수의 한국어 단어를 시험 생성하고 사용자가 발음을 검수한다. 기존 Typecast 승인 예산을 Gemini 승인으로 전용하지 않는다.
5. 단어 누락·부가 발화·잘못된 발음·지나친 쉼·음량·파일 디코딩·MP3 변환·해시·길이를 검증한다. 성공 파일을 재사용하고 실패 상태를 기록한다. 응답 불확실/시간 초과를 무조건 재요청하지 않으며 중복 과금 가능성을 고려한다.
6. 전체 생성 승인 후 파일과 manifest를 갱신하고 180개 카드·26개 퀴즈의 재생을 검증한다. 기존 학습 진도·카드 ID를 보존하고 전환 전 음성을 복구할 수 있게 한다.
7. 음성명·공급자 표기, 소예로 고정된 문구, 내장 MIME, 설정/문서/검증기를 함께 조정한다. 기존 source=api-page/generated_by=codex는 Typecast 출처 기록으로 보존하고 새 Gemini 생성물에 출처를 혼동해서 적용하지 않는다.

현재 상태: 문서 숙지 및 프로젝트 메모만 작성. 인증 API·합성 API·음성 설계/복제 API 호출, SDK 설치, 음성 변경은 수행하지 않았다. 향후 실행 시 이 메모의 버전/수치만 믿고 진행하지 말고 공식 문서를 재확인한다.
