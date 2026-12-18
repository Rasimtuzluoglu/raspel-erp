import { describe, it, expect, vi } from 'vitest'
import { ref } from 'vue'
import { usePosSepet } from '../usePosSepet.js'

/**
 * Terazi barkodu satirlari — usePosSepet davranis testleri.
 * Gomulu kg (0.234 gibi) adim yuvarlamasina takilmamali; gomulu fiyat kilitli
 * olmali; ayni PLU farkli gomulu fiyatla ayri satir acmali.
 */

const urun = (ek = {}) => ({
  id: 1,
  ad: 'Elma',
  stokKodu: 'ELM-1',
  barkod: '8690000000001',
  satisFiyati: 40,
  fiyat: 40,
  miktar: 100,
  birim: 'Kg',
  kdvOrani: 10,
  birimHacim: 1,
  agirlik: 0,
  teraziTipi: 'AGIRLIK',
  pluKodu: '12345',
  ...ek
})

const kur = () => {
  const bildir = { uyari: vi.fn(), basarili: vi.fn(), hata: vi.fn() }
  const seciliMusteri = ref(null)
  const urunFiyatlariniYukleTek = vi.fn().mockResolvedValue([{ ad: 'Toptan', fiyat: 30 }])
  const cariUrunFiyatGecmisi = vi.fn().mockResolvedValue({ data: { sonFiyat: 99, gecmis: [] } })
  const sepet = usePosSepet({
    t: (k, p) => (p ? `${k}:${JSON.stringify(p)}` : k),
    bildir,
    seciliMusteri,
    urunFiyatlariniYukleTek,
    cariUrunFiyatGecmisi
  })
  return { ...sepet, bildir, seciliMusteri, urunFiyatlariniYukleTek, cariUrunFiyatGecmisi }
}

describe('usePosSepet - terazi barkodu', () => {
  it('AGIRLIK: gomulu kg degeri 0.5 adimina yuvarlanmaz', async () => {
    const s = kur()
    await s.sepeteEkle(urun(), 1, {
      terazi: true,
      tip: 'AGIRLIK',
      plu: '12345',
      birimFiyat: 40,
      birim: 'kg',
      sabitMiktar: 0.234,
      fiyatTipi: 'Terazi'
    })
    expect(s.sepet.value).toHaveLength(1)
    expect(s.sepet.value[0].miktar).toBe(0.234)
    expect(s.sepet.value[0].birim).toBe('kg')
    expect(s.sepet.value[0].fiyat).toBe(40)
    expect(s.sepet.value[0].fiyatTipi).toBe('Terazi')
    expect(s.sepet.value[0].terazi).toMatchObject({
      tip: 'AGIRLIK',
      plu: '12345',
      fiyatKilitli: true,
      miktarKilitli: true
    })
    // Fiyat listesi zenginlestirmesi gomulu fiyati ezmez.
    expect(s.urunFiyatlariniYukleTek).not.toHaveBeenCalled()
  })

  it('FIYAT: miktar serbest, birim fiyat gomulu ve kilitli', async () => {
    const s = kur()
    const u = urun({ id: 2, ad: 'Kestane', teraziTipi: 'FIYAT', satisFiyati: 10 })
    await s.sepeteEkle(u, 2, {
      terazi: true,
      tip: 'FIYAT',
      plu: '54321',
      birimFiyat: 12.5,
      birim: 'adet',
      fiyatTipi: 'Terazi'
    })
    expect(s.sepet.value[0].miktar).toBe(2)
    expect(s.sepet.value[0].fiyat).toBe(12.5)
    expect(s.sepet.value[0].fiyatlar).toEqual([{ ad: 'Terazi', fiyat: 12.5 }])
    expect(s.sepet.value[0].terazi.miktarKilitli).toBe(false)
    expect(s.sepet.value[0].terazi.fiyatKilitli).toBe(true)
  })

  it('ayni PLU ayni gomulu fiyatla birlesir, farkli fiyatla ayri satir olur', async () => {
    const s = kur()
    const u = urun({ id: 3, teraziTipi: 'FIYAT' })
    const sec = (fiyat) => ({
      terazi: true,
      tip: 'FIYAT',
      plu: '12345',
      birimFiyat: fiyat,
      birim: 'adet',
      fiyatTipi: 'Terazi'
    })
    await s.sepeteEkle(u, 1, sec(12.5))
    await s.sepeteEkle(u, 1, sec(12.5))
    expect(s.sepet.value).toHaveLength(1)
    expect(s.sepet.value[0].miktar).toBe(2)

    await s.sepeteEkle(u, 1, sec(15))
    expect(s.sepet.value).toHaveLength(2)
    expect(s.sepet.value[1].fiyat).toBe(15)
  })

  it('stok 0 olsa da terazi satiri uyariyla sepete eklenir (backend satista dogrular)', async () => {
    const s = kur()
    await s.sepeteEkle(urun({ id: 4, miktar: 0 }), 1, {
      terazi: true,
      tip: 'AGIRLIK',
      birimFiyat: 40,
      birim: 'kg',
      sabitMiktar: 0.5,
      fiyatTipi: 'Terazi'
    })
    expect(s.sepet.value).toHaveLength(1)
    expect(s.bildir.uyari).toHaveBeenCalledWith(expect.stringContaining('hizliSatis.teraziStokAsimi'))
  })

  it('AGIRLIK satirinda miktar degistirme kilitli, kopyalama engelli', async () => {
    const s = kur()
    await s.sepeteEkle(urun({ id: 5 }), 1, {
      terazi: true,
      tip: 'AGIRLIK',
      birimFiyat: 40,
      birim: 'kg',
      sabitMiktar: 0.75,
      fiyatTipi: 'Terazi'
    })
    const sonuc = s.miktarDegistir(0, 2)
    expect(sonuc.uygulandi).toBe(false)
    expect(s.sepet.value[0].miktar).toBe(0.75)
    expect(s.satiriCogalt(0)).toBe(false)
    expect(s.sepet.value).toHaveLength(1)
    expect(s.bildir.uyari).toHaveBeenCalledWith(expect.stringContaining('hizliSatis.teraziCogaltilamaz'))
  })

  it('musteri fiyat gecmisi terazi satirinin gomulu fiyatini ezmez', async () => {
    const s = kur()
    await s.sepeteEkle(urun({ id: 6, teraziTipi: 'FIYAT' }), 1, {
      terazi: true,
      tip: 'FIYAT',
      birimFiyat: 12.5,
      birim: 'adet',
      fiyatTipi: 'Terazi'
    })
    s.seciliMusteri.value = { id: 9 }
    await s.sepeteCariFiyatUygula()
    expect(s.sepet.value[0].fiyat).toBe(12.5)
    expect(s.cariUrunFiyatGecmisi).not.toHaveBeenCalled()
  })
})
