import { vi, describe, it, expect, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { imzaAPI } from '../modules/imza.js'

describe('imzaAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('ozet ve zarf yonetim uclarini cagirir', () => {
    imzaAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/imzalar/ozet')

    imzaAPI.zarflar({ durum: 'TASLAK', q: 'sozlesme', sayfa: 0, boyut: 20 })
    expect(apiClient.get).toHaveBeenCalledWith('/imzalar/zarflar', {
      params: { durum: 'TASLAK', q: 'sozlesme', sayfa: 0, boyut: 20 }
    })

    const govde = { baslik: 'Sozlesme', aciklama: null, belgeId: 5, sonTarih: '2026-12-31T10:00:00', katilimcilar: [] }
    imzaAPI.zarfOlustur(govde)
    expect(apiClient.post).toHaveBeenCalledWith('/imzalar/zarflar', govde)

    imzaAPI.zarf(7)
    expect(apiClient.get).toHaveBeenCalledWith('/imzalar/zarflar/7')

    imzaAPI.zarfGuncelle(7, govde)
    expect(apiClient.put).toHaveBeenCalledWith('/imzalar/zarflar/7', govde)

    imzaAPI.gonder(7)
    expect(apiClient.post).toHaveBeenCalledWith('/imzalar/zarflar/7/gonder')

    imzaAPI.iptal(7)
    expect(apiClient.post).toHaveBeenCalledWith('/imzalar/zarflar/7/iptal')

    imzaAPI.zarfSil(7)
    expect(apiClient.delete).toHaveBeenCalledWith('/imzalar/zarflar/7')
  })

  it('public imza uclarini sessiz meta ve encode edilmis token ile cagirir', () => {
    imzaAPI.publicZarf('tok/1')
    expect(apiClient.get).toHaveBeenLastCalledWith('/imzalar/public/tok%2F1', {
      meta: { sessiz: true }
    })

    imzaAPI.publicBelge('tok-1')
    expect(apiClient.get).toHaveBeenLastCalledWith(
      '/imzalar/public/tok-1/belge',
      expect.objectContaining({ responseType: 'blob', meta: { sessiz: true } })
    )

    const imza = { imzaGorseli: 'data:image/png;base64,abc', kvkkOnay: true }
    imzaAPI.publicImzala('tok-1', imza)
    expect(apiClient.post).toHaveBeenLastCalledWith('/imzalar/public/tok-1/imzala', imza, {
      meta: { sessiz: true }
    })

    imzaAPI.publicReddet('tok-1', 'Belge eksik')
    expect(apiClient.post).toHaveBeenLastCalledWith(
      '/imzalar/public/tok-1/reddet',
      { neden: 'Belge eksik' },
      { meta: { sessiz: true } }
    )
  })
})
