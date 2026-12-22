import { createI18n } from 'vue-i18n'
import routeNamespaces from './locales/route-namespaces.json'

// Dil seçimi localStorage'da saklanır (useLocale/LANG_KEY).
// Kayıtlı değer yoksa veya desteklenmiyorsa arayüz Türkçe açılır.
export const kayitliDil = typeof localStorage !== 'undefined' && localStorage.getItem('lang') === 'en' ? 'en' : 'tr'

// index.html varsayılan olarak lang="tr" ile gelir; kullanıcı daha önce EN
// seçmişse ekran okuyucu/SEO için doğru dili ilk yüklemede de işaretle.
if (typeof document !== 'undefined') document.documentElement.setAttribute('lang', kayitliDil)

/**
 * Mesajlar paketler halinde tembel yüklenir:
 * - `core` paketi: kabuk, giriş ve ortak bileşenler (küçük, ilk yükte gelir)
 * - diğer paketler: her route yalnızca kendi namespace'lerini router guard
 *   içinde `rotaDilYukle(to)` ile yükler.
 *
 * Böylece ilk açılışta 298 KB'lik tek parça `tr.json` yerine yalnızca core
 * paketi indirilir; ham `tr.json`/`en.json` dosyaları test ve doğrulama
 * araçları için birleşik kaynak olarak korunur.
 */
const trModulleri = import.meta.glob('./locales/tr/*.json')
const enModulleri = import.meta.glob('./locales/en/*.json')

const i18n = createI18n({
  legacy: false,
  locale: kayitliDil,
  fallbackLocale: 'tr',
  messages: {}
})

const yuklenenPaketler = { tr: new Set(), en: new Set() }
const yuklenenSozler = new Map()

const paketYolu = (dil, ad) => `./locales/${dil}/${ad}.json`

function paketModulu(dil, ad) {
  const harita = dil === 'en' ? enModulleri : trModulleri
  return harita[paketYolu(dil, ad)]
}

async function paketYukle(dil, ad) {
  if (!ad) return
  if (yuklenenPaketler[dil]?.has(ad)) return
  const anahtar = `${dil}:${ad}`
  if (yuklenenSozler.has(anahtar)) return yuklenenSozler.get(anahtar)
  const yukleyici = paketModulu(dil, ad)
  if (!yukleyici) {
    // Paket dosyası yoksa route guard'ı kırmamak için sessizce geç.
    yuklenenPaketler[dil]?.add(ad)
    return
  }
  const soz = Promise.resolve()
    .then(() => yukleyici())
    .then((modul) => {
      const mesaj = modul?.default || {}
      const mevcut = i18n.global.getLocaleMessage(dil) || {}
      i18n.global.setLocaleMessage(dil, { ...mevcut, ...mesaj })
      yuklenenPaketler[dil]?.add(ad)
    })
    .catch((hata) => {
      yuklenenSozler.delete(anahtar)
      throw hata
    })
  yuklenenSozler.set(anahtar, soz)
  return soz
}

async function paketleriYukle(dil, adlar) {
  const benzersiz = [...new Set(adlar || [])]
  await Promise.all([paketYukle(dil, 'core'), ...benzersiz.map((ad) => paketYukle(dil, ad))])
}

/** Hedef dile geçerken iki dilde daha önce yüklenen tüm route paketlerini hedefe kopyalar. */
export async function dilPaketleriniHazirla(dil) {
  const hedef = dil === 'en' ? 'en' : 'tr'
  const diger = hedef === 'en' ? 'tr' : 'en'
  const birlesik = [...new Set([...(yuklenenPaketler[hedef] || []), ...(yuklenenPaketler[diger] || [])])]
    .filter((ad) => ad !== 'core')
  await paketleriYukle(hedef, birlesik)
}

/** İngilizce mesajları (gerekirse) tembel yükler ve locale'i günceller. */
export async function ingilizceYukle() {
  await dilPaketleriniHazirla('en')
  if (i18n.global.locale.value !== 'en') i18n.global.locale.value = 'en'
}

/** Başlangıç dilinin core paketini (ve kayıtlı dil EN ise EN core'unu) bir kez yükler. */
export async function dilleriYukle() {
  try {
    await paketYukle(kayitliDil, 'core')
    if (kayitliDil === 'en') {
      // Fallback 'tr' için core'u da hazır tut (küçük paket).
      await paketYukle('tr', 'core')
    }
    return i18n
  } catch (hata) {
    console.error('[RasPel] Dil paketleri yüklenemedi:', hata)
    throw hata
  }
}

/**
 * Router guard'ından çağrılır: hedef route için gerekli dil paketlerini
 * yükler. Public rotalarda ek paket yoktur (tüm anahtarlar core içindedir).
 */
export async function rotaDilYukle(to) {
  const dil = i18n.global.locale.value === 'en' ? 'en' : 'tr'
  let adlar = routeNamespaces.routes?.[to?.name]
  if (!adlar) {
    if (to?.meta?.requiresAuth !== false) adlar = routeNamespaces.all || []
    else adlar = []
  }
  await paketleriYukle(dil, adlar)
  return i18n
}

export { routeNamespaces }

export default i18n
