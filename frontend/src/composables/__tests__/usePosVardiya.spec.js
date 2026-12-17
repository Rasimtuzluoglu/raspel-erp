import { describe, it, expect, vi, beforeEach } from 'vitest'

vi.mock('../../api/index.js', () => ({
  posVardiyaAPI: {
    ac: vi.fn(),
    listele: vi.fn(),
    aktif: vi.fn(),
    getById: vi.fn(),
    kapat: vi.fn(),
    nakitHareket: vi.fn(),
    xRaporu: vi.fn(),
    zRaporu: vi.fn()
  }
}))

import { posVardiyaAPI } from '../../api/index.js'
import { usePosVardiya } from '../usePosVardiya.js'

beforeEach(() => {
  vi.clearAllMocks()
})

describe('usePosVardiya — durum yukleme', () => {
  it('kasaId yoksa API cagirmadan aktif = null', async () => {
    const v = usePosVardiya()
    expect(await v.aktifYukle(null)).toBeNull()
    expect(posVardiyaAPI.aktif).not.toHaveBeenCalled()
    expect(v.aktif.value).toBeNull()
    expect(await v.gecmisYukle('')).toEqual([])
    expect(posVardiyaAPI.listele).not.toHaveBeenCalled()
  })

  it('aktif ucu dizi de nesne de dondurse tek vardiyaya indirger', async () => {
    const v = usePosVardiya()
    posVardiyaAPI.aktif.mockResolvedValueOnce({ data: [{ id: 1 }, { id: 2 }] })
    expect((await v.aktifYukle(5)).id).toBe(1)
    expect(posVardiyaAPI.aktif).toHaveBeenCalledWith(5)

    posVardiyaAPI.aktif.mockResolvedValueOnce({ data: { id: 3, kasaId: 5 } })
    expect((await v.aktifYukle(5)).id).toBe(3)

    posVardiyaAPI.aktif.mockResolvedValueOnce({ data: '' })
    expect(await v.aktifYukle(5)).toBeNull()
    expect(v.aktif.value).toBeNull()
  })

  it('aktif ucu hata verirse sessizce null doner (satis engellenmez)', async () => {
    const v = usePosVardiya()
    posVardiyaAPI.aktif.mockRejectedValueOnce(new Error('ag'))
    await expect(v.aktifYukle(5)).resolves.toBeNull()
    expect(v.yukleniyor.value).toBe(false)
  })

  it('gecmis Yukle: Page content ve duz dizi desteklenir, ilk N alinir', async () => {
    const v = usePosVardiya()
    posVardiyaAPI.listele.mockResolvedValueOnce({
      data: { content: [{ id: 1 }, { id: 2 }, { id: 3 }] }
    })
    const sonuc = await v.gecmisYukle(5, 2)
    expect(sonuc).toEqual([{ id: 1 }, { id: 2 }])
    expect(v.gecmis.value).toEqual([{ id: 1 }, { id: 2 }])

    posVardiyaAPI.listele.mockRejectedValueOnce(new Error('ag'))
    expect(await v.gecmisYukle(5)).toEqual([])
    expect(v.gecmisYukleniyor.value).toBe(false)
  })
})

describe('usePosVardiya — islemler', () => {
  it('ac basarili olunca aktif vardiyayi gunceller', async () => {
    const v = usePosVardiya()
    posVardiyaAPI.ac.mockResolvedValueOnce({ data: { id: 9, kasaId: 5 } })
    const veri = await v.ac({ kasaId: 5, acilisSayim: 100 })
    expect(veri).toEqual({ id: 9, kasaId: 5 })
    expect(v.aktif.value).toEqual({ id: 9, kasaId: 5 })
    expect(v.islemde.value).toBe(false)
  })

  it('kapat basarili olunca aktif vardiyayi temizler', async () => {
    const v = usePosVardiya()
    v.aktif.value = { id: 9 }
    posVardiyaAPI.kapat.mockResolvedValueOnce({ data: { id: 9, durum: 'KAPALI' } })
    const veri = await v.kapat(9, { kapanisSayim: 100, farkAciklama: 'eksik' })
    expect(posVardiyaAPI.kapat).toHaveBeenCalledWith(9, { kapanisSayim: 100, farkAciklama: 'eksik' })
    expect(veri.durum).toBe('KAPALI')
    expect(v.aktif.value).toBeNull()
  })

  it('kapat hata verirse aktif vardiya korunur', async () => {
    const v = usePosVardiya()
    v.aktif.value = { id: 9 }
    posVardiyaAPI.kapat.mockRejectedValueOnce(new Error('x'))
    await expect(v.kapat(9, {})).rejects.toThrow('x')
    expect(v.aktif.value).toEqual({ id: 9 })
    expect(v.islemde.value).toBe(false)
  })

  it('nakitHareket ve X/Z raporu dogru uclara gider', async () => {
    const v = usePosVardiya()
    posVardiyaAPI.nakitHareket.mockResolvedValueOnce({ data: { id: 1 } })
    expect(await v.nakitHareket(9, { tur: 'GIDER', tutar: 20 })).toEqual({ id: 1 })
    expect(posVardiyaAPI.nakitHareket).toHaveBeenCalledWith(9, { tur: 'GIDER', tutar: 20 })

    posVardiyaAPI.xRaporu.mockResolvedValueOnce({ data: { id: 9, nakitGiris: 10 } })
    posVardiyaAPI.zRaporu.mockResolvedValueOnce({ data: { id: 9, fark: 0 } })
    expect((await v.xRaporu(9)).nakitGiris).toBe(10)
    expect((await v.zRaporu(9)).fark).toBe(0)
  })
})
