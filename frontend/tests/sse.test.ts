import { describe, expect, it } from 'vitest'
import { readSse, type SseEvent } from '../app/utils/sse'

function streamOf(chunks: Uint8Array[]) {
  return new ReadableStream<Uint8Array>({
    start(controller) {
      chunks.forEach(chunk => controller.enqueue(chunk))
      controller.close()
    },
  })
}

async function read(chunks: Uint8Array[]) {
  const events: SseEvent[] = []
  for await (const event of readSse(streamOf(chunks))) events.push(event)
  return events
}

const encode = (text: string) => new TextEncoder().encode(text)
const EVENTS = [{ name: 'token', data: '{"text":"연차"}' }, { name: 'sources', data: '[]' }]

describe('readSse', () => {
  it('한 바이트씩 나뉘어 도착해도 한글과 이벤트를 온전히 읽는다', async () => {
    const bytes = encode('event:token\ndata:{"text":"연차"}\n\nevent:sources\ndata:[]\n\n')
    expect(await read([...bytes].map(byte => Uint8Array.of(byte)))).toEqual(EVENTS)
  })

  it('한 조각에 여러 이벤트가 들어 있어도 나눠 읽는다', async () => {
    expect(await read([encode('event: token\r\ndata: {"text":"연차"}\r\n\r\nevent: sources\r\ndata: []\r\n\r\n')]))
      .toEqual(EVENTS)
  })

  it('data가 여러 줄이면 줄바꿈으로 잇고 주석은 무시한다', async () => {
    expect(await read([encode(':주석\ndata:첫 줄\ndata:둘째 줄\n\n')])).toEqual([{ name: 'message', data: '첫 줄\n둘째 줄' }])
  })

  it('끝나지 않은 이벤트는 버린다', async () => {
    expect(await read([encode('event:sources\ndata:[]\n')])).toEqual([])
  })
})
