# Sign Korean — Android 구현 설계서

| 항목 | 기준 |
| --- | --- |
| 설계 버전·작성일 | 1.0 · 2026-10-20 |
| 상태 | 구현 전 설계. Android 코드·일본어 콘텐츠는 아직 작성하지 않음 |
| 대상 | Kotlin 네이티브 Android, Jetpack Compose |
| 기준 기능 | 현재 웹 180카드·50퀴즈·123MP3 + 본 요청의 Android/다국어/기록 이전 요구 |
| 필수 원칙 | 경량 헥사고날, 생성자 의존성 주입, TDD, 원자적 저장, 문화적 현지화 |
| 테스트 명세 | `ANDROID_TEST_MATRIX.md` |

## 1. 입력 문서 최신 여부와 확인 근거

### 1.1 판정

`design.html`과 `PRD_SRS.md` v2.0은 **현재 작업 폴더의 웹 프로토타입 기준 최신본**이다. 원격 저장소 최신 여부를 확인하거나 새로 push한 것은 아니다. HTML은 기존 커밋 `1ace749`의 기능, SRS v2.0은 미커밋 문서 갱신을 포함한다.

| 확인 항목 | 실제 확인 |
| --- | --- |
| 단일 HTML / 경량 HTML | 사진 데이터 저장 방식 외 전체 문자열 동일 |
| 내장 사진 | 180개, JPEG 바이트의 SHA-256과 원본 출처 메타데이터 일치 |
| 퀴즈 | 내장 50문항과 JSON 원본 일치, 전부 free |
| 최근 인터랙션 | 실제 다음 카드 더미·뜻 팝업·다음 확인·언어 전환 코드 존재 |
| 음성 | 고유 단어 MP3 123개, 180카드 연결 자동 검사 |
| SRS | v2.0의 무료/50문항/한영/생성 이미지/새 인터랙션이 구현과 일치 |
| 현재 자동 검사 | 이번 작업에서 npm test: 디자인·가독성 검사 및 Node 테스트 40/40 통과 |
| 현재 한계 | Android 프로젝트·APK·일본어 현지화·Android 기록 가져오기는 미구현 |

확인 시 입력 SHA-256:

- `design.html`: `4882e6915cfd8000f69419a5c9d4d80ae6f1092bcc67597734691ac58eba25d5`
- `PRD_SRS.md`: `9b0512f75c4b2ac3f71c2e7365e999b209f56164d47b5280cd10c437aa750f99`

### 1.2 이번 요청으로 추가된 요구사항

기존 SRS는 웹 현재 상태의 기준이다. 아래는 Android 목표로 추가하며, 이미 구현됐다고 SRS의 현황을 바꾸지 않는다. 구현 착수 시 이 설계의 승인 결과를 Android SRS로 연결한다.

| ID | 추가 요구사항 |
| --- | --- |
| AR-01 | WebView 포장 대신 Kotlin 네이티브 Android로 구현 |
| AR-02 | UI·영속성·미디어와 학습/퀴즈 규칙을 분리한 경량 헥사고날 |
| AR-03 | 외부 의존성 생성자 주입, TDD를 개발 완료 조건으로 적용 |
| AR-04 | 영어·일본어 기본 지원, 기존 한국어 지원 유지; 추가 언어 확장 |
| AR-05 | 단어 뜻·상황 설명도 사용자의 언어로 제공하는 문화적 현지화 |
| AR-06 | 사용자 답변으로 확정: 첫 배포부터 기존 웹 진도·세션·퀴즈·설정 파일 이전 지원 |

## 2. 설계 결정과 개발 범위

1. 현재 핵심 기능·사진·카드/문항 ID·123MP3를 재사용한다. JS를 Kotlin으로 옮기되 동작 동등성 테스트로 검증한다.
2. Compose + 화면 단위 ViewModel + StateFlow/UDF를 사용한다. Android 공식 권고의 UI/데이터 분리·생성자 DI·상태 기반 UI를 바탕으로 이 프로젝트의 포트 경계를 추가한다. [공식 근거](https://developer.android.com/topic/architecture/recommendations)
3. Kotlin 코어, Android 어댑터, 앱 UI/조립의 3개 운영 모듈로 시작한다. 기능마다 Gradle 모듈을 늘리거나 인터페이스를 모든 클래스에 만들지 않는다.
4. Room을 학습·퀴즈·설정의 단일 영속 원천으로 사용한다. 기록 가져오기와 초기화를 한 DB 트랜잭션으로 처리하기 위해 설정을 DataStore와 이중 저장하지 않는다.
5. Hilt는 앱 조립·ViewModel/어댑터 연결에서만 사용한다. 코어는 Hilt/Room/Android를 모른다.
6. minSdk 29(Android 10)를 설계 기본값으로 한다. compileSdk/targetSdk·Kotlin·AGP·Compose·Hilt·Room 버전은 착수 시 안정 버전 호환표와 실제 빌드로 고정한다. 미리보기 버전·동적 `+` 버전 금지, Version Catalog/lock 사용. 출시 시 스토어 요구는 다시 확인한다.
7. 오프라인 전용 번들로 시작하며 계정·결제·광고·운영 API·원격 분석·실행 중 TTS 생성은 추가하지 않는다.
8. APK는 기기 시험용, AAB는 향후 Play 제출용으로 분리한다. 이번 문서로 빌드·배포 승인이 발생하지 않는다.
9. 버그 0개는 보장할 수 없다. 재현 가능한 테스트·상태 불변식·실기기 검증·실패 복구를 통과해야 완료하는 방식으로 위험을 줄인다.

## 3. 경량 헥사고날 구조

### 3.1 모듈·의존 방향

```text
android/
  app/             Compose 화면, ViewModel, navigation, Hilt 조립, 리소스
  core/            Kotlin 모델, 규칙, 유스케이스, 입출력 포트
  adapters/        Room, JSON bundle, 파일 입력, locale, Media3 구현
  gradle/libs.versions.toml
  build-logic/     필요할 때만 공통 빌드 규칙
content/           네이티브용 정규화 콘텐츠와 locale 팩(구현 시 생성)
tools/            기존 데이터 → 콘텐츠 변환/검증(구현 시 생성)
```

```mermaid
flowchart LR
    UI[Compose·ViewModel] --> UC[core 유스케이스·모델]
    UC --> P[core 출력 포트]
    AD[Room·콘텐츠·미디어·파일 어댑터] -. 구현 .-> P
    ROOT[app Hilt 조립] --> UI
    ROOT --> AD
    AD --> ROOM[(Room)]
    AD --> ASSET[번들 JSON·JPEG·MP3]
```

Gradle: `app → core`, `app → adapters`, `adapters → core`. core에서 app/adapters 의존 금지. app의 `di`를 제외한 UI에서 Room DAO·파일·Player 구현체를 직접 참조하지 않는다. app은 화면과 조립 루트, adapters는 외부 기술, core는 판단 규칙을 소유한다. 도메인 모델을 Room Entity/JSON DTO/Compose State와 공유하지 않는다.

### 3.2 포트와 책임

| 포트/의존 | 코어 계약 | 운영 어댑터 | 테스트 대역 |
| --- | --- | --- | --- |
| ContentCatalog | 카드·문항·버전·ID 조회 | 검증된 bundle reader | 작은 fixture catalog |
| LearningStore | 세션/진도 조회, revision 조건부 원자적 판정·Undo | RoomLearningStore | 같은 계약의 메모리 fake |
| QuizStore | 출제 순서/답/위치 원자적 저장 | RoomQuizStore | 메모리 fake |
| UserSettingsStore | 관심·로마자 등 조회/수정 | RoomSettingsStore | fake |
| LocalizationCatalog | ID·locale로 현지화 콘텐츠 조회 | locale bundle reader | 누락/구버전 fake |
| ProgressTransferStore | 이전 미리보기·revision 검증·전체 적용/복구 | RoomTransferStore | 실패 주입 fake |
| PronunciationPlayer | AudioId 재생/정지·상태 | Media3 adapter | FakePlayer |
| LocaleController | 앱 언어 관찰/변경 | Android per-app language adapter | fake |
| DateProvider / IdGenerator / RandomSource | 날짜·타임존·작업 ID·셔플 | 기기 시계·UUID·RNG | 고정 시계/ID/시드 |

Coroutine dispatcher는 어댑터/조립에서 주입한다. 코어의 순수 계산은 dispatcher를 요구하지 않는다. clock·random·DB·player·전역 싱글턴을 함수 내부에서 직접 생성하지 않는다. Context/Resources/문자열 리소스 ID를 코어·ViewModel에 넘기지 않는다. 플랫폼 리소스는 UI/locale adapter 경계에서 해결한다.

### 3.3 유스케이스

- 학습: ConfigureLearning, StartOrResumeLearning, OpenMeaning, ConfirmPractice, MarkKnown, UndoLastJudgment, PauseLearning, GetReviewCandidates.
- 퀴즈: CreateQuiz, SelectQuizAnswer, AdvanceQuiz, ResumeQuiz, GetQuizResult.
- 설정: UpdatePreferences, ResetLearning, ChangeAppLocale.
- 이전: InspectWebExport, PreviewImport, ApplyImport, RestorePreImportSnapshot.

단순 조회마다 클래스/인터페이스를 추가하지 않아도 되지만 공개 유스케이스는 상태 변경 경계가 명확해야 한다. 번역·이미지 좌표·SQL·Toast 문구를 유스케이스에 넣지 않는다.

### 3.4 의존성 주입 준수 규칙

코어 유스케이스는 일반 Kotlin 생성자로 포트를 받는다. app의 Hilt `@Provides`/`@Binds`가 구현을 연결하며 core에 `@Inject`를 요구하지 않는다. DB는 앱 범위, 화면 ViewModel은 화면/세션 범위로 제한한다. Player는 단일 조정 인스턴스를 두어 동시에 두 파일이 재생되지 않게 한다. 화면을 떠나면 stop하고 프로세스 해제 시 release한다. 테스트는 생성자로 fake를 전달하고 통합 테스트에서 Hilt binding을 교체한다. [Hilt 테스트 근거](https://developer.android.com/training/dependency-injection/hilt-testing)

## 4. 상태 머신과 불변식

### 4.1 학습

`Loading → Question → Meaning → Committing → Question/Completed` 및 `Error(previousState)`.

| 입력 | 허용 상태 | 효과 |
| --- | --- | --- |
| 왼쪽/모르겠어요 | Question | Meaning, 저장/인덱스 변화 없음 |
| 닫기/OS 뒤로 | Meaning | Question, 무판정 |
| 다음/완료 | Meaning | practice 트랜잭션 성공 후 다음/완료 |
| 오른쪽/알고 있어요 | Question | known 트랜잭션 성공 후 다음/완료 |
| Undo | 취소 가능한 Question/Completed | 직전 스냅샷 복원, Question, Undo 1회 소진 |
| 확대/생성 정보 | Question | 판정 없음, 닫으면 같은 문제 |
| 중단 | Question | 확인 후 홈, 세션 보존 |

Meaning에서 OS 뒤로는 팝업만 닫는다. Question에서 뒤로는 학습 중단 확인이다. Committing에서는 중복/뒤로 입력을 차단하되 저장 결과를 기다린다. DB commit 성공 후 애니메이션 실패·회전·프로세스 종료가 생겨도 DB에서 다음 문제를 복원한다. transient 팝업/배율/오디오 위치는 재시작 시 복원하지 않아도 되며 판정은 복원해야 한다.

불변식:

- index는 0..N, 카드 ID는 세션 내 고유, 더미는 `ids[index+1..index+2]`만 표시한다.
- 의미 공개는 판정이 아니다. 저장 성공 전 카운터·복습·위치를 확정하지 않는다.
- sessionRevision을 가진 command만 현재 카드에 적용한다. 동일 operationId의 재시도는 같은 결과, 다른 오래된 revision은 거부한다.
- Room 트랜잭션에 progress·action snapshot·index·undoEligible·revision·operation receipt를 함께 쓴다. UI 버튼 잠금만으로 중복 방지를 해결하지 않는다.
- Undo는 이전 progress·예약 날짜·세션 위치를 함께 복원하고 의미를 숨긴다. 확정 전 command 실패는 Undo 이력에 남지 않는다.
- 알려진 복습 규칙 1/3/7일, Practice 즉시와 현재 후보 정렬을 유지한다. 날짜는 DateProvider가 제공하는 현지 LocalDate로 계산하며 DST 경계에 milliseconds를 더하지 않는다.

### 4.2 퀴즈

`Setup → Unanswered → Answered → 다음 Unanswered / Result`. 답 선택 저장 실패는 Unanswered 유지, 다음 이동 실패는 Answered 유지. questionIds·choiceOrders·answers·index는 같은 트랜잭션 경계로 갱신한다. 저장된 ID로 채점하며 번역문·선택지 위치로 채점하지 않는다. 셔플은 세션 생성 시 한 번만 수행한다. 언어 변경·회전·recomposition·재실행에서 RNG를 다시 호출하지 않는다.

퀴즈 데이터는 학습 progress 테이블을 쓰지 않는다. 카드 초기화도 퀴즈를 지우지 않는다. 콘텐츠의 semanticsVersion이 바뀌면 명시적 migration 또는 재시작 확인을 제공하고, 단순 번역 수정만으로 점수와 순서를 바꾸지 않는다.

### 4.3 UI 제스처·사진

사진은 Compose의 네이티브 이미지와 동일 bounds 좌표로 그린다. 실제 content rect(여백·축소·확대 변환 포함)에 정규화 목표 박스를 투영한다. 화면 전체 dp에 좌표를 곱하지 않는다. 이미지 180장을 동시에 decode하지 않고 현재+다음 최대 2장만 표시 크기로 decode/cache한다. 퀴즈는 evidence 영역을 재사용한다.

Android touch slop·dp와 화면 폭을 이용해 방향 잠금/거리·속도 조건을 분리한다. 웹의 px 값을 기계적으로 복사하지 않는다. 초기 제안은 방향 비율 1.25, 거리 카드 폭 25% 또는 최소55dp+800dp/s이며 실기기 경계 테스트로 조정한다. 세로 스크롤·핀치·다중 터치·버튼 탭은 판정 취소가 기본이다. 뒤 카드는 접근성 탐색 대상에서 제외하고 동일 동작의 버튼을 제공한다.

## 5. 영속 데이터·업데이트

### 5.1 Room 개념 스키마

| 테이블 | 키·중요 필드 |
| --- | --- |
| card_progress | cardId PK, status, known, practice, streak, nextReviewDate, lastReviewedAt |
| learning_session | sessionId PK, activeSlot UNIQUE(진행중 1개), revision, ids/order, index, status, options, undoEligible |
| learning_action | actionId PK, sessionId FK, sequence, cardId, judgment, beforeProgress, undone |
| operation_receipt | operationId PK, aggregateId, resultingRevision, resultCode |
| quiz_session | sessionId PK, activeSlot, semanticsVersion, questionOrder, choiceOrders, index, answers, revision |
| user_settings | 단일 행, onboard, interests, roman, recentOptions |
| import_receipt / recovery_snapshot | payloadDigest UNIQUE, importVersion, 사전 스냅샷, 적용 시각·revision |

초기에는 order/스냅샷 등 작은 값 객체를 versioned JSON 컬럼으로 저장할 수 있다. decoding/길이/참조 유효성을 검사하고 무제한 blob을 허용하지 않는다. 카탈로그는 불변 번들, progress는 DB 원천이다. read model은 Flow로 제공하고 UI는 lifecycle을 고려해 수집한다. Room의 async 쿼리와 transaction 범위로 어댑터 계약을 구현한다. [Room async](https://developer.android.com/training/data-storage/room/async-queries), [Transaction](https://developer.android.com/reference/androidx/room/Transaction)

### 5.2 콘텐츠/DB 버전

카드·문항·선택지 ID는 재번역/재정렬로 바꾸지 않는다. bundleVersion, schemaVersion, quizSemanticsVersion, localizationRevision, DB version은 별개다. 콘텐츠 build가 180카드/50문항/123MP3·해시·bounds·언어 완전성을 검증한다. 최초 실행 시 카탈로그를 검증하되 매 화면마다 전체 이미지 해시를 계산하지 않는다.

DB migration을 명시적으로 작성하고 과거 schema fixture로 검증한다. `fallbackToDestructiveMigration`을 운영 빌드에 넣지 않는다. migration 실패 시 사용자 기록을 지우지 않고 복구 안내/원본 보존을 한다. 삭제된 콘텐츠의 기록은 orphan으로 보존하고 활성 집계에서 제외한다. 진행 중 세션의 삭제 ID는 migration 규칙 없이는 자동 건너뛰지 않는다. [Room migration](https://developer.android.com/training/data-storage/room/migrating-db-versions)

## 6. 웹 기록 이전 — 첫 배포 필수

### 6.1 사용자 흐름

1. **기존 기록이 있는 동일 브라우저·주소**에서 웹 프로토타입 설정의 내보내기를 실행한다. localhost와 다른 origin의 저장소는 합쳐 읽을 수 없다.
2. 웹 exporter가 학습·퀴즈·언어 3키를 읽고 구조를 검증한 JSON 파일을 다운로드한다. 원본 localStorage는 삭제/초기화하지 않는다.
3. 사용자가 파일을 휴대폰에 옮긴 후 Android 설정/첫 이용에서 시스템 파일 선택기로 가져온다. 앱의 서버 업로드·자동 동기화는 없다. PC의 localhost를 휴대폰에서 읽을 필요도 없다.
4. 크기/구조/참조/호환성 검사 후 카드 진도 수·학습 위치·퀴즈 위치·이전 설정을 요약한다. 파일 내용은 화면 텍스트로만 표시하며 HTML을 실행하지 않는다.
5. Android에 기존 기록이 있으면 **가져온 기록으로 전체 교체**임을 명시하고 재확인한다. 자동 병합/누적 횟수 합산을 하지 않는다. 취소하면 아무것도 쓰지 않는다.
6. 적용 직전 기존 DB 기록을 복구 스냅샷으로 보관하고 한 트랜잭션으로 가져온 데이터를 교체한다. 실패/강제 종료는 전부 적용 또는 전부 미적용이다.
7. 성공 요약·이어하기·이전 상태로 복구를 제공한다. 복구도 확인+트랜잭션이다. 다음 import는 직전 복구본을 대체함을 안내한다.

웹 exporter·버전 DTO·Android importer는 **향후 구현 파일**이다. 현재 HTML에는 내보내기가 아직 없으며 구현 단계에서 별도 최소 변경·테스트 후 재내장한다. 첫 배포 범위에서 이 단계를 생략하지 않는다.

### 6.2 교환 형식과 변환

형식 예시(실데이터/완성 JSON 아님):

```text
format = sign-korean-progress-export
schemaVersion = 1
exportedAt = ISO-8601
catalogVersion / quizSemanticsVersion
learning = 검증된 sign-korean-design-v1의 허용 필드
quiz = 검증된 sign-korean-situation-quiz-v1
uiLanguage = en | ko (미래 ja 허용)
```

카드 progress의 status/streak/known/practice/date/last, 학습 session의 ids/index/options/actions/undo/status, 마지막 결과, 관심·로마자·언어를 명시적으로 매핑한다. 기존 actions의 before 스냅샷과 id/순서를 검증해 Undo를 보존하고, 세션/액션 ID가 없던 웹 기록에는 digest+순서 기반 결정적 ID를 부여한다. 번역문과 오래된 face는 채점 기준이 아니며 재개는 Question으로 한다. 과거 entitlement는 별도 호환 메타데이터로 보존하되 권한을 부여하지 않는다. 이미지/MP3/API 키는 export에 넣지 않는다.

- UTF-8 JSON 최대 1MiB, 중첩 깊이 32, 문자열/배열 길이 제한, 중복 JSON key 금지, 숫자 유한·음수 카운터 금지, 날짜 형식/인덱스/ID·choice 참조 일치 검사. 제한 초과는 잘라 가져오지 않고 거부한다.
- 허용한 구버전 필드만 명시적으로 변환한다. 지원하지 않는 버전·존재하지 않는 ID·모순된 액션·세션은 사유를 알리고 전체 import를 중단한다. 묵시적 일부 유실을 하지 않는다.
- export 3키 수집 중 저장 상태가 바뀌면 재확인하고, 손상된 한 키가 있으면 데이터 손실을 숨긴 파일을 만들지 않는다. 비어 있는 키는 정상 빈 데이터로 구분한다.
- canonical payload digest(시각/공백 제외)로 반복 import를 감지하고 같은 데이터의 중복 적용을 막는다. digest는 무결성 식별이며 신뢰 서명/위조 방지 수단이 아니다.
- 미리보기 시 DB revision을 기억하고 적용 시 재검사한다. 그 사이 새 학습/다른 import가 발생하면 새 미리보기/확인을 요구한다. import/초기화/학습 command는 같은 쓰기 조정 경계를 따른다.
- 가져온 앱 언어는 DB의 pendingLocaleChange로 commit하고 플랫폼 locale adapter가 멱등 적용/완료 표시한다. OS 언어와 Room의 분산 원자성을 가정하지 않는다. 실패 시 기록 import는 유지하며 언어 적용 재시도 상태를 안내한다.
- 시스템 파일 선택기를 사용하고 전체 저장소 권한은 요구하지 않는다. 파일을 제한 크기로 복사해 URI 접근 종료/취소를 처리한다. 민감한 학습 내역을 로그·crash attachment에 남기지 않는다. [SAF 근거](https://developer.android.com/guide/topics/providers/document-provider)

## 7. 다국어·문화적 현지화

### 7.1 지원·언어 선택

Android 첫 배포 목표는 **en·ja**, 기존 **ko도 유지**한다. 한국어는 학습 대상 언어와 UI locale이라는 두 역할을 구분한다. 기본 fallback은 en이며, 명시적 앱 언어가 없으면 시스템 선호 언어 목록의 지원 언어를 선택한다. 지원하지 않는 언어만 있으면 en을 사용한다.

Android per-app language 설정을 언어의 원천으로 사용하고 app 설정의 선택기도 같은 adapter를 호출한다. Android 13 이상 시스템 언어 선택과 앱 내 선택이 일치해야 하며 이전 OS는 AppCompat 호환 경로를 사용한다. 앱 locale 변경 시 재생 정지·문제/선택지 ID 보존·다시 shuffle 금지다. [Per-app languages](https://developer.android.com/guide/topics/resources/app-languages)

### 7.2 UI와 교육 콘텐츠 분리

| 범위 | 설계 |
| --- | --- |
| 일반 UI | `res/values/strings.xml`(en), values-ja, values-ko, plurals·서식 인자 |
| 단어 뜻/용례 | `content/locales/{locale}/cards.json`: cardId → gloss, contextTip, usageNote |
| 퀴즈 | `content/locales/{locale}/quiz.json`: questionId → prompt, explanation, choices[choiceId] |
| 공통 의미 | Korean text, categoryId, bounds, correctChoiceId, cardId, AudioId는 언어 독립 |
| 관리 | locale, contentRevision, reviewedStatus, reviewer, sourceEvidence를 번역 메타데이터로 보관 |

기존 영어 문자열을 번역 key로 사용하는 웹 방식은 Android에 복사하지 않는다. `study_unknown`, `quiz_answer_saved` 같은 안정 key와 카드/문항 ID를 쓴다. 문자열을 잘라 이어 문장을 만들거나 번역문으로 분기/채점하지 않는다. `UnknownCard` 같은 오류 코드를 UI가 언어별로 표현한다.

일본어는 UI뿐 아니라 123단어의 의미, 카드별 상황 팁, 50문항 질문·200선택지·해설까지 제공해야 지원 완료다. ko도 네이티브 콘텐츠 팩에 맞게 검수하며 한국어 gloss는 동어 반복 대신 간단한 한국어 풀이를 사용한다. 사진 속 한글·한국어 음성은 번역/일본어 TTS로 바꾸지 않는다. 로마자는 선택 사항으로 유지하며 가타카나 발음을 새 필수 데이터로 만들지 않는다.

### 7.3 직역 금지·문화적 정확성

번역은 한국어/영어 문자열만 보고 하지 않는다. 사진 원문·용어 의미·실제 취할 행동·초급 학습자 수준·오답과의 구분을 함께 보고 해당 언어로 다시 쓴다. 한국의 제도를 일본/영미 제도와 동일하다고 단정하지 않는다.

편집 예시(초안, 원어민 검수 전):

| 대상 | 영어 사용자용 | 일본어 사용자용 | 금지 사항 |
| --- | --- | --- | --- |
| 약국 | A pharmacy. You can ask about medicine here; check availability with the staff. | 薬について相談できる薬局です。必要な薬があるかは、お店で確認しましょう。 | 특정 약 재고·처방 필요 여부 보장 |
| 세탁소 | A laundry or dry-cleaning shop. Ask whether they can clean your coat. | 衣類のクリーニングを相談できるお店です。コートをお願いできるか確認しましょう。 | 영어 laundry를 일본의 셀프 코인 세탁소로 오인 |
| 포장 | Ask to take your food away rather than eat here. | 店内で食べずに持ち帰りたいときに使う表現です。 | 한국의 표지를 모든 상품의 서비스 가능 보장으로 확대 |

UI도 Know/Practice의 학습 의미에 맞게 표현하며 영어 어순을 유지하지 않는다. 일본어 문체는 초급 성인 대상의 자연스러운 です・ます체, 영어는 짧고 직접적인 쉬운 문장으로 통일한다. 길이 제한보다 의미 정확성을 우선하며 UI는 문장 증가를 수용한다.

질문 현지화 시 정답 근거와 행동 조건은 고정한다. 일본어에서 두 선택지가 동의어가 되거나 정답이 두 개가 되면 수정·재검수한다. 원어민 검수 + 한국어 교육/사진 근거 검수의 두 관점을 통과해야 published다. 자동 번역은 초안만 허용하며 검수 완료로 취급하지 않는다.

### 7.4 누락·확장 정책

지원 언어의 필수 key/모든 published 콘텐츠가 누락되면 release 빌드를 실패시킨다. 개발 중 fallback은 표식/진단으로 드러내며 일본어 화면 일부가 조용히 영어가 된 채 출시하지 않는다. 알 수 없는 locale만 en fallback이다. 앱의 필수 리소스 기본 세트는 완전해야 한다. [Android localization](https://developer.android.com/guide/topics/resources/localization)

새 언어는 locale 팩·UI 리소스·검수 메타데이터·빌드 지원 목록·locale QA를 추가한다. 도메인·채점·DB progress schema를 바꾸지 않아야 한다. 언어별 코드 분기는 locale resolver/UI 경계로 제한한다. 숫자/복수/날짜는 로케일 서식을 사용하고 복습 날짜 계산과 표시 포맷을 분리한다. 문자열 확대·줄바꿈·일본어 한자/가나·한글 글꼴 혼용·향후 RTL은 설계 테스트에 포함한다.

## 8. 사진·음성·성능·보안

이미지 decode/MP3는 adapters에서 앱 번들 URI로 해석한다. 코어는 경로 대신 ImageId/AudioId를 사용하고 파일명·TTS 공급자를 모른다. Media3 adapter가 단일 재생·audio focus·종료·오류를 관리한다. 화면 UI는 재생 상태만 구독한다. [Media3](https://developer.android.com/media/media3/exoplayer)

원본 JPEG/MP3를 base64로 APK에 중복 내장하지 않는다. 실제 AAB/APK 크기·설치 후 용량·이미지 캐시·저사양 메모리를 측정하고 용량 문제가 생기면 보고한다. 자동 재생성/임의 화질 저하/추가 다운로드 의존성을 몰래 도입하지 않는다. 네트워크 없이 사진/발음/이전 후 학습이 가능해야 한다.

민감값·TTS SDK·서비스 키를 Android 런타임에 넣지 않는다. 자동 서버 전송·분석 SDK·로그인·광범위 저장소 권한은 범위 밖이다. 기본 OS cloud backup은 명시적으로 제외하고 사용자 선택 export/import로 이전한다. 복구 스냅샷은 앱 내부에 직전 1개만 보관하며 사용자가 삭제할 수 있게 한다. 앱 삭제로 로컬 기록이 사라짐을 안내한다. 이전 파일은 사용자 선택으로 공유될 수 있는 학습 데이터이므로 파일 보관·삭제 안내를 제공한다.

목표(미측정): 대표 중저사양 실기기에서 오프라인 첫 학습 3초, 준비된 카드 확정 후 표시 300ms 이내. DB 영속 완료 시간과 애니메이션을 나눠 측정한다. 목표 미달 시 프로파일링 후 원인·해결을 기록하며 fake 테스트 시간으로 성능 달성을 주장하지 않는다.

## 9. TDD·검증 규칙 — 구현 시 필수

1. 요구사항/회귀 버그를 테스트 ID와 연결하고 **실패하는 최소 테스트(Red)**를 먼저 만든다. 잘못된 기대값/fixture가 실패 원인이 아닌지 확인한다.
2. 최소 코드로 통과(Green)시킨 후 중복/책임을 정리(Refactor)한다. 세 단계의 실행 결과를 PR/작업 기록에 남긴다.
3. 날짜/랜덤/DB/플레이어/파일 오류를 주입해 결정적 테스트를 만든다. 실제 sleep·외부 TTS/네트워크 호출로 단위 테스트하지 않는다.
4. 코어 규칙·상태 전이는 JVM 단위/속성 기반 테스트, Room·파일·locale는 계약/통합 테스트, 실제 제스처/권한/회전은 Compose/실기기로 나눈다.
5. FakeStore만 통과하면 완료가 아니다. 같은 계약 테스트를 Room에도 실행해 원자성·중복 처리·revision 충돌·관찰 상태가 같음을 검증한다.
6. 프로세스 종료 복원은 Activity 재생성과 별도 테스트한다. 실제 DB를 닫고 프로세스를 종료한 뒤 재시작해 receipt/위치를 읽는다.
7. 발견한 버그는 재현 테스트를 추가한 후 고친다. 테스트 기대값만 바꾸거나 오류 테스트를 disable해 통과시키지 않는다.
8. UI 스냅샷만으로 학습·채점·저장·현지화 정확성을 검증하지 않는다. 테스트 개수/커버리지 100%를 무결점 보장으로 표현하지 않는다.

권장 도구는 Kotlin/JUnit·kotlinx-coroutines-test, AndroidX Test/Compose UI Test, Room MigrationTestHelper, Hilt test replacement, Macrobenchmark다. 필요 시 생성형 입력/속성 테스트를 추가한다. 버전은 착수 시 고정한다. [Android 테스트 지침](https://developer.android.com/training/testing/fundamentals/what-to-test)

### Red–Green–Refactor 예시

`L-09`(뜻 확인 후 저장 실패)를 먼저 작성한다. fake store가 commit에서 실패하도록 주입하고, Meaning의 카드 ID·index·progress가 이전과 같으며 다시 Next를 누를 수 있음을 검증한다. 아직 해당 동작이 없어서 테스트가 실패하는 것을 확인한 뒤 유스케이스의 트랜잭션 실패 처리를 구현한다. 다음으로 같은 계약을 Room의 강제 rollback으로 검증한다. `L-10`으로 commit 성공 후 응답 유실을 재현해 operation receipt가 중복 판정을 막는지도 확인한다. 이후 저장 구현을 정리해도 이 계약들이 통과해야 한다.

코어의 입력 예시는 `ConfirmPractice(sessionId, expectedRevision, cardId, operationId)`이며 결과는 `Committed`, `AlreadyApplied`, `RevisionConflict`, `StorageFailure` 같은 언어 독립 타입이다. 실패 문구나 SQL 예외를 도메인 반환값으로 흘리지 않는다. UI는 결과 코드와 직전 안정 상태를 받아 현지화된 안내를 표시한다. 공개 포트의 성공/실패/멱등 계약은 구현 전에 테스트로 고정한다.

### CI 통과 조건

- core/adapters/app 의존 방향 검사, Kotlin 컴파일·정적 분석·Android Lint.
- core 테스트, 콘텐츠/locale 검증, JS↔Kotlin 골든 벡터 비교.
- Room 계약·마이그레이션·import rollback 통합 검사.
- en/ja/ko 핵심 Compose 흐름·OS 버전 에뮬레이터 회귀.
- release 빌드·오프라인 기동·번들 자산 해시·비밀값 부재.
- 실기기 음성/제스처/종료 복원/성능/접근성 및 언어 편집 검수 기록.
- 필수 P0 시나리오 전부 통과, 열린 데이터 손실·오채점·중복 판정·오역으로 정답 변경 결함 0건. 불안정 테스트는 숨기지 않고 원인을 해결한다.

현재 웹 테스트 40개는 Kotlin 테스트가 아니다. JS 규칙에서 얻은 검수된 입력/출력 fixture를 Kotlin 테스트에 재사용하되 JS 구현 전체를 정답 oracle로 맹신하지 않는다. 시간대·날짜·정렬 동률·셔플 경계는 별도 기대값을 사람이 검토한다.

## 10. 단계별 구현·완료 조건

| 단계 | TDD 우선 작업 | 완료 조건 |
| --- | --- | --- |
| 0. 기준 고정 | 본 설계 승인·ID/의미 fixture·locale glossary | 입력 해시·추가 요구사항·테스트 추적표 합의 |
| 1. 뼈대 | 모듈 의존 검사·fake DI 테스트 → Gradle/Hilt | Android build, core 무Android, 재현 가능한 버전 고정 |
| 2. 순수 규칙 | 세션/복습/셔플/채점/Undo Red → 코어 | 정상·경계·실패·날짜 속성 검사 통과 |
| 3. 영속성 | Store 공통 계약·Room rollback/migration Red | 원자성·멱등·revision·초기화 보존 검증 |
| 4. 콘텐츠/현지화 | schema/ID/hash/locale coverage Red | 180/50/123 변환, en/ja/ko 검수 팩; 미검수 ja는 출시 차단 |
| 5. 기록 이전 | exporter/importer 골든 파일·실패 Red | 웹 내보내기→Android 이어하기/Undo/복구까지 실제 확인 |
| 6. 학습 UI | ViewModel 상태/Compose 제스처 Red | 더미·팝업·다음·취소·Undo·사진/음성·뒤로 구현 |
| 7. 퀴즈/설정 | 독립 상태·locale 전환·결과 Red | 5/10 무중복·정확 채점·번역·재개·설정 보존 |
| 8. 출시 검증 | 프로세스 종료·저사양·실기기/locale QA | CI·P0·교육/현지화·미디어 이용 조건 통과 후 배포 판단 |

단계는 데이터/상태 규칙을 먼저 구현하고 화면을 붙이는 순서다. 번역 편집은 병행 가능하지만 검수가 덜 된 상태로 일본어 지원 완료를 선언하지 않는다. 일정·비용은 실제 구현 작업량/검수 가능 인력이 정해진 후 산정한다.

## 11. 변경 시 영향 범위·금지 사항

| 변경 | 수정 영역 | 보호하는 영역 |
| --- | --- | --- |
| UI 재디자인 | app Compose·UI 테스트 | 코어/Room/채점 규칙 |
| 언어 추가·문구 개선 | locale 팩/리소스/검수·언어 테스트 | ID·진도·정답·셔플 순서 |
| DB 교체 | Store adapter·공통 계약 | 유스케이스·UI 상태 계약 |
| 음성 파일 공급자 변경 | 생성 파이프라인·manifest·player asset mapper | 한국어 텍스트·진도·AudioId 계약 |
| 복습 정책 변경 | core policy·날짜 벡터·명시적 migration | 사진·번역·Player |
| 결제 도입 | 별도 요구사항·포트·권한 설계 | 현재 무료 기록을 임의 잠금하지 않음 |

실제 개발은 현재 웹 브랜치 변경을 보존한 뒤 승인된 기준 커밋에서 `feature/android-native`로 분리한다. 미커밋 문서를 버리거나 develop으로 자동 병합하지 않는다. 모든 커밋/병합/PR 설명은 한국어로 작성한다. merge/push는 별도 승인에 따른다.

## 12. 확정/후속 확인

- 확정: Kotlin Android, 영어·일본어 기본 지원, 추가 언어 가능, 문화적 현지화, TDD/DI/경량 헥사고날, 첫 배포 기록 이전.
- 설계 기본값: Compose·Hilt·Room·최소 Android 10, 기존 한국어 유지, 오프라인·전체 무료, import는 확인 후 전체 교체+복구.
- 구현 전 명명: 최종 applicationId/개발자 명칭/서명키 소유자는 배포 설정 단계에서 사용자에게 확인한다. 임의로 출시 식별자·서명키를 확정하지 않는다.
- 출시 전 검토: 일본어 원어민/한국어 교육 검수 담당, 음성/이미지 배포 이용 조건, 최종 지원 기기·성능 실측. 이 문서 작성은 검수·라이선스·배포 완료가 아니다.
- 이번 변경: 설계 문서만 추가. 기준 HTML/SRS·음성·기존 사용자 변경 보존, Android 구현/추가 TTS/merge/push 미실행.
