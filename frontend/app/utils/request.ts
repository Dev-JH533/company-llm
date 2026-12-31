/** 사용자에게 그대로 보여 줄 수 있는 문장을 담은 오류 */
export class RequestError extends Error {}

const NOT_CONNECTED = '백엔드에 연결하지 못했습니다. 백엔드가 실행 중인지 확인하세요.'

/** 모든 백엔드 호출이 거치는 함수. 취소는 AbortError로, 그 밖의 실패는 RequestError로 던진다. */
export async function request(path: string, init: RequestInit = {}): Promise<Response> {
  let response: Response
  try {
    response = await fetch(path, init)
  }
  catch (e) {
    if (init.signal?.aborted) throw e
    throw new RequestError(NOT_CONNECTED)
  }
  if (response.ok) return response
  throw new RequestError(await failureMessage(response))
}

async function failureMessage(response: Response): Promise<string> {
  const body: unknown = await response.json().catch(() => null)
  if (body && typeof body === 'object' && 'detail' in body && typeof body.detail === 'string') {
    return body.detail
  }
  // Nuxt 서버가 백엔드에 연결하지 못하면 502를 돌려준다
  if (response.status === 502) return NOT_CONNECTED
  return `요청을 처리하지 못했습니다(${response.status}). 백엔드 로그와 Ollama 실행 여부를 확인하세요.`
}
