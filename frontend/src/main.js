import { createApp, defineAsyncComponent } from 'vue'
import { createPinia } from 'pinia'
import PrimeVue from 'primevue/config'
import Lara from './primevuePreset.js'
import { definePreset } from '@primevue/themes'
import { semantikRenkSemasi, yuklemeBilesenSemasi } from './primevueTemaSemasi.js'

// Faz 4.4 / Sakin Kurumsal: tek petrol aksan paleti. `app.css` icindeki
// `--accent` (#0f766e) ve `tailwind.config.cjs` `brand` token'lariyla AYNI
// degerler; 500 = ana aksan, 400 = acik ton, 600+ = koyu tonlar.
//
// `semantikRenkSemasi` PrimeVue'nun light/dark yuzey, metin, icerik ve
// overlay token'larini app.css paletine baglar; `yuklemeBilesenSemasi`
// iskelet gibi yukleme yuzeylerini koyu temada acik renk birakmaz.
const RaspelPreset = definePreset(Lara, {
  semantic: {
    primary: {
      50: '#f0fdfa',
      100: '#ccfbf1',
      200: '#99f6e4',
      300: '#5eead4',
      400: '#2dd4bf',
      500: '#0f766e',
      600: '#0b665f',
      700: '#0b5b55',
      800: '#0e4d48',
      900: '#103f3b',
      950: '#042f2e'
    },
    colorScheme: semantikRenkSemasi
  },
  components: yuklemeBilesenSemasi
})
import App from './App.vue'
import router from './router/index.js'
import i18n, { dilleriYukle, kayitliDil } from './i18n.js'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'

// Agir global bilesenler tembel yuklenir; boylece entry chunk'i (ilk yuk) kuculur.
// Ilk kullanimda indirilir (oturum acildiktan sonra), login ekranini etkilemez.
const AppDataTable = defineAsyncComponent(() => import('./components/AppDataTable.vue'))
const GecmisZamanCizelgesi = defineAsyncComponent(() => import('./components/GecmisZamanCizelgesi.vue'))
const FaturaGecmisDialog = defineAsyncComponent(() => import('./components/FaturaGecmisDialog.vue'))
const SatirEylemleri = defineAsyncComponent(() => import('./components/SatirEylemleri.vue'))
const PageHeaderAsync = defineAsyncComponent(() => import('./components/PageHeader.vue'))
const EmptyStateAsync = defineAsyncComponent(() => import('./components/EmptyState.vue'))
const SkeletonLoaderAsync = defineAsyncComponent(() => import('./components/SkeletonLoader.vue'))
const TarihAraligiUyarisiAsync = defineAsyncComponent(() => import('./components/TarihAraligiUyarisi.vue'))

import permissionDirective from './directives/permission.js'

import 'primeicons/primeicons.css'
import './assets/fonts.css'
import './assets/main.css'
import { useTheme } from './composables/useTheme.js'
import { formatCurrency, formatDate, formatDateTime } from './utils/format.js'
import { primeVueLocale } from './utils/primevueLocalesTr.js'

const { initTheme } = useTheme()
initTheme()

// Surum uyusmazligi kontrolu: yeni surum yayinlandiysa eski onbellegi temizle
// (surum basina bir kez) ve taze icerik alinmasini sagla. Ayrica sirket disi/
// cihaza kalan eski is taslaklarini ve sepet/kutu verilerini surum gecisinde
// gecersiz kil.
//
// KRITIK: Bu anahtar YALNIZCA bakim/temizlik icindir. "Guncelleme notlari
// goruldu" bilgisi ayri anahtarda tutulur ('raspel_gorulen_surum') ve YALNIZCA
// GuncellemeNotlari bileseni, diyalog kapatildiginda yazar. Onceden ayni anahtar
// acilista guncel surume isaretlendigi icin changelog hic acilmiyordu.
;(function () {
  try {
    const SURUM = __APP_VERSION__
    const BAKIM_ANAHTAR = 'raspel_bakim_surum'
    const onceki = localStorage.getItem(BAKIM_ANAHTAR)
    if (onceki && onceki !== SURUM) {
      if (window.caches && caches.keys) {
        caches.keys().then((k) => Promise.all(k.map((x) => caches.delete(x))))
      }
      if (navigator.serviceWorker && navigator.serviceWorker.getRegistrations) {
        navigator.serviceWorker.getRegistrations().then((r) => r.forEach((x) => x.unregister()))
      }
      // Surum atlarken gecici arayuz verileri temizlenir. Ancak cevrimdisi SATIS KUYRUGU
      // is verisidir; ASLA silinmez (senkronize edilmemis satislar kaybolmasin).
      localStorage.removeItem('raspel_kayitli_sepet')
      Object.keys(localStorage)
        .filter((k) => k.startsWith('raspel_taslak_'))
        .forEach((k) => localStorage.removeItem(k))
      try {
        const bekleyen = JSON.parse(localStorage.getItem('raspel_offline_satis_kuyrugu') || '[]')
        if (bekleyen.length > 0) {
          // eslint-disable-next-line no-console
          console.warn(`[RasPel] Senkronize edilmemis ${bekleyen.length} cevrimdisi satis kuyrukta bekliyor.`)
        }
      } catch {
        /* yoksay */
      }
    }
    localStorage.setItem(BAKIM_ANAHTAR, SURUM)
  } catch (e) { /* yoksay */ }
})()

// Chrome'un kaldırdığı `unload` olayına üçüncü taraf dinleyicilerini (SockJS)
// kaydetmeden önce yamayı kur; ilk boyayı bloklamamak için tembel yüklenir.
setTimeout(() => {
  import('./utils/unloadUyumlulugu.js')
    .then((m) => m.unloadDinleyicileriniKapat())
    .catch(() => {})
}, 0)

const app = createApp(App)

app.config.globalProperties.formatCurrency = formatCurrency
app.config.globalProperties.formatDate = formatDate
app.config.globalProperties.formatDateTime = formatDateTime

app.use(createPinia())
app.use(PrimeVue, {
    theme: {
      preset: RaspelPreset,
      // `useTheme` ve `public/tema-erken.js` koyu temada <html>'e `.p-dark`
      // ekler; PrimeVue koyu semasi (semantic.colorScheme.dark) bu sinif
      // altinda uretilir. Onceden `false` idi ve PrimeVue yalnizca acik
      // token'larla calisiyordu (iskelet/overlay/maske yuzeyleri koyu
      // temada acik kaliyordu).
      options: { darkModeSelector: '.p-dark' }
    },
    // Kayitli dil EN ise PrimeVue yerlesik metinleri de ilk render'dan itibaren EN olur.
    locale: primeVueLocale(kayitliDil),
    // REDTEAM/Faz2.5: Katman merdiveni acikca tanimlandi.
    //
    // Varsayilanlar: overlay=1000, modal=1100. Uygulama ici z-index'ler
    // bunlarla KESISIYORDU:
    //   - mobil offline banner 1001 > overlay 1000 -> POS'ta cevrimdisi
    //     kuyruk banner'i acildiginda urun arama sonuclari GORUNMEZDI
    //   - mobil sidebar 1000 == overlay 1000 -> DOM sirasina bagliydi,
    //     yani kazara calisiyordu
    //   - SatirEylemleri menusu 1200 > modal 1100 -> Dialog maskinin
    //     USTUNDE, modal disinda gorunuyordu
    //
    // Siralama (kucukten buyuge): sticky < sidebar < modal < overlay < menu
    // < tooltip.
    //
    // MODAL < OVERLAY olmali: Select/AutoComplete/Dropdown/DatePicker panelleri
    // `<body>`'ye teleport edilir ve `overlay` tabanini kullanir. Modal ise
    // `modal` tabanini kullanir. overlay < modal olsaydi (eski siralama:
    // overlay 1200 < modal 1300) Dialog veya ozel `.hizli-katman` modal'i
    // icindeki acilir paneller modalin ARKASINDA kalirdi (or.
    // KokpitTahsilatDialog "Odeme Sekli", POS odeme overlay'indeki kasa/banka/
    // POS secimleri, TahsilatGirDialog). Ayni gerekce ile menu > modal.
    // app.css `--z-*` jetonlariyla birebir ayni tutulmalidir.
    zIndex: {
      overlay: 1200,
      menu: 1250,
      modal: 1100,
      tooltip: 1400
    }
  })
app.use(ToastService)
app.use(ConfirmationService)
app.use(i18n)

app.component('AppDataTable', AppDataTable)
  app.component('ListeDurumu', defineAsyncComponent(() => import('./components/ListeDurumu.vue')))
app.component('PageHeader', PageHeaderAsync)
app.component('EmptyState', EmptyStateAsync)
app.component('SkeletonLoader', SkeletonLoaderAsync)
app.component('TarihAraligiUyarisi', TarihAraligiUyarisiAsync)
app.component('GecmisZamanCizelgesi', GecmisZamanCizelgesi)
app.component('FaturaGecmisDialog', FaturaGecmisDialog)
app.component('SatirEylemleri', SatirEylemleri)

app.directive('permission', permissionDirective)

// PrimeVue 4'te bazi bilesenler yeniden adlandirildi (Dropdown->Select,
// InputSwitch->ToggleSwitch, TabView->Tabs...). Eski adlar hala calisir ancak
// her mount'ta "Deprecated since v4" uyarisi basar. Konsolu temiz tutmak icin
// yalnizca bu bilinen deprecation mesajlari filtrelenir.
const _orijinalWarn = console.warn
console.warn = (...args) => {
  const ilk = typeof args[0] === 'string' ? args[0] : ''
  if (ilk.includes('Deprecated since v4')) return
  _orijinalWarn.apply(console, args)
}

// Frontend hata telemetrisi: yalniz uretim derlemesinde gonderilir; modul
// ilk boyayi bloklamamasi icin tembel yuklenir; oturum yoksa/ag kapaliysa
// kayit cihazda kuyruga alinir.
let hataRaporlayici = null
const hataRaporla = (veri) => {
  try {
    hataRaporlayici?.hataYakala(veri)
  } catch {
    /* telemetri hatasi uygulamayi etkilemesin */
  }
}
// Global frontend hata yakalama: app.config.errorHandler, window error ve
// unhandledrejection olaylari `hataRaporlama` modulu tarafindan yakalanir;
// dakikada en fazla 5 olay gonderilir, ayni hata imzasi susturulur ve oturum
// yoksa kayitlar cihazda kuyruga alinir. API 5xx hatalari `api/client.js`
// uzerinden ayni kancaya en fazla bir kez raporlanir.
setTimeout(() => {
  import('./utils/hataRaporlama.js')
    .then(({ hataRaporlamayiBaslat }) => {
      hataRaporlayici = hataRaporlamayiBaslat({
        // Telemetri API modulu agir oldugu icin hata gonderilirken tembel yuklenir;
        // boylece ilk yuk paketine API modulleri sizmaz.
        gonderici: (govde) =>
          import('./api/modules/sistem.js').then((m) => m.telemetriAPI.hata(govde)),
        surum: __APP_VERSION__,
        tarayici: typeof navigator !== 'undefined' ? navigator.userAgent : '',
        kimlikVarMi: () => {
          try {
            // Oturum "beni hatırla" kapalıyken sessionStorage'da tutulur.
            return !!(
              localStorage.getItem('raspel_erp_auth') ||
              sessionStorage.getItem('raspel_erp_auth')
            )
          } catch {
            return false
          }
        }
      })
      // API katmani (5xx) ayni raporlayiciyi kullanir; telemetri istekleri haric.
      import('./utils/hataRaporlamaKancasi.js')
        .then((m) => m.hataRaporlayiciAyarla(hataRaporlayici))
        .catch(() => {})
      hataRaporlayici.dinleyicileriKur()
      window.addEventListener('online', () => {
        hataRaporlayici?.kuyruguBosalt()
      })
      // Oturum sonradan açılırsa bekleyen kayıtlar bir dakika içinde gönderilir.
      setInterval(() => {
        if (navigator.onLine) hataRaporlayici?.kuyruguBosalt()
      }, 60_000)
    })
    .catch(() => {})
}, 0)

// Vue genel hata yakalayici: bir gorunum cokerse beyaz ekran yerine
// kullaniciya bilgi ver ve gerekiyorsa onbellek kurtarmasini tetikle.
app.config.errorHandler = (err, instance, info) => {
  // eslint-disable-next-line no-console
  console.error('[RasPel] Uygulama hatasi:', err, info)
  hataRaporla({
    tur: 'vue',
    mesaj: err?.message || String(err),
    stack: err?.stack || String(info || '')
  })
}

// Yakalanmayan Promise redleri (or. store action'lari) konsolda kaybolmasin;
// kullaniciya gereksiz teknik detay gostermeden loglayalim. HTTP hatalari zaten
// axios interceptor tarafindan toast ile bildirilir.
window.addEventListener('unhandledrejection', (event) => {
  const reason = event.reason
  // Iptal edilmis istekler (AbortError) beklenen durumdur; gurultu yapmasin.
  if (reason && (reason.name === 'AbortError' || reason.code === 'ERR_CANCELED')) return
  // eslint-disable-next-line no-console
  console.error('[RasPel] Yakalanmayan promise hatasi:', reason)
  // HTTP hatalari axios interceptor'da toast/telemetri olarak islenir; ayni
  // hatayi ikinci kez raporlamamak icin yalnizca istemci hatalari gonderilir.
  if (!reason?.response) {
    hataRaporla({
      tur: 'promise',
      mesaj: reason?.message || String(reason || ''),
      stack: reason?.stack
    })
  }
})

// Mount yalnızca core dil paketi hazır olduktan sonra yapılır; route'a özel
// paketler router guard'ı içinde `rotaDilYukle(to)` ile gelir.
app.use(router)
dilleriYukle()
  .catch((hata) => {
    // eslint-disable-next-line no-console
    console.error('[RasPel] Dil dosyalari yuklenemedi:', hata)
  })
  .then(async () => {
    // EN paketi tembel yuklenir; TR varsayilan paketi entry'dedir.
    if (kayitliDil === 'en') {
      try {
        const { primeVueLocale: tamLocale } = await import('./utils/primevueLocales.js')
        if (app.config.globalProperties.$primevue?.config) {
          app.config.globalProperties.$primevue.config.locale = tamLocale('en')
        }
      } catch {
        /* dil paketi yuklenemezse varsayilan kalir */
      }
    }
    // Ilk gezinmede ceviriler hazir olduktan sonra mount et.
    app.mount('#app')
  })

  // Erisilebilirlik/tablo yardimcilari ilk boyayi bloklamaz; bos zamanda yuklenir.
setTimeout(() => {
  import('./utils/a11yUyumlulugu.js')
    .then((m) => m.initA11yUyumlulugu())
    .catch(() => {})
  import('./directives/tabloEtiket.js')
    .then((m) => m.initTabloEtiketleri())
    .catch(() => {})
}, 0)

// Yeni surum hazir oldugunda gosterilen hafif sabit bildirim (bagimliliksiz).
let __guncellemeBannerVar = false
function guncellemeBildir() {
  if (__guncellemeBannerVar) return
  __guncellemeBannerVar = true
  const b = document.createElement('div')
  b.setAttribute('role', 'status')
  b.style.cssText = 'position:fixed;bottom:16px;right:16px;z-index:2147483000;display:flex;align-items:center;gap:10px;padding:10px 14px;border-radius:12px;background:var(--accent);color:var(--accent-contrast);font:600 13px/1.2 system-ui,sans-serif;box-shadow:0 8px 24px rgba(0,0,0,.3);'
  const span = document.createElement('span')
  span.textContent = i18n.global.t('app.yeniSurum')
  const btn = document.createElement('button')
  btn.textContent = i18n.global.t('app.yenile')
  btn.style.cssText = 'background:var(--bg-card);color:var(--accent-text);border:none;padding:6px 12px;border-radius:8px;cursor:pointer;font-weight:700;'
  btn.onclick = () => window.location.reload()
  b.appendChild(span)
  b.appendChild(btn)
  document.body.appendChild(b)
}

// Legacy (surumsuz) service worker kayitlarini temizle: takili kalan eski SW
// beyaz ekrana yol acabiliyor. Surum degistiginde eski kayit kaldirilir.
(function () {
  if (!('serviceWorker' in navigator)) return
  // Dev sunucusu `/sw.js` URETMEZ (vite-plugin-pwa devOptions.enabled=false).
  // Bu durumda Vite SPA fallback'i index.html'i `text/html` MIME'i ile
  // donduruyor ve kayit "The script has an unsupported MIME type
  // ('text/html')" konsol hatasi basiyordu (Lighthouse errors-in-console).
  // Dev'de kayit yapma; varsa eski bir kayit kalintisini temizle.
  if (!import.meta.env.PROD) {
    navigator.serviceWorker.getRegistrations()
      .then((kayitlar) => kayitlar.forEach((r) => r.unregister()))
      .catch(() => {})
    return
  }
  const BEKLENEN = '/sw.js?v=' + __APP_VERSION__
  // Eski (surumsuz VEYA farkli surumlu) SW kaydini dusur. Farkli surumlu SW
  // takili kalirsa tarayici eski arayuzu onbellekten servis edebiliyor; bu
  // durumda kaydi kaldirip bir kez yenileriz (dongu korumali).
  const SURUM_ANAHTARI = 'raspel_sw_surum_temizligi'
  // Otomatik SW yenilemesinde giris animasyonu ikinci kez oynamasin.
  const SW_YENILEME_ANAHTARI = 'raspel_sw_yenileme'
  navigator.serviceWorker.getRegistrations().then((kayitlar) => {
    let eskiSurumVar = false
    kayitlar.forEach((r) => {
      const url = (r.active && r.active.scriptURL) || (r.installing && r.installing.scriptURL) || ''
      if (!url.includes('/sw.js')) return
      if (!url.includes('?v=') || !url.includes('?v=' + __APP_VERSION__)) {
        eskiSurumVar = true
        r.unregister().catch(() => {})
      }
    })
    if (eskiSurumVar && sessionStorage.getItem(SURUM_ANAHTARI) !== __APP_VERSION__) {
      sessionStorage.setItem(SURUM_ANAHTARI, __APP_VERSION__)
      try { sessionStorage.setItem(SW_YENILEME_ANAHTARI, String(Date.now())) } catch { /* yoksay */ }
      window.location.reload()
    }
  }).catch(() => {})

  // Surumlu URL ile kaydet: surum degisince tarayici yeni SW'yi kesin yukler
  // (eski surumun onbelleginde takili kalma sorunu kalici olarak onlenir).
  // updateViaCache:'none' ile sw.js hicbir zaman HTTP onbelleginden gelmez.
  navigator.serviceWorker.register(BEKLENEN, { scope: '/', updateViaCache: 'none' })
    .then((reg) => {
      const kontrol = () => reg.update().then(() => {
        if (reg.waiting && navigator.serviceWorker.controller) guncellemeBildir()
      }).catch(() => {})
      kontrol()
      setInterval(kontrol, 60 * 60 * 1000)
    })
    .catch(() => {})

  // Yeni SW kontrolu devralinca bir kez yenile (taze icerik).
  let devralindi = false
  const ilkKontrolcuVar = !!navigator.serviceWorker.controller
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (devralindi || !ilkKontrolcuVar) return
    devralindi = true
    try { sessionStorage.setItem(SW_YENILEME_ANAHTARI, String(Date.now())) } catch { /* yoksay */ }
    window.location.reload()
  })
})()
