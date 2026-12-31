import { describe, it, expect, afterEach } from 'vitest'
import i18n from '../../i18n.js'
import {
  cariBakiyeYonu,
  formatCariBakiye,
  cariBakiyeEtiketi,
  cariAksiyonYonu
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

  it('cariAksiyonYonu bakiye yonune ve sifirda cari turune gore secilir', () => {
    expect(cariAksiyonYonu({ bakiye: -500, tur: 'Musteri' })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: 500, tur: 'Tedarikci' })).toBe('odeme')
    expect(cariAksiyonYonu({ bakiye: 0, tur: 'Tedarikci' })).toBe('odeme')
    expect(cariAksiyonYonu({ bakiye: 0, tur: 'Musteri' })).toBe('tahsil')
    expect(cariAksiyonYonu({ bakiye: 0, tur: 'Her Ikisi' })).toBe('tahsil')
    expect(cariAksiyonYonu({})).toBe('tahsil')
  })
})
