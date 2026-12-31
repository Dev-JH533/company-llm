import { describe, expect, it } from 'vitest'
import { effectScope } from 'vue'
import { useChat } from '../app/composables/useChat'
import type { Source } from '../app/types/chat'
import type { StreamOptions } from '../app/utils/chat'
import { RequestError } from '../app/utils/request'

const SOURCE: Source = {
  id: 1, documentTitle: '취업규칙', effectiveDate: '2026-01-01', articleNo: '제21조', articleTitle: '연차유급휴가', content: '본문',
}

/** 답변이 끝나는 시점을 테스트에서 정한다. */
function setup() {
  const calls: (StreamOptions & { question: string, resolve: (s: Source[]) => void, reject: (e: Error) => void })[] = []
  const stream = (question: string, options: StreamOptions) => new Promise<Source[]>((resolve, reject) => {
    options.signal.addEventListener('abort', () => reject(new DOMException('취소', 'AbortError')))
    calls.push({ ...options, question, resolve, reject })
  })
  const scope = effectScope()
  const chat = scope.run(() => useChat({ stream }))!
  function ask(text: string) {
    chat.question.value = text
    return chat.ask()
  }
  return { chat, calls, scope, ask }
}

describe('useChat', () => {
  it('답변을 이어 붙이고 끝나면 출처를 표시한다', async () => {
    const { chat, calls, ask } = setup()
    const asked = ask('  연차는?  ')
    expect(chat.question.value).toBe('')
    calls[0]!.onToken('15일')
    calls[0]!.onToken('입니다.')
    expect(chat.streaming.value).toBe(true)
    calls[0]!.resolve([SOURCE])
    await asked
    expect(chat.turns.value[0]).toMatchObject({ question: '연차는?', answer: '15일입니다.', sources: [SOURCE], status: 'done' })
  })

  it('빈 질문은 보내지 않는다', async () => {
    const { calls, ask } = setup()
    await ask(' \n ')
    expect(calls).toHaveLength(0)
  })

  it('실패하면 이유를 남긴다', async () => {
    const { chat, calls, ask } = setup()
    const asked = ask('질문')
    calls[0]!.reject(new RequestError('연결 실패'))
    await asked
    expect(chat.turns.value[0]).toMatchObject({ status: 'failed', error: '연결 실패' })
  })

  it('중지하면 받은 답변을 남기고 오류로 표시하지 않는다', async () => {
    const { chat, calls, ask } = setup()
    const asked = ask('질문')
    calls[0]!.onToken('15일')
    chat.stop()
    calls[0]!.onToken('늦은 조각')
    await asked
    expect(chat.turns.value[0]).toMatchObject({ answer: '15일', status: 'stopped', error: '' })
  })

  it('새 질문을 보내면 이전 요청을 취소한다', async () => {
    const { chat, calls, ask } = setup()
    const first = ask('첫 질문')
    void ask('둘째 질문')
    await first
    expect(calls[0]!.signal.aborted).toBe(true)
    expect(chat.turns.value.map(turn => turn.status)).toEqual(['stopped', 'streaming'])
  })

  it('화면을 떠나면 진행 중인 요청을 취소한다', () => {
    const { calls, scope, ask } = setup()
    void ask('질문')
    scope.stop()
    expect(calls[0]!.signal.aborted).toBe(true)
  })
})
