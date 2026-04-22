import { normalizeSelectedText } from './researchSelection'

function normalizePdfSearchText(value) {
  return normalizeSelectedText(
    String(value || '')
      .toLowerCase()
      .replace(/[^\p{L}\p{N}\s]+/gu, ' ')
  )
}

export function buildPdfHighlightTerms(quote) {
  const normalized = normalizePdfSearchText(quote)
  if (!normalized) {
    return []
  }

  return [...new Set(
    normalized
      .split(' ')
      .map((term) => term.trim())
      .filter((term) => term.length >= 3)
  )]
}

export function findHighlightedTextIndexes(items = [], quote = '') {
  const normalizedQuote = normalizePdfSearchText(quote)
  if (!normalizedQuote) {
    return []
  }

  const normalizedItems = items.map((item) => normalizePdfSearchText(item?.str || ''))
  for (let start = 0; start < normalizedItems.length; start += 1) {
    if (!normalizedItems[start]) {
      continue
    }

    const indexes = []
    let combined = ''
    for (let end = start; end < normalizedItems.length; end += 1) {
      const current = normalizedItems[end]
      if (!current) {
        continue
      }

      indexes.push(end)
      combined = combined ? `${combined} ${current}` : current

      if (combined.includes(normalizedQuote)) {
        return indexes
      }

      if (combined.length > normalizedQuote.length + 48) {
        break
      }
    }
  }

  const terms = new Set(buildPdfHighlightTerms(quote))
  let bestIndexes = []
  let currentIndexes = []

  function commitCurrentIndexes() {
    if (currentIndexes.length > bestIndexes.length) {
      bestIndexes = [...currentIndexes]
    }
    currentIndexes = []
  }

  normalizedItems.forEach((item, index) => {
    const matches = item && [...terms].some((term) => item.includes(term))
    if (matches) {
      currentIndexes.push(index)
      return
    }
    commitCurrentIndexes()
  })

  commitCurrentIndexes()
  return bestIndexes
}
