// node --test .claude/hooks/guard-private.test.js
const { test } = require('node:test')
const assert = require('node:assert')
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
  'cat .env.example.local',
  'cat <<\'EOF\' > x.md\nhello\nEOF\ncat private-docs/a.md',
]

const allowed = [
  'cat .env.example',
  'cat sample-docs/취업규칙.md',
  'node eval/register.mjs --preview sample-docs/개인경비규정.pdf',
  './gradlew check',
  'node --test .claude/hooks/guard-private.test.js',
  'grep -rn process.env eval',
  'cat > a.md <<\'EOF\'\nprivate-docs/와 .env는 읽지 않는다\nEOF',
]

for (const command of denied) {
  test(`거부: ${command.replace(/\n/g, '⏎')}`, () => assert.ok(check(command)))
}

for (const command of allowed) {
  test(`허용: ${command.replace(/\n/g, '⏎')}`, () => assert.strictEqual(check(command), null))
}
