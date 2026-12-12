import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { useOfflineSatisKuyrugu, KUYRUK_YAZMA_HATASI } from '../useOfflineSatisKuyrugu.js'
import { idempotencyAnahtari } from '../../api/idempotency.js'

describe('useOfflineSatisKuyrugu', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('ekle kuyruga ekler ve bekleyen sayisini gunceller', () => {
    const { bekleyen, ekle, hepsi } = useOfflineSatisKuyrugu()
    ekle({ tur: 'SATIS', genelToplam: 100 })
    expect(hepsi()).toHaveLength(1)
    expect(bekleyen.value).toBe(1)
  })

  it('kaldir kaydi siler', () => {
    const { ekle, kaldir, hepsi, bekleyen } = useOfflineSatisKuyrugu()
    ekle({ a: 1 })
    kaldir(hepsi()[0].id)
    expect(hepsi()).toHaveLength(0)
    expect(bekleyen.value).toBe(0)
  })

  it('senkronizeEt basarili gonderimleri kuyruktan cikarir', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    ekle({ a: 1 })
    ekle({ a: 2 })
    const gonderilen = await senkronizeEt(async () => {})
    expect(gonderilen).toBe(2)
    expect(hepsi()).toHaveLength(0)
  })

  it('senkronizeEt hata olunca durur ve kalanlari korur', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    ekle({ a: 1 })
    ekle({ a: 2 })
    let cagri = 0
    const gonderilen = await senkronizeEt(async () => {
      cagri++
      if (cagri === 2) throw new Error('offline')
    })
    expect(gonderilen).toBe(1)
    expect(hepsi()).toHaveLength(1)
  })

  it('bos kuyrukta senkronizeEt 0 doner', async () => {
    const { senkronizeEt } = useOfflineSatisKuyrugu()
    expect(await senkronizeEt(async () => {})).toBe(0)
  })

  it('meta kaydedilir ve senkron sonrasi teslimat callback\'i cagrilir', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    const meta = { driverId: 5, teslimatAdresi: 'Adres 1', durum: 'BEKLEMEDE' }
    ekle({ a: 1 }, meta)

    const teslimatCagrilari = []
    const gonderilen = await senkronizeEt(
      async () => ({ data: { id: 42 } }),
      async (m, yanit) => { teslimatCagrilari.push({ m, yanit }) }
    )

    expect(gonderilen).toBe(1)
    expect(hepsi()).toHaveLength(0)
    expect(teslimatCagrilari).toHaveLength(1)
    expect(teslimatCagrilari[0].m).toEqual(meta)
    expect(teslimatCagrilari[0].yanit.data.id).toBe(42)
  })

  it('teslimat callback hatasi satisi kuyrukta birakmaz', async () => {
    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    ekle({ a: 1 }, { driverId: 5 })

    const gonderilen = await senkronizeEt(
      async () => ({ data: { id: 42 } }),
      async () => { throw new Error('teslimat hatasi') }
    )

    expect(gonderilen).toBe(1)
    expect(hepsi()).toHaveLength(0)
  })

  it('meta yoksa teslimat callback\'i cagrilmaz', async () => {
    const { ekle, senkronizeEt } = useOfflineSatisKuyrugu()
    ekle({ a: 1 })
    let cagri = 0
    await senkronizeEt(async () => ({ data: { id: 1 } }), async () => { cagri++ })
    expect(cagri).toBe(0)
  })

  it('disaridan verilen idempotency anahtari kayda aynen yazilir', () => {
    const { ekle, hepsi } = useOfflineSatisKuyrugu()
    const anahtar = idempotencyAnahtari()
    ekle({ a: 1 }, null, anahtar)
    expect(hepsi()[0].anahtar).toBe(anahtar)
    // Kayit kimligi anahtardan bagimsiz uretilir (kaldir(id) anahtarla eslesmesin).
    expect(hepsi()[0].id).not.toBe(anahtar)
  })

  it('anahtar verilmezse uretilir (geri uyumluluk)', () => {
    const { ekle, hepsi } = useOfflineSatisKuyrugu()
    ekle({ a: 1 })
    expect(hepsi()[0].anahtar).toBeTruthy()
  })

  it('ayni anahtarla iki gonderim sunucuda tek kayit birakir (Y5)', async () => {
    // Sunucunun idempotency davranisi: ayni anahtar ikinci kez gelirse yeni kayit
    // ACMAZ, ilk kaydin yanitini doner.
    const sunucu = new Map()
    const gonder = async (satis, anahtar) => {
      if (sunucu.has(anahtar)) return sunucu.get(anahtar)
      const yanit = { data: { id: sunucu.size + 1 } }
      sunucu.set(anahtar, yanit)
      return yanit
    }

    const { ekle, senkronizeEt, hepsi } = useOfflineSatisKuyrugu()
    const anahtar = idempotencyAnahtari()
    ekle({ a: 1 }, null, anahtar)

    // 1) Ilk POST yaniti kayboldu (timeout) -> kuyruk ayni anahtarla gonderir.
    await senkronizeEt(gonder)
    // 2) Ayni satis bir daha (elle senkron / yeniden deneme) gonderilse bile.
    await gonder({ a: 1 }, anahtar)

    expect(sunucu.size).toBe(1)
    expect(hepsi()).toHaveLength(0)
  })

  it('timeout sonrasi kuyruk ILK anahtari korur (Y5)', async () => {
    const { ekle, hepsi, senkronizeEt } = useOfflineSatisKuyrugu()
    const anahtar = idempotencyAnahtari()
    ekle({ a: 1 }, null, anahtar)
    // Ilk gonderim ag hatasiyla duser: kayit kuyrukta, ANAHTARI degismeden kalir.
    await senkronizeEt(async () => {
      throw new Error('network')
    })
    expect(hepsi()).toHaveLength(1)
    expect(hepsi()[0].anahtar).toBe(anahtar)

    const gonderilenAnahtarlar = []
    await senkronizeEt(async (s, a) => {
      gonderilenAnahtarlar.push(a)
      return { data: { id: 7 } }
    })
    expect(gonderilenAnahtarlar).toEqual([anahtar])
  })

  it('depolama yazilamazsa ekle FIRLATIR ve kuyruk degismez (Y6)', () => {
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
      ekle({ a: 1 }, null, 'sabit-anahtar')
    } catch (e) {
      hata = e
    }
    expect(hata).toBeTruthy()
    expect(hata.kod).toBe(KUYRUK_YAZMA_HATASI)
    expect(hata.neden.message).toBe('QuotaExceededError')
    expect(hepsi()).toHaveLength(0)
    vi.unstubAllGlobals()
  })
})
