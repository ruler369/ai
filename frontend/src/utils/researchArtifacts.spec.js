import { describe, expect, it } from 'vitest'
import { formatCitationMeta, normalizeLibrarySearchResults } from './researchArtifacts'

describe('researchArtifacts', () => {
  it('formats page and locator into one citation label', () => {
    expect(formatCitationMeta({ page: 3, locator: 'paragraph 2' })).toBe('p.3 / paragraph 2')
  })

  it('normalizes search results and fills missing citations', () => {
    expect(normalizeLibrarySearchResults({
      results: [
        { paperId: 1, paperTitle: 'Raft Notes' },
        { paperId: 2, paperTitle: 'Vision Survey', citations: [{ page: 1, locator: 'paragraph 1' }] },
      ],
    })).toEqual([
      { paperId: 1, paperTitle: 'Raft Notes', citations: [] },
      { paperId: 2, paperTitle: 'Vision Survey', citations: [{ page: 1, locator: 'paragraph 1' }] },
    ])
  })
})
