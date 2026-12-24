/**
 * Sistem Merkezi yardimcilari: JSON diff, hassas alan maskeleme, CSV ve
 * bicimlendirme. Saf fonksiyonlardir; test edilebilirlik icin ayri tutulur.
 */

export const HASSAS_ALAN_DESENI =
  /(sifre|password|secret|token|apikey|api_key|authorization|tckn|tcno|iban|kart|cvv|private)/i

export const jsonDegerCoz = (deger) => {
  if (deger == null || deger === '') return null
  if (typeof deger === 'object') return deger
  if (typeof deger !== 'string') return deger
  const metin = deger.trim()
  if (!metin) return null
  try {
    return JSON.parse(metin)
  } catch {
    return deger
  }
}

export const jsonYaz = (deger) => {
  const cozulmus = jsonDegerCoz(deger)
  if (cozulmus == null) return ''
  if (typeof cozulmus === 'string') return cozulmus
  try {
    return JSON.stringify(cozulmus, null, 2)
  } catch {
    return String(cozulmus)
  }
}

const esitMi = (a, b) => {
  try {
    return JSON.stringify(a) === JSON.stringify(b)
  } catch {
    return String(a) === String(b)
  }
}

export const hassasAlanMi = (alan) => HASSAS_ALAN_DESENI.test(String(alan || ''))

export const alanDegeriGoster = (deger, alan) => {
  if (hassasAlanMi(alan) && deger != null && deger !== '') return '***'
  if (deger == null || deger === '') return '-'
  if (typeof deger === 'object') {
    try {
      return JSON.stringify(deger)
    } catch {
      return String(deger)
    }
  }
  return String(deger)
}

/**
 * Eski/yeni JSON degerlerinden alan bazli diff uretir.
 * Donen satirlar: { alan, eski, yeni, degisti, hassas }.
 * Nesne olmayan degerlerde tek satir (`deger`) dondurur.
 */
export const alanDiffOlustur = (eskiDeger, yeniDeger, degisenAlanlar = null) => {
  const eski = jsonDegerCoz(eskiDeger)
  const yeni = jsonDegerCoz(yeniDeger)
  const anahtar = (deger) =>
    deger && typeof deger === 'object' && !Array.isArray(deger) ? Object.keys(deger) : null
  const eskiAnahtarlar = anahtar(eski)
  const yeniAnahtarlar = anahtar(yeni)

  if (!eskiAnahtarlar && !yeniAnahtarlar) {
    const a = eski
    const b = yeni
    const degisti = !esitMi(a, b)
    return [{ alan: 'deger', eski: alanDegeriGoster(a, ''), yeni: alanDegeriGoster(b, ''), degisti, hassas: false }]
  }

  const alanlar = []
  const gorulen = new Set()
  for (const k of [...(eskiAnahtarlar || []), ...(yeniAnahtarlar || [])]) {
    if (gorulen.has(k)) continue
    gorulen.add(k)
    alanlar.push(k)
  }

  const liste = Array.isArray(degisenAlanlar)
    ? degisenAlanlar
    : (() => {
        const coz = jsonDegerCoz(degisenAlanlar)
        return Array.isArray(coz) ? coz : null
      })()

  const satirlar = alanlar.map((alan) => {
    const a = eski && typeof eski === 'object' ? eski[alan] : undefined
    const b = yeni && typeof yeni === 'object' ? yeni[alan] : undefined
    return {
      alan,
      eski: alanDegeriGoster(a, alan),
      yeni: alanDegeriGoster(b, alan),
      degisti: !esitMi(a, b),
      hassas: hassasAlanMi(alan)
    }
  })

  if (liste && liste.length) {
    const kume = new Set(liste.map(String))
    for (const satir of satirlar) {
      if (kume.has(satir.alan)) satir.degisti = true
    }
  }
  return satirlar
}

/** CSV alan kacislamasi (noktali virgul ayirici, TR Excel uyumlu). */
export const csvHucre = (deger) => {
  if (deger == null) return ''
  const metin = typeof deger === 'object' ? JSON.stringify(deger) : String(deger)
  if (/[";\n\r]/.test(metin)) return `"${metin.replace(/"/g, '""')}"`
  return metin
}

export const csvOlustur = (kolonlar, satirlar) => {
  const baslik = kolonlar.map((k) => csvHucre(k.baslik)).join(';')
  const govde = satirlar.map((satir) => kolonlar.map((k) => csvHucre(k.deger(satir))).join(';'))
  return [baslik, ...govde].join('\r\n')
}

export const csvIndir = (dosyaAdi, icerik) => {
  try {
    const blob = new Blob(['\uFEFF' + icerik], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = dosyaAdi
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    setTimeout(() => URL.revokeObjectURL(url), 1000)
    return true
  } catch {
    return false
  }
}

export const boyutFormatla = (bayt) => {
  if (bayt == null || Number.isNaN(Number(bayt))) return '-'
  const b = Number(bayt)
  if (b >= 1024 ** 3) return `${(b / 1024 ** 3).toFixed(2)} GB`
  if (b >= 1024 ** 2) return `${(b / 1024 ** 2).toFixed(1)} MB`
  if (b >= 1024) return `${(b / 1024).toFixed(0)} KB`
  return `${b} B`
}

export const sureFormatla = (ms) => {
  if (ms == null || Number.isNaN(Number(ms))) return '-'
  const sn = Math.max(0, Math.floor(Number(ms) / 1000))
  if (sn < 60) return `${sn} sn`
  const dk = Math.floor(sn / 60)
  if (dk < 60) return `${dk} dk`
  const sa = Math.floor(dk / 60)
  if (sa < 24) return `${sa} sa ${dk % 60} dk`
  return `${Math.floor(sa / 24)} gun ${sa % 24} sa`
}

export const hataMesajiAl = (err, yedek = '') =>
  err?.response?.data?.message || err?.response?.data?.error || err?.message || yedek

/** Denetim olayi / degisiklik gibi kayitlar icin ortak tarih alani. */
export const kayitTarihi = (kayit) =>
  kayit?.tarih || kayit?.olusturmaTarihi || kayit?.zaman || null
