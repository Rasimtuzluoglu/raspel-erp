import { vi, describe, it, expect, beforeEach } from 'vitest'

vi.mock('../client.js', () => ({
  apiClient: {
    get: vi.fn(() => Promise.resolve({ data: {} })),
    post: vi.fn(() => Promise.resolve({ data: {} }))
  }
}))

import { apiClient } from '../client.js'
import { sahaAPI } from '../modules/saha.js'

describe('sahaAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('özet ucunu çağırır', () => {
    sahaAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/saha/ozet')
  })

  it('konumGonder gövdeyi /saha/konum adresine POST eder', () => {
    const govde = {
      enlem: 41.0082,
      boylam: 28.9784,
      dogruluk: 12.5,
      hiz: 1.2,
      yon: 180,
      kaynak: 'PERIYODIK',
      teslimatId: 123
    }
    sahaAPI.konumGonder(govde)
    expect(apiClient.post).toHaveBeenCalledWith('/saha/konum', govde)
  })

  it('konumGonder yalnızca zorunlu alanlar ve TESLIMAT/ZIYARET kaynağıyla da çağrılabilir', () => {
    sahaAPI.konumGonder({ enlem: 40.9, boylam: 29.1, kaynak: 'ZIYARET' })
    expect(apiClient.post).toHaveBeenLastCalledWith('/saha/konum', {
      enlem: 40.9,
      boylam: 29.1,
      kaynak: 'ZIYARET'
    })
    sahaAPI.konumGonder({ enlem: 40.9, boylam: 29.1, kaynak: 'TESLIMAT', teslimatId: 7 })
    expect(apiClient.post).toHaveBeenLastCalledWith('/saha/konum', {
      enlem: 40.9,
      boylam: 29.1,
      kaynak: 'TESLIMAT',
      teslimatId: 7
    })
  })

  it('konumlar canlı saha listesini GET eder ve opsiyonel config iletir', () => {
    sahaAPI.konumlar()
    expect(apiClient.get).toHaveBeenCalledWith('/saha/konumlar', undefined)
    sahaAPI.konumlar({ meta: { sessiz: true } })
    expect(apiClient.get).toHaveBeenLastCalledWith('/saha/konumlar', { meta: { sessiz: true } })
  })

  it('konumGecmis parametreleriyle GET eder (opsiyonel geçmiş ucu)', () => {
    sahaAPI.konumGecmis({ personelId: 1, baslangic: '2026-01-01', bitis: '2026-01-02' })
    expect(apiClient.get).toHaveBeenCalledWith('/saha/konum-gecmis', {
      params: { personelId: 1, baslangic: '2026-01-01', bitis: '2026-01-02' }
    })
  })
})
