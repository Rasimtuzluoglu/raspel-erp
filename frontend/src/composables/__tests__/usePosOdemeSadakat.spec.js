import { describe, it, expect, beforeEach, vi } from 'vitest'
import { ref, nextTick } from 'vue'
import { usePosOdeme } from '../usePosOdeme.js'

vi.mock('../../api/index.js', () => ({
  kasaAPI: { getAllKasalar: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  posAPI: { aktif: vi.fn() }
}))

const kur = ({ toplam = 1000, musteriVar = ref(true), sadakatPuan = ref(200), onizleme = null } = {}) => {
  const toplamRef = ref(toplam)
  const o = usePosOdeme({
    t: (k) => `[${k}]`,
    toplam: toplamRef,
    tercihler: { musteriVar, sadakatPuan },
    onizleme
  })
  return { ...o, toplam: toplamRef, musteriVar, sadakatPuan }
}

beforeEach(() => {
  vi.clearAllMocks()
})

describe('usePosOdeme — veresiye', () => {
  it('veresiye yalniz musteri seciliyken yontem listesine eklenir', () => {
    const musteriVar = ref(false)
    const o = kur({ musteriVar })
    expect(o.odemeYontemleri.value.map((y) => y.value)).toEqual(['NAKIT', 'KART', 'HAVALE', 'TAKSIT'])

    musteriVar.value = true
    expect(o.odemeYontemleri.value.map((y) => y.value)).toContain('VERESIYE')
  })

  it('veresiye secilince odenen 0, durum ODENMEDI olur; genel toplam degismez', async () => {
    const o = kur({ toplam: 1000 })
    o.odemeYontemi.value = 'VERESIYE'
    await nextTick()
    expect(o.odenenTutar.value).toBe(0)
    expect(o.odemeDurumEnum.value).toBe('ODENMEDI')
    expect(o.odemeDurumText.value).toBe('[hizliSatis.veresiye]')
    expect(o.genelToplam.value).toBe(1000)

    o.toplam.value = 1500
    await nextTick()
    expect(o.odenenTutar.value).toBe(0)
  })

  it('veresiyeden baska yonteme donunce tam odeme kurali yeniden isler', async () => {
    const o = kur({ toplam: 800 })
    o.odemeYontemi.value = 'VERESIYE'
    await nextTick()
    expect(o.odenenTutar.value).toBe(0)
    o.odemeYontemi.value = 'NAKIT'
    await nextTick()
    expect(o.odenenTutar.value).toBe(800)
  })

  it('musteri kaldirilinca veresiye NAKIT e doner', async () => {
    const musteriVar = ref(true)
    const o = kur({ musteriVar })
    o.odemeYontemi.value = 'VERESIYE'
    await nextTick()
    musteriVar.value = false
    await nextTick()
    expect(o.odemeYontemi.value).toBe('NAKIT')
  })
})

describe('usePosOdeme — sadakat puani', () => {
  it('puan genel toplamdan dusulur (1 puan = 1 TL)', () => {
    const o = kur({ toplam: 1000, sadakatPuan: ref(200) })
    expect(o.maksimumPuan.value).toBe(200)
    o.sadakatKullanPuan.value = 150
    expect(o.puanIndirimi.value).toBe(150)
    expect(o.genelToplam.value).toBe(850)
  })

  it('puan musteri puani ve odenecek tutar ile sinirlanir', () => {
    const o = kur({ toplam: 120, sadakatPuan: ref(500) })
    expect(o.maksimumPuan.value).toBe(120)
    o.sadakatKullanPuan.value = 500
    expect(o.puanIndirimi.value).toBe(120)
    expect(o.genelToplam.value).toBe(0)
  })

  it('tutar dusunce puan ust siniri kirpilir', async () => {
    const o = kur({ toplam: 500, sadakatPuan: ref(500) })
    o.sadakatKullanPuan.value = 400
    expect(o.puanIndirimi.value).toBe(400)
    o.toplam.value = 100
    await nextTick()
    expect(o.sadakatKullanPuan.value).toBe(100)
    expect(o.genelToplam.value).toBe(0)
  })

  it('taze onizleme genel toplami uzerinden de puan dusulur', () => {
    const onizleme = ref({
      kampanyaIndirimi: 100,
      hediyeCekiTutari: 0,
      manuelIndirim: 0,
      genelToplam: 900,
      taze: true
    })
    const o = kur({ toplam: 1000, sadakatPuan: ref(300), onizleme })
    o.sadakatKullanPuan.value = 100
    expect(o.puanIndirimi.value).toBe(100)
    expect(o.genelToplam.value).toBe(800)
  })

  it('musteri kaldirilinca puan kullanimi sifirlanir', async () => {
    const musteriVar = ref(true)
    const o = kur({ musteriVar, sadakatPuan: ref(200) })
    o.sadakatKullanPuan.value = 50
    musteriVar.value = false
    await nextTick()
    expect(o.sadakatKullanPuan.value).toBe(0)
    expect(o.puanIndirimi.value).toBe(0)
  })

  it('odemeSifirla puani ve veresiyeyi temizler', async () => {
    const o = kur({ toplam: 500, sadakatPuan: ref(100) })
    o.sadakatKullanPuan.value = 50
    o.odemeYontemi.value = 'VERESIYE'
    o.odemeSifirla()
    await nextTick()
    expect(o.sadakatKullanPuan.value).toBe(0)
    expect(o.odemeYontemi.value).toBe('NAKIT')
  })
})
