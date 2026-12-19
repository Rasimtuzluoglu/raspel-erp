import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { IDBFactory } from 'fake-indexeddb'
import { useOfflineSatisKuyrugu, KUYRUK_YAZMA_HATASI, KUYRUK_KEY } from '../useOfflineSatisKuyrugu.js'
import { idempotencyAnahtari } from '../../api/idempotency.js'

const idbKur = () => {
  vi.stubGlobal('indexedDB', new IDBFactory())
}

describe('useOfflineSatisKuyrugu', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.unstubAllGlobals()
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
  })

  it('ekle kuyruga ekler ve bekleyen sayisini gunceller', async () => {
    const { bekleyen, ekle, hepsi } = useOfflineSatisKuyrugu()
    const kayit = await ekle({ tur: 'SATIS', genelToplam: 100 })
    expect(kayit.anahtar).toBeTruthy()
    expect(await hepsi()).toHaveLength(1)
    expect(bekleyen.value).toBe(1)
  })

  it('kaldir kaydi siler', async () => {
    const { ekle, kaldir, hepsi, bekleyen } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    const liste = await hepsi()
    await kaldir(liste[0].id)
    expect(await hepsi()).toHaveLength(0)
    expect(bekleyen.value).toBe(0)
  })

  it('senkronizeEt basarili gonderimleri kuyruktan cikarir', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    await ekle({ a: 2 })
    const gonderilen = await senkronizeEt(async () => {})
    expect(gonderilen).toBe(2)
    expect(await hepsi()).toHaveLength(0)
  })

  it('senkronizeEt hata olunca durur ve kalanlari korur', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    await ekle({ a: 2 })
    let cagri = 0
    const gonderilen = await senkronizeEt(async () => {
      cagri++
      if (cagri === 2) throw new Error('offline')
    })
    expect(gonderilen).toBe(1)
    expect(await hepsi()).toHaveLength(1)
  })

  it('bos kuyrukta senkronizeEt 0 doner', async () => {
    const { senkronizeEt } = useOfflineSatisKuyrugu()
    expect(await senkronizeEt(async () => {})).toBe(0)
  })

  it("meta kaydedilir ve senkron sonrasi teslimat callback'i cagrilir", async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    const meta = { driverId: 5, teslimatAdresi: 'Adres 1', durum: 'BEKLEMEDE' }
    await ekle({ a: 1 }, meta)

    const teslimatCagrilari = []
    const gonderilen = await senkronizeEt(
      async () => ({ data: { id: 42 } }),
      async (m, yanit) => { teslimatCagrilari.push({ m, yanit }) }
    )

    expect(gonderilen).toBe(1)
    expect(await hepsi()).toHaveLength(0)
    expect(teslimatCagrilari).toHaveLength(1)
    expect(teslimatCagrilari[0].m).toEqual(meta)
    expect(teslimatCagrilari[0].yanit.data.id).toBe(42)
  })

  it('teslimat callback hatasi satisi kuyrukta birakmaz', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 }, { driverId: 5 })

    const gonderilen = await senkronizeEt(
      async () => ({ data: { id: 42 } }),
      async () => { throw new Error('teslimat hatasi') }
    )

    expect(gonderilen).toBe(1)
    expect(await hepsi()).toHaveLength(0)
  })

  it("meta yoksa teslimat callback'i cagrilmaz", async () => {
    const { ekle, senkronizeEt } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    let cagri = 0
    await senkronizeEt(async () => ({ data: { id: 1 } }), async () => { cagri++ })
    expect(cagri).toBe(0)
  })

  it('disaridan verilen idempotency anahtari kayda aynen yazilir', async () => {
    const { ekle, hepsi } = useOfflineSatisKuyrugu()
    const anahtar = idempotencyAnahtari()
    await ekle({ a: 1 }, null, anahtar)
    const liste = await hepsi()
    expect(liste[0].anahtar).toBe(anahtar)
    // Kayit kimligi anahtardan bagimsiz uretilir (kaldir(id) anahtarla eslesmesin).
    expect(liste[0].id).not.toBe(anahtar)
  })

  it('anahtar verilmezse uretilir (geri uyumluluk)', async () => {
    const { ekle, hepsi } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    expect((await hepsi())[0].anahtar).toBeTruthy()
  })

  it('ayni anahtarla iki gonderim sunucuda tek kayit birakir (Y5)', async () => {
    const sunucu = new Map()
    const gonder = async (satis, anahtar) => {
      if (sunucu.has(anahtar)) return sunucu.get(anahtar)
      const yanit = { data: { id: sunucu.size + 1 } }
      sunucu.set(anahtar, yanit)
      return yanit
    }

    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    const anahtar = idempotencyAnahtari()
    await ekle({ a: 1 }, null, anahtar)

    await senkronizeEt(gonder)
    await gonder({ a: 1 }, anahtar)

    expect(sunucu.size).toBe(1)
    expect(await hepsi()).toHaveLength(0)
  })

  it('timeout sonrasi kuyruk ILK anahtari korur (Y5)', async () => {
    const { ekle, hepsi, senkronizeEt } = useOfflineSatisKuyrugu()
    const anahtar = idempotencyAnahtari()
    await ekle({ a: 1 }, null, anahtar)
    await senkronizeEt(async () => {
      throw new Error('network')
    })
    let liste = await hepsi()
    expect(liste).toHaveLength(1)
    expect(liste[0].anahtar).toBe(anahtar)

    const gonderilenAnahtarlar = []
    await senkronizeEt(async (s, a) => {
      gonderilenAnahtarlar.push(a)
      return { data: { id: 7 } }
    })
    expect(gonderilenAnahtarlar).toEqual([anahtar])
  })

  it('depolama yazilamazsa ekle FIRLATIR ve kuyruk degismez (Y6)', async () => {
    vi.stubGlobal('localStorage', {
      getItem: () => null,
      setItem: () => {
        throw new Error('QuotaExceededError')
      },
      removeItem: () => {}
    })
    const { ekle, hepsi } = useOfflineSatisKuyrugu()
    let hata = null
    try {
      await ekle({ a: 1 }, null, 'sabit-anahtar')
    } catch (e) {
      hata = e
    }
    expect(hata).toBeTruthy()
    expect(hata.kod).toBe(KUYRUK_YAZMA_HATASI)
    expect(hata.neden.message).toBe('QuotaExceededError')
    expect(await hepsi()).toHaveLength(0)
  })

  it('IndexedDB yoksa localStorage yedegine yazar', async () => {
    const { ekle } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    const ham = JSON.parse(localStorage.getItem(KUYRUK_KEY))
    expect(ham).toHaveLength(1)
  })

  it('IndexedDB acilamazsa localStorage yedegine duser', async () => {
    vi.stubGlobal('indexedDB', {
      open() {
        throw new Error('IDB kapali')
      }
    })
    const { ekle, hepsi } = useOfflineSatisKuyrugu()
    await ekle({ a: 1 })
    expect(await hepsi()).toHaveLength(1)
    expect(JSON.parse(localStorage.getItem(KUYRUK_KEY))).toHaveLength(1)
  })

  describe('IndexedDB kalicilik, migration ve baglam izolasyonu', () => {
    it('IndexedDB kaydi yeni composable orneginde de kalir', async () => {
      idbKur()
      const baglam = () => ({ sirketId: 1, subeId: 10, kullaniciId: 3 })
      const a = useOfflineSatisKuyrugu({ baglam })
      const kayit = await a.ekle({ a: 1 })
      expect(kayit.sirketId).toBe(1)
      expect(kayit.subeId).toBe(10)
      expect(kayit.kullaniciId).toBe(3)

      const b = useOfflineSatisKuyrugu({ baglam })
      const liste = await b.hepsi()
      expect(liste).toHaveLength(1)
      expect(liste[0].id).toBe(kayit.id)
    })

    it("eski localStorage kuyrugu IndexedDB'ye tasinir ve eski anahtar silinir", async () => {
      idbKur()
      localStorage.setItem(
        KUYRUK_KEY,
        JSON.stringify([
          { id: 'eski-1', anahtar: 'ana-1', satis: { a: 1 }, meta: null, olusturma: 123 }
        ])
      )
      const k = useOfflineSatisKuyrugu({
        baglam: () => ({ sirketId: 5, subeId: 2, kullaniciId: 9 })
      })
      const liste = await k.hepsi()
      expect(liste).toHaveLength(1)
      expect(liste[0].id).toBe('eski-1')
      expect(liste[0].anahtar).toBe('ana-1')
      expect(liste[0].sirketId).toBe(5)
      expect(liste[0].subeId).toBe(2)
      expect(liste[0].kullaniciId).toBe(9)
      expect(localStorage.getItem(KUYRUK_KEY)).toBeNull()

      const k2 = useOfflineSatisKuyrugu({
        baglam: () => ({ sirketId: 5, subeId: 2, kullaniciId: 9 })
      })
      expect(await k2.hepsi()).toHaveLength(1)
    })

    it('farkli sirket/sube kayitlari senkronlanmaz, yalniz uyan baglam gonderilir', async () => {
      idbKur()
      const a = useOfflineSatisKuyrugu({ baglam: () => ({ sirketId: 1, subeId: 10 }) })
      const b = useOfflineSatisKuyrugu({ baglam: () => ({ sirketId: 2, subeId: 20 }) })
      const c = useOfflineSatisKuyrugu({ baglam: () => ({ sirketId: 1, subeId: 11 }) })
      await a.ekle({ s: 'a' })
      await b.ekle({ s: 'b' })
      await c.ekle({ s: 'c' })

      const bGonderilen = []
      expect(await b.senkronizeEt(async (s) => { bGonderilen.push(s); return { data: { id: 1 } } })).toBe(1)
      expect(bGonderilen).toEqual([{ s: 'b' }])

      const cGonderilen = []
      expect(await c.senkronizeEt(async (s) => { cGonderilen.push(s); return { data: { id: 2 } } })).toBe(1)
      expect(cGonderilen).toEqual([{ s: 'c' }])

      expect(await a.hepsi()).toHaveLength(1)
      expect((await b.hepsi()).some((k) => k.sirketId === 2 && k.subeId === 20)).toBe(false)
      expect((await c.hepsi()).some((k) => k.sirketId === 1 && k.subeId === 11)).toBe(false)
    })

    it('tum subeler modunda sube etiketli kuyruk kaydi gonderilmez', async () => {
      idbKur()
      const a = useOfflineSatisKuyrugu({ baglam: () => ({ sirketId: 1, subeId: 10 }) })
      await a.ekle({ s: 'a' })
      const tumu = useOfflineSatisKuyrugu({ baglam: () => ({ sirketId: 1, subeId: null }) })
      let cagri = 0
      expect(await tumu.senkronizeEt(async () => { cagri++; return { data: { id: 1 } } })).toBe(0)
      expect(cagri).toBe(0)
      expect((await tumu.hepsi()).filter((k) => k.subeId === 10)).toHaveLength(1)
    })

    it('baska sekmenin kilitledigi senkronizasyon ikinci kez gonderim yapmaz', async () => {
      idbKur()
      const k = useOfflineSatisKuyrugu({ baglam: () => ({ sirketId: 1, subeId: 10 }) })
      await k.ekle({ a: 1 })
      localStorage.setItem('raspel_pos_senkron_kilit', `${Date.now()}:baska-sekme`)
      let cagri = 0
      expect(await k.senkronizeEt(async () => { cagri++; return { data: { id: 1 } } })).toBe(0)
      expect(cagri).toBe(0)
      expect(await k.hepsi()).toHaveLength(1)
    })
  })
})
