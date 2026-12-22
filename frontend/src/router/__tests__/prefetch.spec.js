import { describe, it, expect, vi } from 'vitest'

vi.mock('../../api/index.js', () => ({
  apiClient: { get: vi.fn(), post: vi.fn(), put: vi.fn() },
  sirketAPI: { getById: vi.fn() },
  kullaniciAPI: {
    giris: vi.fn(),
    girisSirket: vi.fn(),
    giris2fa: vi.fn(),
    ben: vi.fn(),
    getAll: vi.fn(),
    getById: vi.fn(),
    cikis: vi.fn(),
    oturumUzat: vi.fn(),
    sirketlerim: vi.fn(),
    sirketDegistir: vi.fn()
  }
}))

import { rotaOnYuklemeKosullari } from '../index.js'

describe('route prefetch kosullari', () => {
  it('oturum yoksa prefetch yapilmaz', () => {
    expect(rotaOnYuklemeKosullari({ girisYapildi: false, gorunurluk: 'visible' })).toBe(false)
  })

  it('gizli sekmede prefetch yapilmaz', () => {
    expect(rotaOnYuklemeKosullari({ girisYapildi: true, gorunurluk: 'hidden' })).toBe(false)
  })

  it('saveData veya yavas baglantida prefetch yapilmaz', () => {
    expect(rotaOnYuklemeKosullari({ girisYapildi: true, baglanti: { saveData: true, effectiveType: '4g' } })).toBe(false)
    expect(rotaOnYuklemeKosullari({ girisYapildi: true, baglanti: { saveData: false, effectiveType: '3g' } })).toBe(false)
    expect(rotaOnYuklemeKosullari({ girisYapildi: true, baglanti: { saveData: false, effectiveType: '2g' } })).toBe(false)
  })

  it('oturum acik, gorunur ve hizli baglantida prefetch uygundur', () => {
    expect(rotaOnYuklemeKosullari({ girisYapildi: true, baglanti: null, gorunurluk: 'visible' })).toBe(true)
    expect(rotaOnYuklemeKosullari({ girisYapildi: true, baglanti: { saveData: false, effectiveType: '4g' }, gorunurluk: 'visible' })).toBe(true)
  })
})
