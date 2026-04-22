import { describe, expect, it } from 'vitest'
import { parseFormulaDataUrl } from './formulaImage'

describe('formulaImage', () => {
  it('extracts mime type and base64 payload from a data url', () => {
    expect(parseFormulaDataUrl('data:image/png;base64,abc123', 'image/jpeg')).toEqual({
      mimeType: 'image/png',
      base64Payload: 'abc123',
    })
  })

  it('falls back to the provided mime type when metadata is missing', () => {
    expect(parseFormulaDataUrl('abc123', 'image/jpeg')).toEqual({
      mimeType: 'image/jpeg',
      base64Payload: '',
    })
  })
})
