import { describe, it, expect, afterEach } from 'vitest'
import i18n from '../../i18n.js'
import {
  cariBakiyeYonu,
  formatCariBakiye,
  cariBakiyeEtiketi,
  cariAksiyonYonu,
  cariOdemeYapilabilir
} from '../cariBakiye.js'

const t = (anahtar) => i18n.global.t(anahtar)

describe('cariBakiye.js', () => {
  afterEach(() => {
    i18n.global.locale.value = 'tr'
  })

  it('cariBakiyeYonu negatif, pozitif ve notr yonleri dondurur', () => {
    expect(cariBakiyeYonu(-500)).toBe('negatif')
    expect(cariBakiyeYonu(2500)).toBe('pozitif')
    expect(cariBakiyeYonu(0)).toBe('notr')
    expect(cariBakiyeYonu(-0)).toBe('notr')
    expect(cariBakiyeYonu(null)).toBe('notr')
    expect(cariBakiyeYonu(undefined)).toBe('notr')
    expect(cariBakiyeYonu('')).toBe('notr')
    expect(cariBakiyeYonu(NaN)).toBe('notr')
    expect(cariBakiyeYonu('-1250.5')).toBe('negatif')
    expect(cariBakiyeYonu('1250.5')).toBe('pozitif')
  })

  it('formatCariBakiye isaretli tutar uretir (TR)', () => {
    i18n.global.locale.value = 'tr'
    expect(formatCariBakiye(-1250)).toBe('-1.250,00 ₺')
    expect(formatCariBakiye(1250)).toBe('+1.250,00 ₺')
    expect(formatCariBakiye(0)).toBe('0,00 ₺')
    expect(formatCariBakiye(-0)).toBe('0,00 ₺')
    expect(formatCariBakiye(null)).toBe('0,00 ₺')
    expect(formatCariBakiye(undefined)).toBe('0,00 ₺')
  })

  it('formatCariBakiye aktif dile (EN) uyumludur', () => {
    i18n.global.locale.value = 'en'
    expect(formatCariBakiye(-1250)).toBe('-₺1,250.00')
    expect(formatCariBakiye(1250)).toBe('+₺1,250.00')
    expect(formatCariBakiye(0)).toBe('₺0.00')
  })

  it('formatCariBakiye gecersiz degeri sifir gibi bicimlendirir', () => {
    expect(formatCariBakiye(NaN)).toBe('0,00 ₺')
    expect(formatCariBakiye('abc')).toBe('0,00 ₺')
  })

  it('cariBakiyeEtiketi yone gore i18n etiketi dondurur', () => {
    i18n.global.locale.value = 'tr'
    expect(cariBakiyeEtiketi(-5, t)).toBe('Bize Borçlu')
    expect(cariBakiyeEtiketi(5, t)).toBe('Biz Borçluyuz')
    expect(cariBakiyeEtiketi(0, t)).toBe('Bakiye yok')

    i18n.global.locale.value = 'en'
    expect(cariBakiyeEtiketi(-5, t)).toBe('Owes Us')
    expect(cariBakiyeEtiketi(5, t)).toBe('We Owe')
  })

  it('cariAksiyonYonu: tedarikci pozitif/sifir odeme, kalan tum durumlar tahsil', () => {
    // Musteri: pozitif de olsa tahsilat (odeme akisi musteri icin acilmaz).
    expect(cariAksiyonYonu({ bakiye: 500, tur: 'Musteri' })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: -500, tur: 'Musteri' })).toBe('tahsil')
    // Her Ikisi: her bakiyede tahsilat.
    expect(cariAksiyonYonu({ bakiye: 500, tur: 'Her Ikisi' })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: -500, tur: 'Her Ikisi' })).toBe('tahsil')
    // Tedarikci: bakiye >= 0 odeme, negatif tahsilat.
    expect(cariAksiyonYonu({ bakiye: 500, tur: 'Tedarikci' })).toBe('odeme')
    expect(cariAksiyonYonu({ bakiye: 0, tur: 'Tedarikci' })).toBe('odeme')
    expect(cariAksiyonYonu({ bakiye: -500, tur: 'Tedarikci' })).toBe('tahsil')
    // Bos / bilinmeyen tur: pozitif bakiyede bile tahsilat (butonsuz kalmaz).
    expect(cariAksiyonYonu({ bakiye: 500, tur: '' })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: 500, tur: null })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: 500, tur: 'Bilinmeyen' })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: 500 })).toBe('tahsil')
    expect(cariAksiyonYonu({})).toBe('tahsil')
    expect(cariAksiyonYonu(null)).toBe('tahsil')
    expect(cariAksiyonYonu(undefined)).toBe('tahsil')
  })

  it('cariOdemeYapilabilir yalnizca tedarikci carilerde true doner', () => {
    expect(cariOdemeYapilabilir({ tur: 'Tedarikci', bakiye: 1000 })).toBe(true)
    expect(cariOdemeYapilabilir({ tur: 'Tedarikci', bakiye: -500 })).toBe(true)
    expect(cariOdemeYapilabilir({ tur: 'Tedarikci', bakiye: 0 })).toBe(true)
    expect(cariOdemeYapilabilir({ tur: 'Musteri', bakiye: 1000 })).toBe(false)
    expect(cariOdemeYapilabilir({ tur: 'Musteri', bakiye: -500 })).toBe(false)
    expect(cariOdemeYapilabilir({ tur: 'Her Ikisi', bakiye: 1000 })).toBe(false)
    expect(cariOdemeYapilabilir({ tur: 'Her Ikisi', bakiye: 0 })).toBe(false)
    expect(cariOdemeYapilabilir({ tur: null })).toBe(false)
    expect(cariOdemeYapilabilir({})).toBe(false)
    expect(cariOdemeYapilabilir(null)).toBe(false)
    expect(cariOdemeYapilabilir(undefined)).toBe(false)
  })
})
