import { describe, it, expect } from 'vitest'
import { usePosFavoriler } from '../usePosFavoriler.js'
import { bellekDeposu } from '../posDeposu.js'

const urun = (id, ad = `Urun ${id}`) => ({ id, ad, fiyat: 10, kdvOrani: 20, stokKodu: `K${id}` })

describe('usePosFavoriler', () => {
  it('favori ekler, favoriMi dogru doner ve cikarir', () => {
    const f = usePosFavoriler()
    expect(f.favoriMi(1)).toBe(false)
    const kayit = f.ekle(urun(1))
    expect(kayit.id).toBe(1)
    expect(f.favoriMi(1)).toBe(true)
    expect(f.favoriler.value).toHaveLength(1)
    f.cikar(1)
    expect(f.favoriMi(1)).toBe(false)
  })

  it('ayni urun ikinci kez eklenmez', () => {
    const f = usePosFavoriler()
    f.ekle(urun(1))
    f.ekle(urun(1))
    expect(f.favoriler.value).toHaveLength(1)
  })

  it('degistir favori durumunu ters cevirir', () => {
    const f = usePosFavoriler()
    expect(f.degistir(urun(2))).toBe(true)
    expect(f.favoriMi(2)).toBe(true)
    expect(f.degistir(urun(2))).toBe(false)
    expect(f.favoriMi(2)).toBe(false)
  })

  it('maks sinirini asmaz', () => {
    const f = usePosFavoriler({ maks: 2 })
    f.ekle(urun(1))
    f.ekle(urun(2))
    expect(f.ekle(urun(3))).toBeNull()
    expect(f.favoriler.value).toHaveLength(2)
  })

  it('depo ile kalicidir (yeni instance listeyi yukler)', async () => {
    const depo = bellekDeposu()
    const f1 = usePosFavoriler({ depo })
    f1.ekle(urun(1))
    f1.ekle(urun(2))
    await f1.kaydetmeleriBekle()
    const f2 = usePosFavoriler({ depo })
    await f2.yukle()
    expect(f2.favoriler.value.map((x) => x.id)).toEqual([1, 2])
    f2.cikar(1)
    await f2.kaydetmeleriBekle()
    const f3 = usePosFavoriler({ depo })
    await f3.yukle()
    expect(f3.favoriler.value.map((x) => x.id)).toEqual([2])
  })

  it('temizle listeyi ve depoyu bosaltir', async () => {
    const depo = bellekDeposu()
    const f = usePosFavoriler({ depo })
    f.ekle(urun(1))
    f.temizle()
    await f.kaydetmeleriBekle()
    expect(f.favoriler.value).toHaveLength(0)
    const f2 = usePosFavoriler({ depo })
    await f2.yukle()
    expect(f2.favoriler.value).toHaveLength(0)
  })
})
