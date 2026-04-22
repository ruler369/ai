import { normalizeSelectedText } from './researchSelection'

export function splitPreviewParagraphs(previewText) {
  return String(previewText || '')
    .split(/\n\s*\n/)
    .map((paragraph) => paragraph.trim())
    .filter(Boolean)
}

export function findCitationTarget(previewText, citation = {}) {
  const paragraphs = splitPreviewParagraphs(previewText)
  if (!paragraphs.length) {
    return null
  }

  const locatorMatch = String(citation.locator || '').match(/paragraph\s+(\d+)/i)
  if (locatorMatch) {
    const paragraphIndex = Number(locatorMatch[1]) - 1
    if (paragraphIndex >= 0 && paragraphIndex < paragraphs.length) {
      return {
        locator: `paragraph ${paragraphIndex + 1}`,
        paragraphIndex,
        paragraphText: paragraphs[paragraphIndex],
      }
    }
  }

  const normalizedQuote = normalizeSelectedText(citation.quote || '')
  if (!normalizedQuote) {
    return null
  }

  const paragraphIndex = paragraphs.findIndex((paragraph) => normalizeSelectedText(paragraph).includes(normalizedQuote))
  if (paragraphIndex < 0) {
    return null
  }

  return {
    locator: `paragraph ${paragraphIndex + 1}`,
    paragraphIndex,
    paragraphText: paragraphs[paragraphIndex],
  }
}
