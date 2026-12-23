/**
 * CRM Musteri Zekasi yardimci bicimleyicileri.
 * Sayisal bicimler aktif dile gore uretilir; is mantigi icermez.
 */

export const yerelKod = (locale) => (locale === 'en' ? 'en-GB' : 'tr-TR')

const gecerliSayi = (deger) => {
  if (deger === null || deger === undefined || deger === '') return null
  const sayi = Number(deger)
  return Number.isFinite(sayi) ? sayi : null
}

/** Oran degerini yuzde metnine cevirir (or. 12.5 -> "%12,5"). */
export const yuzdeMetni = (deger, locale = 'tr') => {
  const sayi = gecerliSayi(deger)
  if (sayi === null) return '-'
  return `%${sayi.toLocaleString(yerelKod(locale), { maximumFractionDigits: 1 })}`
}

/** Gecikme oranini carpan olarak bicimler (or. 3 -> "3,0×"). */
export const carpanMetni = (deger, locale = 'tr') => {
  const sayi = gecerliSayi(deger)
  if (sayi === null) return '-'
  return `${sayi.toLocaleString(yerelKod(locale), { minimumFractionDigits: 1, maximumFractionDigits: 1 })}×`
}

/** Gün sayisini bicimler; bos degerde "-" doner. */
export const gunMetni = (deger) => {
  const sayi = gecerliSayi(deger)
  if (sayi === null) return '-'
  return String(Math.round(sayi))
}

/** Date/ISO degeri yerel offset'siz ISO tarih-saat metnine cevirir (LocalDateTime icin). */
export const yerelTarihSaatIso = (deger) => {
  if (!deger) return null
  const d = deger instanceof Date ? deger : new Date(deger)
  if (isNaN(d.getTime())) return null
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

/** Gecerli bir planlanan tarih mi? (Date veya parse edilebilir deger) */
export const tarihGecerli = (deger) => {
  if (!deger) return false
  const d = deger instanceof Date ? deger : new Date(deger)
  return !isNaN(d.getTime())
}

/** Gecmis tarihli mi? (su ana gore) */
export const gecmisTarihMi = (deger, simdi = Date.now()) => {
  if (!deger) return false
  const d = deger instanceof Date ? deger : new Date(deger)
  return !isNaN(d.getTime()) && d.getTime() < simdi
}

/** Goreli davet adresini tam URL'ye cevirir. */
export const tamUrlYap = (url, origin) => {
  if (!url) return ''
  try {
    const temel = origin || (typeof window !== 'undefined' && window.location ? window.location.origin : '')
    return new URL(url, temel).href
  } catch {
    return url
  }
}

/** Panoya kopyalar; Clipboard API yoksa/reddederse textarea + execCommand'a duser. */
export const panoyaKopyala = async (metin) => {
  if (!metin) return false
  try {
    if (typeof navigator !== 'undefined' && navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(metin)
      return true
    }
  } catch {
    /* fallback */
  }
  try {
    if (typeof document === 'undefined') return false
    const alan = document.createElement('textarea')
    alan.value = metin
    alan.setAttribute('readonly', '')
    alan.style.position = 'fixed'
    alan.style.opacity = '0'
    document.body.appendChild(alan)
    alan.select()
    const basarili = typeof document.execCommand === 'function' && document.execCommand('copy')
    document.body.removeChild(alan)
    return !!basarili
  } catch {
    return false
  }
}
