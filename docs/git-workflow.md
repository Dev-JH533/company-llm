# Git 작업 규칙

커밋, push, PR을 만들기 전에 읽는다. 저장소는 공개되어 있으므로 push한 내용은 누구나 볼 수 있다.

## 작업 순서

1. `main`에서 브랜치를 만든다.
2. 작업하고 검사를 통과시킨 뒤 커밋한다.
3. push하고 PR을 만든다.
4. PR을 리뷰하고 찾은 문제를 처리한다.
5. squash merge한다. 브랜치의 커밋이 `main`에 커밋 하나로 합쳐진다.
6. 합친 브랜치를 지우고 로컬 `main`을 갱신한다.

Claude는 커밋, push, PR 생성, 리뷰, 병합을 사용자가 요청한 것만 한다. 커밋 요청을 받았다고 push하지 않고, PR 생성 요청을 받았다고 병합하지 않는다.

## 브랜치

- `main`에 바로 커밋하거나 push하지 않는다.
- 이름은 `<type>/<작업>`이다. 작업은 영어 소문자와 하이픈으로 쓴다. 예: `feat/chat-page`, `fix/pdf-table-header`
- 브랜치 하나에는 한 가지 목적만 담는다.
- `main`에는 강제 push하지 않는다.

## 커밋 메시지

```
<type>(<scope>): <제목>

<본문>
```

- `type`과 `scope`는 영어 소문자로, 제목과 본문은 한국어로 쓴다. scope가 분명하지 않으면 생략한다.
- 제목은 50자 안팎으로 바뀐 동작을 쓰고 마침표를 찍지 않는다. 예: `feat(frontend): 답변 스트리밍 화면 추가`
- 본문에는 바꾼 이유와 달라지는 점을 쓴다. 제목으로 충분하면 생략한다.
- Claude가 작성한 커밋은 마지막 줄에 `Co-Authored-By`를 넣는다.

| type | 쓰는 경우 |
|---|---|
| `feat` | 기능 추가나 변경 |
| `fix` | 버그 수정 |
| `refactor` | 동작이 바뀌지 않는 구조 변경 |
| `test` | 테스트만 추가하거나 수정 |
| `docs` | 문서만 변경 |
| `build` | 빌드 설정, 의존성 변경 |
| `chore` | 그 밖의 설정과 정리 |

| scope | 대상 |
|---|---|
| `api` | `backend`의 `api`, `app` |
| `extract` | `backend`의 `extract`, `ingest` |
| `retrieval` | `backend`의 `retrieval`, 검색 설정 |
| `document` | `backend`의 `document`, DB 마이그레이션 |
| `frontend` | `frontend/` |
| `eval` | `eval/`, `sample-docs/` |
| `harness` | `CLAUDE.md`, `.claude/`, `ArchitectureTest` |

## 커밋 전 확인

- 백엔드를 바꿨으면 `cd backend && ./gradlew check`를 통과시킨다.
- 프론트엔드를 바꿨으면 `cd frontend && npm run check`를 통과시키고, 화면이 달라졌으면 넓은 화면과 좁은 화면을 캡처해 확인한다.
- 차단 hook을 바꿨으면 `node --test .claude/hooks/guard-private.test.js`를 통과시킨다.
- 검색 방식, 답변 지시문, 모델을 바꿨으면 `CLAUDE.md` 작업 규칙에 따라 평가하고 결과를 커밋 본문에 적는다.
- `git add .` 대신 파일을 지정하고 `git diff --cached`로 올릴 내용을 확인한다.

## push 전 확인

- 실제 회사 규정의 내용, 회사 이름, 비밀값이 파일과 커밋 메시지에 없는지 확인한다.
- `sample-docs/`에 추가한 문서는 가상 규정인지 본문과 문서 속성을 확인한다.
- 비밀값을 push했으면 기록에서 지우는 것만으로는 부족하다. 바로 폐기하고 새로 발급한다.

## PR 리뷰

병합하기 전에 Claude Code에서 `/code-review <강도> <PR 번호>`를 실행한다. 예: `/code-review medium 1`

| 변경 내용 | 강도 |
|---|---|
| 문서만 변경 | 생략할 수 있다. 사용자가 변경 내용을 직접 확인한다 |
| 일반적인 코드와 설정 | `medium` |
| 로그인, 권한, 파일 업로드, DB 마이그레이션, 민감 파일 차단 | `high` |

- PR을 작성한 세션이 아닌 새 세션에서 실행한다. 작성할 때의 판단에 영향받지 않게 하기 위해서다.
- 찾은 문제는 실제 코드에서 확인한 뒤 고친다.
- 고친 뒤에는 커밋 전 확인을 다시 하고 같은 브랜치에 push한다. 코드가 크게 바뀌었으면 다시 리뷰한다.
- 리뷰 결과는 세션에서 먼저 확인한다. 수정한 내용을 push한 뒤 PR에 요약 댓글 하나를 남긴다. 고칠 문제가 없으면 리뷰가 끝난 뒤 바로 남긴다.
- 요약 댓글에는 리뷰한 커밋과 강도, 고친 문제와 수정 커밋, 고치지 않은 문제와 이유, 확인한 것과 확인하지 못한 것을 적는다. 댓글도 공개되므로 개인정보, 비밀값, 실제 규정 내용은 적지 않는다.
- 코드 줄마다 댓글을 다는 `--comment`는 사용자가 요청할 때만 쓴다.
- 리뷰는 테스트와 평가를 대신하지 않는다.

## 계정

이 저장소에서는 커밋, push, PR, 리뷰 댓글에 모두 `Dev-JH533`을 쓴다.

커밋 작성자와 push 로그인은 이 저장소의 `.git/config`에 설정되어 있다. 이 설정은 복제되지 않으므로 저장소를 새로 받으면 다시 설정한다.

`gh`는 이 설정을 따르지 않고 PC의 기본 계정을 쓴다. 기본 계정은 바꾸지 않고, Git Bash에서 명령마다 계정을 지정한다.

```bash
GH_TOKEN=$(gh auth token --user Dev-JH533) gh pr create --base main
GH_TOKEN=$(gh auth token --user Dev-JH533) gh pr comment <PR 번호> --body-file <파일>
GH_TOKEN=$(gh auth token --user Dev-JH533) gh pr merge --squash --delete-branch
```
