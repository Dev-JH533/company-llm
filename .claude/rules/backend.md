---
paths:
  - "backend/**/*.java"
  - "backend/**/*.sql"
  - "backend/**/*.kts"
  - "backend/**/*.properties"
---

# 백엔드 작성 규칙

(자동)은 `ArchitectureTest`가 `./gradlew check`에서 검사하는 규칙이다. 나머지는 코드를 쓰고 리뷰할 때 확인한다.

## 새 코드의 위치

| 만들려는 것 | 위치 | 예 |
|---|---|---|
| HTTP 엔드포인트, 요청 DTO | `api` | `DocumentController` |
| 예외를 HTTP 응답으로 바꾸는 규칙 | `api.ApiExceptionHandler` | |
| 여러 모듈을 잇는 흐름, 트랜잭션 | `app`의 `<기능>Service` | `DocumentService` |
| 파일에서 텍스트 추출 | `extract` | `PdfTextExtractor` |
| 조 단위 분할 | `ingest` | `ArticleParser` |
| 임베딩, 검색 | `retrieval` | `ChunkSearcher` |
| 문서와 버전 저장 | `document` | `DocumentRepository` |

## 계층

- **컨트롤러**는 입력 형식 검사, `app` 서비스 호출, 응답 변환만 한다. 업무 판단, DB 접근, 트랜잭션을 넣지 않는다.
- 입력 형식은 Bean Validation(`@Valid`, `@NotBlank`)으로 검사한다. DB 조회나 업무 상태가 필요한 검사는 서비스에서 한다.
- `api`는 다른 패키지의 `@Component` 빈과 JDBC, 트랜잭션 클래스를 참조하지 않는다. `RetrievedChunk` 같은 결과 record와 예외 클래스는 참조할 수 있다. (자동)
- `extract`, `ingest`, `retrieval`, `document`는 서로를 참조하지 않는다. `app`이 이 모듈들을 연결한다. (자동)
- `@Service`는 `app`에만 쓴다. 다른 패키지의 빈은 `@Component`를 쓴다. (자동)

## 트랜잭션

- `app` 서비스에서만 시작한다. 컨트롤러와 Repository에는 두지 않는다. (자동)
- DB 작업만 하는 쓰기 메서드에는 `@Transactional`을 쓴다.
- 임베딩, 모델 호출, 파일 추출이 섞인 메서드에는 `@Transactional`을 붙이지 않는다. 그 작업을 먼저 끝내고 `TransactionTemplate`으로 저장 부분만 묶는다. 느린 작업을 하는 동안 DB 연결을 잡지 않기 위해서다. 예: `DocumentService.register()`
- `@Transactional`은 다른 빈이 호출하는 public 메서드에 붙인다. 같은 클래스 안에서 직접 호출하면 적용되지 않는다.
- SQL 하나만 실행하는 조회에는 붙이지 않는다.
- 트랜잭션 안에서 예외를 잡아 숨기지 않는다. 예외가 밖으로 나가지 않으면 앞에서 저장한 내용이 롤백되지 않는다.

## 예외

- 예외는 원인이 생긴 패키지에 `<원인>Exception`으로 두고 `RuntimeException`을 상속한다. (unchecked 여부는 자동)
- HTTP 상태는 `ApiExceptionHandler`에서만 정한다. `ResponseStatusException`과 컨트롤러 안의 `@ExceptionHandler`는 쓰지 않는다. (자동)
- 응답은 `ProblemDetail`이다. 메시지는 사용자에게 보여 줄 한국어 문장으로 쓰고, 내부 클래스 이름이나 스택 정보를 넣지 않는다.
- 새 예외를 만들면 `ApiExceptionHandler`에 처리 메서드를 추가하고 컨트롤러 테스트에서 상태와 `detail`을 검사한다.
- SSE는 응답이 시작된 뒤 상태를 바꿀 수 없으므로 스트리밍 도중의 실패는 `error` 이벤트로 보낸다.

## 주입, 추상화, 이름

- 생성자 주입만 쓴다. (필드 주입 금지는 자동)
- 설정값은 `@ConfigurationProperties` record로 받는다. 예: `RagProperties`
- 구현이 하나뿐인 인터페이스와 `util`, `common` 패키지는 만들지 않는다. (`Impl` 접미사 금지는 자동)
- DTO와 결과 묶음은 record로 쓴다. 요청 DTO는 컨트롤러 안에 둔다.

## DB

- `JdbcClient` 결과는 `list()`나 `single()`로 읽는다. 없을 수 있는 한 건은 `optional()`을 쓴다. `stream()`을 닫지 않아 DB 연결이 고갈된 적이 있다.
- SQL에 넣는 값은 문자열로 이어 붙이지 않고 `param()`으로 넘긴다.
- 적용된 Flyway 파일은 고치지 않고 새 버전 파일을 추가한다.

## 테스트

- 컨트롤러는 `@WebMvcTest`와 `@MockitoBean` 서비스로 테스트한다. 예: `DocumentControllerTest`
- 추출, 분할, 결과 병합 같은 순수 로직은 Spring 없이 테스트한다. 예: `ArticleParserTest`
- 메서드 이름은 기대하는 동작을 영어 문장으로 쓴다. 예: `missingFileIs400`

## 아직 맞추지 못한 부분

새 코드는 아래를 따라 하지 않는다. 고치면 이 목록에서 지운다.

- `ChatController.ask()`가 답변 문장을 모아 출처를 표시할지 판단한다. 3단계에서 채팅 API를 다룰 때 `ChatService`로 옮긴다.
