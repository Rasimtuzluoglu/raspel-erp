import { describe, it, expect, vi } from 'vitest'
import { ref } from 'vue'

vi.mock('../../api/index.js', () => ({
  kasaAPI: { getAllKasalar: vi.fn() },
  bankaAPI: { getAll: vi.fn() },
  posAPI: { aktif: vi.fn() }
}))

import { usePosOdeme } from '../usePosOdeme.js'

describe('usePosOdeme — degisim kredisi otomatik mahsup', () => {
  it('kalan krediyi puan sonrasi toplamdan dusurur ve sinirlar', () => {
    const toplam = ref(1000)
    const kredi = ref(300)
    const o = usePosOdeme({ t: (k) => k, toplam, tercihler: { degisimKredisi: kredi } })

    expect(o.degisimKredisiUygulanan.value).toBe(300)
    expect(o.genelToplam.value).toBe(700)

    kredi.value = 5000
    expect(o.degisimKredisiUygulanan.value).toBe(1000)
    expect(o.genelToplam.value).toBe(0)
  })

  it('puan kullanimi ile birlikte kredi kalan tutara uygulanir', () => {
    const toplam = ref(500)
    const kredi = ref(200)
    const puan = ref(100)
    const o = usePosOdeme({
      t: (k) => k,
      toplam,
      tercihler: { musteriVar: ref(true), sadakatPuan: puan, degisimKredisi: kredi }
    })
    o.sadakatKullanPuan.value = 100

    // 500 - 100 puan = 400; kredi 200 -> 200
    expect(o.puanIndirimi.value).toBe(100)
    expect(o.degisimKredisiUygulanan.value).toBe(200)
    expect(o.genelToplam.value).toBe(200)
  })

  it('kredi yokken davranis degismez', () => {
    const toplam = ref(1000)
    const o = usePosOdeme({ t: (k) => k, toplam })
    expect(o.degisimKredisiUygulanan.value).toBe(0)
    expect(o.genelToplam.value).toBe(1000)
  })
})
