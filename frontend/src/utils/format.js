import i18n from '../i18n.js'
import { paraBirimiNormalize } from './paraBirimi.js'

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
 * Doviz tutarini para birimi koduyla bicimlendirir: "100,00 USD".
 * Sembol yerine ISO kodu kullanilir; dovizli hesap bakiyeleri boyle gosterilir.
 */
export const formatDoviz = (value, paraBirimi = 'TRY') => {
  const v = value === null || value === undefined || isNaN(value) ? 0 : value
  const birim = paraBirimiNormalize(paraBirimi)
  const formatted = sayiBicimAl(yerel(), PARA_SECENEKLERI).format(v)
  return `${formatted} ${birim}`
}

/** TL karsiligini yaklasik isaretiyle bicimlendirir: "≈ 3.450,00 ₺". */
export const formatYaklasikTl = (value) => `≈ ${formatCurrency(value)}`

/** Kur degerini 2-4 ondalikla bicimlendirir: "34,50". */
export const formatKur = (value, bos = '-') => {
  const ham = value === null || value === undefined || value === '' ? NaN : Number(value)
  if (!Number.isFinite(ham)) return bos
  return sayiBicimAl(yerel(), { minimumFractionDigits: 2, maximumFractionDigits: 4 }).format(ham)
}

/**
 * Doviz tutari + uygulanan kur: "50,00 USD @ 34,50". Kur yoksa yalniz tutar.
 */
export const formatDovizKur = (dovizTutar, paraBirimi, kur) => {
  const temel = formatDoviz(dovizTutar, paraBirimi)
  const kurSayi = kur === null || kur === undefined || kur === '' ? NaN : Number(kur)
  return Number.isFinite(kurSayi) && kurSayi > 0 ? `${temel} @ ${formatKur(kurSayi)}` : temel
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

/**
 * Aktif arayuz diline gore sayi bicimlendirir (binlik/ondalik ayirici).
 * `secenekler` Intl.NumberFormat secenekleridir; `bos` gecersiz degerde doner.
 */
export const formatSayi = (value, secenekler = {}) => {
  const { bos = '0', ...intlSecenekleri } = secenekler || {}
  const ham = value === null || value === undefined || value === '' ? NaN : Number(value)
  if (!Number.isFinite(ham)) return bos
  return ham.toLocaleString(yerel(), intlSecenekleri)
}

/**
 * Aktif arayuz diline gore yuzde bicimlendirir.
 * Varsayilan: `12,5%` (TR) / `12.5%` (EN). `isaret: true` pozitife `+` ekler.
 * `onek: true` Turkce'de isareti ve `%` isaretini sayidan once yazar (`+%29,6`);
 * Ingilizce'de yuzde isareti her zaman sonda kalir (`+29.6%`).
 */
export const formatYuzde = (value, secenekler = {}) => {
  const {
    isaret = false,
    onek = false,
    maksimumBasamak = 1,
    minimumBasamak,
    bos = ''
  } = secenekler || {}
  const ham = value === null || value === undefined || value === '' ? NaN : Number(value)
  if (!Number.isFinite(ham)) return bos
  const intlSecenekleri = { maximumFractionDigits: maksimumBasamak }
  if (minimumBasamak !== undefined) intlSecenekleri.minimumFractionDigits = minimumBasamak
  const govde = Math.abs(ham).toLocaleString(yerel(), intlSecenekleri)
  const isaretMetni = ham > 0 ? (isaret ? '+' : '') : ham < 0 ? '-' : ''
  if (onek && aktifDil() === 'tr') return `${isaretMetni}%${govde}`
  return `${isaretMetni}${govde}%`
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
  ODEME: 'common.durumOdeme',
  SIPARIS: 'common.durumSiparis',
  SIPARIS_VERILDI: 'common.durumSiparisVerildi',
  TESLIM_ALINDI: 'common.durumTeslimAlindi',
  TESLIM_EDILDI: 'common.durumTeslimEdildi',
  FATURA_KESILDI: 'common.durumFaturaKesildi',
  REDDEDILDI: 'common.durumReddedildi',
  HAZIRLANIYOR: 'common.durumHazirlaniyor',
  YOLDA: 'common.durumYolda',
  BEKLIYOR: 'common.durumBekliyor',
  PLANLANDI: 'common.durumPlanlandi',
  AKTIF: 'common.durumAktif',
  YENI: 'common.durumYeni',
  TEMAS: 'common.durumTemas',
  KAZANILDI: 'common.durumKazanildi',
  NITELIKLI: 'common.durumNitelikli',
  DONUSTURULDU: 'common.durumDonusturuldu',
  KAYBEDILDI: 'common.durumKaybedildi',
  RESMI: 'common.durumResmi',
  GAYRIRESMI: 'common.durumGayriresmi',
  DIGER: 'common.durumDiger',
  DUSUK: 'common.durumDusuk',
  ORTA: 'common.durumOrta',
  YUKSEK: 'common.durumYuksek',
  SATIS: 'common.durumSatis',
  ALIS: 'common.durumAlis'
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
  ODEME: 'Ödeme',
  SIPARIS: 'Sipariş',
  SIPARIS_VERILDI: 'Sipariş Verildi',
  TESLIM_ALINDI: 'Teslim Alındı',
  TESLIM_EDILDI: 'Teslim Edildi',
  FATURA_KESILDI: 'Fatura Kesildi',
  REDDEDILDI: 'Reddedildi',
  HAZIRLANIYOR: 'Hazırlanıyor',
  YOLDA: 'Yolda',
  BEKLIYOR: 'Bekliyor',
  PLANLANDI: 'Planlandı',
  AKTIF: 'Aktif',
  YENI: 'Yeni',
  TEMAS: 'Temas',
  KAZANILDI: 'Kazanıldı',
  NITELIKLI: 'Nitelikli',
  DONUSTURULDU: 'Dönüştürüldü',
  KAYBEDILDI: 'Kaybedildi',
  RESMI: 'Resmi',
  GAYRIRESMI: 'Gayriresmi',
  DIGER: 'Diğer',
  DUSUK: 'Düşük',
  ORTA: 'Orta',
  YUKSEK: 'Yüksek',
  SATIS: 'Satış',
  ALIS: 'Alış'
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
