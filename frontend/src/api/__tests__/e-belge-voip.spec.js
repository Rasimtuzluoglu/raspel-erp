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
import { eBelgeAPI } from '../modules/eBelge.js'
import { voipAPI } from '../modules/voip.js'

describe('eBelgeAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, ayar, e-Defter, e-SMM, gonderim ve cari uclarini dogru yollara baglar', async () => {
    await eBelgeAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/ozet')

    await eBelgeAPI.ayar()
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/ayar')

    const ayar = { entegratorAdi: 'Logo', ortam: 'TEST', aktif: true, apiAnahtarTemizle: true }
    await eBelgeAPI.ayarGuncelle(ayar)
    expect(apiClient.put).toHaveBeenCalledWith('/e-belge/ayar', ayar)

    await eBelgeAPI.edefterler({ durum: 'TASLAK', donemYil: 2026, q: 'DEF', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/edefterler', {
      params: { durum: 'TASLAK', donemYil: 2026, q: 'DEF', sayfa: 0, boyut: 20 }
    })
    await eBelgeAPI.edefter(7)
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/edefterler/7')
    const defter = { donemYil: 2026, donemAy: 12, defterTuru: 'YEVMIYE' }
    await eBelgeAPI.edefterOlustur(defter)
    expect(apiClient.post).toHaveBeenCalledWith('/e-belge/edefterler', defter)
    await eBelgeAPI.edefterGuncelle(7, { aciklama: 'Not' })
    expect(apiClient.put).toHaveBeenCalledWith('/e-belge/edefterler/7', { aciklama: 'Not' })
    await eBelgeAPI.edefterSil(7)
    expect(apiClient.delete).toHaveBeenCalledWith('/e-belge/edefterler/7')
    await eBelgeAPI.edefterGonder(7)
    expect(apiClient.post).toHaveBeenCalledWith('/e-belge/edefterler/7/gonder')

    await eBelgeAPI.esmmler({ durum: 'TASLAK', q: 'SMM', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/esmmler', {
      params: { durum: 'TASLAK', q: 'SMM', sayfa: 0, boyut: 20 }
    })
    await eBelgeAPI.esmm(9)
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/esmmler/9')
    const smm = { musteriAd: 'Acme', kalemler: [{ aciklama: 'Danismanlik', miktar: 1, birimFiyat: 100 }] }
    await eBelgeAPI.esmmOlustur(smm)
    expect(apiClient.post).toHaveBeenCalledWith('/e-belge/esmmler', smm)
    await eBelgeAPI.esmmGuncelle(9, smm)
    expect(apiClient.put).toHaveBeenCalledWith('/e-belge/esmmler/9', smm)
    await eBelgeAPI.esmmDurumGuncelle(9, { durum: 'IPTAL' })
    expect(apiClient.patch).toHaveBeenCalledWith('/e-belge/esmmler/9/durum', { durum: 'IPTAL' })
    await eBelgeAPI.esmmSil(9)
    expect(apiClient.delete).toHaveBeenCalledWith('/e-belge/esmmler/9')
    await eBelgeAPI.esmmGonder(9)
    expect(apiClient.post).toHaveBeenCalledWith('/e-belge/esmmler/9/gonder')

    await eBelgeAPI.gonderimler({ belgeTuru: 'EDEFTER', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/gonderimler', {
      params: { belgeTuru: 'EDEFTER', sayfa: 0, boyut: 20 }
    })

    await eBelgeAPI.cariler({ q: 'acme' })
    expect(apiClient.get).toHaveBeenCalledWith('/e-belge/cariler', { params: { q: 'acme' } })
  })
})

describe('voipAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, ayar, arama, gelen bekleyen, kullanici ve cari uclarini dogru yollara baglar', async () => {
    await voipAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/voip/ozet')

    await voipAPI.ayar()
    expect(apiClient.get).toHaveBeenCalledWith('/voip/ayar')

    const ayar = { saglayici: 'TWILIO', dahiliNo: '100', aktif: true }
    await voipAPI.ayarGuncelle(ayar)
    expect(apiClient.put).toHaveBeenCalledWith('/voip/ayar', ayar)

    await voipAPI.aramalar({ yon: 'GELEN', durum: 'TAMAMLANDI', q: '0555', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/voip/aramalar', {
      params: { yon: 'GELEN', durum: 'TAMAMLANDI', q: '0555', sayfa: 0, boyut: 20 }
    })
    await voipAPI.arama(4)
    expect(apiClient.get).toHaveBeenCalledWith('/voip/aramalar/4')
    const govde = { telefon: '05551112233', karsiAd: 'Ali', musteriCariId: 9 }
    await voipAPI.aramaOlustur(govde)
    expect(apiClient.post).toHaveBeenCalledWith('/voip/aramalar', govde)
    await voipAPI.aramaDurumGuncelle(4, { durum: 'CEVAPLANDI' })
    expect(apiClient.patch).toHaveBeenCalledWith('/voip/aramalar/4/durum', { durum: 'CEVAPLANDI' })
    await voipAPI.aramaNotGuncelle(4, { notlar: 'Geri aradi' })
    expect(apiClient.put).toHaveBeenCalledWith('/voip/aramalar/4/not', { notlar: 'Geri aradi' })

    await voipAPI.gelenBekleyen()
    expect(apiClient.get).toHaveBeenCalledWith('/voip/gelen-bekleyen')

    await voipAPI.kullanicilar()
    expect(apiClient.get).toHaveBeenCalledWith('/voip/kullanicilar')

    await voipAPI.cariler({ q: 'ali' })
    expect(apiClient.get).toHaveBeenCalledWith('/voip/cariler', { params: { q: 'ali' } })
  })
})
