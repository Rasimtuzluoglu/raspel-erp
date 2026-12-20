import { describe, it, expect, beforeEach, vi } from 'vitest'
import { ref } from 'vue'
import { usePosOdeme } from '../usePosOdeme.js'

vi.mock('../../api/index.js', () => ({
  kasaAPI: { getAllKasalar: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  posAPI: { aktif: vi.fn() }
}))

const kur = (toplamDeger = 200) => {
  const toplam = ref(toplamDeger)
  const o = usePosOdeme({ t: (k) => `[${k}]`, toplam })
  return { ...o, toplam }
}

beforeEach(() => {
  vi.clearAllMocks()
})

describe('usePosOdeme - karma / parcali odeme (v1.49)', () => {
  it('tender yokken eski tek-yontem ozeti aynen calisir', () => {
    const o = kur(200)
    expect(o.tenderKullaniliyor.value).toBe(false)
    expect(o.etkinOdenenTutar.value).toBe(o.odenenTutar.value)
    expect(o.etkinOdemeYontemi.value).toBe('NAKIT')
  })

  it('karmaBaslat mevcut yontem ve tutarla ilk tenderi ekler', () => {
    const o = kur(200)
    o.odemeYontemi.value = 'NAKIT'
    const satir = o.karmaBaslat()
    expect(satir.odemeYontemi).toBe('NAKIT')
    expect(satir.tutar).toBe(200)
    expect(o.tenderKullaniliyor.value).toBe(true)
    expect(o.tenderOzet.value.gecerli).toBe(true)
    expect(o.etkinOdemeYontemi.value).toBe('NAKIT')
  })

  it('nakit + veresiye: KARMA, KISMI_ODENDI ve kalan veresiye tutari', () => {
    const musteriVar = ref(true)
    const toplam = ref(200)
    const o2 = usePosOdeme({ t: (k) => k, toplam, tercihler: { musteriVar } })
    o2.tenderEkle('NAKIT', 80)
    o2.tenderEkle('VERESIYE', 120)
    expect(o2.tenderKullaniliyor.value).toBe(true)
    expect(o2.odemeDurumEnum.value).toBe('KISMI_ODENDI')
    expect(o2.odemeDurumSeverity.value).toBe('warning')
    expect(o2.etkinOdemeYontemi.value).toBe('KARMA')
    expect(o2.etkinOdenenTutar.value).toBe(80)
    expect(o2.etkinKalanTutar.value).toBe(120)
    expect(o2.tenderOdemeSatirlari.value).toEqual([
      { odemeYontemi: 'NAKIT', tutar: 80 },
      { odemeYontemi: 'VERESIYE', tutar: 120 }
    ])
  })

  it('yalniz veresiye: ODENMEDI', () => {
    const toplam = ref(100)
    const o = usePosOdeme({
      t: (k) => k,
      toplam,
      tercihler: { musteriVar: ref(true) }
    })
    o.tenderEkle('VERESIYE', 100)
    expect(o.odemeDurumEnum.value).toBe('ODENMEDI')
    expect(o.odemeDurumSeverity.value).toBe('warning')
    expect(o.etkinOdenenTutar.value).toBe(0)
  })

  it('nakit tenderda para ustu nakit tender toplamina gore hesaplanir', () => {
    const o = kur(200)
    o.tenderEkle('NAKIT', 80)
    o.tenderEkle('KART', 120)
    o.alinanNakit.value = 100
    expect(o.paraUstu.value).toBe(20)
    expect(o.nakitHedef.value).toBe(80)
    expect(o.nakitTender.value).toBe(80)
  })

  it('odemeSifirla tender listesini temizler', () => {
    const o = kur(200)
    o.tenderEkle('NAKIT', 200)
    expect(o.tenderKullaniliyor.value).toBe(true)
    o.odemeSifirla()
    expect(o.tenderKullaniliyor.value).toBe(false)
  })
})
