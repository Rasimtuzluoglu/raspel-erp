import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    voipAPI: {
      ozet: f(),
      ayar: f(),
      ayarGuncelle: f(),
      aramalar: f(),
      arama: f(),
      aramaOlustur: f(),
      aramaDurumGuncelle: f(),
      aramaNotGuncelle: f(),
      gelenBekleyen: f(),
      kullanicilar: f(),
      cariler: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Voip from '../Voip.vue'

const OZET = {
  toplamCagri: 10,
  gelenCagri: 4,
  gidenCagri: 6,
  cevaplanan: 7,
  cevapsiz: 1,
  mesgul: 1,
  basarisiz: 1,
  toplamSureSn: 600,
  ortalamaSureSn: 95,
  bugunCagri: 2,
  saglayiciTanimli: false
}
const ARAMA = {
  id: 5,
  cagriNo: 'C-2026-005',
  yon: 'GELEN',
  durum: 'TAMAMLANDI',
  karsiTaraf: '05551112233',
  karsiAd: 'Ali Veli',
  musteriCariId: 9,
  musteriAd: 'Acme Ltd.',
  kullaniciId: 2,
  kullaniciAd: 'Ayse Yonetici',
  dahiliNo: '101',
  baslangicTarihi: '2026-12-20T09:00:00',
  cevaplanmaTarihi: '2026-12-20T09:00:05',
  bitisTarihi: '2026-12-20T09:02:10',
  sureSn: 125,
  kayitUrl: 'https://kayit.example/c-5.mp3',
  notlar: null,
  saglayici: 'TWILIO',
  saglayiciCagriId: 'SC-5',
  olusturmaTarihi: '2026-12-20T09:00:00'
}
const BEKLEYEN = {
  id: 77,
  cagriNo: 'C-2026-077',
  karsiTaraf: '05559998877',
  karsiAd: 'Zeynep Kaya',
  musteriCariId: 5,
  dahiliNo: '102',
  durum: 'CALIYOR',
  baslangicTarihi: new Date(Date.now() - 5000).toISOString(),
  sureSn: 5,
  saglayiciCagriId: 'SC-77'
}
const AYAR = {
  saglayici: 'TWILIO',
  apiUrl: 'https://api.twilio.example',
  apiAnahtarTanimli: true,
  apiAnahtarMaskeli: '****4321',
  dahiliNo: '100',
  aramaYetkisi: true,
  gelenWebhookAnahtari: 'wh-123',
  webhookYolu: '/api/voip/webhook/wh-123',
  aktif: true,
  saglayiciTanimli: true,
  uygulamaUrlTanimli: true,
  guncellemeTarihi: '2026-12-20T09:00:00'
}

let aktifWrapper = null
const kur = async () => {
  aktifWrapper = await gorunumKur(Voip)
  return aktifWrapper
}

const kurulum = () => {
  api.voipAPI.ozet.mockResolvedValue({ data: OZET })
  api.voipAPI.ayar.mockResolvedValue({ data: AYAR })
  api.voipAPI.ayarGuncelle.mockResolvedValue({ data: AYAR })
  api.voipAPI.aramalar.mockResolvedValue({
    data: { content: [ARAMA], totalPages: 1, totalElements: 1, number: 0, size: 20 }
  })
  api.voipAPI.arama.mockResolvedValue({
    data: {
      cagri: { ...ARAMA, durum: 'CALIYOR', notlar: 'Eski not' },
      olaylar: [
        {
          id: 1,
          olay: 'CALIYOR',
          aciklama: 'Cagri baslatildi',
          olusturmaTarihi: '2026-12-20T09:00:00'
        }
      ]
    }
  })
  api.voipAPI.aramaOlustur.mockResolvedValue({
    data: {
      cagriId: 12,
      cagriNo: 'C-2026-012',
      durum: 'BASLATILDI',
      saglayiciCagriId: 'SC-12',
      mesaj: 'Arama baslatildi'
    }
  })
  api.voipAPI.aramaDurumGuncelle.mockResolvedValue({ data: {} })
  api.voipAPI.aramaNotGuncelle.mockResolvedValue({ data: {} })
  api.voipAPI.gelenBekleyen.mockResolvedValue({ data: [] })
  api.voipAPI.kullanicilar.mockResolvedValue({ data: [{ id: 2, ad: 'Ayse Yonetici' }] })
  api.voipAPI.cariler.mockResolvedValue({
    data: [{ id: 9, ad: 'Acme Ltd.', telefon: '05551112233', email: null }]
  })
}

describe('Voip gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })
  afterEach(() => {
    if (aktifWrapper) {
      aktifWrapper.unmount()
      aktifWrapper = null
    }
  })

  it('KPI ozetini, saglayici uyarisini ve cagri listesini gosterir', async () => {
    const w = await kur()
    expect(api.voipAPI.ozet).toHaveBeenCalled()
    const kpi = w.get('[data-test="voip-kpi"]')
    expect(kpi.text()).toContain('Toplam Çağrı')
    expect(kpi.text()).toContain('Ortalama Süre')
    expect(kpi.text()).toContain('1:35')
    expect(w.get('[data-test="voip-saglayici-uyari"]').text()).toContain(
      'VoIP sağlayıcısı yapılandırılmadı'
    )
    const satir = w.get('[data-test="arama-satir-5"]')
    expect(satir.text()).toContain('C-2026-005')
    expect(satir.text()).toContain('Ali Veli')
    expect(satir.text()).toContain('Acme Ltd.')
    expect(satir.text()).toContain('Tamamlandı')
    expect(satir.text()).toContain('2:05')
    expect(w.find('[data-test="arama-kayit-5"]').exists()).toBe(true)
  })

  it('gelen bekleyen aramada dialog acar, Cevapla ve Tamamla aksiyonlarini calistirir', async () => {
    api.voipAPI.gelenBekleyen
      .mockResolvedValueOnce({ data: [BEKLEYEN] })
      .mockResolvedValueOnce({ data: [{ ...BEKLEYEN, durum: 'CEVAPLANDI' }] })
      .mockResolvedValue({ data: [] })
    const w = await kur()
    expect(api.voipAPI.gelenBekleyen).toHaveBeenCalled()
    const dialog = w.get('[data-test="voip-gelen-dialog"]')
    expect(dialog.text()).toContain('05559998877')
    expect(dialog.text()).toContain('Zeynep Kaya')
    expect(dialog.text()).toContain('102')
    expect(w.get('[data-test="voip-gelen-gecen-sure"]').text()).toMatch(/^0:0\d$/)

    await w.get('[data-test="voip-gelen-cevapla"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaDurumGuncelle).toHaveBeenCalledWith(77, { durum: 'CEVAPLANDI' })
    expect(toast.basarili).toHaveBeenCalledWith('Çağrı durumu güncellendi.')

    // Cevap sonrasi ayni cagri CEVAPLANDI olarak doner; Tamamla butonu gorunur.
    expect(w.find('[data-test="voip-gelen-tamamla"]').exists()).toBe(true)
    await w.get('[data-test="voip-gelen-tamamla"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaDurumGuncelle).toHaveBeenLastCalledWith(77, { durum: 'TAMAMLANDI' })
  })

  it('gelen aramayi onayli olarak reddeder (IPTAL)', async () => {
    api.voipAPI.gelenBekleyen.mockResolvedValue({ data: [BEKLEYEN] })
    const w = await kur()
    await w.get('[data-test="voip-gelen-reddet"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="voip-onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaDurumGuncelle).toHaveBeenCalledWith(77, { durum: 'IPTAL' })
  })

  it('cagri detayinda not gunceller ve durum aksiyonlarini calistirir', async () => {
    api.voipAPI.aramaDurumGuncelle
      .mockResolvedValueOnce({
        data: {
          cagri: { ...ARAMA, durum: 'CEVAPLANDI', notlar: 'Eski not' },
          olaylar: []
        }
      })
      .mockResolvedValue({
        data: {
          cagri: { ...ARAMA, durum: 'TAMAMLANDI', notlar: 'Eski not' },
          olaylar: []
        }
      })
    const w = await kur()
    await w.get('[data-test="arama-detay-5"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.arama).toHaveBeenCalledWith(5)
    const detay = w.get('[data-test="arama-detay-dialog"]')
    expect(detay.text()).toContain('C-2026-005')
    expect(detay.text()).toContain('Cagri baslatildi')
    expect(w.get('[data-test="arama-not-metni"]').text()).toContain('Eski not')

    await w.get('[data-test="arama-not-duzenle"]').trigger('click')
    await w.get('[data-test="arama-not-textarea"]').setValue('Yeni not')
    await w.get('[data-test="arama-not-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaNotGuncelle).toHaveBeenCalledWith(5, { notlar: 'Yeni not' })
    expect(toast.basarili).toHaveBeenCalledWith('Notlar kaydedildi.')

    // CALIYOR -> Cevapla dogrudan (onay yok)
    await w.get('[data-test="arama-durum-cevapla"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaDurumGuncelle).toHaveBeenCalledWith(5, { durum: 'CEVAPLANDI' })
    expect(w.find('[data-test="voip-onay-dialog"]').exists()).toBe(false)

    // CEVAPLANDI -> Tamamla onayli
    await w.get('[data-test="arama-durum-tamamla"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="voip-onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaDurumGuncelle).toHaveBeenLastCalledWith(5, { durum: 'TAMAMLANDI' })
  })

  it('tikla-arada basari ve hata durumlarini gosterir', async () => {
    const w = await kur()
    await w.get('[data-test="voip-tab-tiklama"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="voip-tiklama-saglayici-notu"]').exists()).toBe(true)
    await w.get('[data-test="tiklama-musteri"]').setValue('9')
    await flushPromises()
    expect(w.get('[data-test="tiklama-telefon"]').element.value).toBe('05551112233')

    await w.get('[data-test="tiklama-ara"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.aramaOlustur).toHaveBeenCalledWith(
      expect.objectContaining({ telefon: '05551112233', musteriCariId: 9 })
    )
    const basari = w.get('[data-test="tiklama-sonuc-basarili"]')
    expect(basari.text()).toContain('C-2026-012')
    expect(basari.text()).toContain('SC-12')
    expect(toast.basarili).toHaveBeenCalledWith('Arama başlatıldı.')

    api.voipAPI.aramaOlustur.mockRejectedValueOnce({
      response: { status: 400, data: { message: 'VoIP sağlayıcısı yapılandırılmadı' } }
    })
    await w.get('[data-test="tiklama-ara"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="tiklama-sonuc-hata"]').text()).toContain(
      'VoIP sağlayıcısı yapılandırılmadı'
    )
    expect(toast.hata).toHaveBeenCalledWith('VoIP sağlayıcısı yapılandırılmadı')
  })

  it('ayarlari kaydeder, webhook adresini gosterir ve kopyalar', async () => {
    const w = await kur()
    await w.get('[data-test="voip-tab-ayarlar"]').trigger('click')
    await flushPromises()
    expect(api.voipAPI.ayar).toHaveBeenCalled()
    const beklenenAdres = `${window.location.origin}/api/voip/webhook/wh-123`
    expect(w.get('[data-test="voip-webhook-adres"]').text()).toBe(beklenenAdres)
    await w.get('[data-test="voip-webhook-kopyala"]').trigger('click')
    await flushPromises()
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith(beklenenAdres)
    expect(toast.basarili).toHaveBeenCalledWith('Webhook adresi kopyalandı.')

    await w.get('[data-test="voip-anahtar-temizle"]').setValue(true)
    await w.get('[data-test="voip-ayar-dahili"]').setValue('200')
    api.voipAPI.ayarGuncelle.mockResolvedValueOnce({
      data: {
        ...AYAR,
        dahiliNo: '200',
        gelenWebhookAnahtari: 'wh-999',
        webhookYolu: '/api/voip/webhook/wh-999'
      }
    })
    await w.get('[data-test="voip-ayar-kaydet"]').trigger('click')
    await flushPromises()
    const govde = api.voipAPI.ayarGuncelle.mock.calls[0][0]
    expect(govde).toMatchObject({
      saglayici: 'TWILIO',
      dahiliNo: '200',
      aramaYetkisi: true,
      aktif: true,
      apiAnahtarTemizle: true
    })
    expect(govde).not.toHaveProperty('apiAnahtar')
    expect(toast.basarili).toHaveBeenCalledWith('VoIP ayarları kaydedildi.')
    expect(w.get('[data-test="voip-webhook-adres"]').text()).toBe(
      `${window.location.origin}/api/voip/webhook/wh-999`
    )
  })
})
