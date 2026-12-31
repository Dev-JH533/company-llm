---
paths:
  - "frontend/**/*.{vue,ts,css}"
---

# 프론트엔드 작성 규칙

## 새 코드의 위치

| 만들려는 것 | 위치 |
|---|---|
| 화면(채팅, 문서 관리) | `app/pages/` |
| 여러 화면이 함께 쓰는 틀 | `app/layouts/` |
| 화면 한 영역의 마크업과 배치 | `app/components/` |
| 화면 상태와 그 상태를 바꾸는 함수 | `app/composables/use<이름>.ts` |
| 백엔드 호출, SSE 해석, 계산 같은 순수 함수 | `app/utils/` |
| 백엔드 요청·응답 타입 | `app/types/` |
| 색, 간격, 글자 크기, 모서리 값과 공통 클래스 | `app/assets/css/main.css` |
| 브라우저 요청을 백엔드로 넘기는 코드 | `server/api/[...path].ts`, `server/utils/proxyToBackend.ts` |

## 컴포넌트

- `<script setup lang="ts">`를 쓴다. 이름은 두 단어 이상의 PascalCase로 짓는다.
- 컴포넌트와 페이지에는 화면 연결만 둔다. 조건 판단, 계산, 요청, 타이머는 composable이나 utils로 옮긴다.
- 부모와는 props, `defineModel`, emit으로 주고받는다.
- Pinia는 쓰지 않는다. 여러 화면이 함께 쓰는 상태가 생기면 먼저 사용자와 방식을 정한다.
- `v-html`을 쓰지 않는다. 모델의 답변과 규정 조문은 텍스트로 출력하고 줄바꿈은 CSS로 처리한다.

## composable

- 파일 하나에 하나를 둔다.
- 테스트에서 바꿔 넣을 함수는 옵션 객체 하나로 받고, 기본값으로 실제 구현을 쓴다.
- 실패는 throw하지 않고 `error` ref에 사용자에게 보여 줄 문장으로 남긴다. 질문처럼 항목마다 실패할 수 있으면 그 항목의 `error`에 남긴다.
- 타이머, 이벤트, 진행 중인 요청은 `onScopeDispose`에서 정리한다.

## 백엔드 호출

- 브라우저 `fetch`를 쓰는 공통 요청 함수 `request()`(`app/utils/request.ts`)를 거친다. `$fetch`와 `useFetch`는 Nuxt 없이 도는 Vitest에서 쓸 수 없으므로 사용하지 않는다.
- 오류 응답은 `ProblemDetail`이다. `detail`을 화면에 보여 주고, 연결되지 않으면 백엔드 실행 여부를 확인하라고 안내한다.
- 백엔드 응답 형식을 바꾸면 `app/types/`도 같이 고친다.

### 답변 스트리밍

- `/api/chat`은 POST로 SSE를 보낸다. `EventSource`는 GET만 지원하므로 `fetch`로 응답 스트림을 읽는다.
- SSE 해석은 순수 함수로 분리한다. 이벤트 하나나 한글 한 글자가 여러 조각으로 나뉘어 도착하는 경우를 테스트한다.
- `token`은 답변에 이어 붙이고, `sources`를 받으면 출처를 표시한다. `error`를 받으면 `detail`을 보여 준다.
- `sources`나 `error` 없이 연결이 끊기면 실패로 처리한다.
- 새 질문을 보내거나 화면을 떠나면 `AbortController`로 이전 요청을 취소한다. 사용자가 취소한 요청은 오류로 표시하지 않는다.
- 출처는 `sources` 이벤트의 조항 정보로만 표시한다. 답변 문장에서 조항 번호를 뽑지 않는다.

## import

- composable, utils, 타입은 명시적으로 import한다.
- `composables/`와 `utils/` 안에서는 `ref`, `computed`도 `vue`에서 가져오고 다른 파일은 상대 경로로 가져온다. Vitest에서는 Nuxt의 자동 import가 동작하지 않는다.

## 스타일

(자동)은 Stylelint가 `npm run lint:css`에서 검사하는 규칙이다. 나머지는 코드를 쓰고 화면을 캡처해 확인한다.

- 색, 간격, 글자 크기, 줄 높이, 모서리 값은 `main.css`의 `:root` 변수로만 정한다. 새 값이 필요하면 변수를 먼저 추가한다. (자동)
- 컴포넌트의 `<style>`은 `scoped`로 쓰고 배치만 둔다.

### 레이아웃과 정렬

- **간격:** `margin`, `padding`, `gap`은 4px 단위 변수(`--space-1`~`--space-8`)만 쓴다. (자동) 형제 요소 사이는 부모의 `gap`으로 띄운다.
- **글자:** 크기와 줄 높이를 한 쌍의 변수(`--text-*`, `--line-*`)로 정한다. 제목과 문단의 브라우저 기본 여백은 `main.css`에서 없앤다.
- **가로 정렬:** 한 줄에 놓이는 아이콘, 글자, 버튼은 flex와 `align-items: center`로 맞춘다. 크기가 다른 글자끼리는 `baseline`으로 맞춘다.
- **높이:** 버튼, 입력창, 선택 상자는 `--control-height`를 함께 쓴다. 아이콘은 정사각형으로 고정하고 `flex-shrink: 0`을 준다.
- **위치 보정 금지:** `top: 1px`, 음수 margin, `translateY(-1px)`로 어긋난 위치를 맞추지 않는다. 원인이 되는 줄 높이나 정렬을 고친다. (자동)
- **화면 틀:** 페이지 폭, 좌우 여백, 머리글은 `app/layouts/default.vue`에서만 정한다.
- **긴 글자와 숫자:** flex나 grid 안의 글자 영역에는 `min-width: 0`을 준다. 한글은 `word-break: keep-all`과 `overflow-wrap: anywhere`로 줄바꿈한다. 표의 숫자와 날짜는 `tabular-nums`로 자릿수 폭을 맞춘다.
- **상태 변화:** 테두리는 처음부터 투명하게 넣고 hover나 오류 상태에서는 색만 바꾼다. 테두리가 새로 생기면서 요소가 밀리지 않게 하기 위해서다.
- 화면을 만들거나 고치면 넓은 화면(1280px)과 좁은 화면(375px)을 캡처해 정렬과 가로 넘침을 확인한다.

## 테스트

- composable과 utils를 Vitest로 테스트한다. 파일은 `frontend/tests/<대상>.test.ts`에 둔다.
- 테스트 이름은 기대하는 동작을 한국어 문장으로 쓴다.
- 테스트와 예시 데이터에는 가상 규정만 쓴다.
