export interface SseEvent {
  name: string
  data: string
}

/** 응답 스트림을 SSE 이벤트로 바꾼다. 이벤트나 글자가 여러 조각으로 나뉘어 도착해도 이어서 읽는다. */
export async function* readSse(stream: ReadableStream<Uint8Array>): AsyncGenerator<SseEvent> {
  const reader = stream.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let name = 'message'
  let data: string[] = []
  try {
    while (true) {
      const { done, value } = await reader.read()
      if (done) return
      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      // 마지막 줄은 아직 덜 도착했을 수 있다
      buffer = lines.pop() ?? ''
      for (const raw of lines) {
        const line = raw.endsWith('\r') ? raw.slice(0, -1) : raw
        if (line === '') {
          if (data.length > 0) yield { name, data: data.join('\n') }
          name = 'message'
          data = []
          continue
        }
        const colon = line.indexOf(':')
        const field = colon < 0 ? line : line.slice(0, colon)
        const fieldValue = colon < 0 ? '' : line.slice(colon + 1).replace(/^ /, '')
        if (field === 'event') name = fieldValue
        if (field === 'data') data.push(fieldValue)
      }
    }
  }
  finally {
    // 끝까지 읽지 않고 멈춘 경우에도 연결을 닫는다
    await reader.cancel().catch(() => {})
  }
}
