import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { IDBFactory } from 'fake-indexeddb'
import {
  usePosKatalogCache,
  MAKS_ONBELLEK,
  katalogBaglamAnahtari
} from '../usePosKatalogCache.js'

const urun = (id) => ({ id, ad: `Urun ${id}` })
const idbKur = () => {
  vi.stubGlobal('indexedDB', new IDBFactory())
}

describe('usePosKatalogCache', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.unstubAllGlobals()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('kaydedilen urunler geri yuklenir', async () => {
    const c = usePosKatalogCache()
    await c.kaydet([urun(1), urun(2)])
    expect((await c.yukle()).map((u) => u.id)).toEqual([1, 2])
  })

  it('onbellek yoksa bos dizi doner', async () => {
    const c = usePosKatalogCache()
    expect(await c.yukle()).toEqual([])
  })

  it('kayit sayisi maksKayit ile sinirlanir', async () => {
    const c = usePosKatalogCache({ maksKayit: 3 })
    await c.kaydet([urun(1), urun(2), urun(3), urun(4), urun(5)])
    expect(await c.yukle()).toHaveLength(3)
  })

  it('varsayilan ust sinir MAKS_ONBELLEK', async () => {
    const c = usePosKatalogCache()
    await c.kaydet(Array.from({ length: MAKS_ONBELLEK + 50 }, (_, i) => urun(i)))
    expect(await c.yukle()).toHaveLength(MAKS_ONBELLEK)
  })

  it('temizle onbellegi siler', async () => {
    const c = usePosKatalogCache()
    await c.kaydet([urun(1)])
    await c.temizle()
    expect(await c.yukle()).toEqual([])
  })

  it('bozuk kayit guvenli sekilde bos doner', async () => {
    localStorage.setItem('raspel_pos_katalog_onbellek', 'gecersiz-json')
    const c = usePosKatalogCache()
    expect(await c.yukle()).toEqual([])
  })

  it('dizi olmayan icerik bos doner', async () => {
    localStorage.setItem('raspel_pos_katalog_onbellek', JSON.stringify({ urunler: 'x' }))
    const c = usePosKatalogCache()
    expect(await c.yukle()).toEqual([])
  })

  it('sirket + sube + fiyat listesi baglam anahtari uretir', () => {
    expect(katalogBaglamAnahtari()).toBe('varsayilan')
    expect(katalogBaglamAnahtari({ sirketId: 1, subeId: 10 })).toBe(
      'sirket:1|sube:10|fiyat:varsayilan'
    )
    expect(
      katalogBaglamAnahtari({ sirketId: 1, subeId: 10, fiyatListesi: 'toptan' })
    ).toBe('sirket:1|sube:10|fiyat:toptan')
  })

  describe('IndexedDB kalicilik, baglam ve migration', () => {
    it('IndexedDB kaydi yeni ornekte de yuklenir', async () => {
      idbKur()
      const c = usePosKatalogCache({ anahtar: { sirketId: 1, subeId: 10 } })
      await c.kaydet([urun(1), urun(2)])

      const c2 = usePosKatalogCache({ anahtar: { sirketId: 1, subeId: 10 } })
      expect((await c2.yukle()).map((u) => u.id)).toEqual([1, 2])
    })

    it('farkli baglamlar birbirinin onbellegini ezmez', async () => {
      idbKur()
      const a = usePosKatalogCache({ anahtar: { sirketId: 1, subeId: 10 } })
      const b = usePosKatalogCache({ anahtar: { sirketId: 1, subeId: 11 } })
      await a.kaydet([urun(1)])
      await b.kaydet([urun(2)])
      expect((await a.yukle()).map((u) => u.id)).toEqual([1])
      expect((await b.yukle()).map((u) => u.id)).toEqual([2])

      await a.temizle()
      expect(await a.yukle()).toEqual([])
      expect((await b.yukle()).map((u) => u.id)).toEqual([2])
    })

    it('eski localStorage onbellegi IndexedDB varsayilan baglamina tasinir', async () => {
      idbKur()
      localStorage.setItem(
        'raspel_pos_katalog_onbellek',
        JSON.stringify({ tarih: 100, urunler: [urun(7), urun(8)] })
      )
      const c = usePosKatalogCache()
      expect((await c.yukle()).map((u) => u.id)).toEqual([7, 8])
      expect(localStorage.getItem('raspel_pos_katalog_onbellek')).toBeNull()

      const c2 = usePosKatalogCache()
      expect((await c2.yukle()).map((u) => u.id)).toEqual([7, 8])
    })

    it('IndexedDB acilamazsa localStorage yedegine yazar', async () => {
      vi.stubGlobal('indexedDB', {
        open() {
          throw new Error('IDB kapali')
        }
      })
      const c = usePosKatalogCache({ anahtar: { sirketId: 1, subeId: 10 } })
      await c.kaydet([urun(5)])
      expect((await c.yukle()).map((u) => u.id)).toEqual([5])
      expect(
        localStorage.getItem('raspel_pos_katalog_onbellek:sirket:1|sube:10|fiyat:varsayilan')
      ).toBeTruthy()
    })
  })
})
