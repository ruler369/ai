import { describe, expect, it } from 'vitest'
import { buildSelectionLocator, normalizeSelectedText } from './researchSelection'

describe('researchSelection', () => {
  it('normalizes selected text into a compact single line', () => {
    expect(normalizeSelectedText('  Raft\n focuses on   leader election.  ')).toBe('Raft focuses on leader election.')
  })

  it('maps a selected excerpt back to a paragraph locator', () => {
    const preview = [
      '# Raft',
      'Raft is a distributed consensus algorithm.',
      '',
      'It focuses on leader election, log replication, and safety.',
    ].join('\n')

    expect(buildSelectionLocator(preview, 'leader election, log replication')).toBe('paragraph 2')
  })
})
