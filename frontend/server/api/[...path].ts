import { defineEventHandler, proxyRequest } from 'h3'

/** 브라우저의 /api 요청을 백엔드로 넘긴다. 브라우저가 연결을 끊으면 백엔드 요청도 취소해 답변 생성을 멈춘다. */
export default defineEventHandler(async (event) => {
  const abort = new AbortController()
  event.node.res.once('close', () => abort.abort())
  try {
    return await proxyRequest(event, useRuntimeConfig(event).backendUrl + event.path, {
      fetchOptions: { signal: abort.signal },
    })
  }
  catch (e) {
    if (!abort.signal.aborted) throw e
  }
})
