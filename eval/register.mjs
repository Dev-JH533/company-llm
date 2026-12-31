// 사용법: node eval/register.mjs <제목> <시행일 YYYY-MM-DD> <파일(pdf, docx, md, txt)>
//         node eval/register.mjs --preview <파일>   저장하지 않고 조항이 어떻게 나뉘는지 확인
import { readFileSync } from 'node:fs'
import { basename } from 'node:path'

const args = process.argv.slice(2)
const preview = args[0] === '--preview'
const [title, effectiveDate, file] = preview ? [null, null, args[1]] : args
const form = new FormData()
if (!preview) {
  form.set('title', title)
  form.set('effectiveDate', effectiveDate)
}
form.set('file', new Blob([readFileSync(file)]), basename(file))
const res = await fetch(`${process.env.API_URL ?? 'http://127.0.0.1:8081'}/api/documents/${preview ? 'preview' : 'file'}`, { method: 'POST', body: form })
const body = await res.json()
if (preview && res.ok) {
  for (const a of body.articles) console.log(`■ ${a.no}(${a.title})\n${a.content}\n`)
  console.log('확인할 내용:', body.warnings)
}
else console.log(res.status, JSON.stringify(body))
process.exitCode = res.ok ? 0 : 1
