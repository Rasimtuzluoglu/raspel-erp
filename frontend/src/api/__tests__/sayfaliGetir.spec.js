import { describe, it, expect, vi, beforeEach } from 'vitest'
import { sayfaliGetir, SAYFA_TAVANI } from '../utils/sayfaliGetir.js'

// Backend tavani: spring.data.web.pageable.max-page-size=200. `size=500` isteyen
// cagrilar sunucuda sessizce kirpiliyor ve KPI/toplam hesaplari eksik kaliyordu.
const sayfaUret = (tumKayitlar) =>
  vi.fn(({ page = 0, size = SAYFA_TAVANI } = {}) => {
    const boyut = Math.min(size, SAYFA_TAVANI)
    const bas = page * boyut
    return Promise.resolve({
      data: {
        content: tumKayitlar.slice(bas, bas + boyut),
        totalElements: tumKayitlar.length,
        size: boyut
      }
    })
  })

describe('sayfaliGetir', () => {
  beforeEach(() => {
    vi.spyOn(console, 'warn').mockImplementation(() => {})
  })

  it('tek sayfada biten listede tek istek atar', async () => {
    const istek = sayfaUret([{ id: 1 }, { id: 2 }])
    const kayitlar = await sayfaliGetir(istek)

    expect(kayitlar).toHaveLength(2)
    expect(istek).toHaveBeenCalledTimes(1)
    expect(istek).toHaveBeenCalledWith({ page: 0, size: SAYFA_TAVANI })
  })

  it('200+ kayitta totalElements tamamlanana kadar sayfalari sirayla ceker', async () => {
    const tum = Array.from({ length: 450 }, (_, i) => ({ id: i + 1 }))
    const istek = sayfaUret(tum)

    const kayitlar = await sayfaliGetir(istek)

    expect(kayitlar).toHaveLength(450)
    expect(istek).toHaveBeenCalledTimes(3)
    expect(istek.mock.calls.map(([p]) => p.page)).toEqual([0, 1, 2])
    // Sira korunur, kayit atlanmaz.
    expect(kayitlar[0].id).toBe(1)
    expect(kayitlar[449].id).toBe(450)
  })

  it('istenen sayfa boyutunu tavana kirpar (500 -> 200)', async () => {
    const tum = Array.from({ length: 300 }, (_, i) => ({ id: i + 1 }))
    const istek = sayfaUret(tum)

    const kayitlar = await sayfaliGetir(istek, { boyut: 500 })

    expect(kayitlar).toHaveLength(300)
    expect(istek.mock.calls.every(([p]) => p.size === SAYFA_TAVANI)).toBe(true)
    expect(istek).toHaveBeenCalledTimes(2)
  })

  it('filtre parametrelerini her istege ekler', async () => {
    const istek = sayfaUret(Array.from({ length: 250 }, (_, i) => ({ id: i + 1 })))
    await sayfaliGetir(istek, { parametreler: { durum: 'PORTFOY', sort: 'vadeTarihi,asc' } })

    expect(istek.mock.calls[0][0]).toMatchObject({ durum: 'PORTFOY', sort: 'vadeTarihi,asc', page: 0 })
    expect(istek.mock.calls[1][0]).toMatchObject({ durum: 'PORTFOY', sort: 'vadeTarihi,asc', page: 1 })
  })

  it('maksSayfa asilirsa eksik veriyi loglar (sessiz kalmaz)', async () => {
    const istek = sayfaUret(Array.from({ length: 5000 }, (_, i) => ({ id: i + 1 })))
    const kayitlar = await sayfaliGetir(istek, { maksSayfa: 2, uyari: 'test listesi' })

    expect(kayitlar).toHaveLength(400)
    expect(console.warn).toHaveBeenCalledTimes(1)
    expect(console.warn.mock.calls[0][0]).toContain('400/5000')
  })

  it('Page yerine dogrudan dizi donen ucta tek istekle doner', async () => {
    const istek = vi.fn(() => Promise.resolve({ data: [{ id: 1 }] }))
    expect(await sayfaliGetir(istek)).toEqual([{ id: 1 }])
    expect(istek).toHaveBeenCalledTimes(1)
  })

  it('bos sayfa gelirse donguyu erken bitirir', async () => {
    const istek = vi
      .fn()
      .mockResolvedValueOnce({ data: { content: [{ id: 1 }], totalElements: 900, size: SAYFA_TAVANI } })
      .mockResolvedValue({ data: { content: [], totalElements: 900, size: SAYFA_TAVANI } })

    const kayitlar = await sayfaliGetir(istek)

    expect(kayitlar).toHaveLength(1)
    expect(istek).toHaveBeenCalledTimes(2)
  })
})
