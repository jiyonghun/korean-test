# Android 테스트 실행 범위

2026-10-20. 91행은 테스트 요구 묶음이며 JUnit 메서드 수와 다르다. `자동 확인`도 기록한 범위에만 적용한다. 실기기/청취/원어민 검수를 에뮬레이터 결과로 대체하지 않는다.

실행 명령·수치·산출물은 [Android 구현 진행 기록](../../docs/ANDROID_PROGRESS.md)을 함께 본다. 테스트 소스는 core/adapters/app의 src/test 및 src/androidTest에 있다.

| 명세 ID | 상태 | 실행 근거와 남은 범위 |
| --- | --- | --- |
| A-01 | 자동 확인 | core의 Android/Room/Hilt/JSON/구현 모듈 import 차단·순수 JVM 테스트 |
| A-02 | 자동 확인 | UI의 DAO/adapter 직접 import 차단, Activity 포트·Hilt 조립 예외 명시 |
| A-03 | 자동 확인 | ViewModel에 시계·난수·저장·Player·locale·교환 codec fake 주입 |
| A-04 | 부분 확인 | 정적 경계 검사·PresentationContractTest·RoomContractTest; A-05 Hilt 테스트 모듈 교체, scope 누수 계측은 별도 |
| A-05 | 미실행 | Hilt 운영 그래프 기동은 통과했으나 Hilt @TestInstallIn 교체 검사는 미작성 |
| A-06 | 부분 확인 | 정적 경계 검사·PresentationContractTest·RoomContractTest; A-05 Hilt 테스트 모듈 교체, scope 누수 계측은 별도 |
| L-01 | 자동 확인 | 3난이도×6분류×3문항수·서로 다른 후보와 제한 수 |
| L-02 | 자동 확인 | 0분류 UI Start 비활성·코어 거부 |
| L-03 | 부분 확인 | N=1/2/3/30에서 실제 다음 ID/더미 수 코어 전수, 대표 화면 확인 |
| L-04 | 기기 확인 | 실제 swipeLeft/왼쪽 키로 Meaning 표시, 닫은 뒤 1/10 유지 |
| L-05 | 부분 확인 | LearningRulesTest·DomainInvariantTest·NativeFlowTest·RoomContractTest; 행에 열거한 모든 오류/중단 지점의 전수 UI 검사는 아님 |
| L-06 | 기기·JVM 확인 | Meaning Next 이후 2/10·practice 일정·Undo 복원 |
| L-07 | 부분 확인 | 최종 판정/완료/Undo는 JVM, 최종 Meaning 버튼의 기기 검사는 별도 |
| L-08 | 부분 확인 | LearningRulesTest·DomainInvariantTest·NativeFlowTest·RoomContractTest; 행에 열거한 모든 오류/중단 지점의 전수 UI 검사는 아님 |
| L-09 | 부분 확인 | SQL trigger 실패 원자성 통과, Meaning에서 실패 재시도 UI 조합은 별도 |
| L-10 | 부분 확인 | 동일 operation receipt 반환·실제 프로세스 종료 후 복원, commit 응답 손실 주입은 별도 |
| L-11 | 부분 확인 | LearningRulesTest·DomainInvariantTest·NativeFlowTest·RoomContractTest; 행에 열거한 모든 오류/중단 지점의 전수 UI 검사는 아님 |
| L-12 | 자동 확인 | 직전 progress/action/index·streak/date 복원, 두 번째 Undo 차단·최종 Undo |
| L-13 | 부분 확인 | LearningRulesTest·DomainInvariantTest·NativeFlowTest·RoomContractTest; 행에 열거한 모든 오류/중단 지점의 전수 UI 검사는 아님 |
| L-14 | 부분 확인 | preview의 판정 차단 코드 확인; 미리보기의 전 조작 UI 독립성은 별도 |
| L-15 | 부분 확인 | LearningRulesTest·DomainInvariantTest·NativeFlowTest·RoomContractTest; 행에 열거한 모든 오류/중단 지점의 전수 UI 검사는 아님 |
| L-16 | 기기 확인 | Reset 취소/승인·퀴즈/roman 보존·SQL rollback 계약 |
| D-01 | 자동 확인 | known 연속 +1/+3/+7/+7 현지 날짜 |
| D-02 | 자동 확인 | practice의 streak 초기화와 기존 progress 전체 Undo |
| D-03 | 자동 확인 | 윤년/월말/연말 날짜 경계, 자정 실제 시간 이동은 별도 |
| D-04 | 부분 확인 | DomainInvariantTest·LearningRulesTest; 기기 시간대/DST 설정 변경은 미실행 |
| D-05 | 자동 확인 | 어제/오늘/내일 due와 practice/no-date/new 경계 |
| D-06 | 자동 확인 | practice/date/last/ID 동률, 입력 순서 반전에도 동일 결과 |
| Q-01 | 자동 확인 | 100 고정 seed, 50개 중 10개 무중복·ID 채점, 콘텐츠 50 free 확인 |
| Q-02 | 자동 확인 | 지원 외 수·4개 풀·범위 밖 RNG는 거부 |
| Q-03 | 자동 확인 | 50문항×24선택지순서×4답안=4,800 채점 사례 |
| Q-04 | 부분 확인 | QuizRulesTest·NativeAdditionalFlowTest; 저장 참조 손상 거부·원본 보존 검사 포함; 손상 퀴즈 전용 재시작 UI는 추가 인수 필요 |
| Q-05 | 기기·JVM 확인 | 즉시 정오답/해설, 답 잠금·다른 답 재제출 무변경 |
| Q-06 | 자동 확인 | 미응답 advance 거부·이미 응답한 문항 재채점 차단 |
| Q-07 | 부분 확인 | QuizRulesTest·NativeAdditionalFlowTest; 저장 참조 손상 거부·원본 보존 검사 포함; 손상 퀴즈 전용 재시작 UI는 추가 인수 필요 |
| Q-08 | 기기 확인 | 5개 중 4정답 결과·오답 해설 펼침·새 퀴즈 생성 |
| Q-09 | 기기 확인 | 퀴즈 전체 완료 전후 학습 progress/활성 session 동일 |
| Q-10 | 부분 확인 | QuizRulesTest·NativeAdditionalFlowTest; 저장 참조 손상 거부·원본 보존 검사 포함; 손상 퀴즈 전용 재시작 UI는 추가 인수 필요 |
| Q-11 | 콘텐츠·코드 확인 | 50 free·5/10·구매/보상/카테고리 출제 없음 |
| I-01 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-02 | 골든 확인 | 실제 JS export fixture→관심/roman/옵션/quiz 순서/Undo/호환 메타데이터 유지 |
| I-03 | 자동 확인 | 웹 export는 read만 호출·기존 세 키 불변 |
| I-04 | 자동 확인 | 두 번 읽기 불일치/깨진 JSON 거부·없는 키 처리 |
| I-05 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-06 | 자동 확인 | UTF-8/잘린 JSON/null/중복 key/미지원 schema 거부 |
| I-07 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-08 | 자동 확인 | 음수·날짜·알 수 없는 ID·잘못된 choice 검증 |
| I-09 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-10 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-11 | 기기 확인 | 읽기→미리보기 취소 무변경→확인 교체→직전 상태 복구 |
| I-12 | 자동 확인 | semantic digest: export 시각·공백·레거시 객체 키 순서에 영향 없음·중복 적용 차단 |
| I-13 | 자동 확인 | stale revision 거부와 Room 20개 동시 쓰기 중 1개 성공 |
| I-14 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-15 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-16 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-17 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| I-18 | 부분 확인 | LegacyImportTest·TransferTest·TransferRulesTest·NativeAdditionalFlowTest·progress-transfer.test.mjs; SAF 선택기 취소/권한 상실·쓰기 도중 종료의 모든 지점은 미실행 |
| N-01 | 구조 확인/검수 대기 | en/ja/ko UI/180카드/50퀴즈 누락 검사 통과·미검수 release 게이트 차단 |
| N-02 | 부분 확인 | 콘텐츠/format 검사·PresentationContractTest·일본어 기기 테스트; 원어민/교육 검수·pseudo locale·전체 화면 큰 글자는 미완료 |
| N-03 | 부분 확인 | 콘텐츠/format 검사·PresentationContractTest·일본어 기기 테스트; 원어민/교육 검수·pseudo locale·전체 화면 큰 글자는 미완료 |
| N-04 | 부분 확인 | Android10/16 앱 내 일본어 전환·재생성, Android 시스템 설정 UI 변경은 별도 |
| N-05 | 부분 확인 | 콘텐츠/format 검사·PresentationContractTest·일본어 기기 테스트; 원어민/교육 검수·pseudo locale·전체 화면 큰 글자는 미완료 |
| N-06 | 부분 확인 | locale acknowledgement 동기/지연 경합·revision 역행 방지, OS 적용 실패는 별도 |
| N-07 | 부분 확인 | 콘텐츠/format 검사·PresentationContractTest·일본어 기기 테스트; 원어민/교육 검수·pseudo locale·전체 화면 큰 글자는 미완료 |
| N-08 | 부분 확인 | locale별 숫자 인자 ID/타입 일치·문장 단위 format, 280dp/200% 학습 판정 조작은 기기 회귀 추가, 전 화면 인수는 별도 |
| N-09 | 외부 검수 대기 | 180카드/50퀴즈 en/ja 작성·자체 검토, 원어민/교육자 인수 없음 |
| N-10 | 외부 검수 대기 | 문화별 상황 설명 작성, 독립 검수자 확인 없음 |
| N-11 | 부분 확인 | 콘텐츠/format 검사·PresentationContractTest·일본어 기기 테스트; 원어민/교육 검수·pseudo locale·전체 화면 큰 글자는 미완료 |
| N-12 | 부분 확인 | 콘텐츠/format 검사·PresentationContractTest·일본어 기기 테스트; 원어민/교육 검수·pseudo locale·전체 화면 큰 글자는 미완료 |
| P-01 | 자동 확인 | 180사진/180카드/50퀴즈/123MP3·해시/매핑·기존 원본 유지 |
| P-02 | 부분 확인 | 180×9 크기=1,620개 geometry 검사·대표 네이티브 화면, 전체 사진 육안은 별도 |
| P-03 | 부분 확인 | 실제 없는 MP3 오류 callback·이미지 retry 구현, 손상된 이미지 기기 주입은 별도 |
| P-04 | 기기 확인 | 즉시 다른 단어 교체 시 이전 callback 배제·새 재생 종료 |
| P-05 | 부분 확인 | 콘텐츠 해시 검사·PhotoAndGestureTest·NativeMediaTest; 실제 휴대폰 청취/전화/메모리 프로파일링은 미실행 |
| P-06 | 청취 대기 | 123 decode 및 3시험 단어 EOS 통과; 헤드리스 에뮬레이터에서 사람의 청취 없음 |
| P-07 | 정적·기기 확인 | INTERNET 권한/TTS SDK 없이 번들 카드·퀴즈·로컬 MP3 실행 |
| P-08 | 부분 확인 | 콘텐츠 해시 검사·PhotoAndGestureTest·NativeMediaTest; 실제 휴대폰 청취/전화/메모리 프로파일링은 미실행 |
| P-09 | 부분 확인 | Android10/API29·Android16/API36.1 통과, 중간 OS/실제 휴대폰 미검증 |
| P-10 | 부분 확인 | 실제 force-stop 후 별도 instrumentation 프로세스로 저장 학습/퀴즈 검증; 쓰기 중 모든 시점은 별도 |
| U-01 | 부분 확인 | 거리/속도 경계·대각선·취소 JVM, 실제 Compose swipe·키보드 통과; 실터치 별도 |
| U-02 | 부분 확인 | PhotoAndGestureTest·NativeFlowTest·StateMigrationTest·manifest 검사; 280dp/200% 학습 화면 자동 조작은 추가 검증. 실제 TalkBack·전 화면 큰 글자·동작줄이기·실기기 성능은 별도 |
| U-03 | 부분 확인 | PhotoAndGestureTest·NativeFlowTest·StateMigrationTest·manifest 검사; 280dp/200% 학습 화면 자동 조작은 추가 검증. 실제 TalkBack·전 화면 큰 글자·동작줄이기·실기기 성능은 별도 |
| U-04 | 부분 확인 | PhotoAndGestureTest·NativeFlowTest·StateMigrationTest·manifest 검사; 280dp/200% 학습 화면 자동 조작은 추가 검증. 실제 TalkBack·전 화면 큰 글자·동작줄이기·실기기 성능은 별도 |
| U-05 | 부분 확인 | PhotoAndGestureTest·NativeFlowTest·StateMigrationTest·manifest 검사; 280dp/200% 학습 화면 자동 조작은 추가 검증. 실제 TalkBack·전 화면 큰 글자·동작줄이기·실기기 성능은 별도 |
| U-06 | 부분 확인 | JSON v1 문자열 recovery→v2 typed recovery·미지원/손상 원본 보존, SQL 테이블 v2는 아직 없음 |
| U-07 | 실기기 대기 | 중저사양 휴대폰 Macrobenchmark 수치 없음 |
| U-08 | 부분 확인 | debug APK·권한/키/SDK 검사, 미검수 release 차단; 정식 AAB/서명 미완료 |
| S-01 | 기기 확인 | 소개→관심 Save→홈·기록 저장·Replay 검증, skip 분기 코드 구현 |
| S-02 | 부분 확인 | roman/quiz 설정 보존·원자적 저장, 모든 설정 UI 저장 실패 조합은 별도 |
| S-03 | 부분 확인 | 재학습 후보 순서 회귀·빈조건·전체180 목록 구현, 모든 분류 UI 전수는 별도 |
| S-04 | 부분 확인 | 복구본/학습 reset/퀴즈 독립 모델 및 저장 계약, 전 화면 재개 조합은 별도 |
