function parseEventBlock(block) {
  let name = 'message'
  const dataLines = []

  for (const rawLine of block.split(/\r?\n/)) {
    const line = rawLine.trimEnd()

    if (!line || line.startsWith(':')) continue
    if (line.startsWith('event:')) {
      name = line.slice(6).trim()
      continue
    }
    if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trimStart())
    }
  }

  if (!dataLines.length) return null
  return { name, data: dataLines.join('\n') }
}

function splitEventStream(buffer) {
  const normalized = buffer.replace(/\r\n/g, '\n')
  const blocks = normalized.split('\n\n')
  const remaining = blocks.pop() ?? ''
  return { events: blocks.map(parseEventBlock).filter(Boolean), remaining }
}

function readPayload(payload) {
  if (!payload) return ''
  const trimmed = payload.trim()
  if (!trimmed) return ''
  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    try {
      const parsed = JSON.parse(trimmed)
      if (typeof parsed === 'string') return parsed
      if (parsed && typeof parsed.content === 'string') return parsed.content
      if (parsed && typeof parsed.message === 'string') return parsed.message
      if (parsed && typeof parsed.error === 'string') return parsed.error
      if (parsed && parsed.error && typeof parsed.error.message === 'string') return parsed.error.message
    } catch {
      return trimmed
    }
  }
  return trimmed
}

export async function streamChat({
  url = '/api/chat/stream',
  message,
  body,
  headers = {},
  fetchImpl = fetch,
  onToken,
  onDone,
  onEvent,
  timeoutMs = 30000,
  idleTimeoutMs = 12000,
}) {
  const controller = new AbortController()
  let timeoutHandle = null
  let tokenCount = 0

  const armTimeout = (ms) => {
    if (timeoutHandle) clearTimeout(timeoutHandle)
    timeoutHandle = setTimeout(() => {
      controller.abort()
    }, ms)
  }

  try {
    armTimeout(timeoutMs)

    const response = await fetchImpl(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
        ...headers,
      },
      body: JSON.stringify(body ?? { message }),
      signal: controller.signal,
    })

    if (!response.ok) {
      let detail = ''
      if (typeof response.text === 'function') {
        detail = readPayload(await response.text())
      }
      throw new Error(detail || `Request failed (${response.status})`)
    }

    const contentType = response.headers?.get?.('content-type') || ''
    if (!contentType.toLowerCase().includes('text/event-stream')) {
      let detail = ''
      if (typeof response.text === 'function') {
        detail = readPayload(await response.text())
      }
      throw new Error(detail || 'Expected SSE response (text/event-stream), but got a different content type.')
    }

    if (!response.body) throw new Error('Backend did not return a readable stream.')

    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    let sawDone = false
    let shouldStop = false

    while (true) {
      armTimeout(idleTimeoutMs)
      const { value, done } = await reader.read()
      buffer += done ? decoder.decode() : decoder.decode(value, { stream: true })
      const parsed = splitEventStream(buffer)
      buffer = parsed.remaining

      for (const event of parsed.events) {
        await onEvent?.(event)
        if (event.name === 'message') {
          const token = readPayload(event.data)
          if (token) {
            tokenCount += 1
            await onToken?.(token)
          }
          continue
        }
        if (event.name === 'done') {
          sawDone = true
          await onDone?.()
          shouldStop = true
          break
        }
        if (event.name === 'error') {
          throw new Error(readPayload(event.data) || 'Unknown error from backend')
        }
      }

      if (shouldStop) break
      if (done) break
    }

    if (!sawDone) await onDone?.()
    if (tokenCount === 0) {
      throw new Error('AI returned an empty response. Please retry.')
    }
  } catch (error) {
    if (error?.name === 'AbortError') {
      throw new Error('Chat stream timed out. Please retry.')
    }
    throw error
  } finally {
    if (timeoutHandle) clearTimeout(timeoutHandle)
  }
}
