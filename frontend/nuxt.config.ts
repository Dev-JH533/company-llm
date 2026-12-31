export default defineNuxtConfig({
  compatibilityDate: '2026-12-01',
  // 로그인 전까지 검색 노출이나 첫 화면 렌더링이 필요 없는 내부 화면이라 브라우저에서만 그린다
  ssr: false,
  // 사용 통계를 외부로 보내지 않는다
  telemetry: false,
  devtools: { enabled: false },
  css: ['~/assets/css/main.css'],
  app: {
    head: {
      htmlAttrs: { lang: 'ko' },
      title: '사내 규정 안내',
      meta: [{ name: 'viewport', content: 'width=device-width, initial-scale=1' }],
    },
  },
  // 로그인과 권한이 생기기 전에는 이 PC에서만 접속하게 한다
  devServer: { host: '127.0.0.1', port: 3000 },
  runtimeConfig: {
    // 환경 변수 NUXT_BACKEND_URL로 바꾼다
    backendUrl: 'http://127.0.0.1:8081',
  },
})
