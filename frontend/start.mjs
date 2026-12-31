// 빌드한 화면을 실행한다. 로그인과 권한이 생기기 전에는 이 PC에서만 접속하게 한다
process.env.HOST ??= '127.0.0.1'
await import('./.output/server/index.mjs')
