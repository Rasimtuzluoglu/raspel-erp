import { describe, it, expect, afterEach } from 'vitest'
import i18n from '../../i18n.js'
import {
  formatCurrency,
  formatPara,
  formatDoviz,
  formatYaklasikTl,
  formatKur,
  formatDovizKur,
  formatCompactPara,
  formatSayi,
  formatYuzde,
  formatAyKisa,
  formatDate,
  formatDateTime,
  durumLabel,
  getLocalDateString,
  vadeRiskSinifi
} from '../format.js'

describe('format.js', () => {
  afterEach(() => {
    i18n.global.locale.value = 'tr'
  })

  it('formatCurrency handles null/undefined/NaN', () => {
    expect(formatCurrency(null)).toBe('0,00 ₺')
    expect(formatCurrency(undefined)).toBe('0,00 ₺')
    expect(formatCurrency(NaN)).toBe('0,00 ₺')
  })

  it('formatCurrency aktif dile gore bicimlenir (TR/EN)', () => {
    i18n.global.locale.value = 'tr'
    expect(formatCurrency(1234.5)).toBe('1.234,50 ₺')
    i18n.global.locale.value = 'en'
    expect(formatCurrency(1234.5)).toBe('₺1,234.50')
  })

  it('formatDate aktif dile gore bicimlenir (TR/EN)', () => {
    i18n.global.locale.value = 'tr'
    expect(formatDate('2026-12-13')).toBe('13.12.2026')
    i18n.global.locale.value = 'en'
    expect(formatDate('2026-12-13')).toBe('13/12/2026')
  })

  it('formatCurrency formats valid number', () => {
    expect(formatCurrency(1000)).toContain('1.000')
  })

  it('onbellekli sayi bicimlendirici dil degisimini dogru izler', () => {
    i18n.global.locale.value = 'tr'
    const tr = formatPara(1234.5, 'TRY')
    i18n.global.locale.value = 'en'
    const en = formatPara(1234.5, 'TRY')
    expect(tr).toBe('1.234,50 ₺')
    expect(en).toBe('1,234.50 ₺')
    i18n.global.locale.value = 'tr'
    expect(formatPara(1234.5, 'TRY')).toBe(tr)
  })

  it('formatPara para birimine gore sembol kullanir', () => {
    expect(formatPara(1000, 'TRY')).toContain('₺')
    expect(formatPara(1000, 'USD')).toContain('$')
    expect(formatPara(1000, 'EUR')).toContain('€')
    expect(formatPara(1000)).toContain('₺')
    expect(formatPara(null, 'USD')).toContain('$')
  })

  it('formatPara bilinmeyen birimde kodu gosterir', () => {
    expect(formatPara(100, 'XYZ')).toContain('XYZ')
  })

  it('formatDoviz tutari ISO kodla bicimlendirir (100,00 USD)', () => {
    i18n.global.locale.value = 'tr'
    expect(formatDoviz(100, 'USD')).toBe('100,00 USD')
    expect(formatDoviz(1234.5, 'EUR')).toBe('1.234,50 EUR')
    expect(formatDoviz(null, 'GBP')).toBe('0,00 GBP')
    i18n.global.locale.value = 'en'
    expect(formatDoviz(100, 'USD')).toBe('100.00 USD')
  })

  it('formatYaklasikTl TL karsiligini yaklasik isaretiyle gosterir', () => {
    i18n.global.locale.value = 'tr'
    expect(formatYaklasikTl(3450)).toBe('≈ 3.450,00 ₺')
    i18n.global.locale.value = 'en'
    expect(formatYaklasikTl(3450)).toContain('≈')
  })

  it('formatKur ve formatDovizKur doviz satirini olusturur', () => {
    i18n.global.locale.value = 'tr'
    expect(formatKur(34.5)).toBe('34,50')
    expect(formatKur(null)).toBe('-')
    expect(formatDovizKur(50, 'USD', 34.5)).toBe('50,00 USD @ 34,50')
    expect(formatDovizKur(50, 'USD', null)).toBe('50,00 USD')
  })

  it('formatCompactPara kisa para bicimi uretir ve sembolu sonda tutar', () => {
    i18n.global.locale.value = 'tr'
    expect(formatCompactPara(800198, 'TRY')).toBe('800,2 B ₺')
    expect(formatCompactPara(1300000, 'TRY')).toBe('1,3 Mn ₺')
    expect(formatCompactPara(1300000, 'USD')).toBe('1,3 Mn $')
    expect(formatCompactPara(null)).toBe('0 ₺')
  })

  it('formatCompactPara eksen icin sembolsuz kisa sayi uretir', () => {
    i18n.global.locale.value = 'tr'
    expect(formatCompactPara(1300000, 'TRY', { sembol: false })).toBe('1,3 Mn')
    expect(formatCompactPara(835000, 'TRY', { sembol: false })).toBe('835 B')
  })

  it('formatCompactPara aktif dile gore bicimlenir', () => {
    i18n.global.locale.value = 'en'
    expect(formatCompactPara(1300000, 'TRY').toLowerCase()).toBe('1.3m ₺')
  })

  it('formatYuzde aktif dile gore yuzde bicimler (TR/EN)', () => {
    i18n.global.locale.value = 'tr'
    expect(formatYuzde(12.5)).toBe('12,5%')
    expect(formatYuzde(-7.5)).toBe('-7,5%')
    expect(formatYuzde(12.5, { isaret: true })).toBe('+12,5%')
    expect(formatYuzde(29.6, { onek: true, isaret: true })).toBe('+%29,6')
    expect(formatYuzde(-7.5, { onek: true, isaret: true })).toBe('-%7,5')
    expect(formatYuzde(12, { minimumBasamak: 1, maksimumBasamak: 1 })).toBe('12,0%')
    expect(formatYuzde(null, { bos: '—' })).toBe('—')

    i18n.global.locale.value = 'en'
    expect(formatYuzde(12.5)).toBe('12.5%')
    expect(formatYuzde(12.5, { isaret: true })).toBe('+12.5%')
    // EN'de yuzde isareti sonda kalir; TR'deki on ek davranisi uyarlanir.
    expect(formatYuzde(29.6, { onek: true, isaret: true })).toBe('+29.6%')
    expect(formatYuzde(-7.5, { onek: true, isaret: true })).toBe('-7.5%')
    expect(formatYuzde(1234.5)).toBe('1,234.5%')
  })

  it('formatSayi binlik/ondalik ayiricilari aktif dile gore kullanir (TR/EN)', () => {
    i18n.global.locale.value = 'tr'
    expect(formatSayi(1234.5, { maximumFractionDigits: 1 })).toBe('1.234,5')
    expect(formatSayi(42, { maximumFractionDigits: 0 })).toBe('42')
    expect(formatSayi('bozuk', { bos: '—' })).toBe('—')

    i18n.global.locale.value = 'en'
    expect(formatSayi(1234.5, { maximumFractionDigits: 1 })).toBe('1,234.5')
    expect(formatSayi(1234567, { maximumFractionDigits: 0 })).toBe('1,234,567')
  })

  it('formatAyKisa ISO ay etiketini yerel kisa aya cevirir', () => {
    i18n.global.locale.value = 'tr'
    expect(formatAyKisa('2026-09')).toBe('Eyl')
    expect(formatAyKisa('2026-10')).toBe('Eki')
    expect(formatAyKisa('2026-09', { yil: true })).toBe('Eyl 2026')
    i18n.global.locale.value = 'en'
    expect(formatAyKisa('2026-10')).toBe('Oct')
    expect(formatAyKisa('')).toBe('')
    expect(formatAyKisa('bozuk')).toBe('bozuk')
  })

  it('formatDate returns empty for invalid', () => {
    expect(formatDate(null)).toBe('')
    expect(formatDate('invalid')).toBe('')
  })

  it('formatDate formats valid date', () => {
    expect(formatDate('2026-01-01')).not.toBe('')
  })

  it('formatDateTime includes date and time', () => {
    expect(formatDateTime('2026-01-01T10:30:00')).toContain('2026')
    expect(formatDateTime(null)).toBe('')
  })

  it('durumLabel maps known values', () => {
    expect(durumLabel('TASLAK')).toBe('Taslak')
    expect(durumLabel('KESILDI')).toBe('Kesildi')
    expect(durumLabel('SIPARIS_VERILDI')).toBe('Sipariş Verildi')
    expect(durumLabel('TESLIM_ALINDI')).toBe('Teslim Alındı')
    expect(durumLabel('FATURA_KESILDI')).toBe('Fatura Kesildi')
    expect(durumLabel('REDDEDILDI')).toBe('Reddedildi')
    expect(durumLabel('BILINMEYEN')).toBe('BILINMEYEN')
  })

  it('durumLabel uses i18n keys when a translator is provided', () => {
    const fakeT = (key) => `tr:${key}`
    expect(durumLabel('TASLAK', fakeT)).toBe('tr:common.durumTaslak')
    expect(durumLabel('ODEME', fakeT)).toBe('tr:common.durumOdeme')
    expect(durumLabel('BILINMEYEN', fakeT)).toBe('BILINMEYEN')
  })

  it('getLocalDateString defaults to current local day', () => {
    const now = new Date()
    const beklenen = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    expect(getLocalDateString()).toBe(beklenen)
  })

  it('getLocalDateString uses local components (gece 00:00-02:59 dahil)', () => {
    const gece = new Date(2026, 8, 15, 1, 30)
    expect(getLocalDateString(gece)).toBe('2026-09-15')
  })

  it('getLocalDateString keeps an existing YYYY-MM-DD string', () => {
    expect(getLocalDateString('2026-09-15')).toBe('2026-09-15')
  })

  it('getLocalDateString handles datetime strings, null and invalid', () => {
    const now = new Date()
    const bugun = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    expect(getLocalDateString('2026-09-15T10:30:00')).toBe('2026-09-15')
    expect(getLocalDateString(null)).toBe('')
    expect(getLocalDateString(undefined)).toBe(bugun)
    expect(getLocalDateString('gecersiz')).toBe('')
  })
})

// Esikler backend kovalariyla ayni olmali: <=0 vadesi gelmemis, <=30, <=60, <=90, uzeri.
describe('vadeRiskSinifi', () => {
  it('makine-okunur gun alanini kullanir', () => {
    expect(vadeRiskSinifi({ gun: 0 })).toBe('risk-yok')
    expect(vadeRiskSinifi({ gun: -5 })).toBe('risk-yok')
    expect(vadeRiskSinifi({ gun: 1 })).toBe('risk-az')
    expect(vadeRiskSinifi({ gun: 30 })).toBe('risk-az')
    expect(vadeRiskSinifi({ gun: 31 })).toBe('risk-orta')
    expect(vadeRiskSinifi({ gun: 60 })).toBe('risk-orta')
    expect(vadeRiskSinifi({ gun: 61 })).toBe('risk-yuksek')
    expect(vadeRiskSinifi({ gun: 365 })).toBe('risk-yuksek')
  })

  // Regresyon: "0-30 Gün" kovasi vadesi 1-30 gün gecmis alacaklari icerir ve
  // daha once risk-yok (yesil) renklendiriliyordu.
  it('vadesi gecmis kayitlari risk-yok olarak isaretlemez', () => {
    expect(vadeRiskSinifi({ gun: 30, aralik: '0-30 Gün' })).toBe('risk-az')
    expect(vadeRiskSinifi({ gun: 1, aralik: '0-30 Gün' })).not.toBe('risk-yok')
    expect(vadeRiskSinifi({ gun: 0, aralik: 'Vadesi Gelmemiş' })).toBe('risk-yok')
  })

  it('gosterim metni uyumsuz olsa da gun alani esas alinir', () => {
    expect(vadeRiskSinifi({ gun: 75, aralik: 'Vadesi Gelmemiş' })).toBe('risk-yuksek')
    expect(vadeRiskSinifi({ gun: 0, aralik: '90+ Gün' })).toBe('risk-yok')
  })

  it('string gun degerlerini kabul eder', () => {
    expect(vadeRiskSinifi({ gun: '45' })).toBe('risk-orta')
    expect(vadeRiskSinifi({ gun: '0' })).toBe('risk-yok')
  })

  it('gun yoksa gosterim metnine duser (eski API uyumlulugu)', () => {
    expect(vadeRiskSinifi({ aralik: 'Vadesi Gelmemiş' })).toBe('risk-yok')
    expect(vadeRiskSinifi({ aralik: '0-30 Gün' })).toBe('risk-az')
    expect(vadeRiskSinifi({ aralik: '31-60 Gün' })).toBe('risk-orta')
    expect(vadeRiskSinifi({ aralik: '61-90 Gün' })).toBe('risk-yuksek')
    expect(vadeRiskSinifi({ aralik: '90+ Gün' })).toBe('risk-yuksek')
  })

  it('eksik satirda risk-yuksek doner (temkinli varsayilan)', () => {
    expect(vadeRiskSinifi(undefined)).toBe('risk-yuksek')
    expect(vadeRiskSinifi({})).toBe('risk-yuksek')
    expect(vadeRiskSinifi({ gun: null })).toBe('risk-yuksek')
  })
})
