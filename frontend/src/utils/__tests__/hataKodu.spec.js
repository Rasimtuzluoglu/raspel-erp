import { describe, it, expect } from 'vitest'
import { hataKodu, hataMesaji, krediLimitiHatasiMi } from '../hataKodu.js'

const hata = (data) => ({ response: { data } })

describe('hataKodu yardimcilari', () => {
  it('kod ve mesaji okur', () => {
    const e = hata({ kod: 'KREDI_LIMITI', message: 'Kredi limiti asildi' })
    expect(hataKodu(e)).toBe('KREDI_LIMITI')
    expect(hataMesaji(e)).toBe('Kredi limiti asildi')
  })

  it('response yoksa guvenli varsayilan doner', () => {
    expect(hataKodu(new Error('network'))).toBeNull()
    expect(hataMesaji(new Error('network'))).toBe('')
    expect(hataMesaji(undefined)).toBe('')
  })

  it('kod oncelikli calisir (metin degisse de akis bozulmaz)', () => {
    expect(krediLimitiHatasiMi(hata({ kod: 'KREDI_LIMITI' }))).toBe(true)
    expect(krediLimitiHatasiMi(hata({ kod: 'KREDI_LIMITI', message: 'Credit limit exceeded' }))).toBe(true)
  })

  it('kod yoksa Turkce metinle geri uyumlu calisir', () => {
    expect(krediLimitiHatasiMi(hata({ message: 'Kredi limiti asildi: 1000 TL' }))).toBe(true)
  })

  it('kod yoksa Ingilizce metinle de tanir', () => {
    expect(krediLimitiHatasiMi(hata({ message: 'Credit limit exceeded' }))).toBe(true)
  })

  it('alakasiz hatayi kredi limiti saymaz', () => {
    expect(krediLimitiHatasiMi(hata({ message: 'Stok yetersiz' }))).toBe(false)
    expect(krediLimitiHatasiMi(new Error('network'))).toBe(false)
    expect(krediLimitiHatasiMi(undefined)).toBe(false)
  })
})
