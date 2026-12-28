import { describe, it, expect, vi, beforeEach } from 'vitest'
import { gorunumKur, flushPromises } from './modulTestYardimci.js'

const api = vi.hoisted(() => {
  const f = () => vi.fn()
  return {
    eBelgeAPI: {
      ozet: f(),
      ayar: f(),
      ayarGuncelle: f(),
      edefterler: f(),
      edefter: f(),
      edefterOlustur: f(),
      edefterGuncelle: f(),
      edefterSil: f(),
      edefterGonder: f(),
      esmmler: f(),
      esmm: f(),
      esmmOlustur: f(),
      esmmGuncelle: f(),
      esmmDurumGuncelle: f(),
      esmmSil: f(),
      esmmGonder: f(),
      gonderimler: f(),
      cariler: f()
    }
  }
})
const toast = vi.hoisted(() => ({ basarili: vi.fn(), hata: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() }))

vi.mock('../../api/index.js', () => api)
vi.mock('../../composables/useToastBildirim.js', () => ({ useToastBildirim: () => toast }))

import EBelge from '../EBelge.vue'

const OZET = {
  edefterSayisi: 5,
  taslakEdefter: 2,
  gonderilenEdefter: 3,
  esmmSayisi: 4,
  taslakEsmm: 1,
  gonderilenEsmm: 3,
  toplamTahsilEdilecek: 12500,
  basariliGonderim: 6,
  hataliGonderim: 1,
  saglayiciTanimli: false
}
const EDEFTER = {
  id: 11,
  defterNo: 'DEF-2026-12',
  donemYil: 2026,
  donemAy: 12,
  defterTuru: 'YEVMIYE',
  durum: 'TASLAK',
  kayitSayisi: 14,
  toplamBorc: 10000,
  toplamAlacak: 10000,
  olusturmaTarihi: '2026-12-20T09:00:00',
  gonderimTarihi: null
}
const EDEFTER_DETAY = {
  edefter: { ...EDEFTER, aciklama: 'Aralik defteri' },
  gonderimler: []
}
const EDEFTER_HATA_DETAY = {
  edefter: { ...EDEFTER, durum: 'TASLAK' },
  gonderimler: [
    {
      id: 3,
      istekNo: 'REQ-1',
      durum: 'HATA',
      mesaj: 'Saglayici tanimli degil',
      entegratorAdi: null,
      olusturmaTarihi: '2026-12-21T10:00:00'
    }
  ]
}
const SMM = {
  id: 21,
  smmNo: 'SMM-2026-001',
  musteriCariId: 5,
  musteriAd: 'Acme Ltd.',
  musteriVergiNo: '1234567890',
  tarih: '2026-12-15',
  brutTutar: 200,
  kdvTutar: 40,
  netTutar: 240,
  stopajTutar: 20,
  tahsilEdilecek: 220,
  durum: 'TASLAK',
  gonderimTarihi: null,
  olusturmaTarihi: '2026-12-15T09:00:00',
  kalemler: [{ id: 1, aciklama: 'Danismanlik', miktar: 2, birimFiyat: 100 }]
}
const SMM_DETAY = {
  esmm: { ...SMM, kdvOrani: 20, stopajOrani: 10, aciklama: 'Aralik' },
  gonderimler: []
}
const SMM_GONDERILDI = {
  esmm: { ...SMM_DETAY.esmm, durum: 'GONDERILDI', gonderimTarihi: '2026-12-22T11:00:00' },
  gonderimler: [
    {
      id: 5,
      istekNo: 'SMM-REQ-1',
      durum: 'BASARILI',
      mesaj: 'OK',
      entegratorAdi: 'Logo',
      olusturmaTarihi: '2026-12-22T11:00:00'
    }
  ]
}
const AYAR = {
  entegratorAdi: 'Logo',
  apiUrl: 'https://api.logo.example',
  apiAnahtarTanimli: true,
  apiAnahtarMaskeli: '••••1234',
  ortam: 'TEST',
  aktif: true,
  saglayiciTanimli: false,
  uygulamaUrlTanimli: false,
  guncellemeTarihi: '2026-12-20T09:00:00'
}
const GONDERIM = {
  id: 31,
  belgeTuru: 'EDEFTER',
  belgeId: 11,
  istekNo: 'REQ-31',
  durum: 'BASARILI',
  mesaj: 'Gonderildi',
  entegratorAdi: 'Logo',
  olusturmaTarihi: '2026-12-22T10:00:00'
}

const kurulum = () => {
  api.eBelgeAPI.ozet.mockResolvedValue({ data: OZET })
  api.eBelgeAPI.ayar.mockResolvedValue({ data: AYAR })
  api.eBelgeAPI.ayarGuncelle.mockImplementation((govde) =>
    Promise.resolve({ data: { ...AYAR, ...govde, apiAnahtarTanimli: false, apiAnahtarMaskeli: null } })
  )
  api.eBelgeAPI.edefterler.mockResolvedValue({
    data: { content: [EDEFTER], totalPages: 1, totalElements: 1, number: 0, size: 20 }
  })
  api.eBelgeAPI.edefter.mockResolvedValue({ data: EDEFTER_HATA_DETAY })
  api.eBelgeAPI.edefterOlustur.mockResolvedValue({ data: EDEFTER_DETAY })
  api.eBelgeAPI.edefterGonder.mockRejectedValue({
    response: { status: 400, data: { message: 'Saglayici tanimli degil' } }
  })
  api.eBelgeAPI.esmmler.mockResolvedValue({
    data: { content: [SMM], totalPages: 1, totalElements: 1, number: 0, size: 20 }
  })
  api.eBelgeAPI.esmm.mockResolvedValue({ data: SMM_DETAY })
  api.eBelgeAPI.esmmOlustur.mockResolvedValue({ data: SMM_DETAY })
  api.eBelgeAPI.esmmGonder.mockResolvedValue({ data: SMM_GONDERILDI })
  api.eBelgeAPI.gonderimler.mockResolvedValue({
    data: { content: [GONDERIM], totalPages: 1, totalElements: 1, number: 0, size: 20 }
  })
  api.eBelgeAPI.cariler.mockResolvedValue({
    data: [{ id: 5, ad: 'Acme Ltd.', vergiNo: '1234567890', email: null, telefon: null }]
  })
}

describe('EBelge gorunumu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    kurulum()
  })

  it('KPI ozetini, saglayici uyarisini ve e-Defter listesini gosterir', async () => {
    const w = await gorunumKur(EBelge)
    expect(api.eBelgeAPI.ozet).toHaveBeenCalled()
    const kpi = w.get('[data-test="eBelge-kpi"]')
    expect(kpi.text()).toContain('e-Defter')
    expect(kpi.text()).toContain('Taslak e-SMM')
    expect(kpi.text()).toContain('Hatalı Gönderim')
    expect(w.get('[data-test="eBelge-saglayici-uyari"]').text()).toContain(
      'e-Belge entegratörü yapılandırılmadı'
    )
    const satir = w.get('[data-test="edefter-satir-11"]')
    expect(satir.text()).toContain('DEF-2026-12')
    expect(satir.text()).toContain('Aralık 2026')
    expect(satir.text()).toContain('Taslak')

    await w.get('[data-test="eBelge-saglayici-ayar-git"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="eBelge-ayar-form"]').exists()).toBe(true)
    w.unmount()
  })

  it('e-Defter olusturur, detayi acar ve gonderim hatasini HATA kaydiyla gosterir', async () => {
    const w = await gorunumKur(EBelge)
    await w.get('[data-test="eBelge-yeni-edefter"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="edefter-form-dialog"]').exists()).toBe(true)
    expect(w.get('[data-test="edefter-form-dialog"]').text()).toContain(
      'Tutarlar muhasebe fişlerinden (iptal hariç) otomatik hesaplanır.'
    )
    await w.get('[data-test="edefter-yeni-aciklama"]').setValue('Yeni defter')
    await w.get('[data-test="edefter-form-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.eBelgeAPI.edefterOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        donemYil: new Date().getFullYear(),
        donemAy: new Date().getMonth() + 1,
        defterTuru: 'YEVMIYE',
        aciklama: 'Yeni defter'
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('e-Defter oluşturuldu.')
    expect(w.get('[data-test="edefter-detay-dialog"]').text()).toContain('DEF-2026-12')
    expect(w.get('[data-test="edefter-detay-dialog"]').text()).toContain('10.000,00')

    await w.get('[data-test="edefter-gonder"]').trigger('click')
    await flushPromises()
    expect(w.find('[data-test="eBelge-onay-dialog"]').exists()).toBe(true)
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    await flushPromises()
    expect(api.eBelgeAPI.edefterGonder).toHaveBeenCalledWith(11)
    expect(toast.hata).toHaveBeenCalledWith('Saglayici tanimli degil')
    expect(api.eBelgeAPI.edefter).toHaveBeenCalledWith(11)
    expect(w.get('[data-test="edefter-detay-hata-mesaji"]').text()).toContain('Saglayici tanimli degil')
    w.unmount()
  })

  it('e-SMM olustururken canli hesaplama yapar ve basarili gonderir', async () => {
    const w = await gorunumKur(EBelge)
    await w.get('[data-test="eBelge-tab-esmm"]').trigger('click')
    await flushPromises()
    expect(w.get('[data-test="esmm-satir-21"]').text()).toContain('Acme Ltd.')

    await w.get('[data-test="eBelge-yeni-esmm"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="esmm-musteri-sec"]').setValue('5')
    await flushPromises()
    expect(w.get('[data-test="esmm-musteri-ad"]').element.value).toBe('Acme Ltd.')
    expect(w.get('[data-test="esmm-musteri-vergi"]').element.value).toBe('1234567890')

    await w.get('[data-test="esmm-kalem-aciklama-0"]').setValue('Danismanlik')
    await w.get('[data-test="esmm-kalem-miktar-0"]').setValue('2')
    await w.get('[data-test="esmm-kalem-fiyat-0"]').setValue('100')
    await w.get('[data-test="esmm-stopaj-orani"]').setValue('10')
    await flushPromises()
    expect(w.get('[data-test="esmm-onizleme-brut"]').text()).toContain('200')
    expect(w.get('[data-test="esmm-onizleme-kdv"]').text()).toContain('40')
    expect(w.get('[data-test="esmm-onizleme-stopaj"]').text()).toContain('20')
    expect(w.get('[data-test="esmm-onizleme-tahsil"]').text()).toContain('220')

    await w.get('[data-test="esmm-form-kaydet"]').trigger('click')
    await flushPromises()
    expect(api.eBelgeAPI.esmmOlustur).toHaveBeenCalledWith(
      expect.objectContaining({
        musteriCariId: 5,
        musteriAd: 'Acme Ltd.',
        musteriVergiNo: '1234567890',
        kdvOrani: 20,
        stopajOrani: 10,
        kalemler: [{ aciklama: 'Danismanlik', miktar: 2, birimFiyat: 100 }]
      })
    )
    expect(toast.basarili).toHaveBeenCalledWith('e-SMM oluşturuldu.')
    expect(w.get('[data-test="esmm-detay-dialog"]').text()).toContain('SMM-2026-001')

    await w.get('[data-test="esmm-gonder"]').trigger('click')
    await flushPromises()
    await w.get('[data-test="onay-onayla"]').trigger('click')
    await flushPromises()
    await flushPromises()
    expect(api.eBelgeAPI.esmmGonder).toHaveBeenCalledWith(21)
    expect(toast.basarili).toHaveBeenCalledWith('e-SMM gönderildi.')
    w.unmount()
  })

  it('entegrator ayarlarini kaydeder ve anahtari temizleme bayragini gonderir', async () => {
    const w = await gorunumKur(EBelge)
    await w.get('[data-test="eBelge-tab-ayarlar"]').trigger('click')
    await flushPromises()
    expect(api.eBelgeAPI.ayar).toHaveBeenCalled()
    expect(w.get('[data-test="eBelge-ayar-durum"]').text()).toContain('Tanımsız')
    const anahtarInput = w.get('[data-test="eBelge-ayar-api-anahtar"]')
    expect(anahtarInput.attributes('placeholder')).toContain('••••1234')
    await w.get('[data-test="eBelge-anahtar-temizle"]').setValue(true)
    await w.get('[data-test="eBelge-ayar-kaydet"]').trigger('click')
    await flushPromises()
    const govde = api.eBelgeAPI.ayarGuncelle.mock.calls[0][0]
    expect(govde).toMatchObject({
      entegratorAdi: 'Logo',
      apiUrl: 'https://api.logo.example',
      ortam: 'TEST',
      aktif: true,
      apiAnahtarTemizle: true
    })
    expect(govde).not.toHaveProperty('apiAnahtar')
    expect(toast.basarili).toHaveBeenCalledWith('Entegratör ayarları kaydedildi.')
    w.unmount()
  })

  it('gonderim gecmisini belge turune gore filtreler', async () => {
    const w = await gorunumKur(EBelge)
    await w.get('[data-test="eBelge-tab-gonderimler"]').trigger('click')
    await flushPromises()
    expect(api.eBelgeAPI.gonderimler).toHaveBeenCalledWith({ sayfa: 0, boyut: 20 })
    const satir = w.get('[data-test="gonderim-satir-31"]')
    expect(satir.text()).toContain('REQ-31')
    expect(satir.text()).toContain('Başarılı')
    expect(satir.text()).toContain('e-Defter')

    await w.get('[data-test="gonderim-filtre-belge"]').setValue('ESMM')
    await flushPromises()
    expect(api.eBelgeAPI.gonderimler).toHaveBeenLastCalledWith({
      sayfa: 0,
      boyut: 20,
      belgeTuru: 'ESMM'
    })
    w.unmount()
  })
})
