# Android 구현 진행·검증 기록

기준: `ANDROID_IMPLEMENTATION_PLAN.md`. 상태는 구현/자동검사/기기검사/교육검수를 구분한다. 91개 테스트 명세는 실제 대응 테스트가 실행되기 전 통과 처리하지 않는다.

## Phase 1 — 기준 고정

- HTML 우선 기능 44개와 입력 문서 해시를 `android/verification/html-baseline.json`에 고정했다.
- `feature/android-native`를 기존 `1ace749`에서 분리했다. 기존 사용자 AGENTS.md·Gemini 메모는 보존한다.
- 기존 180카드·50퀴즈·123MP3, 좌측 뜻 팝업·우측 known·저장 후 이동을 네이티브 인수 기준으로 한다.
- 레거시 미사용 함수와 실제 활성 화면을 구분한다. Kotlin 이식 시 px→dp·OS 뒤로·로컬 DB·일본어와 기록 이전만 명시적 확장이다.
- 미검증: 실제 네이티브 앱, 원어민/교육 검수, 실기기·배포 권한. 이 기준 파일은 해당 검증 완료를 의미하지 않는다.

## TDD·커밋 후 리뷰 기록

각 구현 묶음에 Red/Green/회귀 결과, 커밋 후 발견한 결함과 수정 커밋을 추가한다.

## Phase 2·5·6 — 빌드 기반과 순수 규칙의 첫 묶음

- Red: `/private/tmp/sign-android-red.log`에서 구현 전 LearningSession/Rules 부재로 테스트 컴파일 실패 확인.
- Green: 학습·복습·Undo·퀴즈 순수 규칙 추가 후 `:core:test` 7개 테스트 통과. 100개 고정 시드의 퀴즈 무중복·ID 채점 검사 포함.
- 공식 Gradle 8.13 wrapper, JDK21·AGP8.13.2·Kotlin2.2.21을 고정했다. Android SDK36은 기존 설치를 사용한다.
- 아직 app/adapters 구현·APK·기기검증·각 Phase 전체 인수는 미완료다. 이 커밋은 기반과 코어의 첫 검증 단위다.
- Phase 1 커밋 후 문서 리뷰: 입력 해시·44개 기능 수·과거 규칙과 현재 규칙의 구분 확인, 명백한 동작 버그 없음. 기존 웹 테스트 40개 통과.

## 1921984 커밋 후 코드 리뷰와 수정

- 발견: 원본 카드의 level ID는 low/medium/high인데 코어에서 easy/hard를 사용해 해당 난이도 세션 생성이 거부될 수 있었다.
- 발견: progress에 명시적으로 status=new가 들어온 가져오기 기록을 새 카드 우선 정렬에서 누락했다.
- 재현 테스트를 먼저 추가해 `:core:test` 실패 확인 후 원본 ID·new 상태 처리로 수정했다. 수정 후 전체 코어 8개 테스트 통과.
