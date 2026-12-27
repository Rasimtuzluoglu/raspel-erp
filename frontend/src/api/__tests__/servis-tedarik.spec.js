import { describe, it, expect, vi, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    patch: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { servisAPI } from '../modules/servis.js'
import { tedarikAPI } from '../modules/tedarik.js'

const SESSIZ = { meta: { sessiz: true } }

describe('servisAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, is emri, kalem ve kullanici uclarini dogru yollara baglar', async () => {
    await servisAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/servis/ozet')

    await servisAPI.isEmirleri({ durum: 'YENI', sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/servis/is-emirleri', { params: { durum: 'YENI', sayfa: 0 } })

    await servisAPI.isEmriOlustur({ baslik: 'Test' })
    expect(apiClient.post).toHaveBeenCalledWith('/servis/is-emirleri', { baslik: 'Test' })

    await servisAPI.isEmri(7)
    expect(apiClient.get).toHaveBeenCalledWith('/servis/is-emirleri/7')

    await servisAPI.isEmriGuncelle(7, { baslik: 'Guncel' })
    expect(apiClient.put).toHaveBeenCalledWith('/servis/is-emirleri/7', { baslik: 'Guncel' })

    await servisAPI.durumGuncelle(7, { durum: 'PLANLANDI', aciklama: 'Plan' })
    expect(apiClient.patch).toHaveBeenCalledWith('/servis/is-emirleri/7/durum', {
      durum: 'PLANLANDI',
      aciklama: 'Plan'
    })

    await servisAPI.kalemEkle(7, { tur: 'HIZMET', aciklama: 'Is', adet: 1, birimFiyat: 100, kdvOrani: 20 })
    expect(apiClient.post).toHaveBeenCalledWith('/servis/is-emirleri/7/kalemler', {
      tur: 'HIZMET',
      aciklama: 'Is',
      adet: 1,
      birimFiyat: 100,
      kdvOrani: 20
    })

    await servisAPI.kalemSil(7, 3)
    expect(apiClient.delete).toHaveBeenCalledWith('/servis/is-emirleri/7/kalemler/3')

    await servisAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/servis/kullanicilar')
  })
})

describe('tedarikAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('cari, RFQ ve public teklif uclarini dogru yollara baglar', async () => {
    await tedarikAPI.cariler({ q: 'Ac' })
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/cariler', { params: { q: 'Ac' } })

    await tedarikAPI.rfqOzet()
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/rfq/ozet')

    await tedarikAPI.rfqListe({ durum: 'TASLAK', sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/rfq', { params: { durum: 'TASLAK', sayfa: 0 } })

    await tedarikAPI.rfqOlustur({ baslik: 'RFQ' })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/rfq', { baslik: 'RFQ' })

    await tedarikAPI.rfqDetay(4)
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/rfq/4')

    await tedarikAPI.rfqGuncelle(4, { baslik: 'RFQ2' })
    expect(apiClient.put).toHaveBeenCalledWith('/tedarik/rfq/4', { baslik: 'RFQ2' })

    await tedarikAPI.rfqSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/tedarik/rfq/4')

    await tedarikAPI.rfqGonder(4)
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/rfq/4/gonder')

    await tedarikAPI.rfqIptal(4)
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/rfq/4/iptal')

    await tedarikAPI.rfqTeklifSec(4, { teklifId: 9 })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/rfq/4/teklif-sec', { teklifId: 9 })

    await tedarikAPI.rfqSipariseDonustur(4, { teklifId: 9 })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/rfq/4/siparise-donustur', { teklifId: 9 })

    await tedarikAPI.rfqSipariseDonustur(4)
    expect(apiClient.post).toHaveBeenLastCalledWith('/tedarik/rfq/4/siparise-donustur', {})

    await tedarikAPI.publicTeklif('tok/1')
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/public/teklif/tok%2F1', SESSIZ)

    await tedarikAPI.publicTeklifGonder('tok/1', { paraBirimi: 'TRY' })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/public/teklif/tok%2F1', { paraBirimi: 'TRY' }, SESSIZ)
  })

  it('cerceve anlasma, eslestirme ve tedarikci puan uclarini dogru yollara baglar', async () => {
    await tedarikAPI.cerceveAnlasmalar({ durum: 'AKTIF' })
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/cerceve-anlasmalar', { params: { durum: 'AKTIF' } })

    await tedarikAPI.cerceveAnlasmaOlustur({ baslik: 'Anlasma' })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/cerceve-anlasmalar', { baslik: 'Anlasma' })

    await tedarikAPI.cerceveAnlasma(2)
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/cerceve-anlasmalar/2')

    await tedarikAPI.cerceveAnlasmaGuncelle(2, { baslik: 'Anlasma2' })
    expect(apiClient.put).toHaveBeenCalledWith('/tedarik/cerceve-anlasmalar/2', { baslik: 'Anlasma2' })

    await tedarikAPI.cerceveAnlasmaSil(2)
    expect(apiClient.delete).toHaveBeenCalledWith('/tedarik/cerceve-anlasmalar/2')

    await tedarikAPI.cerceveKullanimEkle(2, 5, { miktar: 3 })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/cerceve-anlasmalar/2/kalemler/5/kullanim', { miktar: 3 })

    await tedarikAPI.eslesmeOzet()
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/eslesme/ozet')

    await tedarikAPI.eslesmeler({ durum: 'FARKLI', sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/eslesme', { params: { durum: 'FARKLI', sayfa: 0 } })

    await tedarikAPI.tedarikciler({ q: 'Ac' })
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/tedarikciler', { params: { q: 'Ac' } })

    await tedarikAPI.tedarikciPuanlari({ cariId: 5, sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/tedarik/tedarikci-puanlari', {
      params: { cariId: 5, sayfa: 0 }
    })

    await tedarikAPI.tedarikciPuanOlustur({ cariId: 5, puan: 4 })
    expect(apiClient.post).toHaveBeenCalledWith('/tedarik/tedarikci-puanlari', { cariId: 5, puan: 4 })
  })
})
