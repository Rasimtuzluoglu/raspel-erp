import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    iseAlimAPI: {
      ozet: f(),
      ilanlar: f(),
      ilan: f(),
      ilanOlustur: f(),
      ilanGuncelle: f(),
      ilanDurumGuncelle: f(),
      ilanSil: f(),
      basvurular: f(),
      basvuru: f(),
      basvuruOlustur: f(),
      basvuruGuncelle: f(),
      basvuruDurumGuncelle: f(),
      mulakatOlustur: f(),
      mulakatGuncelle: f(),
      mulakatSil: f(),
      teklifOlustur: f(),
      teklifGuncelle: f(),
      teklifDurumGuncelle: f(),
      iseAl: f(),
      kullanicilar: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import IseAlim from '../IseAlim.vue'

const OZET = {
  ilanSayisi: 3,
  acikIlan: 2,
  yayindaIlan: 2,
  basvuruSayisi: 14,
  yeniBasvuru: 5,
  mulakatSayisi: 6,
  teklifSayisi: 2,
  iseAlinan: 1,
  donusumOrani: 25
}
const ILAN = {
  id: 1,
  ilanNo: 'IL-001',
  baslik: 'Satış Temsilcisi',
  departman: 'Satış',
  pozisyon: 'Uzman',
  konum: 'İstanbul',
  calismaSekli: 'TAM_ZAMANLI',
  deneyimSeviyesi: 'ORTA',
  durum: 'YAYINDA',
  acilisTarihi: '2026-12-01',
  kapanisTarihi: null,
  basvuruSayisi: 4,
  maasAlt: 40000,
  maasUst: 60000,
  olusturmaTarihi: '2026-12-01T09:00:00'
}
const ILAN_DETAY = {
  ilan: ILAN,
  basvurular: [{ id: 11, adayAd: 'Ali', adaySoyad: 'Veli', adSoyad: 'Ali Veli', email: 'ali@ornek.com', durum: 'MULAKAT' }],
  istatistik: { basvuru: 4, mulakat: 2, teklif: 1, iseAlinan: 0 }
}
const BASVURU = {
  id: 11,
  ilanId: 1,
  ilanBaslik: 'Satış Temsilcisi',
  adayAd: 'Ali',
  adaySoyad: 'Veli',
  adSoyad: 'Ali Veli',
  email: 'ali@ornek.com',
  telefon: '5551234567',
  durum: 'MULAKAT',
  puan: 4,
  kaynak: 'WEB',
  mulakatSayisi: 1,
  teklifVar: false,
  teklifDurumu: null,
  olusturmaTarihi: '2026-12-02T09:00:00'
}
const MULAKAT = {
  id: 5,
  tur: 'YUZYUZE',
  planlananTarih: '2027-01-10T10:00:00',
  sureDk: 45,
  konum: 'Ofis',
  mulakatciKullaniciId: 2,
  mulakatciAd: 'Ayşe Yönetici',
  durum: 'PLANLANDI',
  notlar: '',
  degerlendirme: null,
  puan: null
}
const TEKLIF = {
  id: 7,
  pozisyon: 'Satış Temsilcisi',
  maas: 45000,
  paraBirimi: 'TRY',
  baslangicTarihi: '2027-02-01',
  sonGecerlilik: '2027-01-20',
  durum: 'HAZIRLANDI',
  notlar: ''
}
const detay = (over = {}) => ({
  data: {
    basvuru: { ...BASVURU, ...(over.basvuru || {}) },
    mulakatlar: over.mulakatlar || [MULAKAT],
    teklif: over.teklif === undefined ? TEKLIF : over.teklif
  }
})

const kurulum = () => {
  api.iseAlimAPI.ozet.mockResolvedValue({ data: OZET })
  api.iseAlimAPI.ilanlar.mockResolvedValue({
    data: { content: [ILAN], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.iseAlimAPI.ilan.mockResolvedValue({ data: ILAN_DETAY })
  api.iseAlimAPI.ilanOlustur.mockResolvedValue({
    data: { ilan: { ...ILAN, id: 2, ilanNo: 'IL-002' }, basvurular: [], istatistik: { basvuru: 0, mulakat: 0, teklif: 0, iseAlinan: 0 } }
  })
  api.iseAlimAPI.ilanDurumGuncelle.mockResolvedValue({ data: { ...ILAN, durum: 'YAYINDA' } })
  api.iseAlimAPI.basvurular.mockResolvedValue({
    data: { content: [BASVURU], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.iseAlimAPI.basvuru.mockResolvedValue(detay({ basvuru: { durum: 'MULAKAT' }, teklif: null }))
  api.iseAlimAPI.kullanicilar.mockResolvedValue({ data: [{ id: 2, ad: 'Ayşe Yönetici' }] })
}

describe('IseAlim gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ozetini ve ilan listesini gosterir', async () => {
    const w = await gorunumKur(IseAlim)
    expect(api.iseAlimAPI.ozet).toHaveBeenCalled()
    expect(api.iseAlimAPI.ilanlar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const kpi = w.get('[data-test="ise-alim-kpi"]')
    expect(kpi.text()).toContain('Açık İlan')
    expect(kpi.text()).toContain('25%')
    const satir = w.get('[data-test="ilan-satir-1"]')
    expect(satir.text()).toContain('IL-001')
    expect(satir.text()).toContain('Satış Temsilcisi')
    expect(satir.text()).toContain('Yayında')
    w.unmount()
  })

  it('yeni ilan olusturur', async () => {
    const w = await gorunumKur(IseAlim)
    await w.get('[data-test="ise-alim-yeni-ilan"]').trigger('click')
    await w.get('[data-test="ilan-baslik"]').setValue('Depo Sorumlusu')
    await w.get('[data-test="ilan-departman"]').setValue('Depo')
    await w.get('[data-test="ilan-maas-alt"]').setValue('30000')
    await w.get('[data-test="ilan-maas-ust"]').setValue('45000')
    await w.get('[data-test="ilan-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.ilanOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        baslik: 'Depo Sorumlusu',
        departman: 'Depo',
        maasAlt: 30000,
        maasUst: 45000
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('İlan oluşturuldu.')
    w.unmount()
  })

  it('ilan detayini acar ve ilan durumunu degistirir', async () => {
    const w = await gorunumKur(IseAlim)
    await w.get('[data-test="ilan-detay-1"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.ilan).toHaveBeenCalledWith(1)
    const dialog = w.get('[data-test="ilan-detay-dialog"]')
    expect(dialog.text()).toContain('Satış Temsilcisi')
    expect(dialog.text()).toContain('Ali Veli')
    await w.get('[data-test="ilan-detay-kapat"]').trigger('click')
    await w.get('[data-test="ilan-satir-1"]')
    api.iseAlimAPI.ilanDurumGuncelle.mockResolvedValueOnce({ data: { ...ILAN, durum: 'KAPALI' } })
    await w.get('[data-test="ilan-kapat-1"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.ilanDurumGuncelle).toHaveBeenCalledWith(1, { durum: 'KAPALI' })
    w.unmount()
  })

  it('basvuru listesini yukler ve yeni basvuru olusturur', async () => {
    const w = await gorunumKur(IseAlim)
    await w.get('[data-test="ise-alim-tab-basvurular"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.basvurular).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    expect(w.get('[data-test="basvuru-satir-11"]').text()).toContain('Ali Veli')
    await w.get('[data-test="ise-alim-yeni-basvuru"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="basvuru-ilan"]').setValue('1')
    await w.get('[data-test="basvuru-ad"]').setValue('Zeynep')
    await w.get('[data-test="basvuru-soyad"]').setValue('Yılmaz')
    await w.get('[data-test="basvuru-email"]').setValue('zeynep@ornek.com')
    const kaydet = w.get('[data-test="basvuru-kaydet"]')
    await kaydet.trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.basvuruOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        ilanId: 1,
        adayAd: 'Zeynep',
        adaySoyad: 'Yılmaz',
        email: 'zeynep@ornek.com'
      })
    )
    w.unmount()
  })

  it('basvuru detayinda mulakat planlar, teklif olusturur ve durum gecirir', async () => {
    const w = await gorunumKur(IseAlim)
    await w.get('[data-test="ise-alim-tab-basvurular"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="basvuru-detay-11"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.basvuru).toHaveBeenCalledWith(11)

    // Mulakat planla
    await w.get('[data-test="mulakat-ekle"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="mulakat-tarih"]').setValue('2027-01-15T10:30')
    await w.get('[data-test="mulakat-sure"]').setValue('60')
    await w.get('[data-test="mulakat-konum"]').setValue('Toplantı Odası')
    api.iseAlimAPI.mulakatOlustur.mockResolvedValueOnce(detay({ teklif: null }))
    await w.get('[data-test="mulakat-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.mulakatOlustur).toHaveBeenCalledWith(
      11,
      expect.objectContaining({
        tur: 'YUZYUZE',
        sureDk: 60,
        konum: 'Toplantı Odası'
      })
    )

    // Teklif olustur
    await w.get('[data-test="teklif-olustur"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="teklif-maas"]').setValue('50000')
    api.iseAlimAPI.teklifOlustur.mockResolvedValueOnce(detay({ teklif: TEKLIF }))
    await w.get('[data-test="teklif-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.teklifOlustur).toHaveBeenCalledWith(
      11,
      expect.objectContaining({ maas: 50000, paraBirimi: 'TRY' })
    )

    // Durum gecisi: MULAKAT -> TEKLIF
    api.iseAlimAPI.basvuruDurumGuncelle.mockResolvedValueOnce(
      detay({ basvuru: { durum: 'TEKLIF' } })
    )
    await w.get('[data-test="basvuru-durum-TEKLIF"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.basvuruDurumGuncelle).toHaveBeenCalledWith(11, { durum: 'TEKLIF' })
    w.unmount()
  })

  it('ise al dialogu personel adiyla basari toast i gosterir', async () => {
    api.iseAlimAPI.basvuru.mockResolvedValue(detay({ basvuru: { durum: 'TEKLIF' }, teklif: TEKLIF }))
    api.iseAlimAPI.iseAl.mockResolvedValue({
      data: { basvuruId: 11, personelId: 20, personelAd: 'Ali Veli', durum: 'ISE_ALINDI' }
    })
    const w = await gorunumKur(IseAlim)
    await w.get('[data-test="ise-alim-tab-basvurular"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="basvuru-detay-11"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="basvuru-durum-ISE_ALINDI"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="ise-al-dialog"]').exists()).toBe(true)
    await w.get('[data-test="ise-al-tarih"]').setValue('2027-02-01')
    await w.get('[data-test="ise-al-maas"]').setValue('50000')
    await w.get('[data-test="ise-al-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.iseAlimAPI.iseAl).toHaveBeenCalledWith(
      11,
      expect.objectContaining({ rol: 'USER', maas: 50000, iseGirisTarihi: '2027-02-01' })
    )
    expect(toast.basarili).toHaveBeenCalledWith(expect.stringContaining('Ali Veli'))
    w.unmount()
  })
})
