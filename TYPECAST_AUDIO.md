# Typecast 소예 음성

공식 문서: https://typecast.ai/docs/llms.txt

`typecast.config.json`의 영속 attribution은 `source=api-page`, `generated_by=codex`입니다. 공식 JavaScript SDK의 `source`, `generatedBy` 설정으로 API 요청에도 전달합니다. API에서 한국어 이름으로 조회해 소예의 ID `tc_6837dec48fc46637a9272b88`을 확인했습니다. 다른 캐릭터를 대신 사용하지 않습니다.

## 현재 상태

2026-10-07: 보이스 목록 조회는 성공했습니다. 음성 생성은 HTTP 403으로 거부됐으며 응답 사유는 “Unusual account activity has been detected”입니다. 이 응답만으로 실제 계정 활동 원인을 확정할 수 없습니다. 생성된 MP3는 없고 `assets/audio/manifest.json`에 미완료 상태를 명시했습니다. 계정 제한 해결 없이 재시도하지 않습니다.

Typecast API 콘솔 https://studio.typecast.ai/developers/api 에서 계정 상태를 확인하거나 Typecast 고객지원에 문의하세요. 유료 플랜 가입·결제·다른 계정을 통한 우회는 자동으로 진행하지 않습니다.

## 계정 제한 해결 후 생성

Node.js 22 이상에서 다음을 실행합니다.

```sh
npm ci
npm run audio:generate
npm test
```

키는 `.env`에 `TYPECAST_API_KEY=발급받은키`로 설정합니다. `.env`와 `node_modules/`는 Git에서 제외됩니다. 키를 브라우저 코드·HTML·manifest에 넣지 않습니다. 채팅에 공유한 키는 재발급 후 `.env`에서 교체하는 것을 권장합니다.

생성 스크립트는 소예를 정확히 조회하고 `ssfm-v30`, 한국어 `kor`, MP3, 속도 0.9로 단어별 발음을 생성합니다. 정상 완료된 파일은 해시로 캐시하고 매 단어 후 manifest를 저장하므로 재실행 시 중복 생성·과금을 줄입니다. 완료 후 `design.html`에 MP3를 base64로 내장합니다. HTML 실행 중 Typecast API를 호출하지 않고 오프라인 파일을 재생합니다.

401·402·403·404·422는 즉시 중단하고 429·서버 오류는 제한적으로 재시도합니다. 생성에는 API 크레딧이 사용될 수 있습니다. 재생 중 다시 누르면 정지하며 카드 변경·닫기·백그라운드 진입 시 음성을 중단합니다. 재생 실패 시 재시도 안내를 표시합니다.

`npm run assets:embed`는 이미 다운로드된 사진·음성만 다시 HTML에 넣고 API를 호출하지 않습니다.
