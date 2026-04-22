const SOURCE_BLOCK_PATTERN = /\n\nSource:\s*(p\.\d+(?:\s+[^\n-]+)?)\s+-\s+([^\n]+)/i

export function splitCommentContent(content) {
  const text = String(content || '').trim()
  if (!text) {
    return {
      bodyMarkdown: '',
      source: null,
    }
  }

  const match = text.match(SOURCE_BLOCK_PATTERN)
  if (!match) {
    return {
      bodyMarkdown: text,
      source: null,
    }
  }

  return {
    bodyMarkdown: text.replace(SOURCE_BLOCK_PATTERN, '').trim(),
    source: {
      locator: match[1].trim(),
      quote: match[2].trim(),
    },
  }
}

export function normalizeCommentMarkdown(content) {
  const { bodyMarkdown, source } = splitCommentContent(content)
  if (!source) {
    return bodyMarkdown
  }

  return `${bodyMarkdown}\n\n**Source**: ${source.locator}\n\n> ${source.quote}`.trim()
}
