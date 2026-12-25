import { vi, describe, it, expect, beforeEach } from 'vitest'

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
import { istisnaAPI, istisnaKuraliAPI, istisnaEskalasyonAPI } from '../modules/istisna.js'

describe('istisna API modulu', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('vaka okuma uclari dogru path ve parametrelerle cagrilir', () => {
    istisnaAPI.liste({ kapsam: 'benim', page: 0, size: 20, q: 'abc' })
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar', {
      params: { kapsam: 'benim', page: 0, size: 20, q: 'abc' }
    })
    const sessiz = { meta: { sessiz: true } }
    istisnaAPI.ozet(sessiz)
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar/ozet', sessiz)
    istisnaAPI.benim({ page: 1, size: 10 })
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar/benim', { params: { page: 1, size: 10 } })
    istisnaAPI.kullanicilar(sessiz)
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar/kullanicilar', sessiz)
    istisnaAPI.roller(sessiz)
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar/roller', sessiz)
    istisnaAPI.kaynakVakalari('STOK', 'a/b 1')
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar/kaynak/STOK/a%2Fb%201')
    istisnaAPI.detay(42)
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisnalar/42')
  })

  it('vaka yazma uclari', () => {
    istisnaAPI.olustur({ baslik: 'X' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar', { baslik: 'X' })
    istisnaAPI.guncelle(42, { baslik: 'Y' })
    expect(apiClient.put).toHaveBeenLastCalledWith('/istisnalar/42', { baslik: 'Y' })
    istisnaAPI.ata(42, { sorumluKullaniciId: 5 })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/ata', { sorumluKullaniciId: 5 })
    istisnaAPI.ustlen(42)
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/ustlen')
    istisnaAPI.durum(42, { durum: 'INCELENIYOR' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/durum', { durum: 'INCELENIYOR' })
    istisnaAPI.yenidenAc(42, { gerekce: 'Yeniden' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/yeniden-ac', { gerekce: 'Yeniden' })
    istisnaAPI.sonTarih(42, { ekDakika: 60, gerekce: 'Uzat' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/son-tarih', { ekDakika: 60, gerekce: 'Uzat' })
    istisnaAPI.adimEkle(42, { baslik: 'Adim' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/adim', { baslik: 'Adim' })
    istisnaAPI.adimGuncelle(42, 9, { tamamlandi: true })
    expect(apiClient.put).toHaveBeenLastCalledWith('/istisnalar/42/adim/9', { tamamlandi: true })
    istisnaAPI.yorumEkle(42, { not: 'Not' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/42/yorum', { not: 'Not' })
    istisnaAPI.tara()
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisnalar/tara')
  })

  it('kural uclari', () => {
    istisnaKuraliAPI.liste({ meta: { sessiz: true } })
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisna-kurallari', { meta: { sessiz: true } })
    istisnaKuraliAPI.guncelle(3, { aktif: false })
    expect(apiClient.put).toHaveBeenLastCalledWith('/istisna-kurallari/3', { aktif: false })
  })

  it('eskalasyon politikasi uclari', () => {
    const sessiz = { meta: { sessiz: true } }
    istisnaEskalasyonAPI.liste(sessiz)
    expect(apiClient.get).toHaveBeenLastCalledWith('/istisna-eskalasyon-politikalari', sessiz)
    istisnaEskalasyonAPI.olustur({ ad: 'P' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/istisna-eskalasyon-politikalari', { ad: 'P' })
    istisnaEskalasyonAPI.guncelle(10, { ad: 'P2' })
    expect(apiClient.put).toHaveBeenLastCalledWith('/istisna-eskalasyon-politikalari/10', { ad: 'P2' })
    istisnaEskalasyonAPI.sil(10)
    expect(apiClient.delete).toHaveBeenLastCalledWith('/istisna-eskalasyon-politikalari/10')
  })
})
