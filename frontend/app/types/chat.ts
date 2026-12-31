/** 검색된 조항. 백엔드의 RetrievedChunk와 같다. */
export interface Source {
  id: number
  documentTitle: string
  effectiveDate: string
  articleNo: string
  articleTitle: string
  content: string
}

export type TurnStatus = 'streaming' | 'done' | 'stopped' | 'failed'

/** 질문 하나와 그 답변 */
export interface ChatTurn {
  id: number
  question: string
  answer: string
  sources: Source[]
  status: TurnStatus
  error: string
}
