# Sign Korean

한국 방문 전·중 외국인이 간판으로 한국어를 익히는 모바일 앱 프로젝트입니다. 한글을 대략 읽을 수 있는 학습자를 대상으로 합니다.

첫 배포는 전체 무료 정책입니다. 실제 사진 180문제의 학습·발음·복습과 Situation Quiz 26문항을 구매 없이 이용합니다. 구매·가격·잠금·복원 UI와 구매 시뮬레이션은 제거했습니다. 향후 유료화는 별도 결정·구현하며 현재는 결제 기능을 제공하지 않습니다.

- [PRD · SRS](PRD_SRS.md): 제품 요구사항과 화면설계 명세.
- [인터랙티브 디자인](design.html): 브라우저에서 직접 여는 단일 HTML 프로토타입.
- [모바일 경량 디자인](design-mobile.html): 사진을 필요할 때 읽는 버전. `assets/photos` 폴더를 함께 유지합니다.
- [디자인 사용 안내](DESIGN_README.md): 실행 방법, 지원 흐름, 검증 범위.
- [Git Flow 규칙](GIT_FLOW.md): 브랜치·커밋·병합 규칙.

현재 최신 변경은 `feature/situation-quiz` 브랜치에 있으며 `develop` 병합은 별도 승인 후 진행합니다. 출시 전에는 `main`에 요구사항·프로토타입 파일이 없을 수 있습니다.

검증은 `koreanTest` 폴더에서 `npm test`로 실행합니다.
로컬 미리보기는 `npm run preview` 후 `http://127.0.0.1:8765/`를 엽니다. 비밀 파일은 제공하지 않습니다.

Situation Quiz는 홈에서 독립적으로 시작하는 무료 상황 이해 퀴즈입니다. 실제 사진 기반 26문항 전체에서 5·10문제를 무작위로 선택하며, 카테고리는 선택하지 않습니다. 선택지도 무작위로 배치하고 답변 즉시 영어 해설을 보여줍니다. 결과·오답 검토·다시 풀기·중단 후 이어하기를 지원하며 카드 학습 진도와 독립적으로 동작합니다.

퀴즈 원본은 `assets/quiz/situation-quiz.json`, 순수 출제·채점 로직은 `situation-quiz-core.mjs`, 화면·스타일은 `situation-quiz-ui.js`와 `situation-quiz.css`에서 관리합니다. 변경 후 `npm run quiz:embed`로 두 HTML을 갱신합니다. 현재 작업 브랜치에서는 퀴즈를 제공하며, develop 반영은 별도 병합 승인 후 진행합니다.
