/**
 * Rota erisim yardimcisi — CTA/menu gorunurlugu icin router guard'inin
 * izin/rol/saha kurallarinin hafif karsiligi.
 *
 * Tek kaynak: navigasyon registry'si (NAV_OGELERI), Ayarlar yonetim
 * baglantilari ve rotaMeta izin haritasi. Router bu kapsamlari ayni
 * dosyadan alir; boylece menu/CTA ile rota korumasi ayrisamaz.
 */
import { NAV_OGELERI } from './navigasyon.js'
import { YONETIM_BAGLANTILARI } from './ayarlar.js'
import { ROTA_IZINLERI } from './rotaMeta.js'

/** Saha kullanicisinin erisebildigi yollar (router guard ile ayni). */
export const SAHA_IZINLI_YOLLAR = new Set([
  '/', // Dashboard; kendi icinde portale yonlendirir
  '/saha-portali',
  '/stoklar',
  '/sohbet',
  '/ajanda',
  '/belgeler',
  '/arsiv',
  '/notlar',
  '/hesap-ayarlari',
  '/durum',
  '/yasal'
])

/** Soforun erisebildigi yollar (router guard ile ayni). */
export const SOFOR_IZINLI_YOLLAR = new Set([
  '/saha-portali',
  '/sohbet',
  '/notlar',
  '/belgeler',
  '/arsiv',
  '/hesap-ayarlari',
  '/durum',
  '/yasal'
])

/** Soforun erismedigi ama yonlendirildigi yollar (router guard ile ayni). */
export const SOFOR_YONLENDIRME_YOLLARI = {
  '/': '/saha-portali',
  '/teslimatlar': '/saha-portali'
}

/** Onboarding adimlarinin hedef rotalari (Dashboard + Onboarding ortak). */
export const ONBOARDING_ADIM_YOLLARI = ['/sirketler', '/cari-hesaplar', '/stoklar', '/faturalar']

/** Kayitli kurallar: NAV registry + Ayarlar > Yonetim baglantilari. */
const KURAL_HARITASI = new Map()
for (const oge of NAV_OGELERI) {
  KURAL_HARITASI.set(oge.path, {
    admin: oge.admin === true,
    roller: Array.isArray(oge.roller) ? oge.roller : null,
    permission: oge.permission || null
  })
}
for (const baglanti of YONETIM_BAGLANTILARI) {
  if (KURAL_HARITASI.has(baglanti.yol)) continue
  KURAL_HARITASI.set(baglanti.yol, {
    admin: baglanti.admin === true,
    roller: Array.isArray(baglanti.roller) ? baglanti.roller : null,
    permission: baglanti.permission || null
  })
}
// Registry'de olmayan ama meta izni tanimli rotalar (or. dinamik detaylar).
for (const [yol, izin] of Object.entries(ROTA_IZINLERI)) {
  if (KURAL_HARITASI.has(yol)) continue
  KURAL_HARITASI.set(yol, {
    admin: izin[2] === 1,
    roller: Array.isArray(izin[1]) ? izin[1] : null,
    permission: izin[0] || null
  })
}

const UZUN_YOLLAR = [...KURAL_HARITASI.keys()].sort((a, b) => b.length - a.length)

/** Serbest yollar (profil alias'i, QR onay, public anket, musteri destek portali, canli destek, public imza, public teklif). */
const serbestYol = (path) =>
  path.startsWith('/profil') ||
  path.startsWith('/qr-onay') ||
  path.startsWith('/anket/') ||
  path.startsWith('/destek/talep/') ||
  path.startsWith('/imza/') ||
  path.startsWith('/tedarik/teklif/') ||
  path === '/canli-destek'

/** `/faturalar/yeni` ve `/faturalar/:id/duzenle` yazma izni ister. */
const faturaFormYolu = (path) =>
  path === '/faturalar/yeni' || /^\/faturalar\/[^/]+\/duzenle$/.test(path)

/**
 * Kullanici (veya authStore) verilen path'e gidebilir mi?
 *
 * `authStore` yoksa/kullanicisi henuz yuklenmediyse true doner: izole test
 * mount'lari ve ilk kare mevcut gorunumu korur. Gercek uygulamada Dashboard
 * yalniz oturum acikken render edilir.
 */
export function rotaErisilebilirMi(authStore, path) {
  const hamYol = String(path || '/').split('?')[0].split('#')[0] || '/'
  if (!authStore || !authStore.kullanici) return true

  const rol = authStore.kullanici.role
  const admin = authStore.isAdmin === true || rol === 'ADMIN'

  const hasPermission = (kod) => {
    if (!kod) return true
    if (admin) return true
    if (typeof authStore.hasPermission === 'function') return authStore.hasPermission(kod)
    if (Array.isArray(authStore.yetkiler) && authStore.yetkiler.length > 0) {
      return authStore.yetkiler.includes(kod)
    }
    return true
  }

  // Saha / sofor: router guard'inda izin kontrolunden once beyaz liste calisir.
  if (authStore.isSaha || authStore.isDriver) {
    if (serbestYol(hamYol)) return true
    if (authStore.isDriver) {
      if (SOFOR_YONLENDIRME_YOLLARI[hamYol]) return false
      return SOFOR_IZINLI_YOLLAR.has(hamYol)
    }
    return SAHA_IZINLI_YOLLAR.has(hamYol)
  }

  if (hamYol === '/') return true
  // Public sayfalar (/destek/talep/:token, /canli-destek) izin istemez; aksi
  // halde `/destek` onek kurali portali DESTEK_READ'e baglardi.
  if (serbestYol(hamYol)) return true

  if (faturaFormYolu(hamYol)) return hasPermission('FATURA_WRITE')

  let kural = KURAL_HARITASI.get(hamYol)
  if (!kural) {
    const onek = UZUN_YOLLAR.find((yol) => hamYol.startsWith(`${yol}/`))
    if (onek) kural = KURAL_HARITASI.get(onek)
  }
  if (!kural) return true

  if (kural.admin && !admin) return false
  if (kural.roller && !kural.roller.includes(rol)) return false
  if (kural.permission && !hasPermission(kural.permission)) return false
  return true
}

/**
 * Onboarding adimlarindan en az biri kullanici icin erisilebilir mi?
 */
export function onboardingAdimiVarMi(authStore) {
  return ONBOARDING_ADIM_YOLLARI.some((yol) => rotaErisilebilirMi(authStore, yol))
}
