<div align="center">

<img src="docs/screenshots/icon.png" width="120" alt="Korean Word Master 앱 아이콘">

# Korean Word Master

**한국 거리의 간판으로 배우는 여행자용 한국어 단어 앱**

간판 사진 속 단어를 읽고 · 뜻과 발음을 익히고 · 실제 상황 퀴즈로 확인합니다.

![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-English%20%C2%B7%20%E6%97%A5%E6%9C%AC%E8%AA%9E-5B3FE6)
![Price](https://img.shields.io/badge/price-all%20free-D932B8)

</div>

<p align="center">
  <img src="docs/screenshots/home.jpg" width="200" alt="홈">
  <img src="docs/screenshots/study-whole.jpg" width="200" alt="간판 학습">
  <img src="docs/screenshots/quiz-ans.jpg" width="200" alt="상황형 퀴즈">
  <img src="docs/screenshots/speed-expose.jpg" width="200" alt="시간초별 간판 판독">
</p>

---

## 목차

- [소개](#소개)
- [주요 기능](#주요-기능)
- [신규 기능](#신규-기능)
- [콘텐츠 규모](#콘텐츠-규모)
- [기술 스택](#기술-스택)
- [시작하기](#시작하기)
- [프로젝트 구조](#프로젝트-구조)
- [콘텐츠 관리](#콘텐츠-관리)
- [문서](#문서)

## 소개

한국을 여행하는 외국인이 **실제로 마주칠 간판**으로 한국어 단어를 익히는 Android 앱입니다. 한글을 대략 읽을 수 있는 학습자를 대상으로 합니다.

- 사진에서 읽어야 할 글자를 **테두리로 짚어 줘서** 어디를 읽으면 되는지 바로 알 수 있습니다.
- 교통 · 음식 · 쇼핑 · 숙박 · 안전 · 공공장소 등 **상황별 6개 테마**로 구성했습니다.
- 계정, 결제, 서버 전송이 없습니다. 모든 기록은 기기 안에만 저장됩니다.
- 첫 배포는 **전체 무료**입니다. 구매·잠금 UI는 제공하지 않습니다.

## 주요 기능

| 홈 · 테마 선택 | 간판 학습 | 뜻 · 발음 확인 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/categories.jpg" width="220"> | <img src="docs/screenshots/study-whole.jpg" width="220"> | <img src="docs/screenshots/meaning.jpg" width="220"> |
| 사진 카드로 테마를 고르고 난이도·장수를 정해 바로 시작 | 읽을 단어에 테두리, 전체 사진/단어 확대 전환 | 뜻 · 로마자 · 해설과 원어민 음성 |

- **판정 버튼과 스와이프:** 모르겠어요 · 되돌리기 · 알아요를 화면 아래에 고정했고, 스와이프로도 판정합니다.
- **간격 반복 복습:** 다시 볼 간판을 복습 탭에 테마별로 모아 줍니다.
- **확대 보기:** 간판을 전체 화면으로 열어 최대 150%까지 확대합니다.
- **현지화:** 영어와 일본어 UI를 지원합니다. 직역이 아니라 각 언어 사용자의 말투로 다듬었고, 일본어는 어절 단위로 줄이 바뀝니다.

## 신규 기능

| 상황형 퀴즈 | 오답 노트 | 일별·주간 학습 기록 | 시간초별 간판 판독 |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/quiz-ans.jpg" width="180"> | <img src="docs/screenshots/mistake.jpg" width="180"> | <img src="docs/screenshots/records.jpg" width="180"> | <img src="docs/screenshots/speed-result.jpg" width="180"> |

### 1. 상황형 퀴즈 50문항 · 무작위 출제
여행 중 겪을 상황을 주고 간판을 보고 알맞은 행동을 고르게 합니다. 50문항 중 5개 또는 10개를 무작위로 뽑고 보기 순서도 섞습니다. 정답은 초록, 내 답은 빨강으로 표시하고 해설과 발음을 바로 보여 줍니다. 결과 화면에서 틀린 문제를 다시 볼 수 있고, 중간에 나가도 이어서 풉니다.

### 2. 오답 노트
학습에서 "모르겠어요"를 누른 간판과 퀴즈에서 틀린 문제가 자동으로 쌓입니다. 퀴즈 오답은 내 답 · 정답 · 해설을 함께 남기고, `Review this sign`으로 바로 복습합니다. 다시 맞히면 ✓ Reviewed로 바뀝니다.

### 3. 일별·주간 학습 기록
날짜를 넘기며 그날 학습한 간판 수와 퀴즈 답변 수를 확인하고, 최근 7일 학습량을 막대 그래프로 봅니다. 오늘 이후 날짜로는 넘어가지 않습니다.

### 4. 시간초별 간판 판독
간판 사진을 **1 · 3 · 5초** 동안만 보여 주고, 사라진 뒤 방금 본 단어를 4지선다로 고릅니다. 5장 또는 10장 단위로 정답 수와 평균 반응 시간을 보여 주며, 순위나 연속 기록 없이 읽기에만 집중합니다.

## 콘텐츠 규모

| 항목 | 수량 |
| --- | --- |
| 간판 단어 (AI 생성 한국 거리 장면) | 180개 · 6개 테마 · 3단계 난이도 |
| 상황형 퀴즈 | 50문항 |
| 원어민 발음 음성 (Typecast · Soye) | 180개 |
| UI 언어 | English · 日本語 |

> 사진은 유명 지역의 분위기를 참고해 AI로 만든 **가상 장면**입니다. 실제 업소, 영업시간, 평점을 나타내지 않습니다.

<p align="center">
  <img src="docs/screenshots/home.jpg" width="200" alt="English">
  <img src="docs/screenshots/home-ja.jpg" width="200" alt="日本語">
</p>

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| Android 앱 | Kotlin · Jetpack Compose (Material 3) · Hilt · Coil 3 · kotlinx.serialization |
| 빌드 | Gradle 8.13 wrapper · Version Catalog · dependency lock · JDK 21 · compileSdk 36 / minSdk 29 |
| 웹 프로토타입 | 단일 HTML (`design.html`, `design-mobile.html`) · Vanilla JS · Node.js 테스트 |
| 콘텐츠 파이프라인 | `content/locales/*.json` → Python 스크립트로 `strings.xml` · `catalog.json` 생성 |

## 시작하기

### Android 앱

준비물: JDK 21, Android SDK 36, Python 3, Node.js

1. Android Studio에서 `android` 폴더를 엽니다.
2. `local.properties`의 `sdk.dir` 또는 `ANDROID_HOME`으로 SDK 위치를 설정합니다. (이 파일과 서명키는 커밋하지 않습니다.)
3. 기기를 연결하고 **Run** 하면 됩니다.

명령줄로 검증하려면:

```sh
cd android
./gradlew :core:test :adapters:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest   # 연결된 기기가 있을 때
```

저장소 루트에서 `./android/verify.sh --connected`로 웹 회귀 · 콘텐츠 · 구조 검사까지 한 번에 실행할 수 있습니다. APK는 `android/app/build/outputs/apk/debug/`에 생성됩니다.

### 웹 프로토타입

```sh
npm install
npm test              # 디자인·가독성·퀴즈·다국어 회귀 검사
npm run preview       # http://127.0.0.1:8765/
```

## 프로젝트 구조

```text
koreanTest/
├─ android/                 # Kotlin 네이티브 앱
│  ├─ core/                 # 학습·퀴즈·판독 규칙 (순수 Kotlin)
│  ├─ adapters/             # 저장소, 상태 JSON, 웹 기록 이전
│  └─ app/                  # Compose 화면, ViewModel, 테마
├─ content/locales/         # en · ja · ko UI/콘텐츠 원본
├─ assets/
│  ├─ photos/               # 간판 사진과 출처
│  ├─ audio/                # 발음 MP3
│  ├─ quiz/                 # 상황형 퀴즈 원본
│  └─ branding/             # 앱 아이콘
├─ tools/                   # Android 콘텐츠 생성·검사 스크립트
├─ design.html              # 인터랙티브 웹 프로토타입
└─ design-mobile.html       # 모바일 경량 프로토타입
```

## 콘텐츠 관리

- **UI 문구:** `content/locales/{en,ja,ko}.json`을 고치면 Android 빌드 때 `strings.xml`과 `catalog.json`이 자동 생성됩니다. 생성된 파일은 직접 수정하지 않습니다.
- **퀴즈:** 원본은 `assets/quiz/situation-quiz.json`, 출제·채점 로직은 `situation-quiz-core.mjs`(웹)와 `android/core`(앱)에 있습니다.
- **웹 프로토타입 갱신:** 퀴즈는 `npm run quiz:embed`, 번역은 `npm run language:embed`, 전체 자산은 `npm run assets:embed`로 HTML에 다시 넣습니다.
- **기록 이전:** 웹 설정의 Export로 저장한 JSON을 Android 설정의 Import web progress로 불러옵니다. 승인 전에는 기존 기록을 바꾸지 않고, 가져온 뒤에도 이전 상태로 되돌릴 수 있습니다.
- 번역·음성 생성 API는 앱 실행 중에 호출하지 않습니다.

## 문서

| 문서 | 내용 |
| --- | --- |
| [PRD · SRS](PRD_SRS.md) | 제품 요구사항과 화면 설계 명세 |
| [Android 안내](android/README.md) | 빌드 · 검증 · 배포 게이트 |
| [Android 진행 현황](ANDROID_PROGRESS.md) | 구현 범위와 남은 검수 |
| [디자인 사용 안내](DESIGN_README.md) | 웹 프로토타입 실행과 지원 흐름 |
| [거리 장면 업데이트](STREET_SCENE_UPDATE.md) | AI 생성 이미지 교체와 검수 내역 |
| [Typecast 음성](TYPECAST_AUDIO.md) | 발음 음성 생성 방식 |
| [Git Flow 규칙](GIT_FLOW.md) | 브랜치 · 커밋 · 병합 규칙 |

---

<div align="center">

**Korean Word Master** · 2026 생성형 AI 바이브코딩 프로젝트 · 지용훈

</div>
