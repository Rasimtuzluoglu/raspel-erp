import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import PrimeVue from 'primevue/config'
import i18n from '../../i18n.js'
import { crmZekaStubs } from '../../__tests__/crmZekaStubs.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    stokZekasiAPI: {
      ozet: f(), yaslandirma: f(),
      iliskiler: f(), iliskiKaydet: f(), iliskiSil: f(), uyumluUrunler: f(), alternatifler: f(),
      rulolar: f(), ruloGiris: f(), ruloCikis: f(),
      lokasyonlar: f(), lokasyonKaydet: f(), lokasyonSil: f(), lokasyonStokAyarla: f(),
      hareketGecmisi: f(),
      toplamalar: f(), toplamaOlustur: f(), toplama: f(), toplamaTara: f(),
      kalemTopla: f(), kalemFarkNedeni: f(), toplamaTamamla: f(), toplamaIptal: f(),
      sayimOturumlari: f(), sayimOturumuOlustur: f(), sayimOturumu: f(),
      sayimTara: f(), sayimSatirGuncelle: f(), sayimTamamla: f(), sayimIptal: f()
    },
    stokAPI: { getAll: f(), getById: f() },
    depoAPI: { getAll: f() },
    siparisAPI: { getAll: f() },
    perakendeRaporAPI: { stokDevir: f() },
    tedarikSiparisOneriAPI: { oneriler: f() }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import StokZekasi from '../StokZekasi.vue'

const OZET = {
  stokKalemSayisi: 42,
  toplamStokDegeri: 123456,
  kritikStokSayisi: 3,
  aktifRuloSayisi: 2,
  ruloKalanMiktar: 45.5,
  rezerveMiktar: 10,
  acikToplamaSayisi: 1,
  acikSayimOturumuSayisi: 1,
  tanimliIliskiSayisi: 4,
  lokasyonSayisi: 5
}

const YAS = {
  satirlar: [
    {
      stokId: 10, stokKodu: 'MDF-01', ad: 'MDF Panel', birim: 'Adet', izlemeTipi: 'ADET',
      miktar: 5, deger: 500, enEskiGirisTarihi: '2026-10-01', yasGun: 80, sonCikisTarihi: '2026-12-01',
      hareketsizGun: 22, yasAraligi: '61-90'
    }
  ],
  aralikDegerleri: { '0-30': 100, '31-60': 200, '61-90': 500, '90+': 0 },
  toplamDeger: 800,
  kalemSayisi: 1
}

const ILISKILER = [
  {
    id: 1, kaynakStokId: 10, kaynakAd: 'MDF Panel', kaynakKod: 'MDF-01',
    hedefStokId: 11, hedefAd: 'PVC Kenar', hedefKod: 'PVC-01', hedefBirim: 'Metre',
    hedefMiktar: 12, hedefFiyat: 50, tur: 'UYUMLULUK', oncelik: 1, aktif: true,
    aciklama: 'Kenar bandı uyumlu'
  }
]

const RULOLAR = [
  {
    id: 5, stokId: 11, stokAdi: 'PVC Kenar', seriNo: 'RUL-5', depoId: 1, lokasyonId: 3,
    miktar: 50, kalanMiktar: 20, durum: 'STOKTA', girisTarihi: '2026-12-01'
  }
]

const LOKASYONLAR = [
  {
    id: 3, depoId: 1, depoAd: 'Merkez Depo', kod: 'A-01', ad: 'Raf A',
    koridor: '1', raf: '2', bolum: '3', barkod: 'LOK-1', aktif: true, toplamMiktar: 20,
    stoklar: [{ stokId: 11, stokKodu: 'PVC-01', stokAd: 'PVC Kenar', birim: 'Metre', miktar: 20 }]
  }
]

const TOPLAMALAR = [
  {
    id: 7, siparisId: 20, siparisNo: 'SIP-20', toplamaNo: 'TOP-SIP-20-1', depoId: 1,
    durum: 'BEKLIYOR', aciklama: '', olusturmaTarihi: '2026-12-20T10:00:00'
  }
]

const TOPLAMA_DETAY = {
  id: 7, siparisId: 20, siparisNo: 'SIP-20', toplamaNo: 'TOP-SIP-20-1', depoId: 1, durum: 'BEKLIYOR',
  kalemler: [
    {
      id: 70, siparisKalemId: 700, stokId: 10, stokKodu: 'MDF-01', stokAd: 'MDF Panel', birim: 'Adet',
      izlemeTipi: 'ADET', istenenMiktar: 10, toplananMiktar: 4, kalanMiktar: 6,
      mevcutStok: 20, kullanilabilirStok: 20, seriId: null, seriNo: null,
      lokasyonId: null, lokasyonKod: null, farkNedeni: '', notlar: null, durum: 'KISMEN_TOPLANDI'
    }
  ]
}

const SAYIMLAR = [
  {
    id: 9, depoId: 1, depoAd: 'Merkez Depo', baslik: 'Aylık Sayım', durum: 'ACIK',
    aciklama: '', baslangicTarihi: '2026-12-22T09:00:00', kalemSayisi: 2, farkliKalemSayisi: 1, toplamFark: -2
  }
]

const SAYIM_DETAY = {
  id: 9, depoId: 1, depoAd: 'Merkez Depo', baslik: 'Aylık Sayım', durum: 'ACIK',
  kalemSayisi: 2, farkliKalemSayisi: 1, toplamFark: -2,
  satirlar: [
    { id: 90, stokId: 10, stokAdi: 'MDF Panel', beklenenMiktar: 10, sayilanMiktar: 8, fark: -2, durum: 'TASLAK', oturumId: 9, sayildi: true },
    { id: 91, stokId: 11, stokAdi: 'PVC Kenar', beklenenMiktar: 5, sayilanMiktar: 0, fark: -5, durum: 'TASLAK', oturumId: 9, sayildi: false }
  ]
}

const HAREKETLER = [
  {
    kaynak: 'STOK_HAREKET', tarih: '2026-12-20', tur: 'GIRIS', miktar: 10, birim: 'Adet',
    aciklama: 'Alış girişi', depoAd: 'Merkez Depo', kaynakTip: 'FATURA', kaynakId: 5, cariHesapAd: 'Tedarikci A'
  },
  {
    kaynak: 'BELGE', tarih: '2026-12-19', tur: 'CIKIS', miktar: 3, birimFiyat: 100, tutar: 300,
    belgeNo: 'FAT-1', cariHesapAd: 'Musteri B', aciklama: 'Fatura'
  }
]

const kopya = (o) => JSON.parse(JSON.stringify(o))

const varsayilanMocks = () => {
  api.stokZekasiAPI.ozet.mockResolvedValue({ data: kopya(OZET) })
  api.stokZekasiAPI.yaslandirma.mockResolvedValue({ data: kopya(YAS) })
  api.stokZekasiAPI.iliskiler.mockResolvedValue({ data: kopya(ILISKILER) })
  api.stokZekasiAPI.iliskiKaydet.mockResolvedValue({ data: { id: 2 } })
  api.stokZekasiAPI.iliskiSil.mockResolvedValue({ data: null })
  api.stokZekasiAPI.rulolar.mockResolvedValue({ data: kopya(RULOLAR) })
  api.stokZekasiAPI.ruloGiris.mockResolvedValue({ data: { id: 6 } })
  api.stokZekasiAPI.ruloCikis.mockResolvedValue({ data: { kalanToplamRulo: 15 } })
  api.stokZekasiAPI.lokasyonlar.mockResolvedValue({ data: kopya(LOKASYONLAR) })
  api.stokZekasiAPI.lokasyonKaydet.mockResolvedValue({ data: { id: 4 } })
  api.stokZekasiAPI.lokasyonSil.mockResolvedValue({ data: null })
  api.stokZekasiAPI.lokasyonStokAyarla.mockResolvedValue({ data: { stokId: 10, miktar: 7 } })
  api.stokZekasiAPI.hareketGecmisi.mockResolvedValue({ data: kopya(HAREKETLER) })
  api.stokZekasiAPI.toplamalar.mockResolvedValue({ data: kopya(TOPLAMALAR) })
  api.stokZekasiAPI.toplamaOlustur.mockResolvedValue({ data: kopya(TOPLAMA_DETAY) })
  api.stokZekasiAPI.toplama.mockResolvedValue({ data: kopya(TOPLAMA_DETAY) })
  api.stokZekasiAPI.toplamaTara.mockResolvedValue({
    data: {
      basarili: true, kalemId: 70, stokId: 10, stokAd: 'MDF Panel', seriId: null, seriNo: null,
      lokasyonId: null, istenenMiktar: 10, toplananMiktar: 4, kalanMiktar: 6
    }
  })
  api.stokZekasiAPI.kalemTopla.mockResolvedValue({ data: { id: 70 } })
  api.stokZekasiAPI.kalemFarkNedeni.mockResolvedValue({ data: kopya(TOPLAMA_DETAY) })
  api.stokZekasiAPI.toplamaTamamla.mockResolvedValue({ data: { ...kopya(TOPLAMA_DETAY), durum: 'TOPLANDI' } })
  api.stokZekasiAPI.toplamaIptal.mockResolvedValue({ data: { ...kopya(TOPLAMA_DETAY), durum: 'IPTAL' } })
  api.stokZekasiAPI.sayimOturumlari.mockResolvedValue({ data: kopya(SAYIMLAR) })
  api.stokZekasiAPI.sayimOturumuOlustur.mockResolvedValue({ data: kopya(SAYIM_DETAY) })
  api.stokZekasiAPI.sayimOturumu.mockResolvedValue({ data: kopya(SAYIM_DETAY) })
  api.stokZekasiAPI.sayimTara.mockResolvedValue({ data: { id: 91, stokAdi: 'PVC Kenar', sayilanMiktar: 1, fark: -4 } })
  api.stokZekasiAPI.sayimSatirGuncelle.mockResolvedValue({ data: { id: 91, sayilanMiktar: 7, fark: 2 } })
  api.stokZekasiAPI.sayimTamamla.mockResolvedValue({ data: { ...kopya(SAYIM_DETAY), durum: 'TAMAMLANDI' } })
  api.stokZekasiAPI.sayimIptal.mockResolvedValue({ data: { ...kopya(SAYIM_DETAY), durum: 'IPTAL' } })
  api.stokAPI.getAll.mockResolvedValue({
    data: {
      content: [
        { id: 10, ad: 'MDF Panel', stokKodu: 'MDF-01', birim: 'Adet', izlemeTipi: 'ADET', miktar: 5 },
        { id: 11, ad: 'PVC Kenar', stokKodu: 'PVC-01', birim: 'Metre', izlemeTipi: 'RULO', miktar: 12 }
      ]
    }
  })
  api.stokAPI.getById.mockResolvedValue({
    data: { id: 99, ad: 'Bilinmeyen Ürün', stokKodu: 'B-99', birim: 'Adet', izlemeTipi: 'ADET', miktar: 1 }
  })
  api.depoAPI.getAll.mockResolvedValue({ data: { content: [{ id: 1, ad: 'Merkez Depo' }, { id: 2, ad: 'Şube Depo' }] } })
  api.siparisAPI.getAll.mockResolvedValue({ data: { content: [{ id: 20, siparisNo: 'SIP-20', cariHesapAd: 'Musteri A' }] } })
  api.perakendeRaporAPI.stokDevir.mockResolvedValue({
    data: [
      { stokId: 10, ad: 'MDF Panel', devirGun: 45 },
      { stokId: 11, ad: 'PVC Kenar', devirGun: 120 },
      { stokId: 12, ad: 'Bilinmeyen', devirGun: null }
    ]
  })
  api.tedarikSiparisOneriAPI.oneriler.mockResolvedValue({
    data: { toplamTahminiTutar: 1500, gruplar: [{ tedarikciId: 1, urunSayisi: 2, kalemler: [] }] }
  })
}

const sayfaKur = async (url = '/stok-zekasi') => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', name: 'Ana', component: { template: '<div />' } },
      { path: '/stok-zekasi', name: 'StokZekasi', component: { template: '<div />' } },
      { path: '/perakende-raporlari', name: 'PerakendeRaporlari', component: { template: '<div />' } },
      { path: '/satinalma', name: 'Satinalma', component: { template: '<div />' } }
    ]
  })
  await router.push(url)
  await router.isReady()
  const wrapper = mount(StokZekasi, {
    global: {
      plugins: [pinia, PrimeVue, i18n, router],
      stubs: crmZekaStubs()
    }
  })
  await flushPromises()
  await flushPromises()
  return { wrapper, router }
}

describe('StokZekasi sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    varsayilanMocks()
  })

  it('genel sekmede KPI, yaslandirma araliklari ve yas tablosu gosterilir', async () => {
    const { wrapper } = await sayfaKur()

    expect(api.stokZekasiAPI.ozet).toHaveBeenCalledTimes(1)
    expect(api.stokZekasiAPI.yaslandirma).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('Stok Zekâsı')
    expect(wrapper.findAll('.kpi-stub').length).toBeGreaterThanOrEqual(10)
    const genel = wrapper.find('[data-test="sz-panel-genel"]')
    expect(genel.exists()).toBe(true)
    expect(genel.text()).toContain('0-30 gün')
    expect(genel.text()).toContain('MDF Panel')
    expect(genel.text()).toContain('61-90 gün')
    expect(wrapper.find('[data-test="sz-iliski-tablo"]').exists()).toBe(false)
  })

  it('uyumluluk sekmesinde iliskiler listelenir, filtre uygulanir ve yeni iliski kaydedilir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-uyumluluk"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.iliskiler).toHaveBeenCalledWith({})
    const tablo = wrapper.find('[data-test="sz-iliski-tablo"]')
    expect(tablo.exists()).toBe(true)
    expect(tablo.text()).toContain('MDF Panel')
    expect(tablo.text()).toContain('PVC Kenar')
    expect(tablo.text()).toContain('Kenar bandı uyumlu')

    await wrapper.find('.sz-arac select').setValue('ALTERNATIF')
    await flushPromises()
    expect(api.stokZekasiAPI.iliskiler).toHaveBeenLastCalledWith({ tur: 'ALTERNATIF' })

    await wrapper.find('[data-test="sz-iliski-yeni"]').trigger('click')
    const dialog = wrapper.find('.dialog-stub')
    expect(dialog.exists()).toBe(true)
    const secimler = dialog.findAll('select')
    await secimler[0].setValue('10')
    await secimler[1].setValue('11')
    await dialog.find('#sz-iliski-oncelik').setValue('2')
    await dialog.find('#sz-iliski-aciklama').setValue('Yeni uyum')
    await wrapper.find('[data-test="sz-iliski-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.iliskiKaydet).toHaveBeenCalledWith({
      kaynakStokId: 10,
      hedefStokId: 11,
      tur: 'UYUMLULUK',
      oncelik: 2,
      aciklama: 'Yeni uyum'
    })
    expect(toast.basarili).toHaveBeenCalledWith('İlişki kaydedildi')
  })

  it('uyumluluk iliskisi onay diyalogu ile silinir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-uyumluluk"]').trigger('click')
    await flushPromises()

    await wrapper.find('[data-test="sz-iliski-sil"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.iliskiSil).not.toHaveBeenCalled()
    expect(wrapper.find('.sz-onay-metin').text()).toContain('PVC Kenar')

    await wrapper.find('[data-test="sz-onay-evet"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.iliskiSil).toHaveBeenCalledWith(1)
    expect(toast.basarili).toHaveBeenCalledWith('İlişki silindi')
  })

  it('rulo sekmesinde kalan miktar vurgulanir; giris ve cikis kaydedilir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-rulo"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.rulolar).toHaveBeenCalledWith({})
    expect(api.stokZekasiAPI.lokasyonlar).toHaveBeenCalled()
    const tablo = wrapper.find('[data-test="sz-rulo-tablo"]')
    expect(tablo.text()).toContain('PVC Kenar')
    expect(tablo.text()).toContain('RUL-5')
    expect(tablo.text()).toContain('20,00 m')
    expect(wrapper.find('.sz-rulo-bar-dolgu').attributes('style')).toContain('width: 40%')

    await wrapper.find('[data-test="sz-rulo-yeni"]').trigger('click')
    const dialog = wrapper.find('.dialog-stub')
    const secimler = dialog.findAll('select')
    await secimler[0].setValue('11')
    await secimler[1].setValue('1')
    await dialog.find('#sz-rulo-giris-seri').setValue('RUL-9')
    await dialog.find('#sz-rulo-giris-uzunluk').setValue('25.5')
    await dialog.find('#sz-rulo-giris-maliyet').setValue('12')
    await wrapper.find('[data-test="sz-rulo-giris-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.ruloGiris).toHaveBeenCalledWith({
      stokId: 11,
      depoId: 1,
      lokasyonId: null,
      seriNo: 'RUL-9',
      uzunluk: 25.5,
      birimMaliyet: 12,
      aciklama: null
    })

    await wrapper.find('[data-test="sz-rulo-cikis-btn"]').trigger('click')
    const cikisDialog = wrapper.find('.dialog-stub')
    await cikisDialog.find('#sz-rulo-cikis-miktar').setValue('5')
    await cikisDialog.find('#sz-rulo-cikis-aciklama').setValue('Sevkiyat')
    await wrapper.find('[data-test="sz-rulo-cikis-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.ruloCikis).toHaveBeenCalledWith({
      stokId: 11,
      depoId: 1,
      miktar: 5,
      aciklama: 'Sevkiyat'
    })
  })

  it('lokasyon sekmesinde kartlar gosterilir; yeni lokasyon ve stok atamasi kaydedilir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-lokasyon"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.lokasyonlar).toHaveBeenCalled()
    const kartlar = wrapper.find('[data-test="sz-lokasyon-kartlari"]')
    expect(kartlar.text()).toContain('A-01')
    expect(kartlar.text()).toContain('PVC Kenar')
    expect(kartlar.text()).toContain('20,00')

    await wrapper.find('[data-test="sz-lokasyon-yeni"]').trigger('click')
    let dialog = wrapper.find('.dialog-stub')
    await dialog.find('select').setValue('1')
    await dialog.find('#sz-lokasyon-form-kod').setValue('B-02')
    await dialog.find('#sz-lokasyon-form-ad').setValue('Raf B')
    await dialog.find('#sz-lokasyon-form-koridor').setValue('2')
    await wrapper.find('[data-test="sz-lokasyon-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.lokasyonKaydet).toHaveBeenCalledWith({
      depoId: 1,
      kod: 'B-02',
      ad: 'Raf B',
      koridor: '2',
      raf: null,
      bolum: null,
      barkod: null,
      aktif: true
    })

    await wrapper.find('[data-test="sz-lokasyon-stok-ata"]').trigger('click')
    dialog = wrapper.find('.dialog-stub')
    await dialog.find('select').setValue('10')
    await dialog.find('#sz-lokasyon-stok-miktar').setValue('7')
    await wrapper.find('[data-test="sz-lokasyon-stok-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.lokasyonStokAyarla).toHaveBeenCalledWith(3, { stokId: 10, miktar: 7 })
  })

  it('lokasyon silme onayi backend hatasini toast ile gosterir', async () => {
    api.stokZekasiAPI.lokasyonSil.mockRejectedValueOnce({
      response: { data: { message: 'Lokasyonda stok bulunuyor; önce transfer/çıkış yapın' } }
    })
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-lokasyon"]').trigger('click')
    await flushPromises()

    await wrapper.find('[data-test="sz-lokasyon-sil"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="sz-onay-evet"]').trigger('click')
    await flushPromises()
    expect(toast.hata).toHaveBeenCalledWith('Lokasyonda stok bulunuyor; önce transfer/çıkış yapın')
  })

  it('toplama detayinda barkodla toplama, fark nedeni zorunlulugu ve tamamlama calisir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-toplama"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.toplamalar).toHaveBeenCalledWith({})
    expect(api.siparisAPI.getAll).toHaveBeenCalled()
    expect(wrapper.find('[data-test="sz-toplama-tablo"]').text()).toContain('TOP-SIP-20-1')

    await wrapper.find('[data-test="sz-toplama-detay-btn"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.toplama).toHaveBeenCalledWith(7)
    const detay = wrapper.find('[data-test="sz-toplama-detay"]')
    expect(detay.text()).toContain('MDF Panel')
    expect(detay.text()).toContain('Kısmen Toplandı')

    const tarama = wrapper.find('[data-test="sz-toplama-tarama"]')
    await tarama.setValue('8690000000001')
    await tarama.trigger('keyup.enter')
    await flushPromises()

    expect(api.stokZekasiAPI.toplamaTara).toHaveBeenCalledWith(7, '8690000000001')
    expect(api.stokZekasiAPI.kalemTopla).toHaveBeenCalledWith(7, 70, {
      miktar: 6,
      seriId: null,
      lokasyonId: null,
      notlar: null
    })
    expect(toast.basarili).toHaveBeenCalledWith('MDF Panel toplandı (6,00)')

    api.stokZekasiAPI.kalemTopla.mockClear()
    await wrapper.find('[data-test="sz-toplama-tamamla"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.toplamaTamamla).not.toHaveBeenCalled()
    expect(toast.uyari).toHaveBeenCalledWith('Eksik kalemler için fark nedeni girilmelidir')

    await wrapper.find('[data-test="sz-fark-nedeni"]').setValue('Stok yok')
    await wrapper.find('[data-test="sz-fark-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.kalemFarkNedeni).toHaveBeenCalledWith(7, 70, 'Stok yok')

    await wrapper.find('[data-test="sz-toplama-tamamla"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="sz-onay-evet"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.toplamaTamamla).toHaveBeenCalledWith(7)
    expect(toast.basarili).toHaveBeenCalledWith('Toplama görevi tamamlandı')
  })

  it('toplama taramasinda hatali barkod backend mesajini toast ile gosterir ve toplama yapmaz', async () => {
    api.stokZekasiAPI.toplamaTara.mockRejectedValueOnce({
      response: { data: { message: 'Hatalı ürün: MDF Panel bu toplama listesinde yok' } }
    })
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-toplama"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="sz-toplama-detay-btn"]').trigger('click')
    await flushPromises()

    const tarama = wrapper.find('[data-test="sz-toplama-tarama"]')
    await tarama.setValue('000')
    await tarama.trigger('keyup.enter')
    await flushPromises()

    expect(api.stokZekasiAPI.kalemTopla).not.toHaveBeenCalled()
    expect(toast.hata).toHaveBeenCalledWith('Hatalı ürün: MDF Panel bu toplama listesinde yok')
    expect(wrapper.find('[data-test="sz-toplama-tarama"]').element.value).toBe('000')
  })

  it('yeni toplama gorevi siparis ve depo ile olusturulur', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-toplama"]').trigger('click')
    await flushPromises()

    await wrapper.find('[data-test="sz-toplama-yeni"]').trigger('click')
    const dialog = wrapper.find('.dialog-stub')
    const secimler = dialog.findAll('select')
    await secimler[0].setValue('20')
    await secimler[1].setValue('1')
    await wrapper.find('[data-test="sz-toplama-olustur-kaydet"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.toplamaOlustur).toHaveBeenCalledWith({ siparisId: 20, depoId: 1 })
    expect(toast.basarili).toHaveBeenCalledWith('Toplama görevi oluşturuldu')
  })

  it('sayim oturumunda fark vurgusu, tarama, satir duzeltme ve tamamlama calisir', async () => {
    const { wrapper } = await sayfaKur()
    await wrapper.find('[data-test="sz-tab-sayim"]').trigger('click')
    await flushPromises()

    expect(api.stokZekasiAPI.sayimOturumlari).toHaveBeenCalled()
    const tablo = wrapper.find('[data-test="sz-sayim-tablo"]')
    expect(tablo.text()).toContain('Aylık Sayım')
    expect(tablo.find('.sz-fark--neg').text()).toContain('-2')

    await wrapper.find('[data-test="sz-sayim-detay-btn"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.sayimOturumu).toHaveBeenCalledWith(9)
    expect(wrapper.find('[data-test="sz-sayim-detay"]').text()).toContain('MDF Panel')

    const tarama = wrapper.find('[data-test="sz-sayim-tarama"]')
    await tarama.setValue('PVC-01')
    await tarama.trigger('keyup.enter')
    await flushPromises()
    expect(api.stokZekasiAPI.sayimTara).toHaveBeenCalledWith(9, 'PVC-01', 1)
    expect(toast.basarili).toHaveBeenCalledWith('PVC Kenar sayıldı (1,00)')

    const girdiler = wrapper.findAll('[data-test="sz-sayim-sayilan-girdi"] input, input[data-test="sz-sayim-sayilan-girdi"]')
    const kaydetler = wrapper.findAll('[data-test="sz-sayim-satir-kaydet"]')
    expect(girdiler.length).toBeGreaterThanOrEqual(2)
    await girdiler[1].setValue('7')
    await kaydetler[1].trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.sayimSatirGuncelle).toHaveBeenCalledWith(9, 91, 7)

    await wrapper.find('[data-test="sz-sayim-tamamla"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-test="sz-onay-evet"]').trigger('click')
    await flushPromises()
    expect(api.stokZekasiAPI.sayimTamamla).toHaveBeenCalledWith(9)
    expect(toast.basarili).toHaveBeenCalledWith('Sayım oturumu tamamlandı')
  })

  it('stokId query parametresi analitik sekmesini acar; hareketler ve ozet kartlari yuklenir', async () => {
    const { wrapper } = await sayfaKur('/stok-zekasi?stokId=10')

    expect(wrapper.find('[data-test="sz-panel-analitik"]').exists()).toBe(true)
    expect(api.stokZekasiAPI.hareketGecmisi).toHaveBeenCalledWith(10, {})
    expect(api.perakendeRaporAPI.stokDevir).toHaveBeenCalledWith({ gun: 30 })
    expect(api.tedarikSiparisOneriAPI.oneriler).toHaveBeenCalledWith({})

    const panel = wrapper.find('[data-test="sz-panel-analitik"]')
    expect(panel.text()).toContain('MDF Panel')
    expect(wrapper.find('[data-test="sz-hareket-tablo"]').text()).toContain('FAT-1')
    expect(wrapper.find('[data-test="sz-hareket-tablo"]').text()).toContain('Alış girişi')

    const devir = wrapper.find('[data-test="sz-devir-ozet"]')
    expect(devir.exists()).toBe(true)
    expect(devir.text()).toContain('3')
    expect(devir.text()).toContain('1')
    const tedarik = wrapper.find('[data-test="sz-tedarik-ozet"]')
    expect(tedarik.exists()).toBe(true)
    expect(tedarik.text()).toContain('1.500,00')
  })

  it('query stokId listede yoksa urun getById ile eklenir ve tarih filtreleri gonderilir', async () => {
    const { wrapper } = await sayfaKur('/stok-zekasi?stokId=99')

    expect(api.stokAPI.getById).toHaveBeenCalledWith(99)
    expect(api.stokZekasiAPI.hareketGecmisi).toHaveBeenCalledWith(99, {})
    expect(wrapper.find('[data-test="sz-panel-analitik"]').text()).toContain('Bilinmeyen Ürün')
  })

  it('genel hata durumunda hata serit ve tekrar dene butonu gosterilir', async () => {
    api.stokZekasiAPI.ozet.mockRejectedValueOnce({ response: { data: { message: 'Yetkisiz erişim' } } })
    const { wrapper } = await sayfaKur()

    expect(wrapper.find('[data-test="sz-genel-hata"]').text()).toContain('Yetkisiz erişim')
    expect(wrapper.find('[data-test="sz-genel-hata"] button').exists()).toBe(true)
  })
})
