# Sign Korean Android

Kotlin 네이티브 앱. 현재 HTML의 전체 카드/퀴즈 흐름, 영어·일본어 UI, 오프라인 자산, 웹 기록 이전을 구현한다. 한국어 학습 단어와 발음 자료는 유지하지만 한국어 UI는 지원 언어에서 제외한다. 현재 검증 범위와 미완료 외부 검수는 저장소 루트 `ANDROID_PROGRESS.md`를 확인한다.

## 준비

- JDK 21, Android SDK36/build tools, Python3, Node.js.
- Android Studio에서 이 `android` 폴더를 연다.
- `local.properties`의 sdk.dir 또는 로컬 ANDROID_HOME으로 SDK 위치를 설정한다. 해당 파일·서명키는 커밋하지 않는다.
- Gradle8.13 wrapper·Version Catalog·dependency lock을 사용한다. 정식 서명과 최종 applicationId는 사용자 설정으로 별도 확정한다.

## 실행/검증

```sh
./gradlew :core:test :adapters:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
./gradlew :adapters:connectedDebugAndroidTest :app:connectedDebugAndroidTest
```

저장소 루트에서 `./android/verify.sh --connected`로 기존 웹 회귀·콘텐츠·구조 검사와 위 검증을 함께 실행할 수 있다. 연결 기기가 없으면 --connected를 생략한다. APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성한다.

UI/콘텐츠 유지 원본은 `content/locales/*.json`, 기존 이미지·MP3는 `assets/photos`/`assets/audio`다. 빌드가 검증한 뒤 자산/언어 리소스를 생성한다. 생성된 대용량 파일을 직접 수정하거나 Git에 넣지 않는다. Typecast/Gemini API 호출·음성 재생성은 없다.

## 기록 이전

기존 기록이 있는 브라우저·주소에서 Settings의 Export learning progress로 파일을 저장한다. Android 설정의 Import web progress에서 JSON을 선택하고 요약을 확인한다. 승인 후 전체 기록을 교체하며 취소/오류는 기존 기록을 유지한다. 성공 후 이전 앱 상태로 복구할 수 있고 복구본 삭제는 별도 확인한다. 원래 웹 기록은 지우지 않는다.

## 배포 게이트

`content/LOCALIZATION_REVIEW.md`와 `content/release-approvals.json`에 원어민/교육·미디어 검토가 완료되기 전 release 빌드는 차단한다. 시험용 debug APK 생성과 정식 배포를 혼동하지 않는다. 업로드/push/merge는 별도 승인 범위다.
