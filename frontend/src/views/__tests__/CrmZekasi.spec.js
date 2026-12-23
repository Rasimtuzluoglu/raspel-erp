import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'
import { useAuthStore } from '../../stores/authStore.js'
import { crmZekaStubs } from '../../__tests__/crmZekaStubs.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    crmZekaAPI: {
      ozet: f(), yenile: f(), musteriler: f(), musteri: f(), segmentler: f(),
      karlilik: f(), temsilciler: f(), teklifDonusum: f(), riskSinyalleri: f(),
      riskYoksay: f(), oneriler: f(), memnuniyet: f(),
      profil: f(), profilKaydet: f(), ozelGunEkle: f(), ozelGunSil: f(), fiyatGecmisi: f(),
      ziyaretler: f(), ziyaretOlustur: f(), ziyaretGuncelle: f(), ziyaretDurum: f(), ziyaretSil: f(),
      sikayetler: f(), sikayetOlustur: f(), sikayetGuncelle: f(), sikayetDurum: f(), sikayetSil: f(),
      anketler: f(), anketOlustur: f(), anketGuncelle: f(), anketSil: f(), anketDavetOlustur: f(),
      anketCevaplari: f(), anketPublic: f(), anketCevapla: f()
    },
    cariHesapAPI: { getAll: f() },
    kullaniciAPI: { getAll: f() }
  }
})

vi.mock('../../api/index.js', () => api)

import CrmZekasi from '../CrmZekasi.vue'

const OZET = {
  musteriSayisi: 120,
  riskliYuksekSayisi: 7,
  riskliOrtaSayisi: 15,
  acikRiskGoreviSayisi: 4,
  acikSikayetSayisi: 2,
  nps: 42.5,
  csat: 4.3,
  anketCevapSayisi: 30,
  teklifDonusumOrani: 35.5,
  toplamCiro: 1250000,
  brutKar: 310000,
  ortalamaSiparisTutari: 2500,
  hesaplamaTarihi: '2026-12-23T10:00:00',
  segmentOzetleri: [
    { segment: 'SADIK', adet: 40, toplamCiro: 500000, brutKar: 120000, ortalamaLtv: 12500, riskliSayisi: 2 }
  ],
  riskSinyalleri: [],
  bugunAranacaklar: [
    { cariHesapId: 11, cariAd: 'Beta A.Ş.', riskSeviyesi: 'ORTA', riskSkoru: 55, gecenGun: 80 },
    { cariHesapId: 10, cariAd: 'Alfa Ltd.', riskSeviyesi: 'YUKSEK', riskSkoru: 88, gecenGun: 120 }
  ],
  yaklasanOzelGunler: [
    { cariHesapId: 12, cariAd: 'Gamma A.Ş.', tur: 'DOGUM_GUNU', ad: 'Kuruluş', tarih: '2026-12-25', kalanGun: 2 }
  ]
}

const RISKLER = [
  { id: 5, cariHesapId: 10, cariAd: 'Alfa Ltd.', temsilciAd: 'Ayşe Temsilci', seviye: 'YUKSEK', skor: 88, gecikmeOrani: 3.0, gerekceler: ['Beklenen aralığın 3 katı', 'Azalan sipariş'], durum: 'ACIK', gorevId: 44, gorevBaslik: 'Risk araması', gorevDurum: 'ACIK' },
  { id: 6, cariHesapId: 11, cariAd: 'Beta A.Ş.', temsilciAd: 'Mehmet Temsilci', seviye: 'ORTA', skor: 55, gecikmeOrani: 1.6, gerekceler: ['Sipariş sıklığı düştü'], durum: 'ACIK' }
]

const MUSTERI_METRIK = {
  cariHesapId: 10, cariAd: 'Alfa Ltd.', temsilciAd: 'Ayşe Temsilci', segment: 'SADIK', segmentGerekce: 'Düzenli alım',
  sonAlisverisTarihi: '2026-09-20', gecenGun: 120, faturaSayisi: 12, toplamCiro: 300000, brutKar: 90000,
  karMarjiYuzde: 30, ortalamaAlisverisAraligiGun: 30, ortalamaSiparisTutari: 25000, medyanSiparisTutari: 24000,
  ltvGerceklesen: 150000, ltvTahmini12Ay: 180000, riskSeviyesi: 'YUKSEK', riskSkoru: 88,
  riskGerekceleri: ['Beklenen aralığın 3 katı'], maliyetVerisiTam: true, riskGuveni: 'ORTA'
}

const MusteriDetay = {
  cariHesapId: 10, cariAd: 'Alfa Ltd.', telefon: '0212 000 00 00', email: 'info@alfa.com', temsilciAd: 'Ayşe Temsilci',
  segment: 'SADIK', aktif: true,
  profil: {
    id: 1, cariHesapId: 10, dogumGunu: 5, dogumAyi: 3, iletisimIzni: true,
    ozelGunler: [{ id: 9, cariHesapId: 10, ad: 'Kuruluş', ay: 4, gun: 12, hatirlatmaGunOnce: 3, aktif: true }]
  },
  metrik: { ...MUSTERI_METRIK, sonAlisverisTarihi: '2026-09-20' },
  aktifRiskSinyali: { ...RISKLER[0] },
  acikGorevler: [{ id: 44, baslik: 'Risk araması', aciklama: 'Ara ve not al', bitisTarihi: '2026-12-24', oncelik: 'YUKSEK', durum: 'ACIK' }],
  oneriler: [{ stokId: 3, urunAd: 'Ürün X', gerekce: 'Birlikte alınır', skor: 91, kaynak: 'BIRLIKTE', tahminiYenidenAlimTarihi: '2027-01-10' }]
}

const kopya = (o) => JSON.parse(JSON.stringify(o))

const varsayilanMocks = () => {
  api.crmZekaAPI.ozet.mockResolvedValue({ data: kopya(OZET) })
  api.crmZekaAPI.yenile.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.riskSinyalleri.mockResolvedValue({ data: kopya(RISKLER) })
  api.crmZekaAPI.riskYoksay.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.musteriler.mockResolvedValue({ data: { icerik: [kopya(MUSTERI_METRIK)], toplam: 45, sayfa: 0, boyut: 20 } })
  api.crmZekaAPI.musteri.mockResolvedValue({ data: kopya(MusteriDetay) })
  api.crmZekaAPI.segmentler.mockResolvedValue({ data: [{ segment: 'SADIK', adet: 40, toplamCiro: 500000, brutKar: 120000, ortalamaLtv: 12500, riskliSayisi: 2 }, { segment: 'UYKUDA', adet: 10, toplamCiro: 20000, brutKar: 5000, ortalamaLtv: 2000, riskliSayisi: 6 }] })
  api.crmZekaAPI.karlilik.mockResolvedValue({ data: [{ cariHesapId: 10, cariAd: 'Alfa Ltd.', temsilciAd: 'Ayşe Temsilci', faturaSayisi: 4, toplamCiro: 100000, toplamMaliyet: 60000, brutKar: 40000, karMarjiYuzde: 40, maliyetVerisiTam: false, ortalamaSiparisTutari: 25000 }] })
  api.crmZekaAPI.temsilciler.mockResolvedValue({ data: [{ temsilciId: 2, temsilciAd: 'Ayşe Temsilci', musteriSayisi: 30, riskliMusteriSayisi: 5, toplamCiro: 400000, brutKar: 120000, karMarjiYuzde: 30, riskGoreviSayisi: 10, tamamlananRiskGoreviSayisi: 8, riskGorevTamamlamaOrani: 80, planlananZiyaretSayisi: 12, tamamlananZiyaretSayisi: 9, teklifSayisi: 20, donusanTeklifSayisi: 7, teklifDonusumOrani: 35, acikSikayetSayisi: 1, ortalamaNps: 44, ortalamaCsat: 4.2 }] })
  api.crmZekaAPI.teklifDonusum.mockResolvedValue({ data: { toplamTeklifSayisi: 20, gonderilenTeklifSayisi: 18, donusanTeklifSayisi: 7, donusumOrani: 35, tutarBazliDonusumOrani: 40, ortalamaDonusumGun: 6, temsilciler: [{ temsilciId: 2, temsilciAd: 'Ayşe Temsilci', gonderilen: 18, donusan: 7, donusumOrani: 38.9, ortalamaDonusumGun: 5 }] } })
  api.crmZekaAPI.ziyaretler.mockResolvedValue({ data: [
    { id: 21, cariHesapId: 10, cariHesapAd: 'Alfa Ltd.', temsilciId: 2, temsilciAd: 'Ayşe Temsilci', tur: 'SAHA', planlananTarih: '2026-12-20T10:00:00', durum: 'PLANLANDI', notlar: 'Yerinde görüşme' },
    { id: 22, cariHesapId: 11, cariHesapAd: 'Beta A.Ş.', temsilciId: 2, temsilciAd: 'Ayşe Temsilci', tur: 'TELEFON', planlananTarih: '2026-12-28T14:00:00', durum: 'PLANLANDI', notlar: '' }
  ] })
  api.crmZekaAPI.ziyaretOlustur.mockResolvedValue({ data: { id: 30 } })
  api.crmZekaAPI.ziyaretGuncelle.mockResolvedValue({ data: { id: 21 } })
  api.crmZekaAPI.ziyaretDurum.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.ziyaretSil.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.sikayetler.mockResolvedValue({ data: [
    { id: 31, cariHesapId: 10, cariHesapAd: 'Alfa Ltd.', baslik: 'Geç teslimat', aciklama: 'Sipariş geç geldi', kategori: 'Sevkiyat', oncelik: 'YUKSEK', durum: 'ACIK', atananKullaniciAd: 'Ayşe Temsilci', slaDurumu: 'YAKLASAN', acilisTarihi: '2026-12-20', cozumNotu: '' },
    { id: 32, cariHesapId: 11, cariHesapAd: 'Beta A.Ş.', baslik: 'Fatura hatası', aciklama: '', kategori: 'Fatura', oncelik: 'ORTA', durum: 'COZULDU', atananKullaniciAd: 'Mehmet Temsilci', slaDurumu: 'TAMAM', acilisTarihi: '2026-12-10', cozumNotu: 'Düzeltildi' }
  ] })
  api.crmZekaAPI.sikayetOlustur.mockResolvedValue({ data: { id: 40 } })
  api.crmZekaAPI.sikayetGuncelle.mockResolvedValue({ data: { id: 31 } })
  api.crmZekaAPI.sikayetDurum.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.sikayetSil.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.anketler.mockResolvedValue({ data: [
    { id: 50, baslik: 'Genel Memnuniyet', aciklama: 'Kısa anket', tur: 'NPS', aktif: true, olusturmaTarihi: '2026-11-01T09:00:00' }
  ] })
  api.crmZekaAPI.anketOlustur.mockResolvedValue({ data: { id: 51 } })
  api.crmZekaAPI.anketGuncelle.mockResolvedValue({ data: { id: 50 } })
  api.crmZekaAPI.anketSil.mockResolvedValue({ data: { basarili: true } })
  api.crmZekaAPI.anketDavetOlustur.mockResolvedValue({ data: { id: 70, anketId: 50, cariHesapId: 10, url: '/anket/rawtok123', token: 'rawtok123', durum: 'AKTIF', sonGecerlilikTarihi: '2027-01-23T10:00:00' } })
  api.crmZekaAPI.anketCevaplari.mockResolvedValue({ data: [
    { id: 60, anketId: 50, anketBaslik: 'Genel Memnuniyet', anketTur: 'NPS', cariHesapId: 10, cariHesapAd: 'Alfa Ltd.', puan: 9, yorum: 'Harika', olusturmaTarihi: '2026-12-15T11:00:00' }
  ] })
  api.crmZekaAPI.memnuniyet.mockResolvedValue({ data: { nps: 42.5, csat: 4.3, cevapSayisi: 30, npsCevapSayisi: 20, csatCevapSayisi: 10, sonCevaplar: [] } })
  api.crmZekaAPI.profil.mockResolvedValue({ data: kopya(MusteriDetay.profil) })
  api.crmZekaAPI.fiyatGecmisi.mockResolvedValue({ data: [] })
  api.cariHesapAPI.getAll.mockResolvedValue({ data: { content: [{ id: 10, ad: 'Alfa Ltd.' }, { id: 11, ad: 'Beta A.Ş.' }] } })
  api.kullaniciAPI.getAll.mockResolvedValue({ data: { content: [{ id: 2, displayName: 'Ayşe Temsilci' }, { id: 3, displayName: 'Mehmet Temsilci' }] } })
}

const sayfaKur = async (url = '/crm-zekasi', role = 'ADMIN') => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const authStore = useAuthStore(pinia)
  authStore.kullanici = { id: 1, role, username: 'kullanici' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', name: 'Ana', component: { template: '<div />' } },
      { path: '/crm-zekasi', name: 'CrmZekasi', component: { template: '<div />' } }
    ]
  })
  await router.push(url)
  await router.isReady()
  const wrapper = mount(CrmZekasi, {
    global: {
      plugins: [pinia, PrimeVue, ToastService, i18n, router],
      stubs: crmZekaStubs()
    }
  })
  await flushPromises()
  return { wrapper, router, pinia }
}

describe('CrmZekasi sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    varsayilanMocks()
  })

  it('genel bakista KPI, risk sinyali aciklamasi, sinyaller ve oncelikli arama listesi gosterilir', async () => {
    const { wrapper } = await sayfaKur()

    expect(wrapper.text()).toContain('Müşteri Zekâsı')
    expect(wrapper.findAll('.kpi-stub').length).toBeGreaterThanOrEqual(10)
    expect(wrapper.text()).toContain('120')
    expect(wrapper.text()).toContain('NPS 42,5 · CSAT 4,3')

    const uyari = wrapper.get('[data-test="zeka-risk-uyari"]')
    expect(uyari.text()).toContain('Geçmiş veriye dayalı risk sinyali, kesin kayıp değildir')

    const satirlar = wrapper.findAll('[data-test="zeka-risk-satiri"]')
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0].text()).toContain('Alfa Ltd.')
    expect(satirlar[0].text()).toContain('3,0×')
    expect(satirlar[0].text()).toContain('Risk araması')

    const bugun = wrapper.findAll('[data-test="zeka-bugun-liste"] li')
    expect(bugun).toHaveLength(2)
    // Yuksek risk once siralanir
    expect(bugun[0].text()).toContain('Alfa Ltd.')
    expect(bugun[1].text()).toContain('Beta A.Ş.')
    expect(wrapper.get('[data-test="zeka-ozelgun-liste"]').text()).toContain('Gamma A.Ş.')
  })

  it('yok sayma nedeni zorunludur ve nedenle birlikte API cagrilir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.findAll('[data-test="zeka-risk-yoksay"]')[0].trigger('click')

    expect(wrapper.find('[data-test="yoksay-neden"]').exists()).toBe(true)
    await wrapper.get('[data-test="yoksay-kaydet"]').trigger('click')
    expect(api.crmZekaAPI.riskYoksay).not.toHaveBeenCalled()

    await wrapper.get('[data-test="yoksay-neden"]').setValue('Müşteri ile görüşüldü')
    await wrapper.get('[data-test="yoksay-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.crmZekaAPI.riskYoksay).toHaveBeenCalledWith(5, 'Müşteri ile görüşüldü')
    expect(api.crmZekaAPI.ozet).toHaveBeenCalledTimes(2)
  })

  it('yenile butonu yalniz admin icin gorunur ve analizi yeniler', async () => {
    const { wrapper } = await sayfaKur('/crm-zekasi', 'USER')
    expect(wrapper.find('[data-test="zeka-yenile"]').exists()).toBe(false)

    const admin = await sayfaKur('/crm-zekasi', 'ADMIN')
    api.crmZekaAPI.ozet.mockClear()
    await admin.wrapper.get('[data-test="zeka-yenile"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.yenile).toHaveBeenCalled()
    expect(api.crmZekaAPI.ozet).toHaveBeenCalledTimes(1)
  })

  it('musteriler sekmesi filtre, sayfalama ve musteri 360 panelini calistirir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.get('[data-test="zeka-tab-musteriler"]').trigger('click')
    await flushPromises()

    expect(api.crmZekaAPI.musteriler).toHaveBeenCalledWith(expect.objectContaining({ sayfa: 0, boyut: 20 }))
    const satir = wrapper.get('[data-test="musteri-satiri"]')
    expect(satir.text()).toContain('Alfa Ltd.')
    expect(satir.text()).toContain('Yüksek')
    expect(satir.text()).toContain('12 ay tahmini')

    await wrapper.get('[data-test="musteri-arama"]').setValue('Alfa')
    await wrapper.get('[data-test="musteri-filtre-risk"]').setValue('YUKSEK')
    await wrapper.get('form.filtre-serit').trigger('submit')
    await flushPromises()
    expect(api.crmZekaAPI.musteriler).toHaveBeenLastCalledWith(expect.objectContaining({ q: 'Alfa', risk: 'YUKSEK', sayfa: 0 }))

    await wrapper.get('[data-test="musteri-sonraki"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.musteriler).toHaveBeenLastCalledWith(expect.objectContaining({ sayfa: 1 }))

    await wrapper.get('[data-test="musteri-satiri"] .musteri-link').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.musteri).toHaveBeenCalledWith(10)
    expect(wrapper.find('[data-test="crm-musteri-360"]').exists()).toBe(true)
  })

  it('segment, karlilik, temsilci ve teklif sekmeleri verileri yukler; maliyet uyarisi gosterilir', async () => {
    const { wrapper } = await sayfaKur()

    await wrapper.get('[data-test="zeka-tab-segmentler"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.segmentler).toHaveBeenCalled()
    expect(wrapper.get('[data-test="segment-tablosu"]').text()).toContain('Uykuda')

    await wrapper.get('[data-test="zeka-tab-karlilik"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.karlilik).toHaveBeenCalledWith(expect.objectContaining({
      baslangic: expect.stringMatching(/^\d{4}-01-01$/),
      bitis: expect.stringMatching(/^\d{4}-\d{2}-\d{2}$/),
      limit: 200
    }))
    expect(wrapper.get('[data-test="karlilik-maliyet-uyari"]').text()).toContain('maliyet bilgisi eksik')
    expect(wrapper.get('[data-test="karlilik-tablosu"]').text()).toContain('Alfa Ltd.')

    await wrapper.get('[data-test="zeka-tab-temsilciler"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.temsilciler).toHaveBeenCalled()
    const temsilciTablo = wrapper.get('[data-test="temsilci-tablosu"]')
    expect(temsilciTablo.text()).toContain('Ayşe Temsilci')
    expect(temsilciTablo.text()).toContain('%80')

    await wrapper.get('[data-test="zeka-tab-teklif"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.teklifDonusum).toHaveBeenCalled()
    expect(wrapper.get('[data-test="teklif-tablosu"]').text()).toContain('%38,9')
  })

  it('ziyaret olusturur, tamamlar ve iptal onayini sorar', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.get('[data-test="zeka-tab-ziyaretler"]').trigger('click')
    await flushPromises()

    const satirlar = wrapper.findAll('[data-test="ziyaret-satiri"]')
    expect(satirlar).toHaveLength(2)
    expect(satirlar[0].classes()).toContain('satir-gecikmis')

    await wrapper.get('[data-test="ziyaret-yeni"]').trigger('click')
    await wrapper.get('[data-test="ziyaret-form-musteri"]').setValue('10')
    await wrapper.get('[data-test="ziyaret-form-temsilci"]').setValue('2')
    await wrapper.get('[data-test="ziyaret-form-not"]').setValue('İlk ziyaret')
    await wrapper.get('[data-test="ziyaret-form-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.ziyaretOlustur).toHaveBeenCalledWith({
      cariHesapId: 10,
      temsilciId: 2,
      tur: 'SAHA',
      planlananTarih: expect.stringMatching(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$/),
      notlar: 'İlk ziyaret'
    })

    const tamamlaButonlari = wrapper.findAll('[data-test="ziyaret-tamamla"]')
    await tamamlaButonlari[0].trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.ziyaretDurum).toHaveBeenCalledWith(21, 'TAMAMLANDI')

    await wrapper.findAll('[data-test="ziyaret-iptal"]')[0].trigger('click')
    expect(wrapper.find('[data-test="onay-kabul"]').exists()).toBe(true)
    await wrapper.get('[data-test="onay-kabul"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.ziyaretDurum).toHaveBeenCalledWith(21, 'IPTAL')
  })

  it('sikayet durum gecislerini calistirir ve cozum notunu zorunlu tutar', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.get('[data-test="zeka-tab-sikayetler"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-test="sikayet-satiri"]')).toHaveLength(2)

    await wrapper.get('[data-test="sikayet-incele"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.sikayetDurum).toHaveBeenCalledWith(31, 'INCELENIYOR')

    await wrapper.get('[data-test="sikayet-coz"]').trigger('click')
    await wrapper.get('[data-test="cozum-kaydet"]').trigger('click')
    expect(api.crmZekaAPI.sikayetDurum).not.toHaveBeenCalledWith(31, 'COZULDU', expect.anything())
    expect(wrapper.find('[data-test="cozum-notu"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Çözüm notu zorunlu')

    await wrapper.get('[data-test="cozum-notu"]').setValue('Ürün yeniden gönderildi')
    await wrapper.get('[data-test="cozum-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.sikayetDurum).toHaveBeenCalledWith(31, 'COZULDU', 'Ürün yeniden gönderildi')

    // COZULDU durumundaki satirda Kapat aksiyonu vardir
    await wrapper.findAll('[data-test="sikayet-kapat"]')[0].trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.sikayetDurum).toHaveBeenCalledWith(32, 'KAPANDI', 'Düzeltildi')

    // Yeni sikayet
    await wrapper.get('[data-test="sikayet-yeni"]').trigger('click')
    await wrapper.get('[data-test="sikayet-form-musteri"]').setValue('10')
    await wrapper.get('[data-test="sikayet-form-baslik"]').setValue('Yeni şikâyet')
    await wrapper.get('[data-test="sikayet-form-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.sikayetOlustur).toHaveBeenCalledWith(expect.objectContaining({
      cariHesapId: 10,
      baslik: 'Yeni şikâyet',
      durum: 'ACIK',
      oncelik: 'ORTA'
    }))
  })

  it('memnuniyet sekmesinde anket olusturur, aktiflik degistirir, davet linki kopyalar', async () => {
    const yaz = vi.fn().mockResolvedValue(undefined)
    navigator.clipboard.writeText = yaz
    const { wrapper } = await sayfaKur()
    await wrapper.get('[data-test="zeka-tab-memnuniyet"]').trigger('click')
    await flushPromises()

    expect(api.crmZekaAPI.anketler).toHaveBeenCalled()
    expect(api.crmZekaAPI.memnuniyet).toHaveBeenCalled()
    expect(api.crmZekaAPI.anketCevaplari).toHaveBeenCalledWith(expect.objectContaining({ limit: 100 }))
    expect(wrapper.get('[data-test="cevap-tablosu"]').text()).toContain('Harika')

    await wrapper.get('[data-test="anket-yeni"]').trigger('click')
    await wrapper.get('[data-test="anket-form-baslik"]').setValue('Yeni Anket')
    await wrapper.get('[data-test="anket-form-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.anketOlustur).toHaveBeenCalledWith({ baslik: 'Yeni Anket', aciklama: '', tur: 'NPS', aktif: true })

    await wrapper.get('[data-test="anket-aktif-degistir"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.anketGuncelle).toHaveBeenCalledWith(50, expect.objectContaining({ aktif: false }))

    await wrapper.get('[data-test="anket-davet"]').trigger('click')
    await wrapper.get('[data-test="davet-cari"]').setValue('10')
    await wrapper.get('[data-test="davet-olustur"]').trigger('click')
    await flushPromises()
    expect(api.crmZekaAPI.anketDavetOlustur).toHaveBeenCalledWith(50, 10)

    const urlAlani = wrapper.get('[data-test="davet-url"]')
    const beklenenUrl = new URL('/anket/rawtok123', window.location.origin).href
    expect(urlAlani.element.value).toBe(beklenenUrl)

    await wrapper.get('[data-test="davet-kopyala"]').trigger('click')
    await flushPromises()
    expect(yaz).toHaveBeenCalledWith(beklenenUrl)
    expect(wrapper.get('[data-test="davet-kopyala"]').text()).toContain('Bağlantı kopyalandı')
  })

  it('cariId sorgu parametresi ile acilinca musteri 360 panelini acar', async () => {
    const { wrapper } = await sayfaKur('/crm-zekasi?cariId=10')
    expect(api.crmZekaAPI.musteri).toHaveBeenCalledWith(10)
    expect(wrapper.find('[data-test="crm-musteri-360"]').exists()).toBe(true)
    expect(wrapper.get('[data-test="crm-musteri-360"]').text()).toContain('Alfa Ltd.')
  })
})
