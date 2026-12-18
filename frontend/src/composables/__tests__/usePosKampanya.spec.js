import { describe, it, expect, beforeEach, vi } from 'vitest'
import { ref, computed, nextTick } from 'vue'

vi.mock('../../api/index.js', () => ({
  posKampanyaAPI: {
    hesapla: vi.fn(),
    yoneticiOnay: vi.fn(),
    ayarlarGet: vi.fn()
  }
}))

import { posKampanyaAPI } from '../../api/index.js'
import { usePosKampanya } from '../usePosKampanya.js'
import { onizlemeImzasi } from '../../utils/posKampanya.js'

const t = (k) => `[${k}]`

const urun = (ek = {}) => ({
  id: 1,
  miktar: 2,
  fiyat: 10,
  kdvOrani: 20,
  ...ek
})

const hesap = (ek = {}) => ({
  araToplam: 20,
  kampanyaIndirimi: 0,
  manuelIndirim: 0,
  hediyeCekiTutari: 0,
  genelToplam: 20,
  kampanyalar: [],
  kupon: null,
  hediyeCeki: null,
  satirIndirimleri: [],
  yoneticiOnayiGerekli: false,
  yoneticiOnayEsigiTutar: 100,
  yoneticiOnayEsigiYuzde: 20,
  manuelIndirimOrani: 0,
  ...ek
})

const kur = ({ sepet = [urun()], gecikmeMs = 0 } = {}) => {
  const sepetRef = ref(sepet)
  const toplam = computed(() => sepetRef.value.reduce((s, i) => s + i.miktar * i.fiyat, 0))
  const indirimTipi = ref('tutar')
  const indirimDegeri = ref(0)
  const k = usePosKampanya({
    t,
    sepet: sepetRef,
    toplam,
    indirimTipi,
    indirimDegeri,
    gecikmeMs
  })
  return { ...k, sepet: sepetRef, toplam, indirimTipi, indirimDegeri }
}

const bekle = async (ms = 15) => {
  await nextTick()
  await new Promise((r) => setTimeout(r, ms))
  await nextTick()
}

beforeEach(() => {
  vi.clearAllMocks()
  localStorage.clear()
  sessionStorage.clear()
  posKampanyaAPI.hesapla.mockResolvedValue({ data: hesap() })
  posKampanyaAPI.ayarlarGet.mockResolvedValue({
    data: { yoneticiOnayEsigiTutar: 100, yoneticiOnayEsigiYuzde: 20 }
  })
})

describe('usePosKampanya — onizleme', () => {
  it('sepet doluyken debounce sonrasi hesapla cagrilir ve sonuc uygulanir', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({
        kampanyaIndirimi: 4,
        genelToplam: 16,
        kampanyalar: [{ id: 1, ad: 'Kampanya 1', indirimTutari: 4 }]
      })
    })
    const k = kur()
    await bekle()
    expect(posKampanyaAPI.hesapla).toHaveBeenCalledTimes(1)
    expect(posKampanyaAPI.hesapla).toHaveBeenCalledWith({
      kalemler: [{ stokId: 1, adet: 2, birimFiyat: 10, kdvOrani: 20 }]
    })
    expect(k.onizlemeDurumu.value).toBe('hazir')
    expect(k.onizlemeGecerli.value).toBe(true)
    expect(k.kampanyaIndirimi.value).toBe(4)
    expect(k.kampanyalar.value).toHaveLength(1)
    expect(k.odemeOnizlemesi.value).toMatchObject({
      kampanyaIndirimi: 4,
      genelToplam: 16,
      taze: true
    })
  })

  it('bos sepette hesapla cagrilmaz, durum bos kalir', async () => {
    const k = kur({ sepet: [] })
    await bekle()
    expect(posKampanyaAPI.hesapla).not.toHaveBeenCalled()
    expect(k.onizlemeDurumu.value).toBe('bos')
    expect(k.onizleme.value).toBeNull()
  })

  it('ag hatasinda onizleme sifirlanir ve cevrimdisi olur (kampanya uygulanmaz)', async () => {
    posKampanyaAPI.hesapla.mockRejectedValue(new Error('network'))
    const k = kur()
    await bekle()
    expect(k.onizlemeDurumu.value).toBe('cevrimdisi')
    expect(k.onizleme.value).toBeNull()
    expect(k.kampanyaIndirimi.value).toBe(0)
    expect(k.onizlemeGecerli.value).toBe(false)
    expect(k.sonOnizlemeHatasi.value).toBe('[hizliSatis.onizlemeHatasi]')
    k.kuponKodu.value = 'A1'
    await bekle()
    expect(k.cevrimdisiEngel()).toBe('hizliSatis.cevrimdisiKuponEngel')
  })

  it('sunucu hatasinda durum hata olur', async () => {
    posKampanyaAPI.hesapla.mockRejectedValue({ response: { status: 500, data: {} } })
    const k = kur()
    await bekle()
    expect(k.onizlemeDurumu.value).toBe('hata')
    expect(k.onizleme.value).toBeNull()
    expect(k.onizlemeGecerli.value).toBe(false)
  })

  it('gec gelen eski yanit yeni sonucu ezmez (istek sirasi)', async () => {
    const cozuculer = []
    posKampanyaAPI.hesapla.mockImplementation(
      () =>
        new Promise((resolve) => {
          cozuculer.push(resolve)
        })
    )
    const k = kur()
    await nextTick()
    await new Promise((r) => setTimeout(r, 0))
    expect(cozuculer).toHaveLength(1)

    k.indirimDegeri.value = 10
    await nextTick()
    await new Promise((r) => setTimeout(r, 0))
    expect(cozuculer).toHaveLength(2)

    cozuculer[1]({
      data: hesap({ kampanyaIndirimi: 20, manuelIndirim: 10, genelToplam: 70 })
    })
    await bekle(25)
    expect(k.kampanyaIndirimi.value).toBe(20)
    expect(k.onizlemeGecerli.value).toBe(true)

    cozuculer[0]({ data: hesap({ kampanyaIndirimi: 999, genelToplam: 0 }) })
    await bekle(10)
    expect(k.kampanyaIndirimi.value).toBe(20)
    expect(k.onizlemeGecerli.value).toBe(true)
  })

  it('onizlemeTazele taze sonuc varken yeniden istek atmaz', async () => {
    const k = kur()
    await bekle()
    expect(posKampanyaAPI.hesapla).toHaveBeenCalledTimes(1)
    const sonuc = await k.onizlemeTazele()
    expect(sonuc.ok).toBe(true)
    expect(posKampanyaAPI.hesapla).toHaveBeenCalledTimes(1)
  })
})

describe('usePosKampanya — kupon / hediye ceki', () => {
  it('kuponUygula kodu normalize eder ve taze onizleme alir', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({
        kampanyaIndirimi: 5,
        genelToplam: 15,
        kupon: { kod: 'INDIRIM10', gecerli: true, uygulandi: true, mesaj: null }
      })
    })
    const k = kur()
    await bekle()
    k.kuponKodu.value = ' indirim10 '
    await k.kuponUygula()
    await nextTick()
    expect(k.kuponKodu.value).toBe('INDIRIM10')
    expect(posKampanyaAPI.hesapla).toHaveBeenLastCalledWith({
      kalemler: [{ stokId: 1, adet: 2, birimFiyat: 10, kdvOrani: 20 }],
      kuponKodu: 'INDIRIM10'
    })
    expect(k.kuponSonuc.value).toMatchObject({ kod: 'INDIRIM10', uygulandi: true })
    expect(k.faturaAlanlari()).toEqual({
      kampanyaUygula: true,
      kuponKodu: 'INDIRIM10'
    })
  })

  it('gecerli ama uygulanmamis kupon faturada gonderilmez, durum bilgisi korunur', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({
        kupon: { kod: 'K1', gecerli: true, uygulandi: false, mesaj: 'Kupon bu sepet icin gecerli degil' }
      })
    })
    const k = kur()
    k.kuponKodu.value = 'k1'
    await k.kuponUygula()
    expect(k.kuponSonuc.value).toMatchObject({ gecerli: true, uygulandi: false })
    expect(k.faturaAlanlari()).toEqual({ kampanyaUygula: true })
  })

  it('hediye ceki yalnizca gecerli ve kullanilacak tutar > 0 ise gonderilir', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({
        hediyeCekiTutari: 12,
        genelToplam: 8,
        hediyeCeki: { kod: 'CEK5', gecerli: true, kullanilacakTutar: 12, kalanBakiye: 13 }
      })
    })
    const k = kur()
    await bekle()
    k.hediyeCekiKodu.value = ' cek5 '
    await k.hediyeCekiUygula()
    expect(k.hediyeCekiKodu.value).toBe('CEK5')
    expect(k.hediyeCekiTutari.value).toBe(12)
    expect(k.faturaAlanlari()).toEqual({
      kampanyaUygula: true,
      hediyeCekiKodu: 'CEK5'
    })
  })

  it('temizle kodu bosaltir ve onizlemeyi tazeler', async () => {
    const k = kur()
    await bekle()
    k.kuponKodu.value = 'A1'
    await k.kuponTemizle()
    expect(k.kuponKodu.value).toBe('')
    expect(posKampanyaAPI.hesapla).toHaveBeenLastCalledWith({
      kalemler: [{ stokId: 1, adet: 2, birimFiyat: 10, kdvOrani: 20 }]
    })
  })
})

describe('usePosKampanya — yonetici onayi', () => {
  it('taze onizlemede onay gerekliyse durum gerekli doner, token yoksa fatura alanlarina girmez', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ yoneticiOnayiGerekli: true })
    })
    const k = kur()
    k.indirimDegeri.value = 150
    await bekle()
    expect(k.yoneticiOnayiDurumu()).toEqual({ gerekli: true, bilinmiyor: false })
    expect(k.faturaAlanlari()).toEqual({ kampanyaUygula: true })
  })

  it('onayTokenAl tokeni yalniz bellekte tutar; fatura alanlarina ekler', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ yoneticiOnayiGerekli: true })
    })
    posKampanyaAPI.yoneticiOnay.mockResolvedValue({
      data: {
        onayToken: 'tok-gizli-123',
        kullaniciId: 9,
        kullaniciAd: 'mudur',
        gecerlilikSaniye: 300
      }
    })
    const k = kur()
    k.indirimDegeri.value = 150
    await bekle()
    const sonuc = await k.onayTokenAl({ kullaniciAdi: ' mudur ', sifre: 's3cret' })
    expect(sonuc).toEqual({ ok: true, kullaniciAd: 'mudur' })
    expect(posKampanyaAPI.yoneticiOnay).toHaveBeenCalledWith({
      kullaniciAdi: 'mudur',
      sifre: 's3cret'
    })
    expect(k.onayTokenGecerli.value).toBe(true)
    expect(k.faturaAlanlari()).toEqual({
      kampanyaUygula: true,
      yoneticiOnayToken: 'tok-gizli-123'
    })

    // Token ve sifre kalici depolara YAZILMAZ.
    const tumDepo = JSON.stringify({
      local: Object.fromEntries(Object.keys(localStorage).map((x) => [x, localStorage.getItem(x)])),
      session: Object.fromEntries(
        Object.keys(sessionStorage).map((x) => [x, sessionStorage.getItem(x)])
      )
    })
    expect(tumDepo).not.toContain('tok-gizli-123')
    expect(tumDepo).not.toContain('s3cret')
    // Bilesen state'inde sifre tutulmaz.
    for (const deger of Object.values(k)) {
      if (deger && typeof deger === 'object' && 'value' in deger) {
        expect(String(deger.value)).not.toContain('s3cret')
      }
    }
  })

  it('sepet/indirim imzasi degisince token gecersizlesir ve temizlenir', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ yoneticiOnayiGerekli: true })
    })
    posKampanyaAPI.yoneticiOnay.mockResolvedValue({
      data: { onayToken: 'tok-1', kullaniciId: 1, kullaniciAd: 'm', gecerlilikSaniye: 300 }
    })
    const k = kur({ sepet: [urun({ miktar: 10, fiyat: 100 })] })
    k.indirimDegeri.value = 150
    await bekle()
    await k.onayTokenAl({ kullaniciAdi: 'm', sifre: 'x' })
    expect(k.onayTokenGecerli.value).toBe(true)

    k.indirimDegeri.value = 160
    await nextTick()
    expect(k.onayToken.value).toBeNull()
    expect(k.onayTokenGecerli.value).toBe(false)
    expect(k.faturaAlanlari()).toEqual({})
  })

  it('onay suresi dolunca token temizlenir', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ yoneticiOnayiGerekli: true })
    })
    posKampanyaAPI.yoneticiOnay.mockResolvedValue({
      data: { onayToken: 'tok-kisa', kullaniciId: 1, kullaniciAd: 'm', gecerlilikSaniye: 0.02 }
    })
    const k = kur()
    k.indirimDegeri.value = 150
    await bekle()
    await k.onayTokenAl({ kullaniciAdi: 'm', sifre: 'x' })
    expect(k.onayTokenGecerli.value).toBe(true)
    await new Promise((r) => setTimeout(r, 40))
    expect(k.onayToken.value).toBeNull()
    expect(k.onayTokenGecerli.value).toBe(false)
  })

  it('bos bilgi / hatali sifre / cevrimdisi icin yerel hata mesaji doner', async () => {
    const k = kur()
    expect(await k.onayTokenAl({ kullaniciAdi: '', sifre: '' })).toEqual({
      ok: false,
      hata: '[hizliSatis.kullaniciAdiSifreZorunlu]'
    })
    expect(posKampanyaAPI.yoneticiOnay).not.toHaveBeenCalled()

    posKampanyaAPI.yoneticiOnay.mockRejectedValueOnce({ response: { status: 400 } })
    expect(await k.onayTokenAl({ kullaniciAdi: 'a', sifre: 'b' })).toEqual({
      ok: false,
      hata: '[hizliSatis.yoneticiOnayHatali]'
    })

    posKampanyaAPI.yoneticiOnay.mockRejectedValueOnce(new Error('offline'))
    expect(await k.onayTokenAl({ kullaniciAdi: 'a', sifre: 'b' })).toEqual({
      ok: false,
      hata: '[hizliSatis.yoneticiOnayCevrimdisi]'
    })
  })

  it('onay gerekmezse token gonderilmez ve temizlenir', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ yoneticiOnayiGerekli: true })
    })
    posKampanyaAPI.yoneticiOnay.mockResolvedValue({
      data: { onayToken: 'tok-x', kullaniciId: 1, kullaniciAd: 'm', gecerlilikSaniye: 300 }
    })
    const k = kur({ sepet: [urun({ miktar: 10, fiyat: 100 })] })
    k.indirimDegeri.value = 150
    await bekle()
    await k.onayTokenAl({ kullaniciAdi: 'm', sifre: 'x' })
    expect(k.onayToken.value).toBe('tok-x')

    // Yeni onizleme artik onay gerekmiyor diyor.
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({ yoneticiOnayiGerekli: false, manuelIndirim: 100, genelToplam: 900 })
    })
    k.indirimDegeri.value = 100
    await bekle()
    expect(k.onayToken.value).toBeNull()
    expect(k.faturaAlanlari()).toEqual({ kampanyaUygula: true })
  })
})

describe('usePosKampanya — ayarlar ve cevrimdisi kurallari', () => {
  it('ayarlariYukle esikleri sayi olarak saklar', async () => {
    const k = kur({ sepet: [] })
    await k.ayarlariYukle()
    expect(k.ayarlar.value).toEqual({
      yoneticiOnayEsigiTutar: 100,
      yoneticiOnayEsigiYuzde: 20
    })
    expect(k.esikTutar.value).toBe(100)
    expect(k.esikYuzde.value).toBe(20)
  })

  it('ayarlar yuklenemezse null kalir; manuel indirimde korumaci davranilir', async () => {
    posKampanyaAPI.ayarlarGet.mockRejectedValue(new Error('offline'))
    posKampanyaAPI.hesapla.mockRejectedValue(new Error('offline'))
    const k = kur({ sepet: [urun({ miktar: 10, fiyat: 100 })] })
    await k.ayarlariYukle()
    expect(k.ayarlar.value).toBeNull()
    k.indirimDegeri.value = 50
    await bekle()
    expect(k.onizlemeDurumu.value).toBe('cevrimdisi')
    expect(k.yoneticiOnayiDurumu()).toEqual({ gerekli: true, bilinmiyor: true })
    expect(k.cevrimdisiEngel()).toBe('hizliSatis.cevrimdisiIndirimOnayEngel')
  })

  it('ayarlar bilinirken esik altindaki manuel indirim cevrimdisi kuyruga uygun', async () => {
    posKampanyaAPI.hesapla.mockRejectedValue(new Error('offline'))
    const k = kur({ sepet: [urun({ miktar: 10, fiyat: 100 })] })
    k.indirimDegeri.value = 50
    await k.ayarlariYukle()
    await bekle()
    expect(k.yoneticiOnayiDurumu()).toEqual({ gerekli: false, bilinmiyor: false })
    expect(k.cevrimdisiEngel()).toBeNull()
  })

  it('onay gerekliyken kupon/hediye yoksa cevrimdisi engel yonetici onayi olur', async () => {
    posKampanyaAPI.hesapla.mockRejectedValue(new Error('offline'))
    const k = kur({ sepet: [urun({ miktar: 10, fiyat: 100 })] })
    k.indirimDegeri.value = 150
    await k.ayarlariYukle()
    await bekle()
    expect(k.cevrimdisiEngel()).toBe('hizliSatis.cevrimdisiYoneticiOnayEngel')
  })
})

describe('usePosKampanya — sifirla', () => {
  it('kodlari, onizlemeyi ve tokeni temizler', async () => {
    posKampanyaAPI.hesapla.mockResolvedValue({
      data: hesap({
        yoneticiOnayiGerekli: true,
        kupon: { kod: 'K1', gecerli: true, uygulandi: true }
      })
    })
    posKampanyaAPI.yoneticiOnay.mockResolvedValue({
      data: { onayToken: 'tok-s', kullaniciId: 1, kullaniciAd: 'm', gecerlilikSaniye: 300 }
    })
    const k = kur()
    k.kuponKodu.value = 'K1'
    await bekle()
    await k.onayTokenAl({ kullaniciAdi: 'm', sifre: 'x' })
    expect(k.onayToken.value).toBe('tok-s')

    k.sifirla()
    expect(k.kuponKodu.value).toBe('')
    expect(k.hediyeCekiKodu.value).toBe('')
    expect(k.onayToken.value).toBeNull()
    expect(k.onizleme.value).toBeNull()
    expect(k.onizlemeDurumu.value).toBe('bos')
    await bekle()
    k.durdur()
  })

  it('durdur bekleyen zamanlayiciyi iptal eder', async () => {
    posKampanyaAPI.hesapla.mockClear()
    const k = kur({ gecikmeMs: 50 })
    await nextTick()
    k.durdur()
    await new Promise((r) => setTimeout(r, 80))
    expect(posKampanyaAPI.hesapla).not.toHaveBeenCalled()
  })
})

describe('usePosKampanya — imza yardimcisi tutarliligi', () => {
  it('sunucuya giden payload imzasi guncel girdiyle ayni', async () => {
    const k = kur()
    await bekle()
    const payload = posKampanyaAPI.hesapla.mock.calls[0][0]
    expect(JSON.stringify(payload)).toBe(
      onizlemeImzasi({
        sepet: k.sepet.value,
        kuponKodu: '',
        hediyeCekiKodu: '',
        manuelIndirim: 0
      })
    )
  })
})
