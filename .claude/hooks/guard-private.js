// PreToolUse hook (Bash, PowerShell): 셸 명령으로 private-docs/나 .env에 접근하는 것을 막는다.
// Read, Edit 도구의 접근은 .claude/settings.json의 permissions.deny가 막는다.
//
// 명령 문자열만 검사한다. 와일드카드나 상위 폴더 전체 검색으로 접근하는 경우는 놓칠 수 있다.

/** heredoc 본문은 파일에 쓰는 글이라 검사에서 뺀다. 문서에 경로 이름을 적는 작업이 막히지 않게 한다. */
function stripHeredocs(command) {
  return command.replace(/<<-?\s*(['"]?)(\w+)\1[^\n]*\n[\s\S]*?\n\s*\2\s*(?=\n|$)/g, '<<heredoc')
}

const RULES = [
  [/(^|[^\w-])private-docs(?![\w-])/i, 'private-docs 폴더'],
  [/(^|[^\w.-])\.env(?![\w.-])/i, '.env 파일'],
  [/(^|[^\w.-])\.env\.(?!example(?![\w.-]))[\w-]+/i, '.env.* 파일'],
]

function check(command) {
  const target = stripHeredocs(command)
  const hit = RULES.find(([re]) => re.test(target))
  return hit ? hit[1] : null
}

module.exports = { check }

if (require.main === module) {
  let input = ''
  process.stdin.on('data', c => (input += c)).on('end', () => {
    let command = ''
    try {
      command = JSON.parse(input).tool_input?.command ?? ''
    }
    catch {
      process.exit(0)
    }
    const what = check(command)
    if (!what) process.exit(0)
    process.stdout.write(JSON.stringify({
      hookSpecificOutput: {
        hookEventName: 'PreToolUse',
        permissionDecision: 'deny',
        permissionDecisionReason: `${what}에 접근하는 명령은 막혀 있습니다. 실제 회사 규정과 비밀값이 대화 기록에 남지 않게 하려는 규칙입니다. 다른 방법으로 우회하지 말고, 필요한 작업은 사용자에게 실행을 요청하세요. 문서에 이 이름을 써야 하면 파일 편집 도구를 쓰세요.`,
      },
    }))
  })
}
