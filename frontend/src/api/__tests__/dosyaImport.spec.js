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
import { importAPI } from '../modules/dosya.js'

describe('importAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it.each([
    ['stok', '/import/stok'],
    ['cari', '/import/cari'],
    ['alisFatura', '/import/alis-fatura'],
    ['hareket', '/import/hareket']
  ])('%s FormData gonderir ve multipart Content-Type ayarlar', (metot, url) => {
    const dosya = new File(['ad;stokKodu\nUrun;K-1\n'], 'raspel_stok.csv', { type: 'text/csv' })

    importAPI[metot](dosya)

    expect(apiClient.post).toHaveBeenCalledTimes(1)
    const [gonderilenUrl, formData, ayarlar] = apiClient.post.mock.calls[0]
    expect(gonderilenUrl).toBe(url)
    expect(formData).toBeInstanceOf(FormData)
    expect(formData.get('file')).toBe(dosya)
    // application/json kalmasi Axios'un FormData'yi JSON'a cevirmesine ve
    // backend'in 500 "not a multipart request" donmesine yol aciyordu.
    expect(ayarlar.headers['Content-Type']).toBe('multipart/form-data')
  })
})
