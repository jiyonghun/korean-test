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
