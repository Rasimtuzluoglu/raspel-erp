import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    ozlukAPI: {
      ozet: f(),
      dosyalar: f(),
      dosya: f(),
      dosyaOlustur: f(),
      dosyaGuncelle: f(),
      belgeEkle: f(),
      belgeGuncelle: f(),
      belgeSil: f(),
      gorevEkle: f(),
      gorevDurumGuncelle: f(),
      gorevSil: f(),
      ayrilik: f(),
      hatirlatmalar: f(),
      personeller: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Ozluk from '../Ozluk.vue'

const OZET = {
  dosyaSayisi: 5,
  aktifDosya: 4,
  belgeSayisi: 22,
  eksikBelge: 2,
  suresiYaklasan: 3,
  suresiDolan: 1,
  acikGorev: 4,
  ayrildi: 1,
  buAyAyrilan: 1
}
const DOSYA = {
  id: 5,
  dosyaNo: 'OZ-001',
  personelId: 8,
  personelAd: 'Ali Veli',
  departman: 'Satış',
  pozisyon: 'Uzman',
  iseGirisTarihi: '2026-01-05',
  cikisTarihi: null,
  durum: 'AKTIF',
  belgeSayisi: 2,
  eksikBelgeSayisi: 1,
  acikGorevSayisi: 1,
  olusturmaTarihi: '2026-01-05T09:00:00'
}
const DOSYA_DETAY = {
  id: 5,
  dosyaNo: 'OZ-001',
  personelId: 8,
  personelAd: 'Ali Veli',
  departman: 'Satış',
  pozisyon: 'Uzman',
  durum: 'AKTIF',
  iseGirisTarihi: '2026-01-05',
  cikisTarihi: null,
  notlar: 'İlk not',
  olusturanKullaniciId: 1,
  olusturanAd: 'Admin',
  olusturmaTarihi: '2026-01-05T09:00:00',
  guncellemeTarihi: null
}
const BELGE = {
  id: 21,
  tur: 'KIMLIK',
  ad: 'Kimlik fotokopisi',
  dosyaAdi: 'kimlik.pdf',
  belgeId: null,
  gecerlilikTarihi: '2030-01-01',
  hatirlatmaGun: 30,
  durum: 'GECERLI',
  aciklama: null,
  olusturmaTarihi: '2026-01-05T09:10:00'
}
const BELGE2 = { ...BELGE, id: 22, tur: 'DIPLOMA', ad: 'Diploma', durum: 'EKSIK' }
const GOREV = {
  id: 1,
  baslik: 'Oryantasyon',
  aciklama: 'İK sunumu',
  tur: 'ONBOARDING',
  sira: 1,
  zorunlu: true,
  durum: 'BEKLIYOR',
  atananKullaniciId: 2,
  atananAd: 'Ayşe İK',
  sonTarih: '2026-02-01',
  tamamlanmaTarihi: null
}
const OLAY = {
  id: 31,
  tur: 'OLUSTURMA',
  aciklama: 'Dosya oluşturuldu',
  kullaniciId: 1,
  kullaniciAd: 'Admin',
  olusturmaTarihi: '2026-01-05T09:00:00'
}
const detay = ({ dosya = DOSYA_DETAY, belgeler = [BELGE], gorevler = [GOREV], olaylar = [OLAY] } = {}) => ({
  data: { dosya, belgeler, gorevler, olaylar }
})

const kurulum = () => {
  api.ozlukAPI.ozet.mockResolvedValue({ data: OZET })
  api.ozlukAPI.dosyalar.mockResolvedValue({
    data: { content: [DOSYA], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.ozlukAPI.dosya.mockResolvedValue(detay())
  api.ozlukAPI.dosyaOlustur.mockResolvedValue(detay())
  api.ozlukAPI.belgeEkle.mockResolvedValue(detay({ belgeler: [BELGE, BELGE2] }))
  api.ozlukAPI.gorevDurumGuncelle.mockResolvedValue(
    detay({ gorevler: [{ ...GOREV, durum: 'TAMAMLANDI' }] })
  )
  api.ozlukAPI.ayrilik.mockResolvedValue(
    detay({ dosya: { ...DOSYA_DETAY, durum: 'AYRILDI', cikisTarihi: '2026-12-31' } })
  )
  api.ozlukAPI.hatirlatmalar.mockResolvedValue({
    data: {
      yaklasan: [
        {
          belgeId: 21,
          dosyaId: 5,
          personelId: 8,
          personelAd: 'Ali Veli',
          tur: 'KIMLIK',
          ad: 'Kimlik fotokopisi',
          gecerlilikTarihi: '2027-01-10',
          kalanGun: 10,
          durum: 'YAKINDA_SURESI_DOLACAK'
        }
      ],
      dolan: [
        {
          belgeId: 22,
          dosyaId: 5,
          personelId: 8,
          personelAd: 'Ali Veli',
          tur: 'DIPLOMA',
          ad: 'Diploma',
          gecerlilikTarihi: '2026-01-01',
          kalanGun: -5,
          durum: 'SURESI_DOLMUS'
        }
      ]
    }
  })
  api.ozlukAPI.personeller.mockResolvedValue({
    data: [{ id: 8, adSoyad: 'Ali Veli', departman: 'Satış', pozisyon: 'Uzman' }]
  })
  api.ozlukAPI.kullanicilar.mockResolvedValue({ data: [{ id: 2, ad: 'Ayşe İK' }] })
}

describe('Ozluk gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ozetini ve dosya listesini gosterir', async () => {
    const w = await gorunumKur(Ozluk)
    expect(api.ozlukAPI.ozet).toHaveBeenCalled()
    expect(api.ozlukAPI.dosyalar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const kpi = w.get('[data-test="ozluk-kpi"]')
    expect(kpi.text()).toContain('Aktif Dosya')
    expect(kpi.text()).toContain('Eksik Belge')
    const satir = w.get('[data-test="dosya-satir-5"]')
    expect(satir.text()).toContain('OZ-001')
    expect(satir.text()).toContain('Ali Veli')
    w.unmount()
  })

  it('yeni ozluk dosyasi olusturur', async () => {
    const w = await gorunumKur(Ozluk)
    await w.get('[data-test="ozluk-yeni-dosya"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="dosya-personel"]').setValue('8')
    await w.get('[data-test="dosya-ise-giris"]').setValue('2026-02-01')
    await w.get('[data-test="dosya-notlar"]').setValue('Yeni kayıt')
    await w.get('[data-test="dosya-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.dosyaOlustur).toHaveBeenCalledWith(
      expect.objectContaining({ personelId: 8, iseGirisTarihi: '2026-02-01', notlar: 'Yeni kayıt' })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Dosya oluşturuldu.')
    w.unmount()
  })

  it('dosya detayinda belge ekler, gorev tamamlar ve ayrilik islemi yapar', async () => {
    const w = await gorunumKur(Ozluk)
    await w.get('[data-test="dosya-detay-5"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.dosya).toHaveBeenCalledWith(5)
    expect(w.get('[data-test="dosya-detay-dialog"]').text()).toContain('Ali Veli')

    await w.get('[data-test="belge-ekle"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="belge-ad"]').setValue('Diploma')
    await w.get('[data-test="belge-gecerlilik"]').setValue('2030-01-01')
    await w.get('[data-test="belge-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.belgeEkle).toHaveBeenCalledWith(
      5,
      expect.objectContaining({
        tur: 'KIMLIK',
        ad: 'Diploma',
        gecerlilikTarihi: '2030-01-01',
        durum: null
      })
    )
    expect(w.get('[data-test="dosya-belgeler"]').text()).toContain('Diploma')

    await w.get('[data-test="ozluk-detay-tab-gorevler"]').trigger('click')
    await w.get('[data-test="gorev-tamamla-1"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.gorevDurumGuncelle).toHaveBeenCalledWith(1, { durum: 'TAMAMLANDI' })

    await w.get('[data-test="dosya-ayrilik-btn"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="ayrilik-dialog"]').exists()).toBe(true)
    await w.get('[data-test="ayrilik-tarih"]').setValue('2026-12-31')
    await w.get('[data-test="ayrilik-aciklama"]').setValue('İstifa')
    await w.get('[data-test="ayrilik-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.ayrilik).toHaveBeenCalledWith(5, {
      cikisTarihi: '2026-12-31',
      aciklama: 'İstifa'
    })
    expect(toast.basarili).toHaveBeenCalledWith('Ayrılık işlemi kaydedildi.')
    w.unmount()
  })

  it('belge hatirlatmalarini listeler ve satirdan dosya detayini acar', async () => {
    const w = await gorunumKur(Ozluk)
    await w.get('[data-test="ozluk-tab-hatirlatmalar"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.hatirlatmalar).toHaveBeenCalled()
    expect(w.get('[data-test="hatirlatma-yaklasan-tablo"]').text()).toContain('Kimlik fotokopisi')
    expect(w.get('[data-test="hatirlatma-dolan-tablo"]').text()).toContain('-5')
    await w.get('[data-test="hatirlatma-yaklasan-ac-0"]').trigger('click')
    await flushPromises()
    expect(api.ozlukAPI.dosya).toHaveBeenCalledWith(5)
    expect(w.find('[data-test="dosya-detay-dialog"]').exists()).toBe(true)
    w.unmount()
  })
})
