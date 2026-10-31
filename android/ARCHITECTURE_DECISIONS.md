# 구현 결정과 설계 대응

## 1. 실제 의존성 방향

`:core`는 Kotlin 규칙·불변 모델·외부 포트만 소유한다. `:adapters`는 Room·미디어·파일·로케일·번들 구현이며 `:app`은 Compose/ViewModel과 Hilt 조립이다. `tools/verify_android_architecture.py`가 코어의 Android 의존, UI의 구체 DB/파일 구현 의존, UI의 시스템 날짜 직접 접근을 검사한다.

ViewModel은 Context/Resources/Room/파일 URI를 직접 읽지 않는다. 파일 선택은 Activity가 담당하고 바이트 읽기/쓰기는 주입된 DocumentAccess가 수행한다. 시간/랜덤/저장/미디어/언어·교환 포맷 codec은 포트로 주입한다. JSON/UTF-8/해시/레거시 파싱은 adapters에서 Default dispatcher로 처리하고 코어의 적용/복구 규칙은 타입이 있는 모델만 다룬다.

## 2. Room 스냅샷 저장 선택

설계서의 개념 테이블을 그대로 여러 DAO로 늘리는 대신 180개 로컬 콘텐츠의 작은 사용자 상태를 versioned JSON 스냅샷 한 행에 저장한다. 학습·퀴즈·설정은 별도 모델/유스케이스이며 하나의 상태에 들어 있어도 서로의 기록을 수정하지 않는다. 한 Room 트랜잭션 안에서 revision·operation receipt와 함께 쓰므로 import/reset/Undo를 여러 DB/저장소에 걸쳐 부분 적용하지 않는다.

장점은 교체/복구 원자성과 작은 구현 범위다. 단점은 변경 때 전체 상태를 직렬화하는 비용과 행 단위 충돌이다. 현 범위에서 회복 스냅샷은 1개·receipt는 최근512개, import digest는 최근128개로 제한한다. 향후 데이터/동시성이 커지면 StateRepository 계약을 유지한 채 정규화 테이블로 옮긴다. 현재 JSON schema는 v2이며 기존 v1의 문자열 복구본을 타입이 있는 복구본으로 옮긴다. 알 수 없는 버전과 손상 파일은 보존한 채 오류 화면과 재시도를 제공한다. SQL schema는 Room export로 고정한다. destructive migration은 사용하지 않는다. 카탈로그를 저장소에 필수 주입하여 DB 읽기와 쓰기 모두에서 참조·진행 순서·날짜를 검사하고, 손상된 원본 행은 보존한다.

## 3. 다국어 소스와 Android 리소스

UI의 유지 원본은 `content/locales/*.json`이다. 빌드에서 `ui_` 접두사를 붙인 values/values-ja/values-ko 리소스로 생성한다. 이로써 Java 예약어 충돌을 피하고 실제 UI는 Android locale 리소스에서 가져온다. 카드 뜻·팁·지역 표기와 퀴즈는 ID 기반 별도 콘텐츠로 유지한다. 영어·일본어·한국어 지원 목록도 카탈로그/locale-config에서 생성하며 코어가 언어 목록을 하드코딩하지 않는다.

한국어 화면의 단어 뜻은 최신 HTML 우선 지시에 따라 기존 영어 뜻을 유지한다. 일본어에는 별도 일본어 풀이를 제공한다. 한국어 음성과 사진의 한국어 원문은 번역하지 않는다. 원어민/교육 검수는 아직 별도 완료 게이트다.

## 4. 재생·파일·동시성

Media3는 단일 Player 조정을 사용하고 화면/카드/언어/포커스 변경 시 멈춘다. 오래된 callback은 epoch로 배제한다. 파일 읽기는 Android10에서 동작하는 제한 크기 streaming이며 임의 경로와 무제한 메모리를 허용하지 않는다. 파일 export/import와 locale 적용은 서로 다른 실패 단계임을 구분한다.

후속 locale acknowledgement도 진행 중 쓰기 수에 포함해 기본 저장이 끝났다고 다음 command를 조기에 허용하지 않는다. 저장 revision을 낮추지 않으며 회전/언어 변경의 화면 경로·진행 중 설정은 SavedStateHandle로 보존한다.

## 5. 완료/검증의 경계

JVM 성공·기기 테스트·파일 해시·디코딩·실제 청취·실제 휴대폰 검수·원어민 검수는 서로 다르다. 에뮬레이터의 디코딩/재생 완료는 사람이 소리를 들었다는 뜻이 아니다. 시험 APK의 서명/식별자는 정식 배포 식별자와 구분한다. 현지화/미디어 검토 기록 전 release 빌드는 게이트로 차단하며 이는 유료 API 호출로 해결하지 않는다.
