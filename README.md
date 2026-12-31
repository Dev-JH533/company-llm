# company-llm

사내 규정을 등록하고 질문하면, 관련 조항을 찾아 로컬 LLM이 답하는 시스템이다. 문서와 질문을 외부로 보내지 않는다.
현재 규정 등록(PDF, DOCX, TXT, MD), 검색, 답변 API와 채팅 화면까지 구현했다. 전체 계획은 `docs/plan.md`에 있다.

## 준비

- Java 21, Node.js(22.22.3 이상인 22 버전, 24.15 이상인 24 버전, 26 이상), Docker Desktop
- Ollama와 모델: `ollama pull qwen3:4b-instruct`, `ollama pull bge-m3`

`qwen3:4b` 기본 태그는 추론 과정을 영어로 출력하므로 `qwen3:4b-instruct`를 쓴다.

## 실행

저장소 루트에서 실행한다.

```bash
docker compose up -d --wait
cd backend && ./gradlew bootRun     # http://127.0.0.1:8081
```

다른 터미널에서 채팅 화면을 실행한다.

```bash
cd frontend
npm install        # 처음 한 번
npm run dev        # http://127.0.0.1:3000
```

다른 터미널에서 가상 규정을 등록하고 평가한다.

```bash
node eval/register.mjs 취업규칙 2026-01-01 sample-docs/취업규칙.md
node eval/register.mjs 개인경비규정 2025-07-01 sample-docs/개인경비규정.pdf
node eval/register.mjs 출장여비규정 2026-03-01 sample-docs/출장여비규정.docx
node eval/run.mjs              # 검색만 평가
node eval/run.mjs --answer     # 답변까지 평가
```

## API

| 요청 | 하는 일 |
|---|---|
| `POST /api/documents/preview` | 저장하지 않고 조항이 어떻게 나뉘는지 확인. multipart `file` |
| `POST /api/documents/file` | 파일로 규정 등록. multipart `title`, `effectiveDate`, `file`. 제목이 같으면 개정본으로 추가한다 |
| `POST /api/documents` | 텍스트로 규정 등록. JSON `title`, `effectiveDate`, `text` |
| `GET /api/documents` | 등록된 문서와 버전 목록 |
| `POST /api/search` | 모델 없이 검색 결과만 확인. `question` |
| `POST /api/chat` | 답변 스트리밍(SSE). `token` 이벤트 뒤에 `sources`를 보내고, 실패하면 `error`를 보낸다 |

문서마다 시행일이 지난 버전 중 가장 최근 것만 검색한다.

## 설정

서버로 옮길 때는 `.env.example`에 있는 환경 변수만 바꾼다. 임베딩 모델을 바꾸면 모든 문서를 다시 등록해야 한다.

화면은 `/api` 요청을 Nuxt 서버를 거쳐 백엔드로 보낸다. 백엔드 주소가 다르면 프론트엔드를 실행할 때 환경 변수 `NUXT_BACKEND_URL`을 지정한다. 기본값은 `http://127.0.0.1:8081`이다.

## 파일 등록 시 주의할 점

등록하기 전에 `node eval/register.mjs --preview <파일>`로 추출 결과를 확인한다.

- 표가 있는 규정은 DOCX가 낫다. DOCX는 행마다 열 제목을 붙이지만 PDF는 열 제목과 값이 떨어질 수 있다.
- DOCX의 자동 번호는 추출되지 않는다. 발견하면 경고를 보여 준다. 이때는 PDF로 저장해 올린다.
- 스캔한 PDF는 글자를 인식(OCR)한 뒤 올린다. HWP와 DOC는 PDF로 변환한다.
- 각 조가 `제1조(목적)` 형식으로 줄 처음에 와야 한다.

## 아직 없는 기능

- 로그인과 권한이 없다. 그래서 백엔드, DB, 화면의 개발 서버는 이 PC에서만 접속할 수 있게 `127.0.0.1`로 연다. 빌드한 화면은 `cd frontend && npm start`로 실행한다. `node .output/server/index.mjs`를 직접 실행하면 모든 주소로 열리므로 쓰지 않는다.
- 문서 관리 화면이 없다. 규정은 API나 `eval/register.mjs`로 등록한다.
- 채팅 화면은 이전 대화를 기억하지 않는다. 질문마다 따로 답하고, 새로 고침하면 목록이 사라진다.

실제 회사 규정은 `private-docs/`에 둔다. 이 폴더는 Git에서 제외된다.

Claude Code는 저장소 루트에서 시작한다. `backend/` 같은 하위 폴더에서 시작하면 `private-docs/`와 `.env` 접근을 막는 설정과 hook이 적용되지 않는다. hook이 실패했을 때도 명령을 막으려면 Claude Code 2.1.295 이상이 필요하다.
