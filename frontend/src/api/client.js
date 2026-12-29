import axios from 'axios'
import { reactive } from 'vue'
import i18n from '../i18n.js'
import { hataRaporla } from '../utils/hataRaporlamaKancasi.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

export const networkStatus = reactive({
  online: navigator.onLine,
  showBanner: false,
  // Tarayici "online" dese bile sunucuya ulasilamiyor olabilir (kapali port,
  // bozuk DNS, gateway). Bu bayrak ayri tutulur; online bayragini yalanla
  // cevrimdisi saymamak icin.
  sunucuyaUlasilamiyor: false
})

window.addEventListener('online', () => {
  networkStatus.online = true
  networkStatus.sunucuyaUlasilamiyor = false
  networkStatus.showBanner = false
})
window.addEventListener('offline', () => {
  networkStatus.online = false
  networkStatus.showBanner = true
})
window.addEventListener('focus', () => {
  if (navigator.onLine) networkStatus.showBanner = false
})

const VARSAYILAN_TIMEOUT_MS = 30000
// PDF/Excel/rapor üretimi sunucuda senkrondur (byte[] bellekte üretilir) ve veri
// hacmine göre dakikalar sürebilir. 30 sn'lik global timeout bu istekleri
// İSTEMCİDE iptal ediyordu: kullanıcı hata görüyor, sunucu ise işi
// tamamlamaya devam ediyor — kullanıcı tekrar denediğinde iş yükü ikiye
// katlanıyordu. Bu yüzden bu uçlara daha uzun süre tanınır.
const UZUN_ISLEM_TIMEOUT_MS = 180000
const UZUN_ISLEM_YOL_DESENI = /(^|\/)(exports?|raporlar?|rapor|belge|pdf|excel|backups)(\/|$)/
// CSV içe aktarma büyük dosyalarda sunucuda dakikalarca sürebilir (satırlar
// parçalar halinde işlenir); 30 sn'lik varsayılan istemci tarafında iptal eder.
const IMPORT_TIMEOUT_MS = 300000
const IMPORT_YOL_DESENI = /(^|\/)import(\/|$)/

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: VARSAYILAN_TIMEOUT_MS,
  withCredentials: true,
  // CSRF: sunucunun XSRF-TOKEN cerezini X-XSRF-TOKEN basligi olarak gonder.
  withXSRFToken: true,
  headers: {
    'Content-Type': 'application/json'
  }
})

// Hafif idempotent istek tekrarı (axios-retry yerine): ağ/5xx hatalarında
// GET/HEAD/OPTIONS/PUT/DELETE en fazla 2 kez, artan gecikmeyle denenir.
// POST/PATCH tekrarı finansal belgelerin mükerrer oluşmasına yol açabileceği
// için kapsam dışıdır.
const YENIDEN_DENEN_METOTLAR = ['get', 'head', 'options', 'put', 'delete']
const MAKS_TEKRAR = 2
apiClient.interceptors.response.use(
  (yanit) => yanit,
  (hata) => {
    const config = hata?.config
    if (!config) return Promise.reject(hata)
    const metot = (config.method || 'get').toLowerCase()
    const denenebilir = YENIDEN_DENEN_METOTLAR.includes(metot)
    const geciciHata = !hata.response || hata.response.status >= 500
    const sayi = config.__tekrarSayisi || 0
    if (!denenebilir || !geciciHata || sayi >= MAKS_TEKRAR) return Promise.reject(hata)
    config.__tekrarSayisi = sayi + 1
    const gecikme = config.__tekrarSayisi * 1000
    console.warn(`API retry (${config.__tekrarSayisi}/2):`, config.url)
    return new Promise((coz) => setTimeout(coz, gecikme)).then(() => apiClient(config))
  }
)

const CIHAZ_ID_ANAHTARI = 'raspel_device_id'
const CIHAZ_AD_ANAHTARI = 'raspel_device_name'

const yeniCihazKimligi = () => {
  try {
    if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID()
  } catch {
    /* yoksay */
  }
  return `dev-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`
}

/** User-agent'tan okunur cihaz adi turetir ("Chrome / Windows" gibi). */
export const cihazAdiTuret = (userAgent = '') => {
  const ua = String(userAgent || '')
  let tarayici = 'Tarayici'
  if (/Edg\//i.test(ua)) tarayici = 'Edge'
  else if (/OPR\//i.test(ua)) tarayici = 'Opera'
  else if (/Chrome\//i.test(ua) && !/Edg\//i.test(ua)) tarayici = 'Chrome'
  else if (/Firefox\//i.test(ua)) tarayici = 'Firefox'
  else if (/Safari\//i.test(ua)) tarayici = 'Safari'
  let sistem = 'Diger'
  if (/Windows NT/i.test(ua)) sistem = 'Windows'
  else if (/Android/i.test(ua)) sistem = 'Android'
  else if (/iPhone|iPad|iPod/i.test(ua)) sistem = 'iOS'
  else if (/Mac OS X|Macintosh/i.test(ua)) sistem = 'macOS'
  else if (/Linux/i.test(ua)) sistem = 'Linux'
  return `${tarayici} / ${sistem}`
}

const cihazKimligiOku = () => {
  try {
    if (typeof localStorage === 'undefined') return null
    let id = localStorage.getItem(CIHAZ_ID_ANAHTARI)
    if (!id) {
      id = yeniCihazKimligi()
      localStorage.setItem(CIHAZ_ID_ANAHTARI, id)
    }
    let ad = localStorage.getItem(CIHAZ_AD_ANAHTARI)
    if (!ad) {
      ad = cihazAdiTuret(typeof navigator !== 'undefined' ? navigator.userAgent : '')
      localStorage.setItem(CIHAZ_AD_ANAHTARI, ad)
    }
    return { id, ad }
  } catch {
    return null
  }
}

// Sunucu tarafi (PDF/fis) belge dili icin aktif arayuz dilini bildir.
apiClient.interceptors.request.use((config) => {
  config.headers = config.headers || {}
  // FormData govdeli isteklerde varsayilan application/json basligi Axios'un
  // FormData'yi JSON'a cevirmesine yol acar (multipart bekleyen uclar 500/400
  // doner). Basligi multipart yaparak donusumu engelle; tarayici adaptoru
  // gonderim sirasinda bu basligi kaldirip boundary'yi kendisi ekler.
  if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
    config.headers['Content-Type'] = 'multipart/form-data'
  }
  try {
    const dil = (typeof localStorage !== 'undefined' && localStorage.getItem('lang') === 'en') ? 'en' : 'tr'
    config.headers['Accept-Language'] = dil
  } catch {
    /* yoksay */
  }
  // Cihaz kimligi: oturum/cihaz envanteri ve supheli islem kurallari icin
  // kalici UUID + okunur cihaz adi her istekte gonderilir.
  try {
    const cihaz = cihazKimligiOku()
    if (cihaz) {
      config.headers['X-Device-Id'] = cihaz.id
      config.headers['X-Device-Name'] = cihaz.ad
    }
  } catch {
    /* yoksay */
  }
  // Uzun süren uçlar için süre uzatılır. Çağıran kendi timeout'unu verirse
  // (null ya da varsayılandan farklı) dokunulmaz. Import uçları daha da uzun
  // sürebildiği için önceliklidir.
  const varsayilanTimeout = config.timeout == null || config.timeout === VARSAYILAN_TIMEOUT_MS
  const url = typeof config.url === 'string' ? config.url : ''
  if (varsayilanTimeout && IMPORT_YOL_DESENI.test(url)) {
    config.timeout = IMPORT_TIMEOUT_MS
  } else if (varsayilanTimeout && UZUN_ISLEM_YOL_DESENI.test(url)) {
    config.timeout = UZUN_ISLEM_TIMEOUT_MS
  }
  return config
})

import NProgress from '../utils/ilerlemeCubugu.js'
import { useAuthStore } from '../stores/authStore.js'
import { subeBasligiOku } from './subeBaglami.js'

let pendingRequests = 0
const handleNProgress = (isStart) => {
  if (isStart) {
    pendingRequests++
    NProgress.start()
  } else {
    pendingRequests = Math.max(0, pendingRequests - 1)
    if (pendingRequests === 0) {
      NProgress.done()
    }
  }
}

apiClient.interceptors.request.use(
  (config) => {
    handleNProgress(true)
    // JWT httpOnly cookie ile gönderilir (withCredentials: true).
    // Bellekteki token varsa ek güvenlik katmanı olarak Authorization header'ı da eklenir;
    // localStorage'dan token ASLA okunmaz (XSS ile çalınamaz).
    let token = ''
    try {
      const authStore = useAuthStore()
      token = authStore.token || ''
    } catch {
      /* empty */
    }
    if (token) {
      config.headers = config.headers || {}
      config.headers.Authorization = `Bearer ${token}`
    }
    // Sube kapsami: secili sube varsa X-Sube-Id gonderilir; "Tum Subeler" modunda
    // ve sube listesi/auth uclarinda baslik eklenmez (sunucu varsayilan kapsami uygular).
    try {
      const url = typeof config.url === 'string' ? config.url : ''
      const muaf = /(^|\/)(subeler\/aktif|subeler\/erisilebilir|kullanicilar\/giris|kullanicilar\/giris-2fa|kullanicilar\/giris-sirket|kurulum)(\/|$)/.test(url)
      const subeId = muaf ? null : subeBasligiOku()
      if (subeId) {
        config.headers = config.headers || {}
        config.headers['X-Sube-Id'] = subeId
      }
    } catch {
      /* yoksay */
    }
    return config
  },
  (error) => {
    handleNProgress(false)
    return Promise.reject(error)
  }
)

let redirectKorumasi = false

// Ayni 5xx hata imzasi oturum boyunca yalnizca bir kez telemetriye gider.
const RAPORLANAN_5XX = new Set()

// Ayni istek/URL icin kisa sure icinde tekrar eden bildirimleri bastirir.
// axios-retry ayni GET'i 2 kez denedigi icin hata toast'i defalarca tetiklenip
// arayuzu mesgul ediyordu.
const SON_HATA_YAYINI = new Map()
const HATA_YAYIN_ARALIGI_MS = 5000

const hataYayinlanabilir = (anahtar) => {
  const simdi = Date.now()
  const onceki = SON_HATA_YAYINI.get(anahtar)
  if (onceki != null && simdi - onceki < HATA_YAYIN_ARALIGI_MS) return false
  SON_HATA_YAYINI.set(anahtar, simdi)
  for (const [k, zaman] of SON_HATA_YAYINI) {
    if (simdi - zaman > 60000) SON_HATA_YAYINI.delete(k)
  }
  return true
}

// Sunucu mesaj uretemeyen hatalarda gosterilecek yerellestirilmis metinler.
// Eskiden bu durumda hicbir bildirim cikmiyordu: kullanici "Kaydet"e tiklayip
// ekranda hicbir sey olmadigini goruyordu.
const SUNUCUSUZ_HATA_ANAHTARI = {
  baglantiHatasi: 'common.baglantiHatasi',
  zamanAsimi: 'common.zamanAsimiHatasi',
  sunucuHatasi: 'common.sunucuHatasi'
}

/**
 * Tek noktadan hata bildirimi.
 * @param {number} status HTTP durumu (yoksa 0)
 * @param {string} url istek adresi (tekrar bastirmada ayirt etmek icin)
 * @param {string|null} sunucuMesaji backend'den gelen is metni (varsa onceliklidir)
 * @param {string|null} anahtar sunucu mesaji yoksa kullanilacak i18n anahtari
 */
const hataYayinla = (status, url, sunucuMesaji, anahtar) => {
  const ayirtEdici = sunucuMesaji || anahtar || ''
  const dedupeAnahtari = `${status}:${url || ''}:${ayirtEdici}`
  if (!hataYayinlanabilir(dedupeAnahtari)) return
  const detail = sunucuMesaji ? { status, message: sunucuMesaji } : { status, anahtar }
  window.dispatchEvent(new CustomEvent('api-error', { detail }))
}

const zamanAsimiMi = (error) => error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT'

/**
 * Alan adını okunur etikete çevirir.
 *
 * Önce `common.alan.<alan>` çevirisine bakar (tr/en). Çeviri yoksa camelCase
 * anahtarı boşluklu metne indirger; böylece yeni bir DTO alanı eklendiğinde
 * kullanıcı ham `cariHesapId` yerine yine okunur bir şey görür.
 */
const alanEtiketi = (alan) => {
  const anahtar = `common.alan.${alan}`
  try {
    if (i18n.global.te(anahtar)) return i18n.global.t(anahtar)
  } catch {
    /* i18n henüz yüklenmemiş olabilir */
  }
  return String(alan)
    .replace(/([a-z0-9])([A-Z])/g, '$1 $2')
    .replace(/[_\-.]+/g, ' ')
    .trim()
}

/**
 * Karşılaştırma için metni sadeleştirir: küçük harf + aksan/noktalama farkı yok.
 * "Satis Fiyat" ile "Satış fiyatı zorunludur" aynı alanı anlattığı için etiket
 * gereksiz yere tekrarlanmasın.
 */
const etiketNormalize = (metin) =>
  String(metin)
    .toLocaleLowerCase('tr')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/ı/g, 'i')
    .trim()

/**
 * Backend'in alan bazlı doğrulama hatalarını (`{ alan: mesaj }`) tek okunur
 * satıra çevirir: ilk `enFazla` alan gösterilir, kalanı "… (+n)" ile özetlenir.
 * Sunucu mesajı zaten alan adıyla başlıyorsa etiket tekrarlanmaz.
 *
 * @param {unknown} errors
 * @param {number} [enFazla]
 * @returns {string} Hata yoksa boş string.
 */
export const dogrulamaMesaji = (errors, enFazla = 3) => {
  if (!errors || typeof errors !== 'object' || Array.isArray(errors)) return ''
  const satirlar = []
  for (const [alan, mesaj] of Object.entries(errors)) {
    if (mesaj == null || mesaj === '') continue
    const metin = String(mesaj)
    const etiket = alanEtiketi(alan)
    const zatenEtiketli =
      !!etiket && etiketNormalize(metin).startsWith(etiketNormalize(etiket))
    satirlar.push(zatenEtiketli ? metin : `${etiket}: ${metin}`)
  }
  if (!satirlar.length) return ''
  if (satirlar.length <= enFazla) return satirlar.join(' • ')
  const kalan = satirlar.length - enFazla
  let fazlasi = `… (+${kalan})`
  try {
    if (i18n.global.te('common.alanFazlasi')) {
      fazlasi = i18n.global.t('common.alanFazlasi', { n: kalan })
    }
  } catch {
    /* i18n henüz yüklenmemiş olabilir */
  }
  return `${satirlar.slice(0, enFazla).join(' • ')} ${fazlasi}`
}

apiClient.interceptors.response.use(
  (response) => {
    handleNProgress(false)
    // Basarili bir istek sunucunun erisilebilir oldugunun kanitidir.
    if (networkStatus.sunucuyaUlasilamiyor) {
      networkStatus.sunucuyaUlasilamiyor = false
      if (networkStatus.online) networkStatus.showBanner = false
    }
    // Başarılı bir istek geldiğinde koruma bayrağını sıfırla; aksi halde ilk 401/403
    // sonrası (SPA yeniden yüklenmeden tekrar giriş yapılsa bile) sonraki oturum
    // kaybında yönlendirme bir daha çalışmaz ve kullanıcı sessizce takılı kalır.
    redirectKorumasi = false
    return response
  },
  async (error) => {
    handleNProgress(false)
    if (!error.response) {
      // Sunucuya hic ulasilamadi: DNS, baglanti reddi, CORS veya zaman asimi.
      // Zaman asiminda sunucu cok yavas olabilir; bu yuzden cevrimdisi banner'i
      // gosterilmez, yalnizca bilgilendirilir.
      const zamanAsimi = zamanAsimiMi(error)
      if (!zamanAsimi) {
        networkStatus.showBanner = true
        networkStatus.sunucuyaUlasilamiyor = true
      }
      if (!error.config?.meta?.sessiz) {
        hataYayinla(0, error.config?.url, null,
          zamanAsimi ? SUNUCUSUZ_HATA_ANAHTARI.zamanAsimi : SUNUCUSUZ_HATA_ANAHTARI.baglantiHatasi)
      }
      return Promise.reject(error)
    }
    let { status, data } = error.response
    // responseType: 'blob' isteklerinde hata gövdesi Blob olur; JSON'a çevir.
    if (typeof Blob !== 'undefined' && data instanceof Blob) {
      try {
        const text = await data.text()
        data = JSON.parse(text)
        error.response.data = data
      } catch {
        data = null
      }
    }

    // 5xx sunucu hatalari Hata Merkezi'ne (telemetri) en fazla bir kez raporlanir.
    // Telemetri isteginin kendisi raporlanmaz (sonsuz dongu korumasi).
    if (status >= 500) {
      try {
        const raporUrl = typeof error.config?.url === 'string' ? error.config.url : ''
        if (!/(^|\/)telemetri(\/|$)/.test(raporUrl)) {
          const anahtar = `${error.config?.method || 'get'}:${raporUrl}:${status}`
          if (!RAPORLANAN_5XX.has(anahtar)) {
            RAPORLANAN_5XX.add(anahtar)
            hataRaporla({
              tur: 'js',
              mesaj: `API ${status}: ${String(error.config?.method || 'GET').toUpperCase()} ${raporUrl}`,
              stack: ''
            })
          }
        }
      } catch {
        /* telemetri hatasi uygulamayi etkilemesin */
      }
    }

    // Global Toast Trigger.
    // Oncelik sirasi: sunucunun is metni > durum koduna karsilik gelen sabit
    // mesaj. Eski davranista yalnizca sunucu mesaji varsa bildirim cikiyordu;
    // Traefik/nginx'in 502/503/504 HTML govdesi veya bos govdeli 500'de ekranda
    // hicbir sey gorunmuyordu.
    if (status >= 400 && status !== 401 && !error.config?.meta?.sessiz) {
      // 400/422 doğrulama hatalarında backend `{message, errors:{alan:mesaj}}`
      // döner. Yalnız "Doğrulama hatası" göstermek kullanıcıya hangi alanın
      // hatalı olduğunu söylemiyordu; alan detayı varsa mesaja eklenir.
      // Diğer durum kodlarında davranış değişmez.
      const alanDetayi = status === 400 || status === 422 ? dogrulamaMesaji(data?.errors) : ''
      const errorMsg = alanDetayi || data?.message || data?.error
      if (errorMsg) {
        hataYayinla(status, error.config?.url, errorMsg, null)
      } else if (status >= 500) {
        hataYayinla(status, error.config?.url, null, SUNUCUSUZ_HATA_ANAHTARI.sunucuHatasi)
      }
    }

    if (status === 401 && !window.location.pathname.startsWith('/giris')) {
      if (redirectKorumasi) return Promise.reject(error)
      redirectKorumasi = true
      try {
        const authStore = useAuthStore()
        // K1: oturum süresi doldu; cihazdaki iş verileri (POS sepeti, taslaklar) silinmez.
        authStore.cikisYap({ temizle: false })
      } catch {
        /* empty */
      }

      import('../router/index.js').then(({ default: router }) => {
        router.push({ name: 'Giris', query: { redirect: router.currentRoute.value.fullPath } })
      })
      return Promise.reject(error)
    }
    if (status === 403 && !window.location.pathname.startsWith('/giris')) {
      // Yalnızca token süresi dolmuşsa oturumu kapat ve girişe yönlendir.
      // Aksi halde (rol kaynaklı 403) route erişimi router guard'ı tarafından yönetilir;
      // arka plan isteklerinin kullanıcıyı yetki-reddi sayfasına düşürmesini engelliyoruz.
      const tokenSuresiDolmus = tokenSuresiDolduMu()
      if (tokenSuresiDolmus) {
        if (redirectKorumasi) return Promise.reject(error)
        redirectKorumasi = true
        try {
          const authStore = useAuthStore()
          // K1: token süresi dolduğunda yerel iş verileri korunur.
          authStore.cikisYap({ temizle: false })
        } catch {
          /* empty */
        }
        import('../router/index.js').then(({ default: router }) => {
          router.push({ name: 'Giris', query: { redirect: router.currentRoute.value.fullPath } })
        })
      }
    }
    return Promise.reject(error)
  }
)

const tokenSuresiDolduMu = () => {
  try {
    // "Beni hatırla" kapalıysa kayıt sessionStorage'da tutulur; ikisini de kontrol et.
    const ham = localStorage.getItem('raspel_erp_auth') || sessionStorage.getItem('raspel_erp_auth')
    const kayitli = JSON.parse(ham || '{}')
    const bitis = kayitli.tokenExpiresAt
    if (!bitis) return false
    return bitis < Date.now()
  } catch {
    return false
  }
}

export { apiClient }
export default apiClient
