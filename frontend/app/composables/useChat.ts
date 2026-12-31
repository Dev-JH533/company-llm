import { computed, onScopeDispose, ref } from 'vue'
import type { ChatTurn } from '../types/chat'
import { streamAnswer } from '../utils/chat'
import { RequestError } from '../utils/request'

export const MAX_QUESTION_LENGTH = 500

/** 질문과 답변 목록. 백엔드는 이전 대화를 기억하지 않으므로 질문마다 따로 답한다. */
export function useChat({ stream = streamAnswer } = {}) {
  const turns = ref<ChatTurn[]>([])
  const question = ref('')
  const streaming = computed(() => turns.value.at(-1)?.status === 'streaming')
  const canAsk = computed(() => question.value.trim() !== '')
  let current: AbortController | undefined

  async function ask() {
    const text = question.value.trim()
    if (text === '') return
    stop()
    question.value = ''
    const abort = new AbortController()
    current = abort
    turns.value.push({
      id: turns.value.length + 1, question: text, answer: '', sources: [], status: 'streaming', error: '',
    })
    const turn = turns.value.at(-1)!
    try {
      const sources = await stream(text, {
        signal: abort.signal,
        onToken: (token) => {
          if (!abort.signal.aborted) turn.answer += token
        },
      })
      if (abort.signal.aborted) return
      turn.sources = sources
      turn.status = 'done'
    }
    catch (e) {
      if (abort.signal.aborted) return
      turn.error = e instanceof RequestError ? e.message : '답변을 표시하지 못했습니다. 다시 질문해 주세요.'
      turn.status = 'failed'
    }
  }

  /** 진행 중인 답변을 멈춘다. 받은 내용은 남긴다. */
  function stop() {
    const turn = turns.value.at(-1)
    if (turn?.status !== 'streaming') return
    turn.status = 'stopped'
    current?.abort()
  }

  onScopeDispose(stop)

  return { turns, question, streaming, canAsk, ask, stop }
}
