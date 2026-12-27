import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    otomasyonAPI: {
      ozet: f(),
      kurallar: f(),
      kural: f(),
      kuralOlustur: f(),
      kuralGuncelle: f(),
      kuralDurumGuncelle: f(),
      kuralSil: f(),
      kuralDene: f(),
      olaylar: f(),
      olay: f(),
      olayYayinla: f(),
      olaylariIsle: f(),
      calismalar: f(),
      calisma: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Otomasyon from '../Otomasyon.vue'

const OZET = {
  toplamKural: 4,
  aktifKural: 3,
  pasifKural: 1,
  bekleyenOlay: 2,
  islenenOlay: 10,
  hataOlay: 1,
  toplamCalisma: 20,
  son24SaatCalisma: 5,
  basariliCalisma: 18,
  hataliCalisma: 2
}
const KURAL = {
  id: 7,
  kuralNo: 'OT-001',
  ad: 'Vadesi Gecen Fatura',
  aciklama: 'Gecikmis faturalar icin bildirim',
  varlikTuru: 'FATURA',
  olay: 'GUNCELLENDI',
  durum: 'AKTIF',
  oncelik: 100,
  kosulSayisi: 1,
  aksiyonSayisi: 1,
  olusturmaTarihi: '2026-12-01T09:00:00',
  guncellemeTarihi: null
}
const KURAL_DETAY = {
  ...KURAL,
  kosullar: [{ alan: 'tutar', operator: 'BUYUK', deger: '1000' }],
  aksiyonlar: [{ tip: 'BILDIRIM_OLUSTUR', kullaniciId: 3, baslik: 'Vade', mesaj: 'Vadesi gecti' }]
}
const KULLANICILAR = [
  { id: 1, ad: 'Admin' },
  { id: 3, ad: 'Ayşe Yönetici' }
]
const KOSUL_DETAYLARI = [
  { alan: 'tutar', operator: 'BUYUK', beklenen: '1000', gercek: '5000', sonuc: true }
]
const DENE_SONUCU = {
  kuralId: 7,
  kuralAd: KURAL.ad,
  kayitId: 5,
  olay: 'GUNCELLENDI',
  kosulSonucu: true,
  kosulDetaylari: KOSUL_DETAYLARI,
  simuleAksiyonlar: [
    { tip: 'BILDIRIM_OLUSTUR', hedef: 'Ayşe Yönetici', mesaj: 'Vadesi gecti', simule: true }
  ],
  calismaId: 21
}
const OLAY = {
  id: 31,
  olayTuru: 'FATURA',
  varlikTuru: 'FATURA',
  kayitId: 5,
  olay: 'GUNCELLENDI',
  durum: 'BEKLIYOR',
  idempotencyKey: 'abc1234567890',
  derinlik: 0,
  denemeSayisi: 0,
  hataMesaji: null,
  olusturmaTarihi: '2026-12-20T09:00:00',
  islemeTarihi: null
}
const OLAY_CALISMA = {
  id: 21,
  kuralId: 7,
  kuralAd: KURAL.ad,
  mod: 'DRY_RUN',
  durum: 'TAMAMLANDI',
  derinlik: 0,
  idempotencyKey: 'x',
  hataMesaji: null,
  sonuc: DENE_SONUCU,
  olusturmaTarihi: '2026-12-20T09:00:00'
}
const OLAY_DETAY = {
  olay: { ...OLAY, veri: { tutar: 5000 } },
  calismalar: [OLAY_CALISMA]
}
const CALISMA = {
  id: 21,
  kuralId: 7,
  kuralAd: KURAL.ad,
  tetikleyiciVarlik: 'FATURA',
  kayitId: 5,
  olay: 'GUNCELLENDI',
  mod: 'CANLI',
  durum: 'TAMAMLANDI',
  derinlik: 0,
  idempotencyKey: 'x',
  hataMesaji: null,
  baslangicTarihi: '2026-12-20T09:00:00.000',
  bitisTarihi: '2026-12-20T09:00:00.250',
  olusturmaTarihi: '2026-12-20T09:00:00'
}
const CALISMA_DETAY = {
  calisma: {
    ...CALISMA,
    olayId: 31,
    tetikleyiciVeri: { tutar: 5000 },
    sonuc: {
      kosulSonucu: true,
      kosulDetaylari: KOSUL_DETAYLARI,
      aksiyonSonuclari: [
        {
          tip: 'BILDIRIM_OLUSTUR',
          hedef: 'Ayşe Yönetici',
          basarili: true,
          mesaj: 'Bildirim olusturuldu',
          referansId: 99
        }
      ]
    },
    olusturanKullaniciId: 1
  },
  loglar: [
    {
      id: 1,
      aksiyonTip: 'BILDIRIM_OLUSTUR',
      hedef: 'Ayşe Yönetici',
      basarili: true,
      mesaj: 'Bildirim olusturuldu',
      olusturmaTarihi: '2026-12-20T09:00:00'
    }
  ]
}

const kurulum = () => {
  api.otomasyonAPI.ozet.mockResolvedValue({ data: OZET })
  api.otomasyonAPI.kurallar.mockResolvedValue({
    data: { content: [KURAL], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.otomasyonAPI.kural.mockResolvedValue({ data: KURAL_DETAY })
  api.otomasyonAPI.kuralOlustur.mockResolvedValue({ data: KURAL_DETAY })
  api.otomasyonAPI.kuralGuncelle.mockResolvedValue({ data: KURAL_DETAY })
  api.otomasyonAPI.kuralDurumGuncelle.mockResolvedValue({ data: { ...KURAL, durum: 'PASIF' } })
  api.otomasyonAPI.kuralSil.mockResolvedValue({ data: { durum: 'SILINDI' } })
  api.otomasyonAPI.kuralDene.mockResolvedValue({ data: DENE_SONUCU })
  api.otomasyonAPI.olaylar.mockResolvedValue({
    data: { content: [OLAY], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.otomasyonAPI.olay.mockResolvedValue({ data: OLAY_DETAY })
  api.otomasyonAPI.olayYayinla.mockResolvedValue({
    data: { olayId: 32, durum: 'BEKLIYOR', mevcutMu: false, mesaj: 'Kuyruga alindi' }
  })
  api.otomasyonAPI.olaylariIsle.mockResolvedValue({
    data: { islenen: 3, basarili: 2, hatali: 1, atlanan: 0, olaylar: [] }
  })
  api.otomasyonAPI.calismalar.mockResolvedValue({
    data: { content: [CALISMA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.otomasyonAPI.calisma.mockResolvedValue({ data: CALISMA_DETAY })
  api.otomasyonAPI.kullanicilar.mockResolvedValue({ data: KULLANICILAR })
}

describe('Otomasyon gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ve kural listesini gosterir; durum degistirir ve silme hatasini toast yapar', async () => {
    const w = await gorunumKur(Otomasyon)
    expect(api.otomasyonAPI.ozet).toHaveBeenCalled()
    expect(api.otomasyonAPI.kurallar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(api.otomasyonAPI.kullanicilar).toHaveBeenCalled()

    const kpi = w.get('[data-test="otomasyon-kpi"]')
    expect(kpi.text()).toContain('Toplam Kural')
    expect(kpi.text()).toContain('Bekleyen Olay')
    expect(kpi.text()).toContain('Son 24 Saat')

    const satir = w.get('[data-test="kural-satir-7"]')
    expect(satir.text()).toContain('OT-001')
    expect(satir.text()).toContain('Vadesi Gecen Fatura')
    expect(satir.text()).toContain('1 koşul')
    expect(satir.text()).toContain('1 aksiyon')

    await w.get('[data-test="kural-durum-7"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.kuralDurumGuncelle).toHaveBeenCalledWith(7, { durum: 'PASIF' })
    expect(toast.basarili).toHaveBeenCalledWith('Kural durumu güncellendi.')

    api.otomasyonAPI.kuralSil.mockRejectedValueOnce({
      response: { data: { message: 'Calisma gecmisi olan kural silinemez.' } }
    })
    await w.get('[data-test="kural-sil-7"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Calisma gecmisi olan kural silinemez.')
    w.unmount()
  })

  it('kural olusturur; kosul ekler ve aksiyon tipi degisince alanlar degisir', async () => {
    const w = await gorunumKur(Otomasyon)
    await w.get('[data-test="otomasyon-yeni-kural"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="kural-form-dialog"]').exists()).toBe(true)
    expect(w.find('[data-test="kosul-yok"]').exists()).toBe(true)

    await w.get('[data-test="kural-ad"]').setValue('Vadesi Gecen Fatura Uyarisi')
    await w.get('[data-test="kural-varlik-turu"]').setValue('FATURA')
    await w.get('[data-test="kural-olay"]').setValue('GUNCELLENDI')
    await w.get('[data-test="kural-oncelik"]').setValue('5')

    await w.get('[data-test="kosul-ekle"]').trigger('click')
    await w.get('[data-test="kosul-alan-0"]').setValue('tutar')
    await w.get('[data-test="kosul-operator-0"]').setValue('BUYUK')
    await w.get('[data-test="kosul-deger-0"]').setValue('1000')

    // BOS operatoru deger alanini devre disi birakir
    await w.get('[data-test="kosul-ekle"]').trigger('click')
    await w.get('[data-test="kosul-operator-1"]').setValue('BOS')
    await flushPromises()
    expect(w.get('[data-test="kosul-deger-1"]').attributes('disabled')).toBeDefined()
    await w.get('[data-test="kosul-sil-1"]').trigger('click')

    // Varsayilan aksiyon BILDIRIM_OLUSTUR alanlarini gosterir
    expect(w.find('[data-test="aksiyon-kullanici-0"]').exists()).toBe(true)
    expect(w.find('[data-test="aksiyon-baslik-0"]').exists()).toBe(true)
    expect(w.find('[data-test="aksiyon-mesaj-0"]').exists()).toBe(true)

    await w.get('[data-test="aksiyon-tip-0"]').setValue('EPOSTA_GONDER')
    await flushPromises()
    expect(w.find('[data-test="aksiyon-mesaj-0"]').exists()).toBe(false)
    expect(w.find('[data-test="aksiyon-alici-0"]').exists()).toBe(true)
    await w.get('[data-test="aksiyon-alici-0"]').setValue('alici@ornek.com')
    await w.get('[data-test="aksiyon-konu-0"]').setValue('Vade hatirlatmasi')
    await w.get('[data-test="aksiyon-icerik-0"]').setValue('Vadesi gecti')

    await w.get('[data-test="kural-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.kuralOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        ad: 'Vadesi Gecen Fatura Uyarisi',
        varlikTuru: 'FATURA',
        olay: 'GUNCELLENDI',
        oncelik: 5,
        durum: 'AKTIF',
        kosullar: [{ alan: 'tutar', operator: 'BUYUK', deger: '1000' }],
        aksiyonlar: [
          {
            tip: 'EPOSTA_GONDER',
            alici: 'alici@ornek.com',
            konu: 'Vade hatirlatmasi',
            icerik: 'Vadesi gecti'
          }
        ]
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Kural oluşturuldu.')
    expect(w.find('[data-test="kural-form-dialog"]').exists()).toBe(false)
    w.unmount()
  })

  it('dry-run sonucunu gosterir, gecersiz JSON istemcide yakalanir ve dialog sifirlanir', async () => {
    const w = await gorunumKur(Otomasyon)
    await w.get('[data-test="kural-dene-7"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="dene-dialog"]').exists()).toBe(true)
    expect(w.find('[data-test="dene-sonuc"]').exists()).toBe(false)

    await w.get('[data-test="dene-kayit-id"]').setValue('5')
    await w.get('[data-test="dene-veri"]').setValue('{bozuk')
    await w.get('[data-test="dene-calistir"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.kuralDene).not.toHaveBeenCalled()
    expect(w.get('[data-test="dene-hata"]').text()).toContain('Geçersiz JSON')

    await w.get('[data-test="dene-veri"]').setValue('{"tutar": 5000}')
    await w.get('[data-test="dene-calistir"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.kuralDene).toHaveBeenCalledWith(7, {
      kayitId: '5',
      veri: { tutar: 5000 }
    })
    const sonuc = w.get('[data-test="dene-sonuc"]')
    expect(sonuc.text()).toContain('Uygun')
    expect(sonuc.text()).toContain('Kural tetiklenir')
    expect(w.get('[data-test="dene-kosul-tablo"]').text()).toContain('tutar')
    expect(w.get('[data-test="dene-kosul-tablo"]').text()).toContain('Büyük')
    expect(w.get('[data-test="dene-kosul-tablo"]').text()).toContain('5000')
    expect(w.get('[data-test="dene-aksiyonlar"]').text()).toContain('Bildirim Oluştur')
    expect(w.get('[data-test="dene-aksiyonlar"]').text()).toContain('Simülasyon')
    expect(sonuc.text()).toContain('Çalışma Detayı')

    await w.get('[data-test="dene-kapat"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="kural-dene-7"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="dene-sonuc"]').exists()).toBe(false)
    w.unmount()
  })

  it('olay yayinlar, mevcut anahtari bildirir ve kuyrugu isler', async () => {
    const w = await gorunumKur(Otomasyon)
    await w.get('[data-test="otomasyon-tab-olaylar"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.olaylar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const olaySatir = w.get('[data-test="olay-satir-31"]')
    expect(olaySatir.text()).toContain('Fatura')
    expect(olaySatir.text()).toContain('Bekliyor')

    await w.get('[data-test="olay-yayinla-ac"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="olay-yayinla-dialog"]').exists()).toBe(true)
    await w.get('[data-test="olay-yayin-kayit"]').setValue('5')
    await w.get('[data-test="olay-yayin-idempotency"]').setValue('key-1')
    await w.get('[data-test="olay-yayin-veri"]').setValue('{"tutar": 5000}')
    await w.get('[data-test="olay-yayinla-gonder"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.olayYayinla).toHaveBeenCalledWith({
      varlikTuru: 'CARI',
      kayitId: '5',
      olay: 'OLUSTURULDU',
      derinlik: 0,
      idempotencyKey: 'key-1',
      veri: { tutar: 5000 }
    })
    expect(toast.basarili).toHaveBeenCalledWith('Olay kuyruğa alındı.')

    api.otomasyonAPI.olayYayinla.mockResolvedValueOnce({
      data: { olayId: 33, durum: 'BEKLIYOR', mevcutMu: true, mesaj: 'Mevcut' }
    })
    await w.get('[data-test="olay-yayinla-ac"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="olay-yayin-kayit"]').setValue('5')
    await w.get('[data-test="olay-yayinla-gonder"]').trigger('click')
    await flushPromises()
    expect(toast.bilgi).toHaveBeenCalledWith('Aynı anahtarla olay mevcut.')

    await w.get('[data-test="otomasyon-kuyruk-isle"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.olaylariIsle).toHaveBeenCalledWith({})
    expect(toast.uyari).toHaveBeenCalledWith('3 olay işlendi (2 başarılı, 1 hatalı, 0 atlandı)')
    w.unmount()
  })

  it('olay detayini acar ve ilgili calisma detayina gider', async () => {
    const w = await gorunumKur(Otomasyon)
    await w.get('[data-test="otomasyon-tab-olaylar"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="olay-detay-31"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.olay).toHaveBeenCalledWith(31)
    const detay = w.get('[data-test="olay-detay-dialog"]')
    expect(detay.text()).toContain('Olay Verisi')
    expect(detay.text()).toContain('Fatura')
    expect(detay.get('[data-test="olay-veri-json"]').text()).toContain('"tutar": 5000')
    expect(detay.text()).toContain('Vadesi Gecen Fatura')

    await detay.get('[data-test="olay-calisma-21"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.calisma).toHaveBeenCalledWith(21)
    const calismaDialog = w.get('[data-test="calisma-detay-dialog"]')
    expect(calismaDialog.text()).toContain('Vadesi Gecen Fatura')
    expect(calismaDialog.text()).toContain('Tamamlandı')
    expect(calismaDialog.text()).toContain('Canlı')
    expect(calismaDialog.get('[data-test="calisma-aksiyon-sonuclari"]').text()).toContain('Başarılı')
    w.unmount()
  })

  it('calisma gecmisi listesini ve detayini gosterir', async () => {
    const w = await gorunumKur(Otomasyon)
    await w.get('[data-test="otomasyon-tab-calismalar"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.kurallar).toHaveBeenCalledWith({ sayfa: 0, boyut: 100 })
    expect(api.otomasyonAPI.calismalar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const satir = w.get('[data-test="calisma-satir-21"]')
    expect(satir.text()).toContain('Vadesi Gecen Fatura')
    expect(satir.text()).toContain('Canlı')
    expect(satir.text()).toContain('Tamamlandı')
    expect(satir.text()).toContain('250 ms')

    await w.get('[data-test="calisma-detay-21"]').trigger('click')
    await flushPromises()
    expect(api.otomasyonAPI.calisma).toHaveBeenCalledWith(21)
    const detay = w.get('[data-test="calisma-detay-dialog"]')
    expect(detay.text()).toContain('Vadesi Gecen Fatura')
    expect(detay.get('[data-test="calisma-tetikleyici-veri"]').text()).toContain('"tutar": 5000')
    expect(detay.get('[data-test="calisma-kosul-tablo"]').text()).toContain('5000')
    expect(detay.get('[data-test="calisma-aksiyon-sonuclari"]').text()).toContain('Referans ID: 99')
    expect(detay.get('[data-test="calisma-loglar"]').text()).toContain('Bildirim Oluştur')
    expect(detay.text()).toContain('Başarılı')
    w.unmount()
  })
})
