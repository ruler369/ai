import { describe, expect, it } from 'vitest'
import { findCitationTarget, splitPreviewParagraphs } from './citationLocator'

describe('citationLocator', () => {
  const previewText = [
    '# Raft',
    '',
    'Raft is a distributed consensus algorithm.',
    '',
    'It focuses on leader election, log replication, and safety.',
    '',
    'Teams often compare it with Paxos when discussing engineering tradeoffs.',
  ].join('\n')

  it('splits preview text into logical paragraphs', () => {
    expect(splitPreviewParagraphs(previewText)).toEqual([
      '# Raft',
      'Raft is a distributed consensus algorithm.',
      'It focuses on leader election, log replication, and safety.',
      'Teams often compare it with Paxos when discussing engineering tradeoffs.',
    ])
  })

  it('resolves a citation by paragraph locator', () => {
    expect(findCitationTarget(previewText, {
      locator: 'paragraph 3',
      quote: 'leader election',
    })).toEqual({
      locator: 'paragraph 3',
      paragraphIndex: 2,
      paragraphText: 'It focuses on leader election, log replication, and safety.',
    })
  })

  it('falls back to matching the quoted text when locator is missing', () => {
    expect(findCitationTarget(previewText, {
      locator: '',
      quote: 'compare it with Paxos',
    })).toEqual({
      locator: 'paragraph 4',
      paragraphIndex: 3,
      paragraphText: 'Teams often compare it with Paxos when discussing engineering tradeoffs.',
    })
  })
})
