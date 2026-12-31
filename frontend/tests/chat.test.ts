import { afterEach, describe, expect, it, vi } from 'vitest'
import { streamAnswer } from '../app/utils/chat'

const SOURCE = {
  id: 1, documentTitle: '취업규칙', effectiveDate: '2026-01-01', articleNo: '제21조', articleTitle: '연차유급휴가', content: '본문',
}

function respond(body: string, init?: ResponseInit) {
  vi.stubGlobal('fetch', vi.fn(async () => new Response(body, init)))
}

function ask(tokens: string[] = [], signal = new AbortController().signal) {
  return streamAnswer('질문', { signal, onToken: text => tokens.push(text) })
}

afterEach(() => vi.unstubAllGlobals())

describe('streamAnswer', () => {
  it('답변 조각을 차례로 넘기고 출처를 돌려준다', async () => {
    respond(`event:token\ndata:{"text":"15일"}\n\nevent:token\ndata:{"text":"입니다."}\n\nevent:sources\ndata:${JSON.stringify([SOURCE])}\n\n`)
    const tokens: string[] = []
    expect(await ask(tokens)).toEqual([SOURCE])
    expect(tokens).toEqual(['15일', '입니다.'])
  })

  it('error 이벤트를 받으면 detail을 알린다', async () => {
    respond('event:error\ndata:{"detail":"답변을 만들지 못했습니다."}\n\n')
    await expect(ask()).rejects.toThrow('답변을 만들지 못했습니다.')
  })

  it('출처 없이 연결이 끊기면 실패로 처리한다', async () => {
    respond('event:token\ndata:{"text":"15일"}\n\n')
    await expect(ask()).rejects.toThrow('연결이 끊겼습니다')
  })

  it('오류 응답의 detail을 알린다', async () => {
    respond('{"detail":"질문을 입력하세요."}', { status: 400 })
    await expect(ask()).rejects.toThrow('질문을 입력하세요.')
  })

  it('백엔드에 연결되지 않으면 실행 여부를 확인하라고 안내한다', async () => {
    respond('{"statusCode":502}', { status: 502 })
    await expect(ask()).rejects.toThrow('백엔드가 실행 중인지 확인하세요')
    vi.stubGlobal('fetch', vi.fn(async () => { throw new TypeError('Failed to fetch') }))
    await expect(ask()).rejects.toThrow('백엔드가 실행 중인지 확인하세요')
  })
})
