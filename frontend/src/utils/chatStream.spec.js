import { describe, expect, it, vi } from 'vitest'
import { streamChat } from './chatStream'

function createResponseStream(chunks) {
  const encoder = new TextEncoder()

  return new ReadableStream({
    start(controller) {
      for (const chunk of chunks) {
        controller.enqueue(encoder.encode(chunk))
      }
      controller.close()
    }
  })
}

function sseHeaders() {
  return {
    get(name) {
      if (String(name).toLowerCase() === 'content-type') {
        return 'text/event-stream;charset=UTF-8'
      }
      return null
    }
  }
}

describe('streamChat', () => {
  it('appends assistant content from multiple SSE message events and stops on done', async () => {
    const onToken = vi.fn()
    const onDone = vi.fn()
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      headers: sseHeaders(),
      body: createResponseStream([
        'event: message\ndata: {"content":"Hello "}\n\n',
        'event: message\ndata: {"content":"world"}\n\n',
        'event: done\ndata: [DONE]\n\n',
        'event: message\ndata: {"content":"ignored"}\n\n'
      ])
    })

    await streamChat({
      message: 'hello',
      fetchImpl,
      onToken,
      onDone
    })

    expect(fetchImpl).toHaveBeenCalledTimes(1)
    expect(onToken.mock.calls).toEqual([['Hello '], ['world']])
    expect(onDone).toHaveBeenCalledTimes(1)
  })

  it('throws the SSE error payload as a readable error', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      headers: sseHeaders(),
      body: createResponseStream([
        'event: error\ndata: upstream unavailable\n\n'
      ])
    })

    await expect(streamChat({ message: 'hello', fetchImpl })).rejects.toThrow('upstream unavailable')
  })

  it('extracts nested error.message from JSON SSE error payload', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      headers: sseHeaders(),
      body: createResponseStream([
        'event: error\ndata: {"error":{"message":"Incorrect API key"}}\n\n'
      ])
    })

    await expect(streamChat({ message: 'hello', fetchImpl })).rejects.toThrow('Incorrect API key')
  })

  it('falls back to a readable message when SSE error payload is blank', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      headers: sseHeaders(),
      body: createResponseStream([
        'event: error\ndata:\n\n'
      ])
    })

    await expect(streamChat({ message: 'hello', fetchImpl })).rejects.toThrow('Unknown error from backend')
  })

  it('surfaces backend error message for non-2xx responses', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      headers: {
        get() { return 'application/json' }
      },
      text: vi.fn().mockResolvedValue('{"message":"message 不能为空"}')
    })

    await expect(streamChat({ message: '', fetchImpl })).rejects.toThrow('message 不能为空')
  })

  it('times out when the request hangs', async () => {
    vi.useFakeTimers()
    const fetchImpl = vi.fn((_, options) => Promise.resolve({
      ok: true,
      headers: sseHeaders(),
      body: new ReadableStream({
        start(controller) {
          options.signal.addEventListener('abort', () => {
            controller.error(Object.assign(new Error('Aborted'), { name: 'AbortError' }))
          })
        }
      })
    }))

    const expectation = expect(
      streamChat({ message: 'hello', fetchImpl, timeoutMs: 20, idleTimeoutMs: 20 })
    ).rejects.toThrow('Chat stream timed out. Please retry.')

    await vi.advanceTimersByTimeAsync(30)
    await expectation
    vi.useRealTimers()
  })

  it('throws when stream finishes with done but without any message token', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      headers: sseHeaders(),
      body: createResponseStream([
        'event: done\ndata: [DONE]\n\n'
      ])
    })

    await expect(streamChat({ message: 'hello', fetchImpl })).rejects.toThrow('AI returned an empty response')
  })

  it('throws when backend does not return SSE content type', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({
      ok: true,
      headers: {
        get() { return 'application/json' }
      },
      text: vi.fn().mockResolvedValue('{"message":"wrong endpoint"}')
    })

    await expect(streamChat({ message: 'hello', fetchImpl })).rejects.toThrow('wrong endpoint')
  })
})
