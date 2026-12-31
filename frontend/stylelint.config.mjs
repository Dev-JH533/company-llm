// 화면이 미세하게 어긋나는 원인이 되는 값을 막는다. 규칙 설명은 .claude/rules/frontend.md에 있다
const space = '(0|auto|var\\(--space-[1-8]\\))'
const color = '(transparent|currentcolor|inherit|var\\(--color-[a-z-]+\\))'
const line = `(0|none|var\\(--border-width\\) solid ${color})`

export default {
  extends: ['stylelint-config-standard'],
  overrides: [{ files: ['**/*.vue'], customSyntax: 'postcss-html' }],
  rules: {
    'declaration-property-value-allowed-list': [
      {
        '/^(margin|padding|scroll-margin|scroll-padding)/': [`/^${space}( ${space}){0,3}$/`],
        '/^(gap|row-gap|column-gap)$/': [`/^${space}( ${space})?$/`],
        '/^(top|right|bottom|left|inset.*)$/': [`/^${space}$/`],
        '/^(color|background|background-color|border.*-color|outline-color|fill|stroke)$/': [
          `/^${color}$/`, 'none',
        ],
        '/^(border|border-(top|right|bottom|left|block|inline).*|outline)$/': [`/^${line}$/`, `/^${color}$/`],
        'font-size': ['inherit', '/^var\\(--text-[a-z]+\\)$/'],
        'line-height': ['inherit', '/^var\\(--line-[a-z]+\\)$/'],
        '/^border.*-radius$/': ['0', '/^var\\(--radius-[a-z]+\\)$/'],
      },
      { message: '값을 직접 쓰지 말고 main.css의 변수를 사용하세요.' },
    ],
    'declaration-property-value-disallowed-list': [
      { transform: ['/translate/'], translate: ['/.*/'] },
      { message: '위치를 밀어서 맞추지 말고 줄 높이나 정렬을 고치세요.' },
    ],
  },
}
