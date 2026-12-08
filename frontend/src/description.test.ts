import { describe, expect, it } from 'vitest'
import { csrfToken } from './api'
import { splitDescription } from './description'
import { buildReport } from './report'

describe('splitDescription', () => {
  it('keeps the first sentence and the likely subject in the summary', () => {
    expect(splitDescription('A bright image. The image is square. The scene may include a mug.')).toEqual({
      summary: 'A bright image. The scene may include a mug.',
      extra: ['The image is square.'],
    })
  })

  it('keeps text found in a picture in one piece', () => {
    expect(splitDescription('The image contains the text “STOP. LOOK.”. A road sign.')).toEqual({
      summary: 'The image contains the text “STOP. LOOK.”.',
      extra: ['A road sign.'],
    })
  })
})

describe('csrfToken', () => {
  it('reads the token from among other cookies', () => {
    expect(csrfToken('a=1; XSRF-TOKEN=abc%3D; b=2')).toBe('abc=')
    expect(csrfToken('a=1')).toBeUndefined()
  })
})

describe('buildReport', () => {
  it('counts descriptions with text and never treats user data as HTML', () => {
    const html = buildReport('<b>me</b>', [
      { id: 1, fileName: '<script>.png', description: 'The image contains the text "HI".', createdAt: '2026-01-02T03:04:00Z' },
    ], new Date())
    expect(html).toContain('<strong>1</strong>with text found')
    expect(html).toContain('&lt;script&gt;.png')
    expect(html).not.toContain('<script>')
    expect(html).not.toContain('<b>me</b>')
  })
})
