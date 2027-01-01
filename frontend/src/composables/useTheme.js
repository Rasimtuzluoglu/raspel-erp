import { ref, computed } from 'vue'

const MODE_KEY = 'raspel_erp_theme'
const COLOR_KEY = 'raspel_primary_color'
const EXPLICIT_KEY = 'raspel_primary_color_user'
const VARSAYILAN_RENK = '#0f766e'
const ESKI_VARSAYILAN = '#10b981'

/**
 * localStorage korumali erisim.
 *
 * Bu modul import edilirken (uygulama acilmadan) localStorage'a dokunuluyor.
 * Gizli mod, "site verilerini engelle" ayari veya kumelenmis iframe gibi
 * durumlarda `getItem` SecurityError firlatir; korumasiz cagri modulu patlatir
 * ve uygulama hic acilmaz (beyaz ekran). Hata yutulur, varsayilan kullanilir.
 */
function depoOku(anahtar) {
  try {
    return localStorage.getItem(anahtar)
  } catch {
    return null
  }
}

function depoYaz(anahtar, deger) {
  try {
    localStorage.setItem(anahtar, deger)
  } catch {
    /* depo kullanilamiyor: tema bu oturumda calisir, kalici olmaz */
  }
}

function depoSil(anahtar) {
  try {
    localStorage.removeItem(anahtar)
  } catch {
    /* depo kullanilamiyor */
  }
}

/**
 * Tema paletleri: kullanici renk secenekleri, ThemeSwitcher ve sirket
 * paletleri icin TEK kaynak. Sirket id'si sayisal ise `id % 6`, degilse 0.
 * palet kullanilir. Her palet `accentTokenlariniUygula` ile iki temada AA
 * kontrasta islenir.
 */
export const TEMA_PALETLERI = [
  // Sakin kurumsal paletler: tum tonlar iki temada da AA kontrast verir.
  // Sirket paleti indeksi `id % 6`; indeks 4 = varsayilan petrol aksan.
  { id: 'okyanus', accent: '#175cd3', accentHover: '#1249a8', labelKey: 'hesapAyarlari.renkOkyanus' },
  { id: 'mor', accent: '#6941c6', accentHover: '#55309e', labelKey: 'hesapAyarlari.renkAsilMor' },
  { id: 'pembe', accent: '#be185d', accentHover: '#9d174d', labelKey: 'hesapAyarlari.renkPembe' },
  { id: 'amber', accent: '#b54708', accentHover: '#93370d', labelKey: 'hesapAyarlari.renkAmber' },
  { id: 'petrol', accent: '#0f766e', accentHover: '#0d9488', labelKey: 'hesapAyarlari.renkPetrol' },
  { id: 'turkuaz', accent: '#0e7090', accentHover: '#155e75', labelKey: 'hesapAyarlari.renkTurkuaz' }
]

export const SIRKET_PALETLERI = TEMA_PALETLERI.map(({ accent, accentHover }) => ({
  accent,
  accentHover
}))

/** Varsayilan palet (petrol) indeksi; kod bos/eslesmeyen durumlar icin. */
const VARSAYILAN_PALET_INDEKSI = Math.max(
  0,
  SIRKET_PALETLERI.findIndex((p) => p.accent === VARSAYILAN_RENK)
)

/**
 * Sirket id'sinden palet indeksi turetir. Saf yardimci: AppKabuk ve giris
 * ekrani ayni kurali paylasir. Sayisal olamayan veya bos id 0'a duser.
 */
export function sirketPaletIndeksi(sirketId) {
  if (sirketId == null) return 0
  const sayi = Number(sirketId)
  if (!Number.isFinite(sayi)) return 0
  return Math.abs(Math.trunc(sayi)) % SIRKET_PALETLERI.length
}

const mode = ref(depoOku(MODE_KEY) || 'light')

// Eski varsayılan renk kayıtlıysa (kullanıcı seçimi yoksa) yeni varsayılana taşı.
let kayitliRenk = depoOku(COLOR_KEY)
if (kayitliRenk && kayitliRenk.toLowerCase() === ESKI_VARSAYILAN) {
  kayitliRenk = VARSAYILAN_RENK
  depoYaz(COLOR_KEY, kayitliRenk)
}
// Eski surumler initTheme icinde varsayilani COLOR_KEY'e yaziyordu; bu,
// App.vue'nun sirket paletini hep bloke etmesine yol aciyordu. Explicit
// isaret yoksa varsayilan degeri override sayma; ozel rengi ise kullanici
// secimi olarak migrate et.
if (kayitliRenk && depoOku(EXPLICIT_KEY) !== '1') {
  if (kayitliRenk.toLowerCase() === VARSAYILAN_RENK) {
    depoSil(COLOR_KEY)
    kayitliRenk = null
  } else {
    depoYaz(EXPLICIT_KEY, '1')
  }
}
const accentColor = ref(kayitliRenk || VARSAYILAN_RENK)
// Aktif accent, kullanici rengi VEYA gecici sirket paleti olabilir. Tema
// degisiminde bu accent yeniden uygulanir; accentColor her zaman kullanici
// secimini temsil eder.
let aktifAksan = { hex: accentColor.value, hover: null }
// Ekrana gercekten uygulanan aksan (kullanici rengi veya sirket paleti).
// `accentColor` yalnizca kullanici tercihini tutar; sirket paleti onu ezmeden
// `--accent` token'ini degistirebilir. UI aktif isareti bunu izlemelidir.
const etkinAksan = ref(accentColor.value)

let systemMedia = null
let mediaHandler = null

function systemTercihiKaranlik() {
  try {
    return !!(window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches)
  } catch {
    return false
  }
}

function applyMode(m) {
  let etkin = m
  if (m === 'system') {
    etkin = systemTercihiKaranlik() ? 'dark' : 'light'
  } else {
    etkin = m === 'light' ? 'light' : 'dark'
  }
  mode.value = m === 'system' ? 'system' : etkin
  const root = document.documentElement
  root.setAttribute('data-theme', etkin)
  root.classList.toggle('p-dark', etkin === 'dark')
  root.style.colorScheme = etkin === 'dark' ? 'dark' : 'light'
  depoYaz(MODE_KEY, mode.value)
  temaRengiSenkron(etkin)
  // Tema değişince aksan metni yeniden hesaplanır (inline token güncel kalır).
  // Tema degisince accent token'lari yeniden hesaplanir; yalniz
  // --accent-text degil, PrimeVue hover/active tonlari da guncellenir.
  accentTokenlariniUygula(aktifAksan.hex, { hover: aktifAksan.hover, kalici: false })
}

/**
 * PWA/mobil tarayici chrome rengini (adres cubugu, durum cubugu) uygulama temasiyla
 * senkronlar. Boylece PWA'da yukleniyor ekrani/splash ve cerceve, masaustundeki
 * uygulama gorunumuyle ayni zemini kullanir.
 */
function temaRengiSenkron(etkinTema) {
  try {
    const renk = etkinTema === 'light' ? '#f5f7fa' : '#0f172a'
    let meta = document.querySelector('meta[name="theme-color"]:not([media])')
    if (!meta) {
      // media'li eski meta etiketlerini kaldir; tek otorite runtime deger olsun.
      document.querySelectorAll('meta[name="theme-color"]').forEach((m) => m.remove())
      meta = document.createElement('meta')
      meta.setAttribute('name', 'theme-color')
      document.head.appendChild(meta)
    }
    meta.setAttribute('content', renk)
  } catch {
    /* yoksay */
  }
}

/** Aksan renginin parlaklığına göre okunabilir metin/ikon rengi döndürür. */
function kontrastRengi(hex) {
  const dizi = hexDizi(hex)
  if (!dizi) return '#ffffff'
  // Eski 0.6 parlaklik esigi #14b8a6 gibi orta tonlarda beyaz metni seciyor
  // ve 2.49:1 kaliyordu. Once tercih edilen koyu/acik tonlari, ikisi de
  // yetmiyorsa saf siyahi dene (or. #8b5cf6 -> siyah 4.96:1).
  for (const aday of ['#0f172a', '#ffffff', '#000000']) {
    if (kontrastOrani(hex, aday) >= 4.5) return aday
  }
  return kontrastOrani(hex, '#0f172a') > kontrastOrani(hex, '#ffffff') ? '#0f172a' : '#ffffff'
}

/** `#rrggbb` rengini "r, g, b" biçimine çevirir; geçersizse null döner. */
function hexToRgb(hex) {
  try {
    const h = String(hex).replace('#', '')
    if (h.length !== 6) return null
    const r = parseInt(h.substring(0, 2), 16)
    const g = parseInt(h.substring(2, 4), 16)
    const b = parseInt(h.substring(4, 6), 16)
    if ([r, g, b].some((n) => Number.isNaN(n))) return null
    return `${r}, ${g}, ${b}`
  } catch {
    return null
  }
}

/** `#rrggbb` -> [r, g, b]; geçersizse null. */
function hexDizi(hex) {
  try {
    const h = String(hex).replace('#', '')
    if (h.length !== 6) return null
    const dizi = [0, 2, 4].map((i) => parseInt(h.substring(i, i + 2), 16))
    return dizi.some((n) => Number.isNaN(n)) ? null : dizi
  } catch {
    return null
  }
}

function rgbHex(dizi) {
  return '#' + dizi.map((v) => Math.round(v).toString(16).padStart(2, '0')).join('')
}

function karistir(a, b, oran) {
  return a.map((v, i) => v + (b[i] - v) * oran)
}

/** WCAG bağıl parlaklık (0-1). */
function parlaklik(rgb) {
  const kanal = (v) => {
    const s = v / 255
    return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4)
  }
  return 0.2126 * kanal(rgb[0]) + 0.7152 * kanal(rgb[1]) + 0.0722 * kanal(rgb[2])
}

/** İki rengin WCAG kontrast oranı (1-21); geçersiz renkte 0. */
export function kontrastOrani(hexA, hexB) {
  const a = hexDizi(hexA)
  const b = hexDizi(hexB)
  if (!a || !b) return 0
  const [l1, l2] = [parlaklik(a), parlaklik(b)].sort((x, y) => y - x)
  return (l1 + 0.05) / (l2 + 0.05)
}

/**
 * Marka renginden küçük metin için WCAG-güvenli bir ton üretir.
 *
 * Hedef zemin `--accent-soft-strong` ile aynı: `%28 aksan + kart` karışımı
 * (aktif çip / rozet). Daha önce `%18` hedefleniyordu; aktif çiplerin zemini
 * `%28` olduğu için açık temada marka rengine yakın tonlar 4.09:1'de kalıyordu.
 * Koyu temada beyaza, açık temada siyaha doğru ikili aramayla >= 5:1 aranır.
 */
export function aksanMetinRengi(hex, koyu) {
  const taban = hexDizi(hex)
  if (!taban) return koyu ? '#2dd4bf' : '#115e59'
  const kart = koyu ? [22, 32, 51] : [255, 255, 255]
  const zemin = rgbHex(karistir(kart, taban, 0.28))
  if (kontrastOrani(hex, zemin) >= 5) return hex
  const hedef = koyu ? [255, 255, 255] : [0, 0, 0]
  let alt = 0
  let ust = 1
  for (let i = 0; i < 12; i += 1) {
    const oran = (alt + ust) / 2
    const deneme = rgbHex(karistir(taban, hedef, oran))
    if (kontrastOrani(deneme, zemin) >= 5) ust = oran
    else alt = oran
  }
  return rgbHex(karistir(taban, hedef, ust))
}

/** Metin rengine gore kontrasti artiran yonde ton uretir. */
function turetilmisTon(hex, metinRengi, oran) {
  const dizi = hexDizi(hex)
  if (!dizi) return hex
  const hedef = metinRengi === '#ffffff' ? [0, 0, 0] : [255, 255, 255]
  return rgbHex(karistir(dizi, hedef, oran))
}

/** Verilen hover tonu metinle AA vermiyorsa guvenli turetilmis tonu kullan. */
function okunabilirTon(aday, taban, metinRengi, oran) {
  if (aday && hexDizi(aday) && kontrastOrani(aday, metinRengi) >= 4.5) return aday
  return turetilmisTon(taban, metinRengi, oran)
}

/**
 * Accent ile ilgili TUM token'lari tek yerden uygular.
 *
 * - `kalici: true` yalnizca kullanici seciminde (applyColor) kullanilir;
 *   localStorage ve accentColor guncellenir.
 * - `applySirketPaleti` `kalici: false` ile cagirir; kullanici secimini
 *   ezmez, sirket paletini tema degisiminde yeniden uygulanabilir kilar.
 */
function accentTokenlariniUygula(hex, { hover = null, kalici = false } = {}) {
  if (!hexDizi(hex)) return false
  const koyu = document.documentElement.getAttribute('data-theme') !== 'light'
  const metinRengi = kontrastRengi(hex)
  const accentText = aksanMetinRengi(hex, koyu)
  const hoverRenk = okunabilirTon(hover, hex, metinRengi, 0.14)
  const aktifRenk = turetilmisTon(hex, metinRengi, 0.24)
  const rgb = hexToRgb(hex)
  const odakHalkasi = rgb ? `rgba(${rgb}, 0.42)` : hex

  const style = document.documentElement.style
  style.setProperty('--accent', hex)
  style.setProperty('--accent-hover', hoverRenk)
  style.setProperty('--accent-text', accentText)
  style.setProperty('--accent-contrast', metinRengi)
  style.setProperty('--primary-color', hex)
  style.setProperty('--primary-color-hover', hoverRenk)
  if (rgb) {
    style.setProperty('--accent-soft', `rgba(${rgb}, 0.18)`)
    style.setProperty('--accent-soft-strong', `rgba(${rgb}, 0.28)`)
    style.setProperty('--accent-border', `rgba(${rgb}, 0.42)`)
  }

  // PrimeVue semantic + primary button token'lari. Hover/active zeminleri
  // metin rengiyle AA veren tonlardan secilir.
  style.setProperty('--p-primary-color', hex)
  style.setProperty('--p-primary-contrast-color', metinRengi)
  style.setProperty('--p-primary-hover-color', hoverRenk)
  style.setProperty('--p-primary-active-color', aktifRenk)
  style.setProperty('--p-focus-ring-color', odakHalkasi)
  style.setProperty('--p-button-primary-background', hex)
  style.setProperty('--p-button-primary-border-color', hex)
  style.setProperty('--p-button-primary-hover-background', hoverRenk)
  style.setProperty('--p-button-primary-active-background', aktifRenk)
  style.setProperty('--p-button-primary-color', metinRengi)
  style.setProperty('--p-button-primary-focus-ring-color', odakHalkasi)

  // Tema degisiminde yeniden uygulanacak aktif accent. Kullanici renginde
  // hover null kalir; her temada yeniden turetilir.
  aktifAksan = { hex, hover: hover && hexDizi(hover) ? hover : null }
  etkinAksan.value = hex

  if (kalici) {
    accentColor.value = hex
    depoYaz(COLOR_KEY, hex)
    // Bu isaret, initTheme'in yazdigi varsayilan ile kullanici secimini ayirir.
    depoYaz(EXPLICIT_KEY, '1')
  }
  return true
}

/** Kullanici secimi: tokenlari uygular ve kalici hale getirir. */
function applyColor(hex) {
  return accentTokenlariniUygula(hex, { kalici: true })
}

/** Sirket paleti: tokenlari uygular; localStorage/accentColor'a dokunmaz. */
function applySirketPaleti(hex, hover) {
  return accentTokenlariniUygula(hex, { hover, kalici: false })
}

/** Kullanici acikca renk sectiyse sirket/varsayilan paletler onu ezmemeli. */
function kullaniciRengiExplicit() {
  return depoOku(EXPLICIT_KEY) === '1'
}

function paletIndeksiIcerideUygula(indeks) {
  if (indeks == null) return false
  const sayi = Number(indeks)
  if (!Number.isInteger(sayi) || sayi < 0 || sayi >= SIRKET_PALETLERI.length) return false
  const palet = SIRKET_PALETLERI[sayi]
  return applySirketPaleti(palet.accent, palet.accentHover)
}

/** Sirket id'sine gore paleti uygular (kalici degil). Explicit kullanici rengi varsa dokunmaz. */
function sirketPaletiUygula(sirketId) {
  if (sirketId == null) return false
  if (kullaniciRengiExplicit()) return false
  return paletIndeksiIcerideUygula(sirketPaletIndeksi(sirketId))
}

/** Sunucudan gelen palet indeksini uygular. Explicit kullanici rengi varsa dokunmaz. */
function paletIndeksiUygula(indeks) {
  if (kullaniciRengiExplicit()) return false
  return paletIndeksiIcerideUygula(indeks)
}

/** Varsayilan (petrol) palete doner. Explicit kullanici rengi varsa dokunmaz. */
function varsayilanPaletUygula() {
  if (kullaniciRengiExplicit()) return false
  return paletIndeksiIcerideUygula(VARSAYILAN_PALET_INDEKSI)
}

function initTheme() {
  try {
    if (window.matchMedia) {
      systemMedia = window.matchMedia('(prefers-color-scheme: dark)')
      if (systemMedia && systemMedia.addEventListener && !mediaHandler) {
        mediaHandler = () => {
          if (mode.value === 'system') applyMode('system')
        }
        systemMedia.addEventListener('change', mediaHandler)
      }
    }
  } catch {
    /* matchMedia desteklenmiyor */
  }
  // applyMode aktif accent'i (kullanici rengi veya sirket paleti) uygular.
  // Burada ayrica accentColor'a donmek, AppSidebar/ThemeSwitcher gibi
  // bilesenler initTheme'i tekrar cagirdiginda sirket paletini ezerdi.
  // Persist yalnizca kullanici applyColor cagirdiginda olur.
  applyMode(mode.value)
}

/**
 * matchMedia 'change' listener'ini kaldirir (component unmount temizligi).
 * Birden fazla component initTheme cagirsa da tek listener eklenir; dispose
 * sonrasi yeniden initTheme cagrilirsa listener tekrar eklenir.
 */
function disposeTheme() {
  try {
    if (systemMedia && mediaHandler && systemMedia.removeEventListener) {
      systemMedia.removeEventListener('change', mediaHandler)
    }
  } catch {
    /* matchMedia desteklenmiyor */
  }
  mediaHandler = null
}

const isDark = computed(() => {
  if (mode.value === 'system') return systemTercihiKaranlik()
  return mode.value === 'dark'
})

export function useTheme() {
  return {
    mode,
    isDark,
    accentColor,
    etkinAksan,
    applyMode,
    applyColor,
    applySirketPaleti,
    sirketPaletiUygula,
    paletIndeksiUygula,
    varsayilanPaletUygula,
    initTheme,
    disposeTheme
  }
}
