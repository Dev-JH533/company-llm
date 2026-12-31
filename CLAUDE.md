# company-llm

사내 규정을 등록하고 질문하면, 관련 조항을 찾아 로컬 LLM(Ollama)이 답하는 시스템. 문서와 질문을 외부로 보내지 않는다.

이 파일과 아래 문서가 이 프로젝트의 기준이다. 다른 프로젝트의 문서나 코드는 사용자가 요청할 때만 참고한다.

| 문서 | 내용 | 읽는 시점 |
|---|---|---|
| `docs/plan.md` | 전체 계획, 진행 상태, 결정 이유, 알려진 답변 오류 | 작업 전 |
| `README.md` | 준비, 실행 방법, API, 파일 등록 시 주의할 점 | 실행하거나 API를 쓸 때 |
| `docs/git-workflow.md` | 브랜치, 커밋 메시지, PR, 리뷰, 계정 | 커밋, push, PR, 리뷰, 병합 전 |
| `.claude/rules/backend.md` | 계층, 트랜잭션, 예외, DB, 테스트 | 백엔드 파일을 다룰 때 자동 로드 |
| `.claude/rules/frontend.md` | 컴포넌트, 백엔드 호출, 스트리밍, 스타일, 테스트 | 프론트엔드 파일을 다룰 때 자동 로드 |

규칙 파일은 Read, Write, Edit로 해당 영역의 파일을 다룰 때 로드된다. 셸 명령으로 파일을 고치거나 구현 계획을 세울 때는 로드되지 않을 수 있으므로 먼저 읽는다.

## 구조

```
backend/      Spring Boot 4, Java 21, Spring AI (포트 8081)
  api/        컨트롤러, 예외를 HTTP 응답으로 바꾸는 ApiExceptionHandler
  app/        흐름을 잇는 서비스. 답변 지시문은 ChatService에 있다
  extract/    PDF, DOCX에서 텍스트 추출
  ingest/     규정을 조 단위로 분할
  retrieval/  임베딩, 벡터·키워드 검색
  document/   문서와 버전 저장
eval/         규정 등록 스크립트, 평가 질문, 평가 스크립트
sample-docs/  테스트용 가상 규정. TextExtractorTest가 여기의 PDF와 DOCX를 읽는다
frontend/     Nuxt 4, TypeScript (포트 3000). 채팅 화면
compose.yaml  PostgreSQL + pgvector (포트 5433)
.claude/      영역별 작성 규칙(rules), 민감 파일 차단 설정과 hook
```

## 명령

| 목적 | 명령 |
|---|---|
| DB 실행 | `docker compose up -d --wait` |
| 백엔드 실행 | `cd backend && ./gradlew bootRun` |
| 테스트와 포맷 검사 | `cd backend && ./gradlew check` |
| Java 포맷 맞추기 | `cd backend && ./gradlew format` (`check`와 따로 실행한다) |
| 프론트엔드 실행 | `cd frontend && npm run dev` |
| 프론트엔드 스타일, 타입, 테스트 검사 | `cd frontend && npm run check` |
| 차단 hook 테스트 | `node --test .claude/hooks/guard-private.test.js` |
| 추출 결과 확인(저장 안 함) | `node eval/register.mjs --preview <파일>` |
| 검색 평가 | `node eval/run.mjs` |
| 답변 평가(28문항, 몇 분 걸림) | `node eval/run.mjs --answer` |

평가는 백엔드가 켜져 있고 `sample-docs/`의 규정 3개가 등록되어 있어야 한다.

## 작업 규칙

1. **`private-docs/`의 파일은 읽거나 출력하지 않는다.** 실제 회사 규정을 두는 폴더다. 확인이 필요하면 사용자에게 실행을 요청한다. `.env`도 읽지 않는다. 설정과 hook이 접근을 막지만 와일드카드나 전체 폴더 검색은 놓칠 수 있으므로, 검색할 때도 이 경로를 제외한다. 예: `grep -rn 검색어 . --exclude-dir=private-docs --exclude='.env*'`. 차단 설정은 저장소 루트에서 Claude Code를 시작해야 적용된다.
2. 테스트와 예제에는 가상 규정만 쓴다. 실제 규정 내용을 코드, 테스트, 문서에 옮기지 않는다.
3. **검색 방식을 바꾸면 검색 평가를, 답변 지시문이나 모델을 바꾸면 답변 평가를 다시 한다.** 자동 채점은 단어만 비교하므로 답변을 직접 읽고 틀린 것을 보고한다.
4. 개발 PC는 RAM이 16GB이고 모델을 켜면 거의 다 쓴다. 답변 평가와 빌드를 동시에 돌리지 않는다.
5. 로그인과 권한이 생기기 전에는 백엔드와 DB를 `127.0.0.1` 밖으로 열지 않는다.
6. 출처는 모델이 쓴 문장이 아니라 `sources` 이벤트의 조항 정보로 표시한다.
7. 적용된 Flyway 파일(`V1__init.sql`)은 고치지 않고 새 버전 파일을 추가한다.
8. 기능, 설정, 실행 방법을 바꾸면 `README.md`를, 단계 진행이나 결정이 바뀌면 `docs/plan.md`를 같이 고친다.
9. 커밋, push, PR은 사용자가 요청할 때만 하고, 하기 전에 `docs/git-workflow.md`를 읽는다.
10. 주석과 사용자 메시지는 한국어로 쓴다.
