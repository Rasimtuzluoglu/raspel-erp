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
import { resmiIkAPI } from '../modules/resmiIk.js'

describe('resmiIkAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('ayar ucunu GET/PUT eder', () => {
    resmiIkAPI.ayarGetir()
    expect(apiClient.get).toHaveBeenCalledWith('/resmi-ik/ayar')
    resmiIkAPI.ayarKaydet({ isyeriSicilNo: '123' })
    expect(apiClient.put).toHaveBeenCalledWith('/resmi-ik/ayar', { isyeriSicilNo: '123' })
  })

  it('özet ve filtrelenmiş bildirim listesini çağırır', () => {
    resmiIkAPI.ozet()
    expect(apiClient.get).toHaveBeenCalledWith('/resmi-ik/ozet')
    resmiIkAPI.bildirimler({ tur: 'ISKUR', durum: 'TASLAK' })
    expect(apiClient.get).toHaveBeenCalledWith('/resmi-ik/bildirimler', {
      params: { tur: 'ISKUR', durum: 'TASLAK' }
    })
  })

  it('bildirim CRUD ve durum güncelleme uçlarını çağırır', () => {
    resmiIkAPI.bildirimOlustur({ tur: 'ISEGIRIS' })
    expect(apiClient.post).toHaveBeenCalledWith('/resmi-ik/bildirimler', { tur: 'ISEGIRIS' })

    resmiIkAPI.bildirimGuncelle(5, { notlar: 'x' })
    expect(apiClient.put).toHaveBeenCalledWith('/resmi-ik/bildirimler/5', { notlar: 'x' })

    resmiIkAPI.durumGuncelle(5, { durum: 'HAZIR' })
    expect(apiClient.post).toHaveBeenCalledWith('/resmi-ik/bildirimler/5/durum', { durum: 'HAZIR' })

    resmiIkAPI.bildirimSil(5)
    expect(apiClient.delete).toHaveBeenCalledWith('/resmi-ik/bildirimler/5')
  })

  it('dosya yüklemeyi FormData ile multipart gönderir, indirmeyi blob olarak alır', () => {
    const dosya = new File(['abc'], 'makbuz.pdf', { type: 'application/pdf' })
    resmiIkAPI.dosyaYukle(7, dosya)
    const [url, govde, config] = apiClient.post.mock.calls[0]
    expect(url).toBe('/resmi-ik/bildirimler/7/dosya')
    expect(govde).toBeInstanceOf(FormData)
    expect(govde.get('file')).toBe(dosya)
    expect(config.headers['Content-Type']).toBe('multipart/form-data')

    resmiIkAPI.dosyaIndir(7)
    expect(apiClient.get).toHaveBeenCalledWith('/resmi-ik/bildirimler/7/dosya', { responseType: 'blob' })
  })

  it('taslak tamamlama ve e-Bildirge uçlarını çağırır', () => {
    resmiIkAPI.taslaklariTamamla()
    expect(apiClient.post).toHaveBeenCalledWith('/resmi-ik/taslaklari-tamamla')

    resmiIkAPI.ebildirgeMutabakat('2026-03', 'EK')
    expect(apiClient.get).toHaveBeenCalledWith('/resmi-ik/ebildirge/2026-03/mutabakat', {
      params: { altTur: 'EK' }
    })

    resmiIkAPI.ebildirgeOlustur('2026-03', 'ASIL')
    expect(apiClient.post).toHaveBeenCalledWith('/resmi-ik/ebildirge/2026-03/olustur', null, {
      params: { altTur: 'ASIL' }
    })

    resmiIkAPI.ebildirgeDisaAktar('2026-03', 'EK', 'xlsx')
    expect(apiClient.get).toHaveBeenCalledWith('/resmi-ik/ebildirge/2026-03/disa-aktar', {
      params: { altTur: 'EK', format: 'xlsx' },
      responseType: 'blob'
    })
  })
})
