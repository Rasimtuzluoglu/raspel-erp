import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'
import { crmZekaStubs } from '../../__tests__/crmZekaStubs.js'

const api = vi.hoisted(() => ({
  crmZekaAPI: {
    musteri: vi.fn(),
    profil: vi.fn(),
    profilKaydet: vi.fn(),
    ozelGunEkle: vi.fn(),
    ozelGunSil: vi.fn(),
    fiyatGecmisi: vi.fn(),
    ziyaretler: vi.fn(),
    sikayetler: vi.fn(),
    anketCevaplari: vi.fn()
  }
}))

vi.mock('../../api/index.js', () => api)

import CrmMusteriZekasiDrawer from '../crm/CrmMusteriZekasiDrawer.vue'

const PROFIL = {
  id: 1,
  cariHesapId: 10,
  dogumGunu: 5,
  dogumAyi: 3,
  iletisimIzni: true,
  ozelGunler: [{ id: 9, cariHesapId: 10, ad: 'Kuruluş', ay: 4, gun: 12, hatirlatmaGunOnce: 3, aktif: true }]
}

const DETAY = {
  cariHesapId: 10,
  cariAd: 'Alfa Ltd.',
  telefon: '0212 000 00 00',
  email: 'info@alfa.com',
  temsilciAd: 'Ayşe Temsilci',
  bakiye: 12000,
  krediLimiti: 50000,
  aktif: true,
  segment: 'SADIK',
  profil: PROFIL,
  metrik: {
    cariHesapId: 10, cariAd: 'Alfa Ltd.', segment: 'SADIK', segmentGerekce: 'Düzenli alım',
    sonAlisverisTarihi: '2026-09-20', gecenGun: 120, faturaSayisi: 12, toplamCiro: 300000,
    toplamMaliyet: 210000, brutKar: 90000, karMarjiYuzde: 30, ortalamaAlisverisAraligiGun: 30,
    ortalamaSiparisTutari: 25000, medyanSiparisTutari: 24000, ltvGerceklesen: 150000,
    ltvTahmini12Ay: 180000, riskSeviyesi: 'YUKSEK', riskSkoru: 88, riskGuveni: 'ORTA',
    riskGerekceleri: ['Beklenen aralığın 3 katı', 'Azalan sipariş'], gecikmeOrani: 3.0,
    beklenenAralikGun: 45
  },
  aktifRiskSinyali: {
    id: 5, cariHesapId: 10, seviye: 'YUKSEK', skor: 88, gecikmeOrani: 3.0,
    gerekceler: ['Beklenen aralığın 3 katı'], durum: 'GOREVLENDIRILDI',
    gorevId: 44, gorevBaslik: 'Risk araması', gorevDurum: 'ACIK'
  },
  acikGorevler: [
    { id: 44, baslik: 'Risk araması', aciklama: 'Ara ve not al', bitisTarihi: '2026-12-24', oncelik: 'YUKSEK', durum: 'ACIK' }
  ],
  oneriler: [
    { stokId: 3, urunAd: 'Ürün X', gerekce: 'Birlikte alınır', skor: 91, kaynak: 'BIRLIKTE', tahminiYenidenAlimTarihi: '2027-01-10' }
  ]
}

const kur = async (props = {}) => {
  const wrapper = mount(CrmMusteriZekasiDrawer, {
    props: { visible: true, cariId: 10, ...props },
    global: {
      plugins: [PrimeVue, ToastService, i18n],
      stubs: crmZekaStubs()
    }
  })
  await flushPromises()
  return wrapper
}

describe('CrmMusteriZekasiDrawer', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    api.crmZekaAPI.musteri.mockResolvedValue({ data: JSON.parse(JSON.stringify(DETAY)) })
    api.crmZekaAPI.profil.mockResolvedValue({ data: JSON.parse(JSON.stringify(PROFIL)) })
    api.crmZekaAPI.profilKaydet.mockImplementation((_id, veri) => Promise.resolve({ data: veri }))
    api.crmZekaAPI.ozelGunEkle.mockResolvedValue({ data: { id: 12 } })
    api.crmZekaAPI.ozelGunSil.mockResolvedValue({ data: { basarili: true } })
    api.crmZekaAPI.fiyatGecmisi.mockResolvedValue({ data: [
      { id: 1, cariHesapId: 10, stokId: 3, urunAd: 'Ürün X', eskiFiyat: 100, yeniFiyat: 120, degisimTarihi: '2026-11-10T09:00:00', degistirenKullaniciAd: 'Admin', kaynak: 'EL' }
    ] })
    api.crmZekaAPI.ziyaretler.mockResolvedValue({ data: [
      { id: 21, cariHesapId: 10, cariHesapAd: 'Alfa Ltd.', tur: 'SAHA', planlananTarih: '2026-12-20T10:00:00', durum: 'TAMAMLANDI', notlar: 'Görüşüldü' }
    ] })
    api.crmZekaAPI.sikayetler.mockResolvedValue({ data: [
      { id: 31, cariHesapId: 10, cariHesapAd: 'Alfa Ltd.', baslik: 'Geç teslimat', oncelik: 'YUKSEK', durum: 'ACIK', acilisTarihi: '2026-12-20' }
    ] })
    api.crmZekaAPI.anketCevaplari.mockResolvedValue({ data: [
      { id: 60, cariHesapId: 10, anketBaslik: 'Genel Memnuniyet', anketTur: 'NPS', puan: 9, yorum: 'Harika', olusturmaTarihi: '2026-12-15T11:00:00' }
    ] })
  })

  it('ozet sekmesinde metrikler, risk gerekceleri, aktif sinyal, gorevler ve onerileri gosterir', async () => {
    const w = await kur()
    expect(api.crmZekaAPI.musteri).toHaveBeenCalledWith(10)
    const metin = w.get('[data-test="crm-musteri-360"]').text()
    expect(metin).toContain('Alfa Ltd.')
    expect(metin).toContain('Düzenli alım')
    expect(metin).toContain('Yüksek · 88')
    expect(metin).toContain('3,0×')
    expect(metin).toContain('Beklenen aralığın 3 katı')
    expect(metin).toContain('Risk araması')
    expect(metin).toContain('Ürün X')
    expect(metin).toContain('Birlikte alınan')
    expect(w.get('[data-test="m360-risk-gerekceleri"]').text()).toContain('Azalan sipariş')
    expect(w.get('[data-test="m360-aktif-sinyal"]').text()).toContain('Risk araması')
  })

  it('profil kaydeder, aralik hatasini yakalar ve ozel gun ekleyip siler', async () => {
    const w = await kur()
    await w.get('[data-test="m360-tab-profil"]').trigger('click')

    const gun = w.get('[data-test="m360-dogum-gunu"]')
    const ay = w.get('[data-test="m360-dogum-ayi"]')
    expect(gun.element.value).toBe('5')
    expect(ay.element.value).toBe('3')

    await w.get('[data-test="m360-iletisim-izni"]').trigger('click')
    await gun.setValue('15')
    await w.get('form.profil-form').trigger('submit')
    await flushPromises()
    expect(api.crmZekaAPI.profilKaydet).toHaveBeenCalledWith(10, { dogumGunu: 15, dogumAyi: 3, iletisimIzni: false })

    await gun.setValue('40')
    await w.get('form.profil-form').trigger('submit')
    expect(w.text()).toContain('Gün 1-31, ay 1-12 aralığında olmalı')

    // Ozel gun ekleme
    await w.get('form.ozelgun-form').trigger('submit')
    expect(api.crmZekaAPI.ozelGunEkle).not.toHaveBeenCalled()
    await w.get('[data-test="m360-og-ad"]').setValue('Bayram')
    await w.get('[data-test="m360-og-gun"]').setValue('1')
    await w.get('[data-test="m360-og-ay"]').setValue('5')
    await w.get('[data-test="m360-og-hatirlatma"]').setValue('2')
    await w.get('form.ozelgun-form').trigger('submit')
    await flushPromises()
    expect(api.crmZekaAPI.ozelGunEkle).toHaveBeenCalledWith(10, { ad: 'Bayram', gun: 1, ay: 5, hatirlatmaGunOnce: 2 })

    // Ozel gun silme (satir ici onay)
    await w.get('[data-test="m360-ozelgun-sil"]').trigger('click')
    expect(api.crmZekaAPI.ozelGunSil).not.toHaveBeenCalled()
    await w.get('[data-test="m360-ozelgun-sil-onayla"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.ozelGunSil).toHaveBeenCalledWith(9)
  })

  it('fiyat gecmisi, ziyaret, sikayet ve cevap sekmelerini yukler', async () => {
    const w = await kur()

    await w.get('[data-test="m360-tab-fiyat"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.fiyatGecmisi).toHaveBeenCalledWith(10, { limit: 50 })
    expect(w.text()).toContain('Ürün X')
    expect(w.text()).toContain('100,00 ₺')
    expect(w.text()).toContain('120,00 ₺')

    await w.get('[data-test="m360-tab-ziyaretler"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.ziyaretler).toHaveBeenCalledWith({ cariId: 10 })
    expect(w.text()).toContain('Görüşüldü')

    await w.get('[data-test="m360-tab-sikayetler"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.sikayetler).toHaveBeenCalledWith({ cariId: 10 })
    expect(w.text()).toContain('Geç teslimat')

    await w.get('[data-test="m360-tab-cevaplar"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.anketCevaplari).toHaveBeenCalledWith({ cariId: 10, limit: 50 })
    expect(w.text()).toContain('Harika')
  })

  it('yukleme hatasinda hata ve tekrar dene gosterir', async () => {
    api.crmZekaAPI.musteri.mockRejectedValueOnce(new Error('boom'))
    const w = await kur()
    expect(w.text()).toContain('Müşteri verileri yüklenemedi')
    const tekrar = w.findAll('button').find((b) => b.text().includes('Tekrar Dene'))
    expect(tekrar).toBeTruthy()
    await tekrar.trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.musteri).toHaveBeenCalledTimes(2)
    expect(w.text()).toContain('Alfa Ltd.')
  })
})
