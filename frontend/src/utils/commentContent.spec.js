import { describe, expect, it } from 'vitest'
import { normalizeCommentMarkdown, splitCommentContent } from './commentContent'

describe('commentContent', () => {
  it('rewrites ai source lines into markdown source blocks', () => {
    expect(normalizeCommentMarkdown(
      "Raft focuses on leader election and log replication.\n\nSource: p.1 paragraph 2 - It focuses on leader election, log replication, and safety."
    )).toBe(
      "Raft focuses on leader election and log replication.\n\n**Source**: p.1 paragraph 2\n\n> It focuses on leader election, log replication, and safety."
    )
  })

  it('leaves normal comments unchanged', () => {
    expect(normalizeCommentMarkdown('Please compare Raft with Paxos.')).toBe('Please compare Raft with Paxos.')
  })

  it('extracts ai source metadata from comments', () => {
    expect(splitCommentContent(
      "Raft focuses on leader election.\n\nSource: p.1 paragraph 2 - It focuses on leader election, log replication, and safety."
    )).toEqual({
      bodyMarkdown: 'Raft focuses on leader election.',
      source: {
        locator: 'p.1 paragraph 2',
        quote: 'It focuses on leader election, log replication, and safety.',
      },
    })
  })
})
