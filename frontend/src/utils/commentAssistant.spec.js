import { describe, expect, it } from 'vitest'
import { buildQuickSelectionActions, shouldTriggerAiComment } from './commentAssistant'

describe('commentAssistant', () => {
  it('detects @AI mentions in comment text', () => {
    expect(shouldTriggerAiComment('@AI compare Raft with Paxos')).toBe(true)
    expect(shouldTriggerAiComment('Please compare Raft')).toBe(false)
  })

  it('builds explain and translate actions for selected text', () => {
    expect(buildQuickSelectionActions('leader election')).toEqual([
      { key: 'explain', label: 'AI 解释', tool: 'explain' },
      { key: 'translate', label: 'AI 翻译', tool: 'translate' },
    ])
  })
})
