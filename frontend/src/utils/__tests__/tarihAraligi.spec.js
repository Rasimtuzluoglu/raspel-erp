import { describe, it, expect } from 'vitest'
import { tarihAraligiGecersiz } from '../tarihAraligi.js'

describe('tarihAraligiGecersiz', () => {
  it('bos veya tek tarafli araligi gecerli sayar', () => {
    expect(tarihAraligiGecersiz(null, null)).toBe(false)
    expect(tarihAraligiGecersiz(new Date(2026, 0, 1), null)).toBe(false)
    expect(tarihAraligiGecersiz(null, new Date(2026, 0, 1))).toBe(false)
  })

  it('baslangic > bitis oldugunda true doner', () => {
    expect(tarihAraligiGecersiz(new Date(2026, 5, 10), new Date(2026, 5, 1))).toBe(true)
  })

  it('baslangic <= bitis oldugunda false doner', () => {
    expect(tarihAraligiGecersiz(new Date(2026, 5, 1), new Date(2026, 5, 1))).toBe(false)
    expect(tarihAraligiGecersiz(new Date(2026, 4, 1), new Date(2026, 5, 1))).toBe(false)
  })

  it('ISO string ve gecersiz degerleri dogru ele alir', () => {
    expect(tarihAraligiGecersiz('2026-12-31', '2026-01-01')).toBe(true)
    expect(tarihAraligiGecersiz('2026-01-01', '2026-12-31')).toBe(false)
    expect(tarihAraligiGecersiz('gecersiz', '2026-01-01')).toBe(false)
  })
})
