/**
 * Grafik ve KPI renk paleti (tek otorite).
 *
 * Chart.js ve KpiKart renk değerleri CSS değişkeni okuyamaz (dataset'e somut
 * renk gerekir). Bu yüzden token'ların hex karşılıkları burada tutulur; her
 * değer `app.css` semantik token'ı ile birebir aynıdır (test bunu doğrular).
 * Yeni bir grafik rengi gerekiyorsa önce app.css token'ı, sonra buradaki kayıt
 * eklenir.
 */

export const GRAFIK = {
  mavi: '#3b82f6',
  yesil: '#10b981',
  amber: '#f59e0b',
  amberAcik: '#fbbf24',
  kirmizi: '#ef4444',
  mor: '#8b5cf6',
  teal: '#14b8a6',
  gri: '#64748b',
  camgobegi: '#06b6d4',
  lime: '#a3e635'
}

/** Çok serili grafiklerde sabit sıra (renk körlüğü için ayrışan tonlar). */
export const SERI = [
  GRAFIK.mavi,
  GRAFIK.yesil,
  GRAFIK.amber,
  GRAFIK.mor,
  GRAFIK.kirmizi,
  GRAFIK.camgobegi,
  GRAFIK.lime
]

/** Durum → renk eşlemesi (KPI/rozet/grafik ortak). */
export const DURUM_RENK = {
  basarili: GRAFIK.yesil,
  uyari: GRAFIK.amber,
  hata: GRAFIK.kirmizi,
  bilgi: GRAFIK.mavi,
  notr: GRAFIK.gri
}

/**
 * Tema duyarli grafik paleti sozlesmesi.
 *
 * Rapor grafikleri sabit hex yerine bu CSS degiskenlerini okur; boylece hem
 * dark/light hem tenant aksani degisince palet kendiliginden uyum saglar.
 * `GRAFIK` sabitleri yalnizca CSS degiskeni okunamayan ortamlar (SSR/test)
 * icin yedek degerdir; mevcut tuketiciler bozulmadan kullanilabilir.
 */
export const GRAFIK_TOKENLARI = {
  mavi: '--info',
  yesil: '--success',
  amber: '--warning',
  amberAcik: '--warning',
  kirmizi: '--danger',
  mor: '--purple',
  teal: '--accent',
  gri: '--text-muted',
  camgobegi: '--accent',
  lime: '--success'
}

export const GRAFIK_SERI_TOKENLARI = [
  '--info',
  '--success',
  '--warning',
  '--purple',
  '--danger',
  '--accent',
  '--text-muted'
]

export const DURUM_TOKENLARI = {
  basarili: '--success',
  uyari: '--warning',
  hata: '--danger',
  bilgi: '--info',
  notr: '--text-muted'
}

function cssDegiskenOku(token, yedek) {
  if (typeof document === 'undefined' || !document.documentElement || typeof getComputedStyle !== 'function') {
    return yedek
  }
  const deger = getComputedStyle(document.documentElement).getPropertyValue(token)
  return (deger && deger.trim()) || yedek
}

/**
 * CSS degiskenlerinden cozulmus tema grafik paletini uretir.
 * `oku(token, yedek)` enjekte edilebilir; testler ve SSR icin saftir.
 */
export function temaGrafikPaleti(oku = cssDegiskenOku) {
  const renkler = {}
  for (const [anahtar, token] of Object.entries(GRAFIK_TOKENLARI)) {
    renkler[anahtar] = oku(token, GRAFIK[anahtar])
  }
  const seri = GRAFIK_SERI_TOKENLARI.map((token, index) => oku(token, SERI[index] || GRAFIK.gri))
  const durum = {}
  for (const [anahtar, token] of Object.entries(DURUM_TOKENLARI)) {
    durum[anahtar] = oku(token, DURUM_RENK[anahtar] || GRAFIK.gri)
  }
  return { renkler, seri, durum }
}
