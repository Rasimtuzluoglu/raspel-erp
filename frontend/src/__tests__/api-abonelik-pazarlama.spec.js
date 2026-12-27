import { describe, it, expect, vi, beforeEach } from 'vitest'

vi.mock('../api/client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    patch: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../api/client.js'
import { abonelikAPI } from '../api/modules/abonelik.js'
import { pazarlamaAPI } from '../api/modules/pazarlama.js'

describe('abonelikAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('ozet, plan, abonelik ve cari uclarini dogru yollara baglar', async () => {
    await abonelikAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/abonelikler/ozet')

    await abonelikAPI.planlar()
    expect(apiClient.get).toHaveBeenCalledWith('/abonelikler/planlar')

    await abonelikAPI.planOlustur({ ad: 'Pro' })
    expect(apiClient.post).toHaveBeenCalledWith('/abonelikler/planlar', { ad: 'Pro' })

    await abonelikAPI.planGuncelle(3, { ad: 'Pro+' })
    expect(apiClient.put).toHaveBeenCalledWith('/abonelikler/planlar/3', { ad: 'Pro+' })

    await abonelikAPI.planSil(3)
    expect(apiClient.delete).toHaveBeenCalledWith('/abonelikler/planlar/3')

    await abonelikAPI.liste({ durum: 'AKTIF', sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/abonelikler/abonelikler', { params: { durum: 'AKTIF', sayfa: 0 } })

    await abonelikAPI.detay(9)
    expect(apiClient.get).toHaveBeenCalledWith('/abonelikler/abonelikler/9')

    await abonelikAPI.olustur({ cariId: 5, planId: 1 })
    expect(apiClient.post).toHaveBeenCalledWith('/abonelikler/abonelikler', { cariId: 5, planId: 1 })

    await abonelikAPI.guncelle(9, { fiyat: 100 })
    expect(apiClient.patch).toHaveBeenCalledWith('/abonelikler/abonelikler/9', { fiyat: 100 })

    await abonelikAPI.duraklat(9)
    expect(apiClient.post).toHaveBeenCalledWith('/abonelikler/abonelikler/9/duraklat')

    await abonelikAPI.devam(9)
    expect(apiClient.post).toHaveBeenCalledWith('/abonelikler/abonelikler/9/devam')

    await abonelikAPI.iptal(9)
    expect(apiClient.post).toHaveBeenCalledWith('/abonelikler/abonelikler/9/iptal')

    await abonelikAPI.faturaUret(9)
    expect(apiClient.post).toHaveBeenCalledWith('/abonelikler/abonelikler/9/fatura-uret')

    await abonelikAPI.cariler({ q: 'Ac' })
    expect(apiClient.get).toHaveBeenCalledWith('/abonelikler/cariler', { params: { q: 'Ac' } })
  })
})

describe('pazarlamaAPI uclari', () => {
  beforeEach(() => vi.clearAllMocks())

  it('sablon, segment, izin, kampanya ve otomasyon uclarini dogru yollara baglar', async () => {
    await pazarlamaAPI.sablonlar({ tur: 'SMS' })
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/sablonlar', { params: { tur: 'SMS' } })
    await pazarlamaAPI.sablonOlustur({ ad: 'S' })
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/sablonlar', { ad: 'S' })
    await pazarlamaAPI.sablonGuncelle(1, { ad: 'S2' })
    expect(apiClient.put).toHaveBeenCalledWith('/pazarlama/sablonlar/1', { ad: 'S2' })
    await pazarlamaAPI.sablonSil(1)
    expect(apiClient.delete).toHaveBeenCalledWith('/pazarlama/sablonlar/1')

    await pazarlamaAPI.segmentler()
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/segmentler')
    await pazarlamaAPI.segmentOlustur({ ad: 'Seg' })
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/segmentler', { ad: 'Seg' })
    await pazarlamaAPI.segmentGuncelle(2, { ad: 'Seg2' })
    expect(apiClient.put).toHaveBeenCalledWith('/pazarlama/segmentler/2', { ad: 'Seg2' })
    await pazarlamaAPI.segmentSil(2)
    expect(apiClient.delete).toHaveBeenCalledWith('/pazarlama/segmentler/2')
    await pazarlamaAPI.segmentAlicilar(2, { tur: 'EPOSTA', sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/segmentler/2/alicilar', {
      params: { tur: 'EPOSTA', sayfa: 0 }
    })

    await pazarlamaAPI.izinler({ q: 'Ay', sayfa: 0 })
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/izinler', { params: { q: 'Ay', sayfa: 0 } })
    await pazarlamaAPI.izinGuncelle(5, { onay: true, iysOnayi: true })
    expect(apiClient.put).toHaveBeenCalledWith('/pazarlama/izinler/5', { onay: true, iysOnayi: true })

    await pazarlamaAPI.kampanyalar({ durum: 'TASLAK' })
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/kampanyalar', { params: { durum: 'TASLAK' } })
    await pazarlamaAPI.kampanya(4)
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/kampanyalar/4')
    await pazarlamaAPI.kampanyaOlustur({ ad: 'K' })
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/kampanyalar', { ad: 'K' })
    await pazarlamaAPI.kampanyaGuncelle(4, { ad: 'K2' })
    expect(apiClient.put).toHaveBeenCalledWith('/pazarlama/kampanyalar/4', { ad: 'K2' })
    await pazarlamaAPI.kampanyaSil(4)
    expect(apiClient.delete).toHaveBeenCalledWith('/pazarlama/kampanyalar/4')
    await pazarlamaAPI.kampanyaIptal(4)
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/kampanyalar/4/iptal')
    await pazarlamaAPI.kampanyaGonder(4)
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/kampanyalar/4/gonder')

    await pazarlamaAPI.otomasyonlar()
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/otomasyonlar')
    await pazarlamaAPI.otomasyonOlustur({ ad: 'O' })
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/otomasyonlar', { ad: 'O' })
    await pazarlamaAPI.otomasyonGuncelle(6, { ad: 'O2' })
    expect(apiClient.put).toHaveBeenCalledWith('/pazarlama/otomasyonlar/6', { ad: 'O2' })
    await pazarlamaAPI.otomasyonSil(6)
    expect(apiClient.delete).toHaveBeenCalledWith('/pazarlama/otomasyonlar/6')
    await pazarlamaAPI.otomasyonCalistir(6)
    expect(apiClient.post).toHaveBeenCalledWith('/pazarlama/otomasyonlar/6/calistir')
    await pazarlamaAPI.otomasyonGecmis(6, { sayfa: 1, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/pazarlama/otomasyonlar/6/gecmis', {
      params: { sayfa: 1, boyut: 20 }
    })
  })
})
