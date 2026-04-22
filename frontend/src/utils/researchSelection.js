export function normalizeSelectedText(text) {
  return (text || '').replace(/\s+/g, ' ').trim()
}

export function buildSelectionLocator(previewText, selectedText) {
  const normalizedSelection = normalizeSelectedText(selectedText)
  if (!normalizedSelection) {
    return 'selection'
  }

  const paragraphs = String(previewText || '')
    .split(/\n\s*\n/)
    .map((paragraph) => normalizeSelectedText(paragraph))
    .filter(Boolean)

  const index = paragraphs.findIndex((paragraph) => paragraph.includes(normalizedSelection))
  return index >= 0 ? `paragraph ${index + 1}` : 'selection'
}
