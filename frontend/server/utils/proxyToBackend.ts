import { proxyRequest, type H3Event } from 'h3'

/** 요청을 백엔드로 넘긴다. 브라우저나 백엔드 중 한쪽의 연결이 끊기면 다른 쪽 연결도 끊는다. */
export async function proxyToBackend(event: H3Event, backendUrl: string) {
  const { res } = event.node
  const abort = new AbortController()
  res.once('close', () => abort.abort())
  try {
    return await proxyRequest(event, backendUrl + event.path, { fetchOptions: { signal: abort.signal } })
  }
  catch (e) {
    if (abort.signal.aborted) return
    if (!res.headersSent) throw e
    // 답변을 보내던 중에는 상태 코드를 바꿀 수 없다. 연결을 끊어야 화면이 실패를 알 수 있다
    res.destroy()
  }
}
