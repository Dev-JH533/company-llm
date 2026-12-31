import { createServer, type RequestListener, type Server } from 'node:http'
import type { AddressInfo } from 'node:net'
import { createApp, defineEventHandler, toNodeListener } from 'h3'
import { afterEach, describe, expect, it } from 'vitest'
import { proxyToBackend } from '../server/utils/proxyToBackend'

const servers: Server[] = []

async function listen(listener: RequestListener) {
  const server = createServer(listener)
  servers.push(server)
  await new Promise<void>(resolve => server.listen(0, '127.0.0.1', resolve))
  return `http://127.0.0.1:${(server.address() as AddressInfo).port}`
}

async function proxyTo(backend: RequestListener) {
  const backendUrl = await listen(backend)
  const app = createApp().use(defineEventHandler(event => proxyToBackend(event, backendUrl)))
  return listen(toNodeListener(app))
}

afterEach(() => {
  for (const server of servers.splice(0)) {
    server.closeAllConnections()
    server.close()
  }
})

describe('proxyToBackend', () => {
  it('답변 도중 백엔드 연결이 끊기면 브라우저 연결도 끊는다', async () => {
    let cut = () => {}
    const url = await proxyTo((_, res) => {
      res.write('조각')
      cut = () => res.destroy()
    })
    const reader = (await fetch(url)).body!.getReader()
    await reader.read()
    cut()
    await expect(reader.read()).rejects.toThrow()
  })

  it('브라우저가 연결을 끊으면 백엔드 요청도 취소한다', async () => {
    let closed = () => {}
    const backendClosed = new Promise<void>((resolve) => { closed = resolve })
    const url = await proxyTo((_, res) => {
      res.on('close', closed)
      res.write('조각')
    })
    const abort = new AbortController()
    const response = await fetch(url, { signal: abort.signal })
    await response.body!.getReader().read()
    abort.abort()
    await backendClosed
  })

  it('백엔드에 연결하지 못하면 502를 돌려준다', async () => {
    const url = await proxyTo((req) => { req.socket.destroy() })
    expect((await fetch(url)).status).toBe(502)
  })
})
