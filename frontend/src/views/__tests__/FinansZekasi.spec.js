import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import ToastService from 'primevue/toastservice'
import i18n from '../../i18n.js'
import { crmZekaStubs } from '../../__tests__/crmZekaStubs.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    finansZekasiAPI: {
      pozisyon: f(),
      projeksiyon: f(),
      tahsilatSkorlari: f(),
      riskOzeti: f(),
      musteriPerformansi: f(),
      transferler: f(),
      transferOlustur: f(),
      transferKarar: f(),
      transferIptal: f(),
      posKurallari: f(),
      posKuraliKaydet: f(),
      posKuraliSil: f(),
      posKomisyonHesapla: f(),
      planKalemleri: f(),
      planKalemiKaydet: f(),
      planKalemiSil: f(),
      butceKarsilastirma: f(),
      krediDurumu: f(),
      krediIstekleri: f(),
      krediIstegiOlustur: f(),
      krediIstegiKarar: f(),
      mutabakatOzeti: f()
    },
    bankaAPI: { getAll: f() },
    cariHesapAPI: { getAll: f() },
    posAPI: { liste: f() }
  }
})

vi.mock('../../api/index.js', () => api)

import FinansZekasi from '../FinansZekasi.vue'

const POZISYON = {
  tarih: '2026-12-24',
  toplamBakiye: 150000,
  kasaToplam: 50000,
  bankaToplam: 100000,
  hesaplar: [
    { tur: 'KASA', id: 1, ad: 'Merkez Kasa', bakiye: 50000 },
    { tur: 'BANKA', id: 2, ad: 'Ana Banka', bakiye: 100000 }
  ],
  gunluk: [
    { tarih: '2026-12-23', giris: 10000, cikis: 5000, net: 5000, kapanis: 150000 },
    { tarih: '2026-12-24', giris: 0, cikis: 2000, net: -2000, kapanis: 148000 }
  ]
}

const PROJEKSIYON = {
  senaryo: 'BAZ',
  gunSayisi: 30,
  baslangicTarihi: '2026-12-24',
  bitisTarihi: '2027-01-23',
  baslangicBakiyesi: 150000,
  toplamBeklenenGiris: 40000,
  toplamBeklenenCikis: 30000,
  tahminiBitisBakiyesi: 160000,
  enDusukBakiye: 120000,
  enDusukTarih: '2027-01-05',
  acikGunSayisi: 2,
  gunluk: [
    { tarih: '2026-12-24', giris: 1000, cikis: 500, net: 500, kumulatif: 150500, olaySayisi: 2 }
  ],
  kaynaklar: [
    {
      tarih: '2026-12-25',
      yon: 'GIRIS',
      kaynakTip: 'SATIS_FATURA',
      kaynakId: 9,
      aciklama: 'Satis faturasi F-1',
      tutar: 10000,
      olasilik: 0.8,
      beklenenTutar: 8000,
      kesinlik: 'TAHMINI'
    }
  ],
  kategoriToplamlari: { SATIS_FATURA: 8000 }
}

const RISK_OZETI = {
  yaslandirma: {
    VADESI_GECMEMIS: 100000,
    '1-30_GUN': 50000,
    '31-60_GUN': 0,
    '61-90_GUN': 0,
    '90+_GUN': 10000
  },
  yaslandirmaAdet: {
    VADESI_GECMEMIS: 4,
    '1-30_GUN': 2,
    '31-60_GUN': 0,
    '61-90_GUN': 0,
    '90+_GUN': 1
  },
  riskDagilimi: { DUSUK: 3, ORTA: 1, YUKSEK: 1, KRITIK: 0 },
  toplamAcikAlacak: 160000,
  toplamVadesiGecmis: 60000
}

const SKOR = {
  id: 1,
  cariId: 10,
  cariAd: 'Alfa Ltd.',
  skor: 85,
  riskSinifi: 'DUSUK',
  tahsilatOlasiligi: 0.85,
  acikAlacak: 20000,
  vadesiGecmisAlacak: 5000,
  ortalamaGecikmeGun: 12.5,
  faturaSayisi: 10,
  odemeliFaturaSayisi: 8,
  krediLimiti: 100000,
  bakiye: -20000,
  hesaplamaTarihi: '2026-12-24T10:00:00'
}

const TRANSFER = {
  id: 5,
  kaynakBankaId: 1,
  hedefBankaId: 2,
  kaynakBankaAd: 'Ana Banka',
  hedefBankaAd: 'Yedek Banka',
  tutar: 25000,
  transferTarihi: '2026-12-24',
  valorTarihi: '2026-12-25',
  aciklama: 'Acil aktarim',
  durum: 'ONAY_BEKLIYOR',
  talepEdenId: 1
}

const POS_KURAL = {
  id: 7,
  posId: 3,
  bankaId: 1,
  kartMarka: 'VISA',
  taksitSayisi: 1,
  komisyonOrani: 1.5,
  sabitUcret: 0,
  valorGunu: 1,
  oncelik: 1,
  aktif: true,
  aciklama: 'Varsayilan'
}

const KOMISYON = {
  bulundu: true,
  kuralId: 7,
  komisyonOrani: 1.5,
  sabitUcret: 0,
  komisyon: 150,
  netTutar: 9850,
  valorGunu: 1,
  valorTarihi: '2026-12-25'
}

const PLAN_KALEMI = {
  id: 11,
  tur: 'GIDER',
  kategori: 'Kira',
  aciklama: 'Ofis kirasi',
  tutar: 12000,
  tarih: '2027-01-01',
  tekrar: 'AYLIK',
  aktif: true
}

const BUTCE = {
  yil: 2026,
  ay: 12,
  butceGelir: 200000,
  butceGider: 150000,
  gerceklesenNakitGelir: 180000,
  gerceklesenNakitGider: 140000,
  gelirSapma: -20000,
  giderSapma: -10000,
  'gelirGerçekleşmeYuzde': 90,
  'giderGerçekleşmeYuzde': 93.3,
  kalemler: [
    { id: 1, tur: 'GIDER', kategori: 'Kira', ad: 'Ofis', butce: 15000, nakitYayilimGunu: 5 }
  ]
}

const KREDI_DURUM = {
  cariId: 10,
  cariAd: 'Alfa Ltd.',
  krediLimiti: 100000,
  mevcutBorc: 120000,
  kullanilabilirLimit: 0,
  limitAsildi: true,
  riskSkoru: 85,
  riskSinifi: 'DUSUK',
  tahsilatOlasiligi: 0.85
}

const KREDI_ISTEK = {
  id: 9,
  cariId: 10,
  cariAd: 'Alfa Ltd.',
  islemTur: 'FATURA',
  islemId: null,
  tutar: 30000,
  mevcutBorc: 120000,
  krediLimiti: 100000,
  asimTutar: 50000,
  gerekce: 'Buyuk siparis',
  durum: 'BEKLIYOR',
  olusturmaTarihi: '2026-12-24T09:00:00'
}

const MUTABAKAT = {
  bankaId: 1,
  bankaAd: 'Ana Banka',
  bankaBakiye: 100000,
  ekstreSatirSayisi: 20,
  eslesenSayisi: 15,
  eslesmeyenSayisi: 5,
  eslesmeyenTutar: 8000,
  sonEkstreTarihi: '2026-12-23'
}

const kopya = (o) => JSON.parse(JSON.stringify(o))

const varsayilanMocks = () => {
  api.finansZekasiAPI.pozisyon.mockResolvedValue({ data: kopya(POZISYON) })
  api.finansZekasiAPI.projeksiyon.mockResolvedValue({ data: kopya(PROJEKSIYON) })
  api.finansZekasiAPI.tahsilatSkorlari.mockResolvedValue({ data: [kopya(SKOR)] })
  api.finansZekasiAPI.riskOzeti.mockResolvedValue({ data: kopya(RISK_OZETI) })
  api.finansZekasiAPI.musteriPerformansi.mockResolvedValue({
    data: { ...kopya(SKOR), dsoGun: 45.5, son90Satis: 120000 }
  })
  api.finansZekasiAPI.transferler.mockResolvedValue({ data: [kopya(TRANSFER)] })
  api.finansZekasiAPI.transferOlustur.mockResolvedValue({ data: { id: 6 } })
  api.finansZekasiAPI.transferKarar.mockResolvedValue({ data: { id: 5, durum: 'ONAYLANDI' } })
  api.finansZekasiAPI.transferIptal.mockResolvedValue({ data: { id: 5, durum: 'IPTAL' } })
  api.finansZekasiAPI.posKurallari.mockResolvedValue({ data: [kopya(POS_KURAL)] })
  api.finansZekasiAPI.posKuraliKaydet.mockResolvedValue({ data: kopya(POS_KURAL) })
  api.finansZekasiAPI.posKuraliSil.mockResolvedValue({ data: null })
  api.finansZekasiAPI.posKomisyonHesapla.mockResolvedValue({ data: kopya(KOMISYON) })
  api.finansZekasiAPI.planKalemleri.mockResolvedValue({ data: [kopya(PLAN_KALEMI)] })
  api.finansZekasiAPI.planKalemiKaydet.mockResolvedValue({ data: kopya(PLAN_KALEMI) })
  api.finansZekasiAPI.planKalemiSil.mockResolvedValue({ data: null })
  api.finansZekasiAPI.butceKarsilastirma.mockResolvedValue({ data: kopya(BUTCE) })
  api.finansZekasiAPI.krediDurumu.mockResolvedValue({ data: kopya(KREDI_DURUM) })
  api.finansZekasiAPI.krediIstekleri.mockResolvedValue({ data: [kopya(KREDI_ISTEK)] })
  api.finansZekasiAPI.krediIstegiOlustur.mockResolvedValue({ data: { id: 10, durum: 'BEKLIYOR' } })
  api.finansZekasiAPI.krediIstegiKarar.mockResolvedValue({ data: { id: 9, durum: 'ONAYLANDI' } })
  api.finansZekasiAPI.mutabakatOzeti.mockResolvedValue({ data: kopya(MUTABAKAT) })
  api.bankaAPI.getAll.mockResolvedValue({
    data: { content: [{ id: 1, ad: 'Ana Banka' }, { id: 2, ad: 'Yedek Banka' }] }
  })
  api.cariHesapAPI.getAll.mockResolvedValue({ data: { content: [{ id: 10, ad: 'Alfa Ltd.' }] } })
  api.posAPI.liste.mockResolvedValue({ data: [{ id: 3, ad: 'POS-1' }] })
}

const sayfaKur = async () => {
  const wrapper = mount(FinansZekasi, {
    global: {
      plugins: [PrimeVue, ToastService, i18n],
      stubs: crmZekaStubs()
    }
  })
  await flushPromises()
  return wrapper
}

describe('FinansZekasi sayfasi', () => {
  beforeEach(() => {
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    varsayilanMocks()
  })

  it('acilista ozet KPI, hesap ve gunluk hareketleri yukler', async () => {
    const wrapper = await sayfaKur()

    expect(api.finansZekasiAPI.pozisyon).toHaveBeenCalledWith({ gun: 30 })
    expect(api.finansZekasiAPI.projeksiyon).toHaveBeenCalledWith({ gun: 30, senaryo: 'BAZ' })
    expect(api.finansZekasiAPI.riskOzeti).toHaveBeenCalled()
    expect(wrapper.findAll('.kpi-stub')).toHaveLength(6)
    expect(wrapper.find('[data-test="fz-hesap-tablo"]').text()).toContain('Merkez Kasa')
    expect(wrapper.findAll('[data-test="fz-gunluk-tablo"] tbody tr')).toHaveLength(2)
    expect(wrapper.findAll('.fz-grafik-satir')).toHaveLength(2)
  })

  it('projeksiyon sekmesinde gun ve senaryo degisimi API yi parametreli cagirir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-projeksiyon"]').trigger('click')
    await flushPromises()

    expect(api.finansZekasiAPI.projeksiyon).toHaveBeenCalledWith({ gun: 30, senaryo: 'BAZ' })
    expect(wrapper.findAll('[data-test="fz-proj-gunluk"] tbody tr')).toHaveLength(1)
    expect(wrapper.find('[data-test="fz-proj-kaynak"]').text()).toContain('Satis faturasi F-1')
    expect(wrapper.find('[data-test="fz-proj-kaynak"]').text()).toContain('Satış Faturası')

    api.finansZekasiAPI.projeksiyon.mockClear()
    await wrapper.get('[data-test="fz-proj-gun-7"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.projeksiyon).toHaveBeenCalledWith({ gun: 7, senaryo: 'BAZ' })

    await wrapper.get('[data-test="fz-proj-senaryo"]').setValue('IYIMSER')
    await flushPromises()
    expect(api.finansZekasiAPI.projeksiyon).toHaveBeenLastCalledWith({ gun: 7, senaryo: 'IYIMSER' })
  })

  it('tahsilat sekmesinde skor, risk dagilimi ve musteri performansi gosterilir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-tahsilat"]').trigger('click')
    await flushPromises()

    expect(api.finansZekasiAPI.tahsilatSkorlari).toHaveBeenCalled()
    expect(wrapper.findAll('[data-test="fz-skor-satiri"]')).toHaveLength(1)
    const skorSatiri = wrapper.get('[data-test="fz-skor-tablo"]').text()
    expect(skorSatiri).toContain('Alfa Ltd.')
    expect(skorSatiri).toContain('85%')
    expect(wrapper.text()).toContain('Vadesi Geçmemiş')
    expect(wrapper.text()).toContain('90+ Gün')

    await wrapper.get('[data-test="fz-performans-ac"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.musteriPerformansi).toHaveBeenCalledWith(10)
    const performans = wrapper.get('[data-test="fz-performans"]').text()
    expect(performans).toContain('DSO')
    expect(performans).toContain('45,5')
    expect(performans).toContain('Son 90 Gün Satış')
  })

  it('transfer listesi, onay, red ve iptal akislari calisir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-transferler"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-test="fz-transfer-tablo"]').text()).toContain('Ana Banka')
    expect(wrapper.get('[data-test="fz-transfer-tablo"]').text()).toContain('Onay Bekliyor')

    await wrapper.get('[data-test="fz-transfer-onayla"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.transferKarar).toHaveBeenCalledWith(5, { onay: true, gerekce: '' })

    await wrapper.get('[data-test="fz-transfer-iptal"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.transferIptal).toHaveBeenCalledWith(5)

    api.finansZekasiAPI.transferler.mockClear()
    await wrapper.get('[data-test="fz-transfer-yeni"]').trigger('click')
    await wrapper.get('[data-test="fz-transfer-kaynak"]').setValue('1')
    await wrapper.get('[data-test="fz-transfer-hedef"]').setValue('2')
    await wrapper.get('[data-test="fz-transfer-tutar"]').setValue('5000')
    await wrapper.get('[data-test="fz-transfer-form"]').trigger('submit')
    await flushPromises()

    expect(api.finansZekasiAPI.transferOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        kaynakBankaId: 1,
        hedefBankaId: 2,
        tutar: 5000
      })
    )
    expect(api.finansZekasiAPI.transferler).toHaveBeenCalled()
  })

  it('transfer reddi gerekce zorunludur ve gerekceyle karar ucuna gider', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-transferler"]').trigger('click')
    await flushPromises()

    await wrapper.get('[data-test="fz-transfer-reddet"]').trigger('click')
    expect(wrapper.find('[data-test="fz-red-gerekce"]').exists()).toBe(true)

    await wrapper.get('[data-test="fz-red-form"]').trigger('submit')
    await flushPromises()
    expect(api.finansZekasiAPI.transferKarar).not.toHaveBeenCalled()
    expect(wrapper.find('.fz-form-hata').text()).toContain('Red gerekçesi zorunludur')

    await wrapper.get('[data-test="fz-red-gerekce"]').setValue('Tutar hatali')
    await wrapper.get('[data-test="fz-red-form"]').trigger('submit')
    await flushPromises()
    expect(api.finansZekasiAPI.transferKarar).toHaveBeenCalledWith(5, {
      onay: false,
      gerekce: 'Tutar hatali'
    })
  })

  it('POS sekmesinde kural listesi, komisyon hesaplama, ekleme ve silme calisir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-pos"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-test="fz-pos-kural-tablo"]').text()).toContain('VISA')
    expect(wrapper.get('[data-test="fz-pos-kural-tablo"]').text()).toContain('POS-1')

    await wrapper.get('[data-test="fz-komisyon-tutar"]').setValue('10000')
    await wrapper.get('[data-test="fz-komisyon-form"]').trigger('submit')
    await flushPromises()

    expect(api.finansZekasiAPI.posKomisyonHesapla).toHaveBeenCalledWith(
      expect.objectContaining({ tutar: 10000, taksitSayisi: 1 })
    )
    expect(wrapper.get('[data-test="fz-komisyon-sonuc"]').text()).toContain('Kural No')

    await wrapper.get('[data-test="fz-pos-kural-yeni"]').trigger('click')
    await wrapper.get('[data-test="fz-kural-marka"]').setValue('MASTERCARD')
    await wrapper.get('[data-test="fz-kural-pos"]').setValue('3')
    await wrapper.get('[data-test="fz-pos-kural-form"]').trigger('submit')
    await flushPromises()
    expect(api.finansZekasiAPI.posKuraliKaydet).toHaveBeenCalledWith(
      expect.objectContaining({ kartMarka: 'MASTERCARD', posId: 3 })
    )

    await wrapper.get('[data-test="fz-pos-kural-sil"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.posKuraliSil).toHaveBeenCalledWith(7)
  })

  it('plan sekmesinde kalem ekleme ve silme calisir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-plan"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-test="fz-plan-tablo"]').text()).toContain('Ofis kirasi')

    await wrapper.get('[data-test="fz-plan-aciklama"]').setValue('Yeni gider')
    await wrapper.get('[data-test="fz-plan-tutar"]').setValue('5000')
    await wrapper.get('[data-test="fz-plan-form"]').trigger('submit')
    await flushPromises()

    expect(api.finansZekasiAPI.planKalemiKaydet).toHaveBeenCalledWith(
      expect.objectContaining({ tur: 'GIDER', aciklama: 'Yeni gider', tutar: 5000, tekrar: 'TEK' })
    )

    await wrapper.get('[data-test="fz-plan-sil"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.planKalemiSil).toHaveBeenCalledWith(11)
  })

  it('butce sekmesinde yil/ay ile karsilastirma getirilir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-butce"]').trigger('click')
    await flushPromises()

    const yil = new Date().getFullYear()
    const ay = new Date().getMonth() + 1
    expect(api.finansZekasiAPI.butceKarsilastirma).toHaveBeenCalledWith({ yil, ay })
    expect(wrapper.findAll('.kpi-stub').length).toBeGreaterThanOrEqual(8)
    expect(wrapper.get('[data-test="fz-butce-tablo"]').text()).toContain('Ofis')

    api.finansZekasiAPI.butceKarsilastirma.mockClear()
    await wrapper.get('[data-test="fz-butce-yil"]').setValue(String(yil - 1))
    await wrapper.get('[data-test="fz-butce-form"]').trigger('submit')
    await flushPromises()
    expect(api.finansZekasiAPI.butceKarsilastirma).toHaveBeenCalledWith({ yil: yil - 1, ay })
  })

  it('kredi sekmesinde durum, talep olusturma ve onay calisir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-kredi"]').trigger('click')
    await flushPromises()

    expect(api.finansZekasiAPI.krediIstekleri).toHaveBeenCalledWith('BEKLIYOR')
    expect(wrapper.get('[data-test="fz-kredi-talep-tablo"]').text()).toContain('Alfa Ltd.')

    await wrapper.get('[data-test="fz-kredi-cari-secim"]').setValue('10')
    await wrapper.get('[data-test="fz-kredi-durum-form"]').trigger('submit')
    await flushPromises()
    expect(api.finansZekasiAPI.krediDurumu).toHaveBeenCalledWith(10)
    const durum = wrapper.get('[data-test="fz-kredi-durum"]').text()
    expect(durum).toContain('Alfa Ltd.')
    expect(durum).toContain('Aşım Var')

    await wrapper.get('[data-test="fz-kredi-talep-yeni"]').trigger('click')
    await wrapper.get('[data-test="fz-talep-cari"]').setValue('10')
    await wrapper.get('[data-test="fz-talep-tutar"]').setValue('30000')
    await wrapper.get('[data-test="fz-kredi-talep-form"]').trigger('submit')
    await flushPromises()
    expect(api.finansZekasiAPI.krediIstegiOlustur).toHaveBeenCalledWith(
      expect.objectContaining({ cariId: 10, tutar: 30000, islemTur: 'FATURA' })
    )

    await wrapper.get('[data-test="fz-kredi-onayla"]').trigger('click')
    await flushPromises()
    expect(api.finansZekasiAPI.krediIstegiKarar).toHaveBeenCalledWith(9, { onay: true, gerekce: '' })
  })

  it('mutabakat sekmesinde banka secilince ozet yuklenir', async () => {
    const wrapper = await sayfaKur()
    await wrapper.get('[data-test="fz-tab-mutabakat"]').trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('Özeti görmek için bir banka seçin')
    expect(api.finansZekasiAPI.mutabakatOzeti).not.toHaveBeenCalled()

    await wrapper.get('[data-test="fz-mutabakat-banka"]').setValue('1')
    await flushPromises()
    expect(api.finansZekasiAPI.mutabakatOzeti).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('Ana Banka')
    const ozet = wrapper.get('[data-test="fz-mutabakat-ozet"]').text()
    expect(ozet).toContain('15')
    expect(ozet).toContain('20')
  })
})
