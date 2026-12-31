// 사용법: node eval/run.mjs           검색만 평가 (정답 조항이 결과에 들어왔는지)
//         node eval/run.mjs --answer  답변까지 평가 (모델이 느려 질문당 10~30초)
import { readFileSync } from 'node:fs'

const API = process.env.API_URL ?? 'http://127.0.0.1:8081'
const withAnswer = process.argv.includes('--answer')
const from = Number(process.env.FROM ?? 0)
const limit = Number(process.env.LIMIT ?? Infinity)
const cases = JSON.parse(readFileSync(new URL('./questions.json', import.meta.url), 'utf8')).slice(from, from + limit)

async function post(path, question) {
  const res = await fetch(API + path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question }),
  })
  if (!res.ok) throw new Error(`${path} HTTP ${res.status}: ${await res.text()}`)
  return res
}

/** SSE 응답을 읽어 답변, 출처, 첫 글자까지 걸린 시간을 돌려준다. */
async function ask(question) {
  const start = performance.now()
  const res = await post('/api/chat', question)
  let buffer = '', text = '', sources = [], first = null
  const decoder = new TextDecoder()
  for await (const chunk of res.body) {
    buffer += decoder.decode(chunk, { stream: true })
    let end
    while ((end = buffer.indexOf('\n\n')) >= 0) {
      const block = buffer.slice(0, end)
      buffer = buffer.slice(end + 2)
      const name = block.match(/^event:(.*)$/m)?.[1].trim()
      const data = JSON.parse([...block.matchAll(/^data:(.*)$/gm)].map(m => m[1]).join('\n'))
      if (name === 'token') { first ??= performance.now() - start; text += data.text }
      if (name === 'sources') sources = data
      if (name === 'error') throw new Error(data.detail)
    }
  }
  return { text, sources, first, total: performance.now() - start }
}

/** 조 번호는 문서끼리 겹치므로 문서명과 함께 비교한다. */
function label(source) {
  return `${source.documentTitle} ${source.articleNo}`
}

let top1 = 0, topK = 0, answered = 0
const answerable = cases.filter(c => c.article).length
for (const c of cases) {
  const found = (await (await post('/api/search', c.q)).json()).map(label)
  const expected = c.article && `${c.doc} ${c.article}`
  if (expected) {
    if (found[0] === expected) top1++
    if (found.includes(expected)) topK++
  }
  const mark = !expected ? '-' : found.includes(expected) ? 'O' : 'X'
  console.log(`[검색 ${mark}] ${c.q} 정답 ${expected ?? '없음'} / 결과 ${found.join(', ')}`)
  if (withAnswer) {
    const r = await ask(c.q)
    // must는 모두 들어 있어야 하고 reject는 하나도 맞으면 안 된다. 문장의 뜻까지 채점하지는 못하므로 답변을 직접 읽어 본다
    // 인용한 조문은 빼고 결론만 채점한다
    const text = r.text.split('답변:').at(-1).trim()
    const ok = c.must.every(m => text.includes(m)) && !(c.reject ?? []).some(p => new RegExp(p, 'm').test(text)) && (expected ? r.sources.some(s => label(s) === expected) : !r.sources.length)
    if (ok) answered++
    console.log(`[답변 ${ok ? 'O' : 'X'}] 첫 글자 ${(r.first / 1000).toFixed(1)}초, 완료 ${(r.total / 1000).toFixed(1)}초: ${r.text.replace(/\s*\n\s*/g, ' / ')}`)
  }
}
console.log(`\n검색: 1위 ${top1}/${answerable}, 결과 안 ${topK}/${answerable}` + (withAnswer ? ` | 답변(단어 기준): ${answered}/${cases.length}` : ''))
