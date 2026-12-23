import { describe, it, expect, vi, afterEach } from 'vitest'
import {
  carpanMetni,
  gecmisTarihMi,
  gunMetni,
  panoyaKopyala,
  tamUrlYap,
  tarihGecerli,
  yerelKod,
  yuzdeMetni,
  yerelTarihSaatIso
} from '../crmZekaFormat.js'

afterEach(() => {
  vi.restoreAllMocks()
})

describe('crmZekaFormat yardimcilari', () => {
  it('sayisal bicimler bos degerde tire doner', () => {
    expect(yuzdeMetni(null)).toBe('-')
    expect(carpanMetni(undefined)).toBe('-')
    expect(gunMetni('')).toBe('-')
    expect(yerelKod('en')).toBe('en-GB')
    expect(yerelKod('tr')).toBe('tr-TR')
  })

  it('yuzde ve carpan degerlerini yerel bicimde yazar', () => {
    expect(yuzdeMetni(12.5, 'tr')).toBe('%12,5')
    expect(yuzdeMetni(35, 'en')).toBe('%35')
    expect(carpanMetni(3, 'tr')).toBe('3,0×')
    expect(carpanMetni(1.25, 'en')).toBe('1.3×')
    expect(gunMetni(44.6)).toBe('45')
  })

  it('yerel ISO tarih-saat uretir ve gecmis tarihi dogru siniflandirir', () => {
    const d = new Date(2026, 11, 23, 9, 5, 3)
    expect(yerelTarihSaatIso(d)).toBe('2026-12-23T09:05:03')
    expect(yerelTarihSaatIso(null)).toBeNull()
    expect(tarihGecerli(d)).toBe(true)
    expect(tarihGecerli('gecersiz')).toBe(false)
    expect(gecmisTarihMi('2020-01-01T10:00:00')).toBe(true)
    expect(gecmisTarihMi('2099-01-01T10:00:00')).toBe(false)
    expect(gecmisTarihMi(null)).toBe(false)
  })

  it('goreli adresi tam URL yapar', () => {
    expect(tamUrlYap('/anket/tok', 'https://erp.ornek.com')).toBe('https://erp.ornek.com/anket/tok')
    expect(tamUrlYap('', 'https://erp.ornek.com')).toBe('')
    expect(tamUrlYap('https://baska.com/x', 'https://erp.ornek.com')).toBe('https://baska.com/x')
  })

  it('panoya kopyalama Clipboard API basarisizsa execCommand yedegine duser', async () => {
    const yaz = vi.fn().mockRejectedValue(new Error('izin yok'))
    navigator.clipboard.writeText = yaz
    document.execCommand = vi.fn().mockReturnValue(true)
    const sonuc = await panoyaKopyala('https://erp.ornek.com/anket/tok')
    expect(sonuc).toBe(true)
    expect(yaz).toHaveBeenCalledWith('https://erp.ornek.com/anket/tok')
    expect(document.execCommand).toHaveBeenCalledWith('copy')
    expect(await panoyaKopyala('')).toBe(false)
  })
})
