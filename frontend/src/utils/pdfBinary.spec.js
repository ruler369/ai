import { describe, expect, it } from 'vitest'
import { hasPdfSignature, normalizePdfBlob } from './pdfBinary'

describe('pdfBinary', () => {
  it('detects PDF signature from binary bytes', async () => {
    const blob = new Blob(['%PDF-1.7\nsample'], { type: '' })
    await expect(hasPdfSignature(blob)).resolves.toBe(true)
  })

  it('normalizes PDF blob type when server omits content type', async () => {
    const blob = new Blob(['%PDF-1.7\nsample'], { type: '' })
    const normalized = await normalizePdfBlob(blob)
    expect(normalized.type).toBe('application/pdf')
  })

  it('rejects non-PDF binary payload', async () => {
    const blob = new Blob(['{"message":"not pdf"}'], { type: 'application/json' })
    await expect(normalizePdfBlob(blob)).rejects.toThrow('Downloaded file is not a valid PDF document.')
  })
})
