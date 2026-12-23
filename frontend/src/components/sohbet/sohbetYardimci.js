/**
 * Sohbet genisletme yardimcilari. Yalnizca Sohbet lazy chunk'inda kullanilir.
 */

/** XSS/gizlilik korumasi: yalnizca kendi yukleme yolumuz ve blob URL'ler. */
export const guvenliDosyaUrl = (url) => {
  const u = String(url || '').trim()
  return u.startsWith('/api/uploads/') || u.startsWith('blob:') ? u : null
}

export const resimMi = (url) => /\.(png|jpe?g|gif|webp|bmp)$/i.test(url || '')

export const sesMi = (url) => /\.(webm|ogg|mp3|m4a|wav)$/i.test(url || '')

export const formatBoyut = (boyut) => {
  const n = Number(boyut)
  if (!Number.isFinite(n) || n < 0) return '-'
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / (1024 * 1024)).toFixed(1)} MB`
}

/** Milisaniyeyi m:ss bicimine cevirir. */
export const formatSure = (ms) => {
  const toplam = Math.max(0, Math.round(Number(ms || 0) / 1000))
  const dk = Math.floor(toplam / 60)
  const sn = toplam % 60
  return `${dk}:${String(sn).padStart(2, '0')}`
}

/** Dosya turu/mime icin primeicon sinifi. */
export const dosyaIkonu = (tur, mime) => {
  const t = String(tur || '').toUpperCase()
  if (t === 'GORSEL' || String(mime || '').startsWith('image/')) return 'pi pi-image'
  if (t === 'SESLI' || String(mime || '').startsWith('audio/')) return 'pi pi-microphone'
  if (t === 'PDF' || String(mime || '').includes('pdf')) return 'pi pi-file-pdf'
  if (t === 'BELGE') return 'pi pi-file-word'
  return 'pi pi-file'
}

/** Yalnizca uygulama ici mutlak yol baglanti olarak kullanilabilir. */
export const guvenliBaglamUrl = (url) => {
  const u = String(url || '').trim()
  if (!u.startsWith('/') || u.startsWith('//')) return null
  return u
}
