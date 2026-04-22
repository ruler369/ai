export function formatCitationMeta(citation = {}) {
  const parts = []

  if (Number.isFinite(citation.page) && citation.page > 0) {
    parts.push(`p.${citation.page}`)
  }

  if (typeof citation.locator === 'string' && citation.locator.trim()) {
    parts.push(citation.locator.trim())
  }

  return parts.join(' / ') || 'source'
}

export function normalizeLibrarySearchResults(response) {
  if (!Array.isArray(response?.results)) {
    return []
  }

  return response.results.map((result) => ({
    ...result,
    citations: Array.isArray(result.citations) ? result.citations : [],
  }))
}
