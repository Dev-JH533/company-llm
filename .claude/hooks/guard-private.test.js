// node --test .claude/hooks/guard-private.test.js
const { test } = require('node:test')
const assert = require('node:assert')
const { spawnSync } = require('node:child_process')
const { check } = require('./guard-private.js')

const denied = [
  'cat private-docs/a.md',
  'ls ./private-docs',
  'cd private-docs && ls',
  'Get-Content D:\\Side-Project\\company-llm\\private-docs\\a.md',
  'type PRIVATE-DOCS\\a.md',
  'node eval/register.mjs --preview "private-docs/a.pdf"',
  'cat .env',
  'cat ../.env',
  'Get-Content .env.local',
  'cat .env.production',
  'cat .env.example.local',
  // 경로 앞뒤에 글자가 붙은 경우
  'tar -cf - -Cprivate-docs .',
  'grep -f.env a.txt',
  'Get-Content .env.',
  // heredoc 앞뒤의 명령
  'cat <<\'EOF\' > x.md\nhello\nEOF\ncat private-docs/a.md',
  'cat <<\'EOF\' && cat private-docs/a.md\nhi\nEOF',
  'cat > x.md <<\'EOF\' && cat private-docs/a.md\nhi\nEOF',
  'cat > private-docs/a.md <<\'EOF\'\nhi\nEOF',
  'cat <<EOF > a\nEOF\ncat private-docs/a.md\ncat <<EOF > b\nx\nEOF',
  'cat <<\'EOF\' > a.md\nEOF\ncat private-docs/a.md\ncat <<\'EOF\' > b.md\nx\nEOF',
  // 본문이 실행되는 heredoc
  'python - <<\'EOF\'\nprint(open("private-docs/a.md").read())\nEOF',
  'bash <<\'EOF\'\ncat private-docs/a.md\nEOF',
  'cat <<\'EOF\' | bash\ncat private-docs/a.md\nEOF',
  'cat > a.md <<EOF\n$(cat .env)\nEOF',
  'cat > a.sh <<\'EOF\'\ncat .env\nEOF\nbash a.sh',
  // 제외 옵션이 있어도 경로에 직접 접근하는 경우
  'grep -rn foo private-docs --exclude-dir=private-docs',
  'grep -rn foo . --exclude=private-docs',
  'rg foo -g \'private-docs/**\'',
]

const allowed = [
  'cat .env.example',
  'cat sample-docs/취업규칙.md',
  'node eval/register.mjs --preview sample-docs/개인경비규정.pdf',
  './gradlew check',
  'node --test .claude/hooks/guard-private.test.js',
  'grep -rn process.env eval',
  // 글로만 쓰이는 heredoc
  'cat > a.md <<\'EOF\'\nprivate-docs/와 .env는 읽지 않는다\nEOF',
  'cat <<\'EOF\' > a.md\nprivate-docs/와 .env는 읽지 않는다\nEOF',
  'git commit -m "$(cat <<\'EOF\'\nfix(harness): private-docs 차단 보완\nEOF\n)"',
  'git commit -F - <<\'EOF\'\nfix(harness): .env 차단 보완\nEOF',
  // 검색에서 제외하는 옵션
  'grep -rn foo . --exclude-dir=private-docs --exclude=\'.env*\'',
  'rg foo -g \'!private-docs/**\' -g \'!.env*\'',
  'git grep foo -- \':!private-docs\'',
  'find . -name \'*.md\' -not -path \'./private-docs/*\'',
]

for (const command of denied) {
  test(`거부: ${command.replace(/\n/g, '⏎')}`, () => assert.ok(check(command)))
}

for (const command of allowed) {
  test(`허용: ${command.replace(/\n/g, '⏎')}`, () => assert.strictEqual(check(command), null))
}

const run = input => spawnSync(process.execPath, [require.resolve('./guard-private.js')], { input, encoding: 'utf8' })

test('실행: 접근하는 명령이면 deny를 출력한다', () => {
  const { status, stdout } = run(JSON.stringify({ tool_input: { command: 'cat .env' } }))
  assert.strictEqual(status, 0)
  assert.strictEqual(JSON.parse(stdout).hookSpecificOutput.permissionDecision, 'deny')
})

test('실행: 문제없는 명령이면 아무것도 출력하지 않는다', () => {
  const { status, stdout } = run(JSON.stringify({ tool_input: { command: 'ls' } }))
  assert.strictEqual(status, 0)
  assert.strictEqual(stdout, '')
})

for (const input of ['', '{', '{}', '{"tool_input":{}}']) {
  test(`실행: 검사할 수 없는 입력이면 종료 코드 2로 막는다: ${input || '(빈 입력)'}`, () => {
    assert.strictEqual(run(input).status, 2)
  })
}
