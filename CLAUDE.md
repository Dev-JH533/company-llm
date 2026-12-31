# company-llm

사내 규정을 등록하고 질문하면, 관련 조항을 찾아 로컬 LLM(Ollama)이 답하는 시스템. 문서와 질문을 외부로 보내지 않는다.

- 전체 계획, 진행 상태, 결정 이유, 알려진 답변 오류: `docs/plan.md`. 작업 전에 읽는다.
- 준비, 실행 방법, API, 파일 등록 시 주의할 점: `README.md`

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
compose.yaml  PostgreSQL + pgvector (포트 5433)
```

`frontend/`(Nuxt 4)는 3단계에서 만든다.

## 명령

| 목적 | 명령 |
|---|---|
| DB 실행 | `docker compose up -d --wait` |
| 백엔드 실행 | `cd backend && ./gradlew bootRun` |
| 테스트와 포맷 검사 | `cd backend && ./gradlew check` |
| Java 포맷 맞추기 | `cd backend && ./gradlew format` (`check`와 따로 실행한다) |
| 추출 결과 확인(저장 안 함) | `node eval/register.mjs --preview <파일>` |
| 검색 평가 | `node eval/run.mjs` |
| 답변 평가(28문항, 몇 분 걸림) | `node eval/run.mjs --answer` |

평가는 백엔드가 켜져 있고 `sample-docs/`의 규정 3개가 등록되어 있어야 한다.

## 작업 규칙

1. **`private-docs/`의 파일은 읽거나 출력하지 않는다.** 실제 회사 규정을 두는 폴더다. 확인이 필요하면 사용자에게 실행을 요청한다. `.env`도 읽지 않는다.
2. 테스트와 예제에는 가상 규정만 쓴다. 실제 규정 내용을 코드, 테스트, 문서에 옮기지 않는다.
3. **검색 방식을 바꾸면 검색 평가를, 답변 지시문이나 모델을 바꾸면 답변 평가를 다시 한다.** 자동 채점은 단어만 비교하므로 답변을 직접 읽고 틀린 것을 보고한다.
4. 개발 PC는 RAM이 16GB이고 모델을 켜면 거의 다 쓴다. 답변 평가와 빌드를 동시에 돌리지 않는다.
5. 로그인과 권한이 생기기 전에는 백엔드와 DB를 `127.0.0.1` 밖으로 열지 않는다.
6. 출처는 모델이 쓴 문장이 아니라 `sources` 이벤트의 조항 정보로 표시한다.
7. 적용된 Flyway 파일(`V1__init.sql`)은 고치지 않고 새 버전 파일을 추가한다.
8. 기능, 설정, 실행 방법을 바꾸면 `README.md`를, 단계 진행이나 결정이 바뀌면 `docs/plan.md`를 같이 고친다.
9. 커밋과 push는 사용자가 요청할 때만 한다.

## 코드 관례

`../notion-cli/docs/`의 `backend-conventions.md`, `frontend-conventions.md`를 바탕으로 한다. 자주 쓰는 규칙은 다음과 같다.

- 컨트롤러는 `app` 서비스를 부르고 결과를 돌려준다. `@Service`는 `app`에만 쓰고 다른 패키지의 빈은 `@Component`를 쓴다.
- 예외는 원인이 생긴 패키지에 `<원인>Exception`(unchecked)으로 두고, HTTP 상태는 `ApiExceptionHandler`에서만 정한다. 메시지는 사용자에게 보여 줄 한국어 문장이다.
- 생성자 주입만 쓴다. 구현이 하나뿐인 인터페이스와 `util`, `common` 패키지는 만들지 않는다. DTO는 record로 쓴다.
- `JdbcClient` 결과는 `list()`나 `single()`로 읽는다. `stream()`을 닫지 않아 DB 연결이 고갈된 적이 있다.
- 임베딩과 모델 호출은 DB 트랜잭션 밖에서 한다.
- 프론트엔드는 상태를 `app/composables/`, 순수 함수와 백엔드 호출을 `app/utils/`에 두고 Vitest로 테스트한다. 색과 모서리 값은 `main.css` 변수로만 정한다.
- 주석과 사용자 메시지는 한국어로 쓴다. 테스트 메서드 이름은 영어 문장으로 쓴다.
