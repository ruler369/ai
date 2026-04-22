const PDF_SIGNATURE = [0x25, 0x50, 0x44, 0x46, 0x2d] // %PDF-

function isBlobPayload(value) {
  return typeof Blob !== 'undefined' && value instanceof Blob
}

function hasPdfMimeType(blob) {
  return String(blob?.type || '').toLowerCase().includes('pdf')
}

export async function hasPdfSignature(blob) {
  if (!isBlobPayload(blob) || blob.size < PDF_SIGNATURE.length) {
    return false
  }

  const headerBuffer = await blob.slice(0, PDF_SIGNATURE.length).arrayBuffer()
  const headerBytes = new Uint8Array(headerBuffer)
  return PDF_SIGNATURE.every((byte, index) => headerBytes[index] === byte)
}

export async function normalizePdfBlob(blob) {
  if (!isBlobPayload(blob) || blob.size <= 0) {
    throw new Error('Downloaded file is empty.')
  }

  if (hasPdfMimeType(blob)) {
    return blob
  }

  if (!(await hasPdfSignature(blob))) {
    throw new Error('Downloaded file is not a valid PDF document.')
  }

  return new Blob([blob], { type: 'application/pdf' })
}
