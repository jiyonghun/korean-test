# Sign Korean

한국 방문 전·중 외국인이 간판으로 한국어를 익히는 모바일 앱 프로젝트입니다. 한글을 대략 읽을 수 있는 학습자를 대상으로 합니다.

- [PRD · SRS](PRD_SRS.md): 제품 요구사항과 화면설계 명세.
- [인터랙티브 디자인](design.html): 브라우저에서 직접 여는 단일 HTML 프로토타입.
- [모바일 경량 디자인](design-mobile.html): 사진을 필요할 때 읽는 버전. `assets/photos` 폴더를 함께 유지합니다.
- [디자인 사용 안내](DESIGN_README.md): 실행 방법, 지원 흐름, 검증 범위.
- [Git Flow 규칙](GIT_FLOW.md): 브랜치·커밋·병합 규칙.

현재 개발 결과는 `develop` 브랜치에 있습니다. 출시 전에는 `main`에 요구사항·프로토타입 파일이 없을 수 있습니다.

검증은 `koreanTest` 폴더에서 `node design-check.cjs`로 실행합니다.
로컬 미리보기는 `npm run preview` 후 `http://127.0.0.1:8765/`를 엽니다. 비밀 파일은 제공하지 않습니다.
