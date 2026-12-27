import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    performansAPI: {
      ozet: f(),
      sablonlar: f(),
      sablon: f(),
      sablonOlustur: f(),
      sablonGuncelle: f(),
      sablonSil: f(),
      donemler: f(),
      donem: f(),
      donemOlustur: f(),
      donemGuncelle: f(),
      donemDurumGuncelle: f(),
      donemSil: f(),
      degerlendirmeOlustur: f(),
      degerlendirme: f(),
      degerlendirmeGuncelle: f(),
      degerlendirmeDurumGuncelle: f(),
      degerlendirmeSil: f(),
      hedefler: f(),
      hedef: f(),
      hedefOlustur: f(),
      hedefGuncelle: f(),
      hedefDurumGuncelle: f(),
      hedefSil: f(),
      personeller: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Performans from '../Performans.vue'

const OZET = {
  sablonSayisi: 2,
  donemSayisi: 3,
  acikDonem: 1,
  degerlendirmeSayisi: 8,
  tamamlananDegerlendirme: 5,
  ortalamaPuan: 3.8,
  hedefSayisi: 4,
  tamamlananHedef: 2
}
const SABLON = {
  id: 1,
  ad: 'Yıllık Değerlendirme',
  aciklama: 'Tüm çalışanlar',
  donemTipi: 'YILLIK',
  durum: 'AKTIF',
  kriterSayisi: 2,
  olusturmaTarihi: '2026-12-01T09:00:00'
}
const KRITERLER = [
  { id: 11, sira: 1, ad: 'İş Kalitesi', aciklama: null, agirlik: 60, hedefAciklama: 'Hedefi aş' },
  { id: 12, sira: 2, ad: 'Takım Çalışması', aciklama: null, agirlik: 40, hedefAciklama: null }
]
const DONEM = {
  id: 4,
  donemNo: 'DN-2026',
  ad: '2026 Yıllık Değerlendirme',
  sablonId: 1,
  sablonAd: 'Yıllık Değerlendirme',
  baslangicTarihi: '2026-01-01',
  bitisTarihi: '2026-12-31',
  durum: 'ACIK',
  degerlendirmeSayisi: 1,
  tamamlananSayisi: 0,
  olusturmaTarihi: '2026-01-02T09:00:00'
}
const DEGERLENDIRME = {
  id: 9,
  donemId: 4,
  donemAd: '2026 Yıllık Değerlendirme',
  personelId: 8,
  personelAd: 'Ali Veli',
  degerlendirenKullaniciId: 2,
  degerlendirenAd: 'Yönetici',
  durum: 'TASLAK',
  genelPuan: null,
  genelYorum: '',
  olusturmaTarihi: '2026-12-10T09:00:00',
  guncellemeTarihi: null
}
const DETAY_KRITERLER = [
  { kriterId: 11, kriterAd: 'İş Kalitesi', aciklama: null, agirlik: 60, hedefAciklama: 'Hedefi aş', puan: null, yorum: null },
  { kriterId: 12, kriterAd: 'Takım Çalışması', aciklama: null, agirlik: 40, hedefAciklama: null, puan: null, yorum: null }
]
const HEDEF = {
  id: 12,
  personelId: 8,
  personelAd: 'Ali Veli',
  donemId: 4,
  donemAd: '2026 Yıllık Değerlendirme',
  baslik: 'Aylık satış hedefi',
  hedefDeger: 100,
  gerceklesenDeger: 80,
  birim: 'Adet',
  baslangicTarihi: '2026-01-01',
  bitisTarihi: '2026-12-31',
  durum: 'ACIK',
  ilerlemeYuzde: 80
}

const kurulum = () => {
  api.performansAPI.ozet.mockResolvedValue({ data: OZET })
  api.performansAPI.sablonlar.mockResolvedValue({
    data: { content: [SABLON], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.performansAPI.sablon.mockResolvedValue({ data: { sablon: SABLON, kriterler: KRITERLER } })
  api.performansAPI.sablonOlustur.mockResolvedValue({ data: { sablon: { ...SABLON, id: 2 }, kriterler: KRITERLER } })
  api.performansAPI.donemler.mockResolvedValue({
    data: { content: [DONEM], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.performansAPI.donem.mockResolvedValue({ data: { donem: DONEM, degerlendirmeler: [DEGERLENDIRME] } })
  api.performansAPI.degerlendirme.mockResolvedValue({ data: { degerlendirme: DEGERLENDIRME, kriterler: DETAY_KRITERLER } })
  api.performansAPI.degerlendirmeOlustur.mockResolvedValue({
    data: { degerlendirme: DEGERLENDIRME, kriterler: DETAY_KRITERLER }
  })
  api.performansAPI.degerlendirmeGuncelle.mockResolvedValue({
    data: { degerlendirme: { ...DEGERLENDIRME, genelPuan: 4.2 }, kriterler: DETAY_KRITERLER }
  })
  api.performansAPI.degerlendirmeDurumGuncelle.mockResolvedValue({
    data: { degerlendirme: { ...DEGERLENDIRME, durum: 'TAMAMLANDI' }, kriterler: DETAY_KRITERLER }
  })
  api.performansAPI.hedefler.mockResolvedValue({
    data: { content: [HEDEF], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.performansAPI.hedef.mockResolvedValue({ data: HEDEF })
  api.performansAPI.hedefOlustur.mockResolvedValue({ data: HEDEF })
  api.performansAPI.personeller.mockResolvedValue({ data: [{ id: 8, adSoyad: 'Ali Veli', departman: 'Satış' }] })
}

describe('Performans gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ozetini ve sablon listesini gosterir', async () => {
    const w = await gorunumKur(Performans)
    expect(api.performansAPI.ozet).toHaveBeenCalled()
    expect(api.performansAPI.sablonlar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const kpi = w.get('[data-test="performans-kpi"]')
    expect(kpi.text()).toContain('Açık Dönem')
    expect(kpi.text()).toContain('3,8')
    expect(w.get('[data-test="sablon-satir-1"]').text()).toContain('Yıllık Değerlendirme')
    w.unmount()
  })

  it('sablon formunda agirlik toplami 100 olmadan kaydetmeyi engeller', async () => {
    const w = await gorunumKur(Performans)
    await w.get('[data-test="performans-yeni-sablon"]').trigger('click')
    await w.get('[data-test="sablon-ad"]').setValue('Yeni Şablon')
    await w.get('[data-test="kriter-ad-0"]').setValue('İş Kalitesi')
    await w.get('[data-test="kriter-agirlik-0"]').setValue('60')
    await flushPromises()
    expect(w.get('[data-test="sablon-agirlik-toplam"]').text()).toContain('60')
    expect(w.find('[data-test="sablon-agirlik-uyari"]').exists()).toBe(true)
    expect(w.get('[data-test="sablon-kaydet"]').attributes('disabled')).toBeDefined()
    await w.get('[data-test="sablon-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.sablonOlustur).not.toHaveBeenCalled()

    await w.get('[data-test="kriter-agirlik-0"]').setValue('100')
    await flushPromises()
    expect(w.find('[data-test="sablon-agirlik-uyari"]').exists()).toBe(false)
    await w.get('[data-test="sablon-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.sablonOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        ad: 'Yeni Şablon',
        kriterler: [expect.objectContaining({ ad: 'İş Kalitesi', agirlik: 100 })]
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Şablon oluşturuldu.')
    w.unmount()
  })

  it('donem detayindan degerlendirme acar, kaydeder ve tamamlar', async () => {
    const w = await gorunumKur(Performans)
    await w.get('[data-test="performans-tab-donemler"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="donem-satir-4"]').text()).toContain('DN-2026')
    await w.get('[data-test="donem-detay-4"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.donem).toHaveBeenCalledWith(4)
    expect(w.get('[data-test="donem-degerlendirmeler"]').text()).toContain('Ali Veli')

    await w.get('[data-test="degerlendirme-ac-9"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.degerlendirme).toHaveBeenCalledWith(9)
    await w.get('[data-test="degerlendirme-puan-0"]').setValue('4')
    await w.get('[data-test="degerlendirme-yorum-0"]').setValue('Başarılı')
    await w.get('[data-test="degerlendirme-genel-yorum"]').setValue('Genel olarak iyi')
    await flushPromises()
    await w.get('[data-test="degerlendirme-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.degerlendirmeGuncelle).toHaveBeenCalledWith(9, {
      genelYorum: 'Genel olarak iyi',
      puanlar: [{ kriterId: 11, puan: 4, yorum: 'Başarılı' }]
    })

    await w.get('[data-test="degerlendirme-tamamla"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.degerlendirmeDurumGuncelle).toHaveBeenCalledWith(9, { durum: 'TAMAMLANDI' })
    w.unmount()
  })

  it('tamamlanamayan degerlendirmede backend hata mesajini toast gosterir', async () => {
    const w = await gorunumKur(Performans)
    await w.get('[data-test="performans-tab-donemler"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="donem-detay-4"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="degerlendirme-ac-9"]').trigger('click')
    await flushPromises()
    api.performansAPI.degerlendirmeDurumGuncelle.mockRejectedValueOnce({
      response: { data: { message: 'Tüm kriterler puanlanmalıdır.' } }
    })
    await w.get('[data-test="degerlendirme-tamamla"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Tüm kriterler puanlanmalıdır.')
    w.unmount()
  })

  it('hedef listesini filtreler ve yeni hedef olusturur', async () => {
    const w = await gorunumKur(Performans)
    await w.get('[data-test="performans-tab-hedefler"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.hedefler).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.get('[data-test="hedef-satir-12"]').text()).toContain('Aylık satış hedefi')
    expect(w.get('[data-test="hedef-ilerleme-12"]').text()).toContain('80%')

    await w.get('[data-test="performans-yeni-hedef"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="hedef-personel"]').setValue('8')
    await w.get('[data-test="hedef-baslik"]').setValue('Yeni hedef')
    await w.get('[data-test="hedef-hedef-deger"]').setValue('150')
    await w.get('[data-test="hedef-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.performansAPI.hedefOlustur).toHaveBeenCalledWith(
      expect.objectContaining({ personelId: 8, baslik: 'Yeni hedef', hedefDeger: 150 })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Hedef oluşturuldu.')
    w.unmount()
  })
})
