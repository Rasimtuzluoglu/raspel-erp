import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    filoAPI: {
      ozet: f(),
      araclar: f(),
      arac: f(),
      aracOlustur: f(),
      aracGuncelle: f(),
      aracDurumGuncelle: f(),
      aracSil: f(),
      suruculer: f(),
      surucuOlustur: f(),
      surucuGuncelle: f(),
      surucuSil: f(),
      bakimlar: f(),
      bakimOlustur: f(),
      bakimGuncelle: f(),
      bakimSil: f(),
      yakitlar: f(),
      yakitOlustur: f(),
      yakitGuncelle: f(),
      yakitSil: f(),
      masraflar: f(),
      masrafOlustur: f(),
      masrafGuncelle: f(),
      masrafSil: f(),
      sigortalar: f(),
      sigortaOlustur: f(),
      sigortaGuncelle: f(),
      sigortaSil: f(),
      raporlar: f(),
      personeller: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import Filo from '../Filo.vue'

const OZET = {
  aracSayisi: 4,
  aktifArac: 3,
  bakimdaArac: 1,
  arizaliArac: 0,
  surucuSayisi: 3,
  yakitTutari: 12500,
  bakimTutari: 4000,
  masrafTutari: 1500,
  toplamGider: 18000,
  buAyGider: 2500
}
const ARAC = {
  id: 3,
  plaka: '34 ABC 123',
  marka: 'Ford',
  model: 'Focus',
  yil: 2022,
  tur: 'OTOMOBIL',
  yakitTipi: 'DIZEL',
  renk: 'Beyaz',
  guncelKm: 52000,
  durum: 'AKTIF',
  surucuPersonelId: 8,
  surucuAd: 'Ali Veli',
  sigortaBitis: '2027-01-15',
  kaskoBitis: '2027-03-01',
  muayeneBitis: '2026-06-01',
  alisTarihi: '2024-01-10',
  alisFiyati: 850000,
  olusturmaTarihi: '2024-01-10T09:00:00'
}
const YAKIT = {
  id: 6,
  aracId: 3,
  aracPlaka: '34 ABC 123',
  plaka: '34 ABC 123',
  tarih: '2026-12-05',
  km: 52000,
  litre: 40,
  birimFiyat: 50,
  tutar: 2000,
  istasyon: 'Petrol Ofisi',
  yakitTipi: 'DIZEL',
  fisNo: 'F-1',
  aciklama: null
}
const ARAC_DETAY = {
  arac: { ...ARAC, sasiNo: 'WX123', motorNo: 'MT123', aciklama: 'Servis aracı' },
  suruculer: [
    {
      id: 4,
      ad: 'Ali',
      soyad: 'Veli',
      adSoyad: 'Ali Veli',
      personelId: 8,
      tcKimlik: null,
      telefon: '5551112233',
      ehliyetSinifi: 'B',
      ehliyetNo: 'EH-1',
      ehliyetBitis: '2028-01-01',
      aracId: 3,
      aracPlaka: '34 ABC 123',
      aktif: true
    }
  ],
  bakimlar: [],
  yakitlar: [YAKIT],
  masraflar: [],
  sigortalar: [],
  ozet: { yakitTutari: 12500, bakimTutari: 4000, masrafTutari: 1500, toplamGider: 18000, ortalamaTuketim: 7.2 }
}
const RAPOR = {
  ozet: {
    aracSayisi: 4,
    yakitTutari: 12500,
    bakimTutari: 4000,
    masrafTutari: 1500,
    toplamGider: 18000,
    toplamKm: 12000,
    ortalamaTuketim: 7.2
  },
  aracBazli: [
    {
      aracId: 3,
      plaka: '34 ABC 123',
      marka: 'Ford',
      model: 'Focus',
      yakitTutari: 5000,
      bakimTutari: 1000,
      masrafTutari: 500,
      toplamGider: 6500,
      toplamKm: 4000,
      ortalamaTuketim: 6.5
    }
  ],
  aylik: [
    { ay: '2026-12', yakitTutari: 5000, bakimTutari: 1000, masrafTutari: 500, toplam: 6500 }
  ]
}

const kurulum = () => {
  api.filoAPI.ozet.mockResolvedValue({ data: OZET })
  api.filoAPI.araclar.mockResolvedValue({
    data: { content: [ARAC], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.filoAPI.arac.mockResolvedValue({ data: ARAC_DETAY })
  api.filoAPI.aracOlustur.mockResolvedValue({ data: ARAC })
  api.filoAPI.yakitlar.mockResolvedValue({
    data: { content: [YAKIT], totalElements: 1, totalPages: 1, number: 0, size: 20 }
  })
  api.filoAPI.yakitOlustur.mockResolvedValue({ data: YAKIT })
  api.filoAPI.bakimlar.mockResolvedValue({
    data: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
  })
  api.filoAPI.masraflar.mockResolvedValue({
    data: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
  })
  api.filoAPI.sigortalar.mockResolvedValue({
    data: { content: [], totalElements: 0, totalPages: 0, number: 0, size: 20 }
  })
  api.filoAPI.suruculer.mockResolvedValue({ data: ARAC_DETAY.suruculer })
  api.filoAPI.raporlar.mockResolvedValue({ data: RAPOR })
  api.filoAPI.personeller.mockResolvedValue({ data: [{ id: 8, adSoyad: 'Ali Veli' }] })
}

describe('Filo gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ozetini ve arac listesini gosterir', async () => {
    const w = await gorunumKur(Filo)
    expect(api.filoAPI.ozet).toHaveBeenCalled()
    expect(api.filoAPI.araclar).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const kpi = w.get('[data-test="filo-kpi"]')
    expect(kpi.text()).toContain('Aktif Araç')
    expect(kpi.text()).toContain('Bu Ay Gider')
    const satir = w.get('[data-test="arac-satir-3"]')
    expect(satir.text()).toContain('34 ABC 123')
    expect(satir.text()).toContain('Ali Veli')
    w.unmount()
  })

  it('yeni arac olusturur', async () => {
    const w = await gorunumKur(Filo)
    await w.get('[data-test="filo-yeni-arac"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="arac-plaka"]').setValue('34 XYZ 789')
    await w.get('[data-test="arac-marka"]').setValue('Toyota')
    await w.get('[data-test="arac-model"]').setValue('Corolla')
    await w.get('[data-test="arac-guncel-km"]').setValue('1000')
    await w.get('[data-test="arac-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.aracOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        plaka: '34 XYZ 789',
        marka: 'Toyota',
        model: 'Corolla',
        guncelKm: 1000
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Araç oluşturuldu.')
    w.unmount()
  })

  it('arac detayindan yakit kaydi ekler', async () => {
    const w = await gorunumKur(Filo)
    await w.get('[data-test="arac-detay-3"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.arac).toHaveBeenCalledWith(3)
    const dialog = w.get('[data-test="arac-detay-dialog"]')
    expect(dialog.text()).toContain('34 ABC 123')
    expect(w.get('[data-test="arac-detay-ozet"]').text()).toContain('7,2')

    await w.get('[data-test="arac-yakit-ekle"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="yakit-km"]').setValue('53000')
    await w.get('[data-test="yakit-litre"]').setValue('45')
    await w.get('[data-test="yakit-birim-fiyat"]').setValue('52')
    await w.get('[data-test="yakit-istasyon"]').setValue('Shell')
    await w.get('[data-test="yakit-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.yakitOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        aracId: 3,
        km: 53000,
        litre: 45,
        birimFiyat: 52,
        istasyon: 'Shell'
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('Yakıt kaydı oluşturuldu.')
    w.unmount()
  })

  it('yakit kaydinda birim fiyat veya tutar zorunludur', async () => {
    const w = await gorunumKur(Filo)
    await w.get('[data-test="filo-tab-yakit"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="yakit-satir-6"]').text()).toContain('Petrol Ofisi')
    await w.get('[data-test="filo-yeni-yakit"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="yakit-arac"]').setValue('3')
    await w.get('[data-test="yakit-km"]').setValue('100')
    await w.get('[data-test="yakit-litre"]').setValue('10')
    await w.get('[data-test="yakit-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.yakitOlustur).not.toHaveBeenCalled()
    expect(w.find('[data-test="yakit-form-hata"]').exists()).toBe(true)
    w.unmount()
  })

  it('raporlari tarih araligi ile getirir', async () => {
    const w = await gorunumKur(Filo)
    await w.get('[data-test="filo-tab-raporlar"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.raporlar).toHaveBeenCalledWith({})
    expect(w.get('[data-test="rapor-ozet"]').text()).toContain('18.000,00')
    expect(w.get('[data-test="rapor-arac-tablo"]').text()).toContain('34 ABC 123')
    expect(w.get('[data-test="rapor-aylik-tablo"]').text()).toContain('12.2026')

    await w.get('[data-test="rapor-baslangic"]').setValue('2026-01-01')
    await w.get('[data-test="rapor-bitis"]').setValue('2026-12-31')
    await w.get('[data-test="rapor-uygula"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.raporlar).toHaveBeenLastCalledWith({
      baslangic: '2026-01-01',
      bitis: '2026-12-31'
    })
    w.unmount()
  })

  it('surucu listesini gosterir ve arac durumunu degistirir', async () => {
    api.filoAPI.aracDurumGuncelle.mockResolvedValue({ data: { ...ARAC, durum: 'BAKIMDA' } })
    const w = await gorunumKur(Filo)
    await w.get('[data-test="arac-durum-3"]').setValue('BAKIMDA')
    await flushPromises()
    expect(api.filoAPI.aracDurumGuncelle).toHaveBeenCalledWith(3, { durum: 'BAKIMDA' })

    await w.get('[data-test="filo-tab-suruculer"]').trigger('click')
    await flushPromises()
    expect(api.filoAPI.suruculer).toHaveBeenCalledWith({})
    expect(w.get('[data-test="surucu-satir-4"]').text()).toContain('Ali Veli')
    w.unmount()
  })
})
