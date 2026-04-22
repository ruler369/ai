import { describe, expect, it } from 'vitest'
import { buildPdfPreviewUrl, buildPdfSelectionLocator, resolveCitationPage } from './pdfPreview'

describe('pdfPreview', () => {
  it('appends a page fragment to a blob preview url', () => {
    expect(buildPdfPreviewUrl('blob:http://localhost/mock-id', 7)).toBe('blob:http://localhost/mock-id#page=7')
  })

  it('replaces an existing page fragment when navigating again', () => {
    expect(buildPdfPreviewUrl('blob:http://localhost/mock-id#page=2', 9)).toBe('blob:http://localhost/mock-id#page=9')
  })

  it('extracts the page number from a structured citation', () => {
    expect(resolveCitationPage({ page: 4, locator: 'paragraph 2' })).toBe(4)
  })

  it('falls back to parsing the page from a locator string', () => {
    expect(resolveCitationPage({ locator: 'p.12 paragraph 3' })).toBe(12)
  })

  it('builds a stable locator for a pdf text selection', () => {
    expect(buildPdfSelectionLocator(5)).toBe('p.5 selected text')
  })
})
