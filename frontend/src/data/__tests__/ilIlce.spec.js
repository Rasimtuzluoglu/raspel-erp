import { describe, it, expect } from 'vitest'
import { IL_ILCE, IL_ADLARI, ilceListesi } from '../ilIlce.js'

describe('il/ilce veri kaynagi', () => {
  it('81 il ve 973 ilce icerir', () => {
    expect(IL_ADLARI).toHaveLength(81)
    expect(IL_ILCE).toHaveLength(81)
    expect(IL_ILCE.reduce((toplam, x) => toplam + x.ilceler.length, 0)).toBe(973)
  })

  it('il adlari tekildir ve Turkce alfabetik siradadir', () => {
    expect(new Set(IL_ADLARI).size).toBe(81)
    const sirali = [...IL_ADLARI].sort((a, b) => a.localeCompare(b, 'tr'))
    expect([...IL_ADLARI]).toEqual(sirali)
  })

  it('her ilin en az bir ilcesi vardir, ilce adlari tekildir', () => {
    for (const { il, ilceler } of IL_ILCE) {
      expect(ilceler.length, il).toBeGreaterThan(0)
      expect(new Set(ilceler).size, il).toBe(ilceler.length)
    }
  })

  it('bilinen il/ilce eslesmeleri dogrudur', () => {
    expect(IL_ADLARI).toContain('İstanbul')
    expect(IL_ADLARI).toContain('Ankara')
    expect(ilceListesi('İstanbul')).toContain('Kadıköy')
    expect(ilceListesi('Ankara')).toContain('Çankaya')
    expect(ilceListesi('İzmir')).toContain('Konak')
  })

  it('bilinmeyen il veya bos deger icin bos dizi doner', () => {
    expect(ilceListesi('Olmayan İl')).toEqual([])
    expect(ilceListesi('')).toEqual([])
    expect(ilceListesi(undefined)).toEqual([])
  })

  it('veri dondurulmustur (yanlislikla degistirilemez)', () => {
    expect(Object.isFrozen(IL_ILCE)).toBe(true)
    expect(Object.isFrozen(IL_ADLARI)).toBe(true)
    expect(Object.isFrozen(IL_ILCE[0].ilceler)).toBe(true)
  })
})
