export function shouldTriggerAiComment(content) {
  return /(^|\s)@AI\b/i.test(content || '')
}

export function buildQuickSelectionActions(selectedText) {
  if (!String(selectedText || '').trim()) {
    return []
  }

  return [
    { key: 'explain', label: 'AI 解释', tool: 'explain' },
    { key: 'translate', label: 'AI 翻译', tool: 'translate' },
  ]
}
