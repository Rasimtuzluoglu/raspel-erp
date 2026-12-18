import { describe, it, expect } from 'vitest'
import {
  kodNormalle,
  sayi,
  kurusYuvarla,
  yerelManuelIndirim,
  hesaplaPayloadUret,
  onizlemeImzasi,
  yerelOnayGerekli,
  cevrimdisiEngelNedeni,
  faturaKampanyaAlanlari
} from '../posKampanya.js'

describe('posKampanya — yardimcilar', () => {
  it('kodNormalle trim + buyuk harf (bos -> bos string)', () => {
    expect(kodNormalle('  indirim10 ')).toBe('INDIRIM10')
    expect(kodNormalle(null)).toBe('')
    expect(kodNormalle(undefined)).toBe('')
  })

  it('sayi ve kurusYuvarla guvenli', () => {
    expect(sayi('12.345')).toBe(12.345)
    expect(sayi('abc')).toBe(0)
    expect(kurusYuvarla(10.005)).toBe(10.01)
    expect(kurusYuvarla(0.1 + 0.2)).toBe(0.3)
  })

  it('yerelManuelIndirim tutar/yuzde ve sinirlar', () => {
    expect(yerelManuelIndirim({ toplam: 1000, indirimTipi: 'tutar', indirimDegeri: 100 })).toBe(100)
    expect(yerelManuelIndirim({ toplam: 1000, indirimTipi: 'tutar', indirimDegeri: 5000 })).toBe(1000)
    expect(yerelManuelIndirim({ toplam: 1000, indirimTipi: 'yuzde', indirimDegeri: 25 })).toBe(250)
    expect(yerelManuelIndirim({ toplam: 1000, indirimTipi: 'yuzde', indirimDegeri: 500 })).toBe(1000)
    expect(yerelManuelIndirim({ toplam: 1000, indirimTipi: 'tutar', indirimDegeri: 0 })).toBe(0)
    expect(yerelManuelIndirim({ toplam: 0, indirimTipi: 'yuzde', indirimDegeri: 10 })).toBe(0)
  })
})

describe('posKampanya — hesapla payload / imza', () => {
  const sepet = [
    { id: 1, miktar: 2, fiyat: 10.5, kdvOrani: 20 },
    { id: 2, miktar: 1, fiyat: 5, kdvOrani: 10 }
  ]

  it('kalemleri stokId/adet/birimFiyat/kdvOrani bicimine cevirir', () => {
    const p = hesaplaPayloadUret({ sepet, manuelIndirim: 0 })
    expect(p).toEqual({
      kalemler: [
        { stokId: 1, adet: 2, birimFiyat: 10.5, kdvOrani: 20 },
        { stokId: 2, adet: 1, birimFiyat: 5, kdvOrani: 10 }
      ]
    })
    expect('kuponKodu' in p).toBe(false)
    expect('hediyeCekiKodu' in p).toBe(false)
    expect('manuelIndirim' in p).toBe(false)
  })

  it('kodlari normalize eder, manuel indirimi iki haneye yuvarlar', () => {
    const p = hesaplaPayloadUret({
      sepet,
      kuponKodu: '  kod-1 ',
      hediyeCekiKodu: ' cek 2 ',
      manuelIndirim: 12.346
    })
    expect(p.kuponKodu).toBe('KOD-1')
    expect(p.hediyeCekiKodu).toBe('CEK 2')
    expect(p.manuelIndirim).toBe(12.35)
  })

  it('onizlemeImzasi bosluk/harf farkina duyarli degil, deger farkina duyarli', () => {
    const a = onizlemeImzasi({ sepet, kuponKodu: 'abc', manuelIndirim: 0 })
    const b = onizlemeImzasi({ sepet, kuponKodu: '  ABC ', manuelIndirim: 0 })
    const c = onizlemeImzasi({ sepet, kuponKodu: 'abc', manuelIndirim: 5 })
    const d = onizlemeImzasi({ sepet: [{ ...sepet[0], miktar: 3 }, sepet[1]], kuponKodu: 'abc' })
    expect(a).toBe(b)
    expect(a).not.toBe(c)
    expect(a).not.toBe(d)
  })
})

describe('posKampanya — yerelOnayGerekli (backend >= kuraliyla ayni)', () => {
  const ayarlar = { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 20 }

  it('ayarlar yoksa null (bilinmiyor)', () => {
    expect(yerelOnayGerekli({ manuelIndirim: 100, araToplam: 1000, ayarlar: null })).toBeNull()
  })

  it('manuel indirim 0 ise onay gerekmez', () => {
    expect(yerelOnayGerekli({ manuelIndirim: 0, araToplam: 1000, ayarlar })).toBe(false)
  })

  it('tutar esigine ESIT veya uzeri onay gerektirir', () => {
    expect(yerelOnayGerekli({ manuelIndirim: 99.99, araToplam: 1000, ayarlar })).toBe(false)
    expect(yerelOnayGerekli({ manuelIndirim: 100, araToplam: 1000, ayarlar })).toBe(true)
    expect(yerelOnayGerekli({ manuelIndirim: 150, araToplam: 1000, ayarlar })).toBe(true)
  })

  it('yuzde esigi (>=) onay gerektirir; oran 2 haneye yuvarlanir (backend gibi)', () => {
    // Tutar esigi devre disi; ara toplam 1000, yuzde esigi 20
    const sadeceYuzde = { yoneticiOnayEsigiTutar: 0, yoneticiOnayEsigiYuzde: 20 }
    expect(yerelOnayGerekli({ manuelIndirim: 199.9, araToplam: 1000, ayarlar: sadeceYuzde })).toBe(false)
    expect(yerelOnayGerekli({ manuelIndirim: 200, araToplam: 1000, ayarlar: sadeceYuzde })).toBe(true)
    // 199.99 / 1000 = %19.999 -> 2 hane %20.00 (backend de ayni yuvarlamayi yapar)
    expect(yerelOnayGerekli({ manuelIndirim: 199.99, araToplam: 1000, ayarlar: sadeceYuzde })).toBe(true)
  })

  it('0 olan kural devre disidir', () => {
    expect(
      yerelOnayGerekli({
        manuelIndirim: 5000,
        araToplam: 1000,
        ayarlar: { yoneticiOnayEsigiTutar: 0, yoneticiOnayEsigiYuzde: 0 }
      })
    ).toBe(false)
    expect(
      yerelOnayGerekli({
        manuelIndirim: 200,
        araToplam: 1000,
        ayarlar: { yoneticiOnayEsigiTutar: 0, yoneticiOnayEsigiYuzde: 20 }
      })
    ).toBe(true)
    expect(
      yerelOnayGerekli({
        manuelIndirim: 100,
        araToplam: 1000,
        ayarlar: { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 0 }
      })
    ).toBe(true)
  })
})

describe('posKampanya — cevrimdisiEngelNedeni', () => {
  const ayarlar = { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 20 }

  it('kupon / hediye kodu girilmisse kuyruk engellenir', () => {
    expect(cevrimdisiEngelNedeni({ kuponKodu: 'A1' })).toBe('hizliSatis.cevrimdisiKuponEngel')
    expect(cevrimdisiEngelNedeni({ hediyeCekiKodu: 'C1' })).toBe(
      'hizliSatis.cevrimdisiHediyeCekiEngel'
    )
  })

  it('yonetici onayi gerekiyorsa engellenir', () => {
    expect(cevrimdisiEngelNedeni({ onayGerekli: true, ayarlar })).toBe(
      'hizliSatis.cevrimdisiYoneticiOnayEngel'
    )
  })

  it('manuel indirim esik altindaysa engel yok (normal offline satis)', () => {
    expect(
      cevrimdisiEngelNedeni({ manuelIndirim: 50, araToplam: 1000, ayarlar })
    ).toBeNull()
    expect(
      cevrimdisiEngelNedeni({ manuelIndirim: 0, araToplam: 1000, ayarlar })
    ).toBeNull()
  })

  it('esik asilirsa / esikler bilinmiyorsa engellenir', () => {
    expect(
      cevrimdisiEngelNedeni({ manuelIndirim: 100, araToplam: 1000, ayarlar })
    ).toBe('hizliSatis.cevrimdisiYoneticiOnayEngel')
    expect(
      cevrimdisiEngelNedeni({ manuelIndirim: 10, araToplam: 1000, ayarlar: null })
    ).toBe('hizliSatis.cevrimdisiIndirimOnayEngel')
  })

  it('puan kullanimi ve veresiye cevrimdisi kuyrukta engellenir', () => {
    expect(
      cevrimdisiEngelNedeni({ sadakatKullanPuan: 5, araToplam: 1000, ayarlar })
    ).toBe('hizliSatis.cevrimdisiPuanEngel')
    expect(
      cevrimdisiEngelNedeni({ veresiye: true, araToplam: 1000, ayarlar })
    ).toBe('hizliSatis.cevrimdisiVeresiyeEngel')
    expect(
      cevrimdisiEngelNedeni({ sadakatKullanPuan: 0, veresiye: false, araToplam: 1000, ayarlar })
    ).toBeNull()
  })
})

describe('posKampanya — faturaKampanyaAlanlari', () => {
  const onizleme = {
    kampanyaUygula: true,
    yoneticiOnayiGerekli: false,
    kupon: { kod: 'K1', gecerli: true, uygulandi: true },
    hediyeCeki: { kod: 'C1', gecerli: true, kullanilacakTutar: 25 }
  }

  it('onizleme taze degilse hicbir alan gonderilmez', () => {
    expect(
      faturaKampanyaAlanlari({
        onizleme,
        onizlemeGecerli: false,
        onayToken: 'tok',
        onayTokenGecerli: true
      })
    ).toEqual({})
  })

  it('taze onizlemede kampanyaUygula true; gecerli kupon/hediye eklenir', () => {
    expect(faturaKampanyaAlanlari({ onizleme, onizlemeGecerli: true })).toEqual({
      kampanyaUygula: true,
      kuponKodu: 'K1',
      hediyeCekiKodu: 'C1'
    })
  })

  it('kampanya uygulanmasa bile taze onizlemede kampanyaUygula true gonderilir', () => {
    const alanlar = faturaKampanyaAlanlari({
      onizleme: { kampanyalar: [] },
      onizlemeGecerli: true
    })
    expect(alanlar).toEqual({ kampanyaUygula: true })
  })

  it('gecersiz / uygulanmamis kupon ve sifir hediye ceki gonderilmez', () => {
    expect(
      faturaKampanyaAlanlari({
        onizleme: {
          kupon: { kod: 'K1', gecerli: true, uygulandi: false },
          hediyeCeki: { kod: 'C1', gecerli: true, kullanilacakTutar: 0 }
        },
        onizlemeGecerli: true
      })
    ).toEqual({ kampanyaUygula: true })

    expect(
      faturaKampanyaAlanlari({
        onizleme: {
          kupon: { kod: 'K1', gecerli: false, uygulandi: false },
          hediyeCeki: { kod: 'C1', gecerli: false, kullanilacakTutar: 10 }
        },
        onizlemeGecerli: true
      })
    ).toEqual({ kampanyaUygula: true })
  })

  it('yonetici onayi gerekiyorsa yalniz gecerli token eklenir', () => {
    const onayli = { ...onizleme, yoneticiOnayiGerekli: true }
    expect(
      faturaKampanyaAlanlari({
        onizleme: onayli,
        onizlemeGecerli: true,
        onayToken: 'tok-1',
        onayTokenGecerli: true
      })
    ).toMatchObject({ yoneticiOnayToken: 'tok-1' })

    expect(
      faturaKampanyaAlanlari({
        onizleme: onayli,
        onizlemeGecerli: true,
        onayToken: 'tok-1',
        onayTokenGecerli: false
      })
    ).not.toHaveProperty('yoneticiOnayToken')
  })

  it('onay gerekmediginde token gonderilmez', () => {
    expect(
      faturaKampanyaAlanlari({
        onizleme: { ...onizleme, yoneticiOnayiGerekli: false },
        onizlemeGecerli: true,
        onayToken: 'tok-1',
        onayTokenGecerli: true
      })
    ).not.toHaveProperty('yoneticiOnayToken')
  })
})
