import { describe, it, expect } from 'vitest'
import {
  alanDiffOlustur,
  alanDegeriGoster,
  boyutFormatla,
  csvHucre,
  csvOlustur,
  hataMesajiAl,
  hassasAlanMi,
  jsonDegerCoz,
  jsonYaz,
  sureFormatla
} from '../sistemYardimci.js'

describe('sistemYardimci', () => {
  it('JSON degeri guvenli cozer ve yazar', () => {
    expect(jsonDegerCoz('{"a":1}')).toEqual({ a: 1 })
    expect(jsonDegerCoz('duz metin')).toBe('duz metin')
    expect(jsonDegerCoz(null)).toBeNull()
    expect(jsonDegerCoz({ a: 1 })).toEqual({ a: 1 })
    expect(jsonYaz('{"a":1}')).toContain('"a": 1')
    expect(jsonYaz(null)).toBe('')
  })

  it('alan bazli diff sadece degisenleri isaretler ve hassas alanlari maskeler', () => {
    const eski = { ad: 'Ali', sifre: 'eski', tutar: 10, sabit: 'x' }
    const yeni = { ad: 'Veli', sifre: 'yeni', tutar: 10, sabit: 'x' }
    const satirlar = alanDiffOlustur(eski, yeni)
    const ad = satirlar.find((s) => s.alan === 'ad')
    expect(ad).toMatchObject({ eski: 'Ali', yeni: 'Veli', degisti: true })
    const sifre = satirlar.find((s) => s.alan === 'sifre')
    expect(sifre).toMatchObject({ eski: '***', yeni: '***', degisti: true, hassas: true })
    expect(satirlar.find((s) => s.alan === 'tutar')?.degisti).toBe(false)
    expect(satirlar.find((s) => s.alan === 'sabit')?.degisti).toBe(false)
  })

  it('nesne olmayan degerlerde tek satir uretir ve degisenAlanlar ipucunu kullanir', () => {
    const tek = alanDiffOlustur('eski', 'yeni')
    expect(tek).toHaveLength(1)
    expect(tek[0]).toMatchObject({ alan: 'deger', eski: 'eski', yeni: 'yeni', degisti: true })

    const zorla = alanDiffOlustur({ a: 1 }, { a: 1 }, '["a"]')
    expect(zorla[0].degisti).toBe(true)
  })

  it('hassas alan deseni ve deger gosterimi', () => {
    expect(hassasAlanMi('password')).toBe(true)
    expect(hassasAlanMi('token')).toBe(true)
    expect(hassasAlanMi('ad')).toBe(false)
    expect(alanDegeriGoster('gizli', 'apiKey')).toBe('***')
    expect(alanDegeriGoster(null, 'ad')).toBe('-')
    expect(alanDegeriGoster({ x: 1 }, 'ad')).toBe('{"x":1}')
  })

  it('CSV olusturma noktali virgul ve kacislamayi dogru yapar', () => {
    expect(csvHucre('a;b')).toBe('"a;b"')
    expect(csvHucre('tirnak "x"')).toBe('"tirnak ""x"""')
    const csv = csvOlustur(
      [
        { baslik: 'Ad', deger: (s) => s.ad },
        { baslik: 'Detay', deger: (s) => s.detay }
      ],
      [{ ad: 'A;B', detay: { x: 1 } }]
    )
    expect(csv.split('\r\n')[0]).toBe('Ad;Detay')
    expect(csv.split('\r\n')[1]).toBe('"A;B";"{""x"":1}"')
  })

  it('boyut, sure ve hata mesaji bicimlendirme', () => {
    expect(boyutFormatla(1024)).toBe('1 KB')
    expect(boyutFormatla(1024 * 1024)).toBe('1.0 MB')
    expect(boyutFormatla(null)).toBe('-')
    expect(sureFormatla(5000)).toBe('5 sn')
    expect(sureFormatla(120000)).toBe('2 dk')
    expect(sureFormatla(3600000)).toBe('1 sa 0 dk')
    expect(sureFormatla(90000000)).toBe('1 gun 1 sa')
    expect(sureFormatla(null)).toBe('-')
    expect(hataMesajiAl({ response: { data: { message: 'Sunucu hatasi' } } }, 'x')).toBe('Sunucu hatasi')
    expect(hataMesajiAl({ message: 'Ag' }, 'x')).toBe('Ag')
    expect(hataMesajiAl({}, 'yedek')).toBe('yedek')
  })
})
