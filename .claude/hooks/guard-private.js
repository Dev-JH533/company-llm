// PreToolUse hook (Bash, PowerShell): 셸 명령으로 private-docs/나 .env에 접근하는 것을 막는다.
// Read, Edit 도구의 접근은 .claude/settings.json의 permissions.deny가 막는다.
//
// 명령 문자열만 검사한다. 와일드카드, 상위 폴더 전체 검색, 다른 스크립트 파일을 거친 접근은 놓칠 수 있다.

const HEREDOC = String.raw`<<-?\s*(['"])(?<end>\w+)\1`
const TEXT_FILE = String.raw`>>?\s*(?:"[^"$\x60]+\.(?:md|txt)"|'[^']+\.(?:md|txt)'|[^\s"'$\x60;&|<>()]+\.(?:md|txt))`

/** 본문이 글로만 쓰이는 heredoc의 시작 줄. 구분자에 따옴표가 있어야 본문의 $(...)가 실행되지 않는다. */
const TEXT_HEREDOCS = [
  // cat > a.md <<'EOF'
  new RegExp(String.raw`(?:^|&&|;)\s*cat\s*${TEXT_FILE}\s*${HEREDOC}\s*$`),
  // cat <<'EOF' > a.md
  new RegExp(String.raw`(?:^|&&|;)\s*cat\s*${HEREDOC}\s*${TEXT_FILE}\s*$`),
  // git commit -m "$(cat <<'EOF'
  new RegExp(String.raw`\b(?:git commit|gh pr \w+)\s[^;&|]*(?:-m|--message|--body)[ =]"\$\(cat\s*${HEREDOC}\s*$`),
  // git commit -F - <<'EOF'
  new RegExp(String.raw`\bgit commit\s[^;&|]*-F\s*-\s*${HEREDOC}\s*$`),
]

/**
 * 글로만 쓰이는 heredoc의 본문을 뺀다. 문서나 커밋 메시지에 경로 이름을 적는 작업이 막히지 않게 한다.
 * bash나 python에 넘기는 본문은 실행되므로 남겨서 검사한다.
 */
function stripTextHeredocs(command) {
  const lines = command.split(/\r?\n/)
  const kept = []
  for (let i = 0; i < lines.length; i++) {
    kept.push(lines[i])
    // 한 줄에 heredoc이 여러 개면 본문의 순서를 구분하지 않고 모두 검사한다
    if (lines[i].split('<<').length !== 2) continue
    const match = TEXT_HEREDOCS.map(re => re.exec(lines[i])).find(Boolean)
    if (!match) continue
    const end = lines.findIndex((line, j) => j > i && line.replace(/^\t+/, '') === match.groups.end)
    if (end !== -1) i = end
  }
  return kept.join('\n')
}

const ARG_END = String.raw`(?=[\s;&|)]|$)`

/** 검색 대상에서 제외하는 옵션. 접근이 아니므로 검사하기 전에 뺀다. */
const EXCLUSIONS = [
  // grep --exclude-dir=private-docs. --exclude는 폴더를 제외하지 않으므로 .env에만 허용한다
  String.raw`--exclude-dir[= ](['"]?)private-docs/?\1`,
  String.raw`--exclude[= ](['"]?)\.env(?:\.?\*)?\1`,
  // rg -g '!private-docs/**'
  String.raw`(?:-g|--glob)[= ]?(['"]?)!(?:\*\*/|/)?(?:private-docs(?:/(?:\*\*)?)?|\.env(?:\.?\*)?)\1`,
  // git grep foo -- ':!private-docs'
  String.raw`(['"]?):(?:!|\(exclude\))(?:private-docs/?|\.env(?:\.?\*)?)\1`,
  // find . -not -path './private-docs/*'
  String.raw`(?:-not|!)\s+-path\s+(['"])(?:\.|\*)/private-docs/\*\1`,
].map(pattern => new RegExp(String.raw`(?<=\s)${pattern}${ARG_END}`, 'g'))

const RULES = [
  // -Cprivate-docs처럼 옵션에 붙여 쓴 경로도 막는다
  [/private-docs(?![\w-])/i, 'private-docs 폴더'],
  // process.env는 허용하고 -f.env는 막는다. Windows는 파일 이름 끝의 점을 무시하므로 '.env.'도 막는다
  [/(^|[^\w.-]|\s-\w)\.env(?!\.example(?![\w.-]))(?![\w-])/i, '.env 파일'],
]

function check(command) {
  const target = EXCLUSIONS.reduce((text, re) => text.replace(re, ' '), stripTextHeredocs(command))
  const hit = RULES.find(([re]) => re.test(target))
  return hit ? hit[1] : null
}

module.exports = { check }

if (require.main === module) {
  let input = ''
  process.stdin.on('data', c => (input += c)).on('end', () => {
    let what
    try {
      what = check(JSON.parse(input).tool_input.command)
    }
    catch {
      // 검사하지 못한 명령은 실행하지 않는다. 종료 코드 2는 도구 호출을 막는다
      process.stderr.write('guard-private.js가 명령을 검사하지 못해 실행을 막았습니다. 사용자에게 알리세요.')
      process.exitCode = 2
      return
    }
    if (!what) return
    process.stdout.write(JSON.stringify({
      hookSpecificOutput: {
        hookEventName: 'PreToolUse',
        permissionDecision: 'deny',
        permissionDecisionReason: `${what}에 접근하는 명령은 막혀 있습니다. 실제 회사 규정과 비밀값이 대화 기록에 남지 않게 하려는 규칙입니다. 다른 방법으로 우회하지 말고, 필요한 작업은 사용자에게 실행을 요청하세요. 문서에 이 이름을 써야 하면 파일 편집 도구를 쓰세요.`,
      },
    }))
  })
}
