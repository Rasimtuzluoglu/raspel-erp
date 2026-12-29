import { describe, it, expect } from 'vitest'
import {
  OTURUM_MAKS_MAKUL_MS,
  oturumKalanHesapla,
  oturumKalanMetni
} from '../oturumSayaci.js'

const SN = 1000
const DK = 60 * SN
const SA = 60 * DK
const GUN = 24 * SA

describe('oturumKalanHesapla', () => {
  it('gecerli bitis icin kalan sureyi dondurur', () => {
    expect(oturumKalanHesapla(1_000_000 + 5 * DK, 1_000_000)).toEqual({
      gecerli: true,
      kalanMs: 5 * DK
    })
  })

  it('gecmis bitis gecerli kabul edilir, kalan 0 olur', () => {
    expect(oturumKalanHesapla(1_000_000, 2_000_000)).toEqual({
      gecerli: true,
      kalanMs: 0
    })
  })

  it('8 gunden uzun sure gecersiz sayilir (saat sapmasi korumasi)', () => {
    const simdi = 1_700_000_000_000
    expect(oturumKalanHesapla(simdi + OTURUM_MAKS_MAKUL_MS + 1, simdi)).toEqual({
      gecerli: false,
      kalanMs: 0
    })
    // Tam 8 gun sinirda gecerlidir.
    expect(oturumKalanHesapla(simdi + OTURUM_MAKS_MAKUL_MS, simdi)).toEqual({
      gecerli: true,
      kalanMs: OTURUM_MAKS_MAKUL_MS
    })
  })

  it('null/undefined/NaN/sifir/negatif bitis gecersizdir', () => {
    for (const deger of [null, undefined, NaN, 0, -5]) {
      expect(oturumKalanHesapla(deger, 1_000_000)).toEqual({ gecerli: false, kalanMs: 0 })
    }
  })
})

describe('oturumKalanMetni', () => {
  it('dakika:saniye formati', () => {
    expect(oturumKalanMetni(59 * DK + 59 * SN)).toBe('59:59')
    expect(oturumKalanMetni(4 * DK + 9 * SN)).toBe('04:09')
    expect(oturumKalanMetni(0)).toBe('00:00')
  })

  it('saat formati en fazla 23:59:59 olur', () => {
    expect(oturumKalanMetni(23 * SA + 59 * DK + 59 * SN)).toBe('23:59:59')
    expect(oturumKalanMetni(GUN - SN)).toBe('23:59:59')
  })

  it('gun formati saat sinirini asla gecmez', () => {
    expect(oturumKalanMetni(GUN)).toBe('1g 00sa')
    expect(oturumKalanMetni((6 * 24 + 23) * SA)).toBe('6g 23sa')
    expect(oturumKalanMetni(7 * GUN)).toBe('7g 00sa')
    expect(oturumKalanMetni(7 * GUN + 23 * SA + 59 * DK)).toBe('7g 23sa')
  })

  it('negatif/NaN degerler 00:00 doner', () => {
    expect(oturumKalanMetni(-1000)).toBe('00:00')
    expect(oturumKalanMetni(NaN)).toBe('00:00')
    expect(oturumKalanMetni(undefined)).toBe('00:00')
    expect(oturumKalanMetni(null)).toBe('00:00')
  })
})
