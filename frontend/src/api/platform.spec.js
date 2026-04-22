import { afterEach, describe, expect, it, vi } from 'vitest'
import { runPaperAssistantTool, searchLibrary } from './platform'

describe('platform api', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('posts the semantic library query to the search endpoint', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve({
        query: 'distributed consensus',
        results: [
          { paperId: 9, paperTitle: 'Raft Notes', citations: [] },
        ],
      }),
    })
    vi.stubGlobal('fetch', fetchMock)

    const response = await searchLibrary('token-1', 'distributed consensus')

    expect(fetchMock).toHaveBeenCalledWith('/api/search/library', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ query: 'distributed consensus' }),
    }))
    expect(response.results[0].paperTitle).toBe('Raft Notes')
  })

  it('forwards qa payload fields to the assistant endpoint', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve({ tool: 'qa', content: 'answer', citations: [] }),
    })
    vi.stubGlobal('fetch', fetchMock)

    await runPaperAssistantTool('token-1', 3, 7, 'qa', {
      question: 'What does Raft focus on?',
      selectedText: 'Raft uses leader election.',
    })

    expect(fetchMock).toHaveBeenCalledWith('/api/projects/3/papers/7/assistant/qa', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({
        question: 'What does Raft focus on?',
        selectedText: 'Raft uses leader election.',
      }),
    }))
  })

  it('forwards formula image payloads to the latex assistant endpoint', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: () => Promise.resolve({ tool: 'latex', content: '\\frac{a}{b}', citations: [] }),
    })
    vi.stubGlobal('fetch', fetchMock)

    await runPaperAssistantTool('token-1', 3, 7, 'latex', {
      selectedText: 'a / b',
      formulaImageBase64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB',
      formulaMimeType: 'image/png',
    })

    expect(fetchMock).toHaveBeenCalledWith('/api/projects/3/papers/7/assistant/latex', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({
        selectedText: 'a / b',
        formulaImageBase64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB',
        formulaMimeType: 'image/png',
      }),
    }))
  })
})
