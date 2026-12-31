import type { Source } from '../types/chat'
import { request, RequestError } from './request'
import { readSse } from './sse'

export interface StreamOptions {
  signal: AbortSignal
  onToken: (text: string) => void
}

const DISCONNECTED = '답변을 받는 도중에 연결이 끊겼습니다. 다시 질문해 주세요.'

/** 답변 조각을 onToken으로 넘기고, 답변이 끝나면 출처를 돌려준다. */
export async function streamAnswer(question: string, { signal, onToken }: StreamOptions): Promise<Source[]> {
  const response = await request('/api/chat', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Accept': 'text/event-stream, application/problem+json' },
    body: JSON.stringify({ question }),
    signal,
  })
  if (!response.body) throw new RequestError(DISCONNECTED)
  try {
    for await (const event of readSse(response.body)) {
      const data = JSON.parse(event.data)
      if (event.name === 'token') onToken(data.text)
      if (event.name === 'sources') return data
      if (event.name === 'error') throw new RequestError(data.detail)
    }
  }
  catch (e) {
    if (signal.aborted || e instanceof RequestError) throw e
    throw new RequestError(DISCONNECTED)
  }
  throw new RequestError(DISCONNECTED)
}
