export function parseFormulaDataUrl(dataUrl, fallbackMimeType = 'image/png') {
  const [meta, base64Payload = ''] = String(dataUrl || '').split(',', 2)
  const mimeType = meta.match(/^data:(.*?);base64$/i)?.[1] || fallbackMimeType

  return {
    mimeType,
    base64Payload,
  }
}
