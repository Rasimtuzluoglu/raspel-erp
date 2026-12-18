import i18n from '../i18n.js'

// Aktif arayuz dili. vue-i18n locale'i bir ref'tir; bu deger render sirasinda
// okundugunda bilesen locale degisimine baglanir ve para/tarih bicimi aninda
// yenilenir. EN icin en-GB kullanilir (gun/ay/yil ve 1.234,50 -> 1,234.50).
const aktifDil = () => {
  const locale = i18n?.global?.locale
  const deger = locale && typeof locale === 'object' && 'value' in locale ? locale.value : locale
  return deger === 'en' ? 'en' : 'tr'
}
const yerel = () => (aktifDil() === 'en' ? 'en-GB' : 'tr-TR')

// Intl.NumberFormat olusturmak pahalidir; sayac animasyonu (useSayacSayi) her
// karede formatPara cagirdigi icin bicimlendiriciler yerel + secenek bazinda
// onbelleklenir. Anahtar kucuk bir kume oldugundan sinirsiz buyume riski yok.
const sayiBicimOnbellek = new Map()
const sayiBicimAl = (dil, secenekler) => {
  const anahtar = secenekler ? `${dil}|${JSON.stringify(secenekler)}` : dil
  let bicim = sayiBicimOnbellek.get(anahtar)
  if (!bicim) {
    bicim = new Intl.NumberFormat(dil, secenekler)
    sayiBicimOnbellek.set(anahtar, bicim)
  }
  return bicim
}
const PARA_SECENEKLERI = { minimumFractionDigits: 2, maximumFractionDigits: 2 }

export const formatCurrency = (value) => {
  const sayi = sayiBicimAl(yerel(), PARA_SECENEKLERI)
    .format(value === null || value === undefined || isNaN(value) ? 0 : value)
  // Para birimi simgesi korunur. TR'de "1.234,50 ₺", EN'de "₺1,234.50".
  return aktifDil() === 'en' ? `₺${sayi}` : `${sayi} ₺`
}

// Para birimine duyarli bicimlendirme. Kayit para birimi TRY disinda ise dogru
// sembolu gosterir (yanlis ₺ algisini onler). Sembol eslemesi dovizStore ile aynidir.
const PARA_SEMBOL = { TRY: '₺', USD: '$', EUR: '€', GBP: '£', SAR: '﷼', GAU: ' GAU', BTC: '₿' }

export const formatPara = (value, paraBirimi = 'TRY') => {
  const v = value === null || value === undefined || isNaN(value) ? 0 : value
  const birim = (paraBirimi || 'TRY').toUpperCase()
  const sembol = PARA_SEMBOL[birim] || ` ${birim}`
  const formatted = sayiBicimAl(yerel(), PARA_SECENEKLERI).format(v)
  return birim === 'GAU' ? `${formatted}${sembol}` : `${formatted} ${sembol}`
}

/**
 * Grafik ekseni ve merkez etiketi icin kisa para bicimi (or. "1,3 Mn ₺",
 * "800,2 B ₺"). Tam tutar bicimi `formatPara` olarak kalir; burada da sembol
 * sonda yer alir. `sembol: false` yalnizca eksen etiketlerinde birim yazmadan
 * kisa sayi uretir ("1,3 Mn").
 */
export const formatCompactPara = (value, paraBirimi = 'TRY', { sembol = true, basamak = 1 } = {}) => {
  const ham = value === null || value === undefined || value === '' ? 0 : Number(value)
  const v = Number.isFinite(ham) ? ham : 0
  // Intl bazi ortamlarda sayi ile birim arasina kirilmaz bosluk (U+00A0) koyar;
  // metin karsilastirmalari ve sablonlarda tek bicim icin normal bosluga cevrilir.
  const formatted = sayiBicimAl(yerel(), {
    notation: 'compact',
    maximumFractionDigits: basamak
  }).format(v).replace(/\u00a0/g, ' ')
  if (!sembol) return formatted
  const birim = (paraBirimi || 'TRY').toUpperCase()
  const sembolMetni = PARA_SEMBOL[birim] || ` ${birim}`
  return birim === 'GAU' ? `${formatted}${sembolMetni}` : `${formatted} ${sembolMetni}`
}

const parseDate = (value) => {
  if (!value) return null
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split('-').map(Number)
    return new Date(y, m - 1, d)
  }
  const d = new Date(value)
  return isNaN(d.getTime()) ? null : d
}

export const formatDate = (date, bos = '') => {
  const d = parseDate(date)
  if (!d) return bos
  return d.toLocaleDateString(yerel())
}

/**
 * Grafik x ekseni icin yerel kisa ay adi ("2026-09" -> "Eyl" / "Sep").
 * `yil: true` yalnizca birden fazla yila yayilan serilerde belirsizligi
 * onlemek icin kullanilir; varsayilan yalniz ay adidir.
 */
export const formatAyKisa = (date, { yil = false } = {}) => {
  if (date === null || date === undefined || date === '') return ''
  const metin = String(date).trim()
  const ayYili = metin.match(/^(\d{4})-(\d{1,2})/)
  const d = ayYili
    ? new Date(Number(ayYili[1]), Number(ayYili[2]) - 1, 1)
    : parseDate(date)
  if (!d || isNaN(d.getTime())) return metin
  const ay = new Intl.DateTimeFormat(yerel(), { month: 'short' }).format(d).replace(/\.$/, '')
  return yil ? `${ay} ${d.getFullYear()}` : ay
}

export const formatDateTime = (date, bos = '') => {
  const d = parseDate(date)
  if (!d) return bos
  return d.toLocaleDateString(yerel()) + ' ' + d.toLocaleTimeString(yerel(), { hour: '2-digit', minute: '2-digit' })
}

export const formatTarih = (date) => formatDate(date) || '-'

// Yerel (TR) saat dilimine göre YYYY-MM-DD üretir. toISOString() UTC kullandığı için
// gece 00:00-02:59 arası bir önceki güne kayma hatasını önler.
export const getLocalDateString = (date = new Date()) => {
  if (date === null || date === undefined) return ''
  if (typeof date === 'string') {
    if (/^\d{4}-\d{2}-\d{2}$/.test(date)) return date
    date = new Date(date)
  }
  if (!(date instanceof Date) || isNaN(date.getTime())) return ''
  const yil = date.getFullYear()
  const ay = String(date.getMonth() + 1).padStart(2, '0')
  const gun = String(date.getDate()).padStart(2, '0')
  return `${yil}-${ay}-${gun}`
}

export const formatTarihSaat = (date, bos = '-') => {
  const d = parseDate(date)
  if (!d) return bos
  return d.toLocaleString(yerel())
}

export const formatTarihKisa = (date, bos = '') => {
  const d = parseDate(date)
  if (!d) return bos
  return new Intl.DateTimeFormat(yerel(), { dateStyle: 'short', timeStyle: 'short' }).format(d)
}

export const formatGunAy = (date) => {
  const d = parseDate(date)
  if (!d) return ''
  return d.toLocaleDateString(yerel(), { day: '2-digit', month: '2-digit' })
}

export const formatGunSaat = (date) => {
  const d = parseDate(date)
  if (!d) return ''
  return d.toLocaleString(yerel(), { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })
}

const DURUM_KEYS = {
  TASLAK: 'common.durumTaslak',
  TEKLIF: 'common.durumTeklif',
  KESILDI: 'common.durumKesildi',
  IPTAL: 'common.durumIptal',
  BEKLEMEDE: 'common.durumBeklemede',
  ONAYLANDI: 'common.durumOnaylandi',
  TAMAMLANDI: 'common.durumTamamlandi',
  DEVAM_EDIYOR: 'common.durumDevamEdiyor',
  PORTFOY: 'common.durumPortfoy',
  TAHSILAT: 'common.durumTahsilat',
  ODEME: 'common.durumOdeme'
}

const DURUM_TR = {
  TASLAK: 'Taslak',
  TEKLIF: 'Teklif',
  KESILDI: 'Kesildi',
  IPTAL: 'İptal',
  BEKLEMEDE: 'Beklemede',
  ONAYLANDI: 'Onaylandı',
  TAMAMLANDI: 'Tamamlandı',
  DEVAM_EDIYOR: 'Devam Ediyor',
  PORTFOY: 'Portföy',
  TAHSILAT: 'Tahsilat',
  ODEME: 'Ödeme'
}

export const durumLabel = (durum, t) => {
  const key = DURUM_KEYS[durum]
  if (!key) return durum
  return t ? t(key) : DURUM_TR[durum]
}

// Vade riski renk sinifi. Makine-okunur `gun` (gecikme gün sayısı) kullanılır;
// gosterim metni (`aralik`) ceviri veya bicim degisince bozulmamalidir.
// Esikler backend ile ayni kovalari izler (RaporService.aralik / TahsilatService.aralik):
//   gun <= 0 -> "Vadesi Gelmemis", <=30, <=60, <=90, uzeri.
// "0-30 Gün" kovasi vadesi 1-30 gün GECMIS alacaklari icerir; bu yuzden risk-yok
// rengi yalnizca vadesi gelmemis (gun <= 0) kayitlara verilir.
export const vadeRiskSinifi = (satir) => {
  const ham = satir?.gun
  let gun = typeof ham === 'number' ? ham : Number.parseInt(ham, 10)
  if (Number.isNaN(gun)) {
    // Eski API yanitlarinda `gun` yoktur; bu durumda gosterim metninden kovar.
    const aralik = String(satir?.aralik || '')
    if (aralik.startsWith('Vadesi Gelmemiş')) gun = 0
    else if (aralik.startsWith('0')) gun = 30
    else if (aralik.startsWith('31')) gun = 60
    else if (aralik.startsWith('61')) gun = 90
    else gun = 91
  }
  if (gun <= 0) return 'risk-yok'
  if (gun <= 30) return 'risk-az'
  if (gun <= 60) return 'risk-orta'
  return 'risk-yuksek'
}
