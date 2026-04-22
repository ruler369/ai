import { describe, expect, it } from 'vitest'
import { buildPdfHighlightTerms, findHighlightedTextIndexes } from './pdfHighlight'

describe('pdfHighlight', () => {
  it('extracts searchable terms from a citation quote', () => {
    expect(buildPdfHighlightTerms('Distributed consistency relies on replicated logs.')).toEqual([
      'distributed',
      'consistency',
      'relies',
      'replicated',
      'logs',
    ])
  })

  it('finds contiguous text items that match a citation quote', () => {
    const items = [
      { str: 'Distributed ' },
      { str: 'consistency ' },
      { str: 'relies on ' },
      { str: 'replicated logs.' },
      { str: 'Extra sentence.' },
    ]

    expect(findHighlightedTextIndexes(items, 'Distributed consistency relies on replicated logs.')).toEqual([0, 1, 2, 3])
  })

  it('falls back to token matching when an exact phrase sequence is unavailable', () => {
    const items = [
      { str: 'The system uses leader election.' },
      { str: 'Consensus requires safety guarantees.' },
      { str: 'Log replication keeps the cluster aligned.' },
    ]

    expect(findHighlightedTextIndexes(items, 'leader election and safety guarantees')).toEqual([0, 1])
  })
})
