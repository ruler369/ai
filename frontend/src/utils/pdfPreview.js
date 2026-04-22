export function buildPdfPreviewUrl(previewUrl, page) {
  const baseUrl = String(previewUrl || '').replace(/#page=\d+$/i, '')
  const targetPage = Number(page)
  if (!baseUrl || !Number.isInteger(targetPage) || targetPage <= 0) {
    return baseUrl
  }
  return `${baseUrl}#page=${targetPage}`
}

export function buildPdfSelectionLocator(page) {
  const parsedPage = Number(page)
  return Number.isInteger(parsedPage) && parsedPage > 0 ? `p.${parsedPage} selected text` : 'pdf selected text'
}

export function resolveCitationPage(citation = {}) {
  if (Number.isInteger(citation.page) && citation.page > 0) {
    return citation.page
  }

  const locatorMatch = String(citation.locator || '').match(/p\.(\d+)/i)
  if (!locatorMatch) {
    return null
  }

  const parsedPage = Number(locatorMatch[1])
  return Number.isInteger(parsedPage) && parsedPage > 0 ? parsedPage : null
}
