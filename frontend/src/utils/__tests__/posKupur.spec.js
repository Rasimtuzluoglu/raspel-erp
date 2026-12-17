import { describe, it, expect } from 'vitest'
import {
  KUPURLER,
  bosKupurModeli,
  kupurModeliNormalize,
  kupurToplam,
  kupurSatirlari,
  kupurPayload,
  kupurEtiketi,
  farkHesapla,
  farkDurumu,
  farkAciklamaGecerli,
  kupurRaporSatirlari
} from '../posKupur.js'

describe('posKupur — kupur modeli ve toplam', () => {
  it('10 birim buyukten kucuge tanimli, bos model sifir adetli', () => {
    expect(KUPURLER).toEqual([200, 100, 50, 20, 10, 5, 1, 0.5, 0.25, 0.1])
    const model = bosKupurModeli()
    expect(model).toHaveLength(10)
    expect(model.every((s) => s.adet === 0)).toBe(true)
  })

  it('kurus hassasiyeti: 0.10 x 3 + 0.25 x 2 = 0.80 (float kaymasi yok)', () => {
    const model = bosKupurModeli().map((s) => ({
      ...s,
      adet: s.kupur === 0.1 ? 3 : s.kupur === 0.25 ? 2 : 0
    }))
    expect(kupurToplam(model)).toBe(0.8)
    expect(kupurToplam([{ kupur: 200, adet: 2 }, { kupur: 0.25, adet: 3 }])).toBe(400.75)
  })

  it('normalize dizi ve nesne girdisini sirali/tam modele cevirir', () => {
    const dizi = kupurModeliNormalize([{ kupur: 50, adet: 2 }, { kupur: 1, adet: '3' }])
    expect(dizi).toHaveLength(10)
    expect(dizi.find((s) => s.kupur === 50).adet).toBe(2)
    expect(dizi.find((s) => s.kupur === 1).adet).toBe(3)
    expect(dizi.find((s) => s.kupur === 200).adet).toBe(0)

    const nesne = kupurModeliNormalize({ 100: 1, 0.5: 4 })
    expect(nesne.find((s) => s.kupur === 100).adet).toBe(1)
    expect(nesne.find((s) => s.kupur === 0.5).adet).toBe(4)

    expect(kupurModeliNormalize(null).every((s) => s.adet === 0)).toBe(true)
  })

  it('negatif / ondalik / gecersiz adetler guvenli sekilde ele alinir', () => {
    expect(kupurModeliNormalize([{ kupur: 200, adet: -5 }, { kupur: 100, adet: 2.9 }]))
      .toEqual(expect.arrayContaining([
        { kupur: 200, adet: 0 },
        { kupur: 100, adet: 2 }
      ]))
    expect(kupurToplam([{ kupur: 50, adet: -1 }])).toBe(0)
    expect(kupurToplam(null)).toBe(0)
  })

  it('satir gorunumu ve payload: yalnizca adet > 0 kalemler', () => {
    const model = bosKupurModeli().map((s) => ({
      ...s,
      adet: s.kupur === 200 ? 1 : s.kupur === 0.1 ? 3 : 0
    }))
    const satirlar = kupurSatirlari(model)
    expect(satirlar.find((s) => s.kupur === 200).tutar).toBe(200)
    expect(satirlar.find((s) => s.kupur === 0.1).tutar).toBe(0.3)
    expect(kupurPayload(model)).toEqual([{ kupur: 200, adet: 1 }, { kupur: 0.1, adet: 3 }])
    expect(kupurPayload(bosKupurModeli())).toBeNull()
  })
})

describe('posKupur — fark ve aciklama', () => {
  it('farkHesapla kurus yuvarlar', () => {
    expect(farkHesapla(100.1, 99.9)).toBe(0.2)
    expect(farkHesapla(1000, 1000)).toBe(0)
    expect(farkHesapla(950, 1000)).toBe(-50)
  })

  it('farkDurumu sifir / eksik / fazla / gecersiz', () => {
    expect(farkDurumu(0)).toBe('sifir')
    expect(farkDurumu(-0.1)).toBe('eksik')
    expect(farkDurumu(0.5)).toBe('fazla')
    expect(farkDurumu(null)).toBeNull()
    expect(farkDurumu(undefined)).toBeNull()
    expect(farkDurumu('abc')).toBeNull()
  })

  it('farkAciklamaGecerli: trim sonrasi en az 3 karakter', () => {
    expect(farkAciklamaGecerli('')).toBe(false)
    expect(farkAciklamaGecerli('   ')).toBe(false)
    expect(farkAciklamaGecerli('ab')).toBe(false)
    expect(farkAciklamaGecerli(' abc ')).toBe(true)
    expect(farkAciklamaGecerli(null)).toBe(false)
  })
})

describe('posKupur — rapor tablosu ve etiket', () => {
  it('kupurRaporSatirlari iki tarafta da 0 olan birimleri gizler', () => {
    const satirlar = kupurRaporSatirlari(
      [{ kupur: 200, adet: 2 }, { kupur: 50, adet: 1 }],
      [{ kupur: 200, adet: 1 }, { kupur: 20, adet: 3 }]
    )
    expect(satirlar).toEqual([
      { kupur: 200, acilis: 2, kapanis: 1 },
      { kupur: 50, acilis: 1, kapanis: 0 },
      { kupur: 20, acilis: 0, kapanis: 3 }
    ])
    expect(kupurRaporSatirlari(null, null)).toEqual([])
  })

  it('kupurEtiketi tam sayiyi kisa, kesirli birimleri sabit 2 ondalikla yazar', () => {
    expect(kupurEtiketi(200)).toBe('200 ₺')
    expect(kupurEtiketi(5)).toBe('5 ₺')
    expect(kupurEtiketi(0.5)).toContain('0,50 ₺')
    expect(kupurEtiketi(0.25)).toContain('0,25 ₺')
    expect(kupurEtiketi(0.1)).toContain('0,10 ₺')
  })
})
