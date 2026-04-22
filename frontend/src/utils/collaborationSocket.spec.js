import { describe, expect, it } from 'vitest'
import { buildCollaborationSocketUrl, parseCollaborationMessage } from './collaborationSocket'

describe('collaborationSocket', () => {
  it('builds a websocket url with paper, project, and token context', () => {
    expect(buildCollaborationSocketUrl({
      token: 'token-1',
      projectId: 3,
      paperId: 7,
      baseUrl: 'ws://localhost:5173',
    })).toBe('ws://localhost:5173/ws/collaboration?token=token-1&projectId=3&paperId=7')
  })

  it('parses collaboration payloads from websocket messages', () => {
    expect(parseCollaborationMessage({
      data: '{"type":"highlight","locator":"paragraph 1"}',
    })).toEqual({
      type: 'highlight',
      locator: 'paragraph 1',
    })
  })
})
