import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { useSahaKonum, mesafeMetre } from '../useSahaKonum.js'

const orijinalGeo = Object.getOwnPropertyDescriptor(navigator, 'geolocation')

function geoKur(overrides = {}) {
  const geo = {
    watchPosition: vi.fn(() => 11),
    clearWatch: vi.fn(),
    getCurrentPosition: vi.fn(),
    ...overrides
  }
  Object.defineProperty(navigator, 'geolocation', { configurable: true, value: geo })
  return geo
}

function konum(overrides = {}) {
  return {
    coords: {
      latitude: 41.0082,
      longitude: 28.9784,
      accuracy: 12.5,
      speed: 1.2,
      heading: 180,
      ...overrides
    }
  }
}

beforeEach(() => {
  Object.defineProperty(navigator, 'onLine', { configurable: true, value: true })
})

afterEach(() => {
  if (orijinalGeo) Object.defineProperty(navigator, 'geolocation', orijinalGeo)
  else delete navigator.geolocation
  vi.restoreAllMocks()
})

describe('useSahaKonum', () => {
  it('mesafeMetre iki koordinat arasındaki mesafeyi yaklaşık hesaplar', () => {
    expect(mesafeMetre({ enlem: 41, boylam: 29 }, { enlem: 41, boylam: 29 })).toBe(0)
    const yakin = mesafeMetre({ enlem: 41.0, boylam: 29.0 }, { enlem: 41.0003, boylam: 29.0 })
    expect(yakin).toBeGreaterThan(30)
    expect(yakin).toBeLessThan(40)
    const uzak = mesafeMetre({ enlem: 41.0, boylam: 29.0 }, { enlem: 41.001, boylam: 29.0 })
    expect(uzak).toBeGreaterThan(100)
  })

  it('watchPosition ile periyodik gönderim yapar; 30 sn veya 40 m eşiğiyle throttle uygular', () => {
    let simdi = 1_000_000
    const gonderici = vi.fn(() => Promise.resolve())
    const uyariGoster = vi.fn()
    const geo = geoKur()
    const takip = useSahaKonum({
      gonderici,
      uyariGoster,
      aktifTeslimatId: () => 6,
      simdi: () => simdi
    })

    expect(takip.izlemeyiBaslat()).toBe(true)
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)
    expect(takip.izleniyor.value).toBe(true)
    const basarili = geo.watchPosition.mock.calls[0][0]
    expect(geo.watchPosition.mock.calls[0][2]).toEqual(
      expect.objectContaining({ enableHighAccuracy: true })
    )

    basarili(konum())
    expect(gonderici).toHaveBeenCalledTimes(1)
    expect(gonderici).toHaveBeenLastCalledWith({
      enlem: 41.0082,
      boylam: 28.9784,
      dogruluk: 12.5,
      hiz: 1.2,
      yon: 180,
      kaynak: 'PERIYODIK',
      teslimatId: 6
    })

    // 10 sn sonra, 5 m hareket: eşik aşılmadı.
    simdi += 10_000
    basarili(konum({ latitude: 41.00824 }))
    expect(gonderici).toHaveBeenCalledTimes(1)

    // 40 m'yi aşan hareket: zaman dolmasa da gönderilir.
    simdi += 1_000
    basarili(konum({ latitude: 41.0087 }))
    expect(gonderici).toHaveBeenCalledTimes(2)

    // Hareketsiz ama 30 sn doldu: tekrar gönderilir.
    simdi += 30_000
    basarili(konum({ latitude: 41.0087 }))
    expect(gonderici).toHaveBeenCalledTimes(3)
  })

  it('izin reddedilirse uyarıyı bir kez verir, izlemeyi bırakır ve akışı bloklamaz', () => {
    let hataCb = null
    const geo = geoKur({
      watchPosition: vi.fn((ok, hata) => {
        hataCb = hata
        return 21
      })
    })
    const uyariGoster = vi.fn()
    const takip = useSahaKonum({ gonderici: vi.fn(), uyariGoster })

    takip.izlemeyiBaslat()
    expect(takip.izleniyor.value).toBe(true)
    hataCb({ code: 1, message: 'denied' })

    expect(geo.clearWatch).toHaveBeenCalledWith(21)
    expect(takip.izleniyor.value).toBe(false)
    expect(uyariGoster).toHaveBeenCalledTimes(1)
    expect(uyariGoster).toHaveBeenCalledWith('izinReddedildi')

    // İzin reddi sonrası tekrar başlatma isteği sessizce yok sayılır (toast spam yok).
    expect(takip.izlemeyiBaslat()).toBe(false)
    expect(geo.watchPosition).toHaveBeenCalledTimes(1)
    expect(uyariGoster).toHaveBeenCalledTimes(1)
  })

  it('geolocation desteklenmiyorsa bir kez uyarır ve çökmez', () => {
    Object.defineProperty(navigator, 'geolocation', { configurable: true, value: undefined })
    const uyariGoster = vi.fn()
    const takip = useSahaKonum({ gonderici: vi.fn(), uyariGoster })
    expect(takip.izlemeyiBaslat()).toBe(false)
    expect(takip.izlemeyiBaslat()).toBe(false)
    expect(uyariGoster).toHaveBeenCalledTimes(1)
    expect(uyariGoster).toHaveBeenCalledWith('desteklenmiyor')
  })

  it('ağ hatası sessizce yutulur, izleme devam eder', async () => {
    const gonderici = vi.fn(() => Promise.reject(new Error('offline')))
    const geo = geoKur()
    const takip = useSahaKonum({ gonderici, simdi: () => 1000 })
    takip.izlemeyiBaslat()
    const basarili = geo.watchPosition.mock.calls[0][0]
    expect(() => basarili(konum())).not.toThrow()
    await Promise.resolve()
    await Promise.resolve()
    expect(takip.izleniyor.value).toBe(true)
  })

  it('çevrimdışıyken istek atmaz', async () => {
    Object.defineProperty(navigator, 'onLine', { configurable: true, value: false })
    const gonderici = vi.fn()
    const takip = useSahaKonum({ gonderici })
    const sonuc = await takip.konumGonder({ enlem: 41, boylam: 29 }, 'ZIYARET')
    expect(sonuc).toBe(false)
    expect(gonderici).not.toHaveBeenCalled()
  })

  it('tekSeferlikGonder anlık konumu istenen kaynak ve teslimatId ile gönderir', async () => {
    const gonderici = vi.fn(() => Promise.resolve())
    geoKur({
      getCurrentPosition: vi.fn((ok) => ok(konum({ speed: null, heading: null })))
    })
    const takip = useSahaKonum({ gonderici })
    await takip.tekSeferlikGonder('TESLIMAT', { teslimatId: 5 })
    expect(gonderici).toHaveBeenCalledWith({
      enlem: 41.0082,
      boylam: 28.9784,
      dogruluk: 12.5,
      kaynak: 'TESLIMAT',
      teslimatId: 5
    })
  })

  it('tekSeferlikGonder konum alınamazsa son bilinen konuma düşer', async () => {
    const gonderici = vi.fn(() => Promise.resolve())
    let basarili = null
    const geo = geoKur({
      watchPosition: vi.fn((ok) => {
        basarili = ok
        return 5
      }),
      getCurrentPosition: vi.fn((ok, hata) => hata({ code: 2, message: 'unavailable' }))
    })
    const takip = useSahaKonum({ gonderici, simdi: () => 5000 })
    takip.izlemeyiBaslat()
    basarili(konum())
    await Promise.resolve()
    gonderici.mockClear()

    await takip.tekSeferlikGonder('TESLIMAT', { teslimatId: 9 })
    expect(gonderici).toHaveBeenCalledWith(
      expect.objectContaining({ enlem: 41.0082, boylam: 28.9784, kaynak: 'TESLIMAT', teslimatId: 9 })
    )
    expect(geo.clearWatch).not.toHaveBeenCalled()
  })

  it('konumGonder (ziyaret) sayısal koordinatları ZIYARET kaynağıyla iletir', () => {
    const gonderici = vi.fn(() => Promise.resolve())
    const takip = useSahaKonum({ gonderici })
    takip.konumGonder(
      { enlem: 41.012345, boylam: 29.012345, dogruluk: 8, hiz: null, yon: undefined },
      'ZIYARET'
    )
    expect(gonderici).toHaveBeenCalledWith({
      enlem: 41.012345,
      boylam: 29.012345,
      dogruluk: 8,
      kaynak: 'ZIYARET'
    })
  })

  it('izlemeyiDurdur clearWatch çağırır ve tekrar başlatılabilir', () => {
    const geo = geoKur()
    const takip = useSahaKonum({ gonderici: vi.fn() })
    takip.izlemeyiBaslat()
    takip.izlemeyiDurdur()
    expect(geo.clearWatch).toHaveBeenCalledWith(11)
    expect(takip.izleniyor.value).toBe(false)
    takip.izlemeyiDurdur()
    expect(geo.clearWatch).toHaveBeenCalledTimes(1)
    takip.izlemeyiBaslat()
    expect(geo.watchPosition).toHaveBeenCalledTimes(2)
  })
})
