import { describe, it, expect, vi, beforeEach } from 'vitest'

vi.mock('../api/client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../api/client.js'
import { iadeAPI } from '../api/modules/ticaret.js'

describe('iadeAPI — durum guncelleme govdesi', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('token yoksa yalniz durum gonderir', async () => {
    await iadeAPI.durumGuncelle(12, 'TAMAMLANDI')
    expect(apiClient.put).toHaveBeenCalledWith('/iadeler/12/durum', { durum: 'TAMAMLANDI' })
  })

  it('yonetici onay token varsa govdeye eklenir', async () => {
    await iadeAPI.durumGuncelle(12, 'TAMAMLANDI', 'tok-abc')
    expect(apiClient.put).toHaveBeenCalledWith('/iadeler/12/durum', {
      durum: 'TAMAMLANDI',
      yoneticiOnayToken: 'tok-abc'
    })
  })
})
