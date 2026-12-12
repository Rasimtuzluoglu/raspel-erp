import { createRouter, createWebHistory } from 'vue-router'
import { getActivePinia } from 'pinia'
import { useAuthStore } from '../stores/authStore.js'
import i18n from '../i18n.js'
import { rotaBasligi } from '../config/navigasyon.js'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({
  showSpinner: false,
  minimum: 0.12,
  trickleSpeed: 200,
  // Rol degistirildiginde NProgress'in varsayilan `[role="bar"]` secicisi
  // kirilmasin; bar sinifla bulunur.
  barSelector: '.bar'
})

// NProgress `.bar` elementi `role="bar"` (gecersiz ARIA) ile olusturulur.
// Lighthouse erisilebilirlik denetimini dusurmemesi icin baslatildiktan sonra
// gecerli `progressbar` rolune cevrilir.
//
// NOT: Dil dosyalari tembel yuklenir (bkz. i18n.js). Ilk gezinme, ceviriler
// hazir olmadan baslar; bu anda `t('common.loading')` cagirmak vue-i18n'in
// "Not found 'common.loading' key" uyarisini basar ve aria-label anahtar
// metniyle ("common.loading") kalir. Bu yuzden etiket yalnizca ceviri hazirsa
// yazilir; main.js dil dosyalari yuklendikten sonra bu fonksiyonu bir kez daha
// cagirarak ilk ilerleme cubugunun etiketini tamamlar.
const nprogressEtiketi = () => {
  const { t, te } = i18n.global
  return te('common.loading') ? t('common.loading') : ''
}

export const nprogressRolDuzelt = () => {
  const bar = document.querySelector('#nprogress .bar')
  if (!bar) return
  bar.setAttribute('role', 'progressbar')
  const etiket = nprogressEtiketi()
  if (etiket) bar.setAttribute('aria-label', etiket)
  bar.setAttribute('aria-valuemin', '0')
  bar.setAttribute('aria-valuemax', '100')
}

const routes = [
  {
    path: '/giris',
    name: 'Giris',
    component: () => import('../views/Giris.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/qr-onay/:token',
    name: 'QrOnay',
    component: () => import('../views/QrOnay.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/sifre-sifirla',
    name: 'SifreSifirla',
    component: () => import('../views/SifreSifirla.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/durum',
    name: 'Durum',
    component: () => import('../views/Durum.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    name: 'Dashboard',
    component: () => import('../views/Dashboard.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/cari-hesaplar',
    name: 'CariHesaplar',
    component: () => import('../views/CariHesaplar.vue'),
    meta: { requiresAuth: true, permission: 'CARI_READ' }
  },
  {
    path: '/hareketler',
    name: 'Hareketler',
    component: () => import('../views/Hareketler.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/faturalar',
    name: 'Faturalar',
    component: () => import('../views/Faturalar.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/faturalar/yeni',
    name: 'FaturaYeni',
    component: () => import('../views/FaturaFormEkrani.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_WRITE' }
  },
  {
    path: '/faturalar/:id/duzenle',
    name: 'FaturaDuzenle',
    component: () => import('../views/FaturaFormEkrani.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_WRITE' }
  },
  {
    path: '/faturalar/:id',
    name: 'FaturaDetay',
    component: () => import('../views/FaturaDetay.vue'),
    props: true,
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/tekrarlayan-faturalar',
    name: 'TekrarlayanFaturalar',
    component: () => import('../views/TekrarlayanFaturalar.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/bankalar',
    name: 'Bankalar',
    component: () => import('../views/Bankalar.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/kasa',
    name: 'Kasa',
    component: () => import('../views/Kasa.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/raporlar',
    name: 'Raporlar',
    component: () => import('../views/Raporlar.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/raporlar/karlilik-analizi',
    name: 'KarlilikAnalizi',
    component: () => import('../views/KarlilikAnalizi.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/raporlar/fatura-gecmis',
    name: 'FaturaGecmisRaporu',
    component: () => import('../views/FaturaGecmisRaporu.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/raporlar/gorunumler-360',
    name: 'Gorunumler360',
    component: () => import('../views/Gorunumler360.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/kategoriler',
    name: 'Kategoriler',
    component: () => import('../views/Kategoriler.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/adres-defteri',
    name: 'AdresDefteri',
    component: () => import('../views/AdresDefteri.vue'),
    meta: { requiresAuth: true, permission: 'CARI_READ' }
  },
  {
    path: '/kullanicilar',
    name: 'Kullanicilar',
    component: () => import('../views/Kullanicilar.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/stoklar',
    name: 'Stoklar',
    component: () => import('../views/Stoklar.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/satislar',
    name: 'Satislar',
    component: () => import('../views/Satis.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/hizli-satis',
    name: 'HizliSatis',
    component: () => import('../views/HizliSatis.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/sirketler',
    name: 'Sirketler',
    component: () => import('../views/Sirketler.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/donemler',
    name: 'Donemler',
    component: () => import('../views/Donemler.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/yeni-yil-sihirbazi',
    name: 'YeniYilSihirbazi',
    component: () => import('../views/YeniYilSihirbazi.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/satinalma',
    name: 'Satinalma',
    component: () => import('../views/Satinalma.vue'),
    meta: { requiresAuth: true, permission: 'SATINALMA_READ' }
  },
  {
    path: '/personel',
    name: 'Personel',
    component: () => import('../views/Personel.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/izinler',
    name: 'Izinler',
    component: () => import('../views/Izinler.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/puantaj',
    name: 'Puantaj',
    component: () => import('../views/Puantaj.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/siparisler',
    name: 'Siparisler',
    component: () => import('../views/Siparisler.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/siparis-takip',
    name: 'SiparisTakip',
    component: () => import('../views/SiparisTakip.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/teklifler',
    name: 'Teklifler',
    component: () => import('../views/Teklifler.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/yonetici-kokpiti',
    name: 'YoneticiKokpiti',
    component: () => import('../views/YoneticiKokpiti.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/saha-portali',
    name: 'SahaPortali',
    component: () => import('../views/SahaPortali.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/cek-senet',
    name: 'CekSenet',
    component: () => import('../views/CekSenet.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/tahsilat',
    name: 'Tahsilat',
    component: () => import('../views/Tahsilat.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/taksit-takvimi',
    name: 'TaksitTakvimi',
    component: () => import('../views/TaksitTakvimi.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/pos-terminalleri',
    name: 'PosTerminalleri',
    component: () => import('../views/PosTerminalleri.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/irsaliyeler',
    name: 'Irsaliyeler',
    component: () => import('../views/Irsaliyeler.vue'),
    meta: { requiresAuth: true, permission: 'IRSALIYE_READ' }
  },
  {
    path: '/teslimatlar',
    name: 'Teslimatlar',
    component: () => import('../views/Teslimatlar.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/projeler',
    name: 'Projeler',
    component: () => import('../views/Projeler.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/denetim',
    name: 'Denetim',
    component: () => import('../views/Denetim.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/yedekler',
    name: 'Yedekler',
    component: () => import('../views/Yedekler.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/subeler',
    name: 'Subeler',
    component: () => import('../views/Subeler.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/depolar',
    name: 'Depolar',
    component: () => import('../views/Depolar.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/butceler',
    name: 'Butceler',
    component: () => import('../views/Butceler.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/masraflar',
    name: 'Masraflar',
    component: () => import('../views/Masraflar.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/fiyat-listesi',
    name: 'FiyatListesi',
    component: () => import('../views/FiyatListesi.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/iskonto-kurallari',
    name: 'IskontoKurallari',
    component: () => import('../views/IskontoKurallari.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/crm-merkezi',
    name: 'CrmMerkezi',
    component: () => import('../views/CrmMerkezi.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/iadeler',
    name: 'Iadeler',
    component: () => import('../views/Iadeler.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/stok-seriler',
    name: 'StokSeriler',
    component: () => import('../views/StokSeriler.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/stok-sayim',
    name: 'StokSayim',
    component: () => import('../views/StokSayim.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/uretim',
    name: 'Uretim',
    component: () => import('../views/Uretim.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/stok-duzeltmeler',
    name: 'StokDuzeltmeler',
    component: () => import('../views/StokDuzeltmeler.vue'),
    meta: { requiresAuth: true, permission: 'STOK_READ' }
  },
  {
    path: '/maas-bordro',
    name: 'MaasBordro',
    component: () => import('../views/MaasBordro.vue'),
    meta: { requiresAuth: true, roller: ['ADMIN', 'MUHASEBE'] }
  },
  {
    path: '/vardiyalar',
    name: 'Vardiyalar',
    component: () => import('../views/Vardiyalar.vue'),
    meta: { requiresAuth: true, permission: 'IK_READ' }
  },
  {
    path: '/anomaliler',
    name: 'Anomaliler',
    component: () => import('../views/Anomaliler.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/notlar',
    name: 'Notlar',
    component: () => import('../views/Notlar.vue'),
    meta: { requiresAuth: true }
  },
  {
    // Sifre kasasi: her oturum acmis kullanici kendi kasasina erisir.
    // Sirket geneli kayitlari yalniz ADMIN yazabilir (backend'de zorlanir).
    // SAHA/DRIVER asagidaki rol guard'lariyla disarida tutulur.
    path: '/sifre-kasasi',
    name: 'SifreKasasi',
    component: () => import('../views/SifreKasasi.vue'),
    meta: { requiresAuth: true }
  },
  {
    // Kitaplik (yer imleri + snippet). Sir icermez; kisisel + sirket kapsami.
    // SAHA/DRIVER rol guard'lariyla disarida tutulur.
    path: '/kitaplik',
    name: 'Kitaplik',
    component: () => import('../views/Kitaplik.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/veri-aktar',
    name: 'VeriImport',
    component: () => import('../views/VeriImport.vue'),
    meta: { requiresAuth: true, permission: 'SISTEM_READ' }
  },
  {
    path: '/yasal',
    name: 'YasalMetinler',
    component: () => import('../views/YasalMetinler.vue'),
    // Kullanım şartları/KVKK giriş ekranından da erişilebilir olmalı.
    meta: { requiresAuth: false }
  },
  {
    path: '/kullanim-sartlari',
    redirect: { path: '/yasal', query: { sekme: 'kullanim' } }
  },
  {
    path: '/gizlilik-politikasi',
    redirect: { path: '/yasal', query: { sekme: 'gizlilik' } }
  },
  {
    path: '/yetki-yonetimi',
    name: 'YetkiYonetimi',
    component: () => import('../views/YetkiYonetimi.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/yetki-reddi',
    name: 'YetkiReddi',
    component: () => import('../views/YetkiReddi.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/muhasebe',
    name: 'Muhasebe',
    component: () => import('../views/Muhasebe.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/crm',
    name: 'Crm',
    component: () => import('../views/Crm.vue'),
    meta: { requiresAuth: true, permission: 'SIPARIS_READ' }
  },
  {
    path: '/e-fatura',
    name: 'EFatura',
    component: () => import('../views/EFatura.vue'),
    meta: { requiresAuth: true, permission: 'FATURA_READ' }
  },
  {
    path: '/kritik-stok',
    name: 'KritikStok',
    component: () => import('../views/KritikStok.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/hesap-ayarlari',
    name: 'HesapAyarlari',
    component: () => import('../views/HesapAyarlari.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profil',
    redirect: '/hesap-ayarlari'
  },
  {
    path: '/banka-mutabakat',
    name: 'BankaMutabakat',
    component: () => import('../views/BankaMutabakat.vue'),
    meta: { requiresAuth: true, permission: 'FINANS_READ' }
  },
  {
    path: '/vergi-raporlari',
    name: 'VergiRaporlari',
    component: () => import('../views/VergiRaporlari.vue'),
    meta: { requiresAuth: true, permission: 'RAPOR_READ' }
  },
  {
    path: '/sohbet',
    name: 'Sohbet',
    component: () => import('../views/Sohbet.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/ajanda',
    name: 'Ajanda',
    component: () => import('../views/Ajanda.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/iletisim',
    name: 'Iletisim',
    component: () => import('../views/Iletisim.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/onaylar',
    name: 'Onaylar',
    component: () => import('../views/Onaylar.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/onay-ayarlari',
    name: 'OnayAyarlari',
    component: () => import('../views/OnayAyarlari.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/belgeler',
    name: 'Belgeler',
    component: () => import('../views/Belgeler.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/sistem-durum',
    name: 'SistemDurum',
    component: () => import('../views/SistemDurum.vue'),
    meta: { requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('../views/NotFound.vue')
  }
]

// Navigasyon registry'sinden route meta titleKey (yalnizca path birebir
// eslesenler; parametreli/detay rotalari mevcut fallback'i kullanir).
for (const route of routes) {
  const anahtar = rotaBasligi(route.path)
  if (anahtar && !route.meta?.titleKey) {
    route.meta = { ...(route.meta || {}), titleKey: anahtar }
  }
}

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0 }
  }
})

router.beforeEach((to, from, next) => {
  NProgress.start()
  nprogressRolDuzelt()
  requestAnimationFrame(nprogressRolDuzelt)
  // Pinia kurulmadan (or. birim testinde router dogrudan import edilirse)
  // store cagirmak unhandled rejection uretiyordu. Uygulamada main.js pinia'yi
  // router'dan once kurar; bu dal yalnizca test/bootstrap disi kullanim icindir.
  const pinia = getActivePinia()
  if (!pinia) {
    next()
    return
  }
  const authStore = useAuthStore(pinia)
  if (to.meta.requiresAuth !== false && !authStore.isLoggedIn) {
    next({ name: 'Giris', query: { redirect: to.fullPath } })
  } else if (to.path === '/giris' && authStore.isLoggedIn && to.name === 'Giris') {
    next('/')
  } else if (to.meta.requiresAdmin && !authStore.isAdmin) {
    next('/yetki-reddi')
  } else if (to.meta.roller && !to.meta.roller.includes(authStore?.kullanici?.role)) {
    // Rolla sınırlı sayfalar (ör. bordro: ADMIN veya MUHASEBE).
    next('/yetki-reddi')
  } else if (authStore.isDriver && to.path === '/teslimatlar') {
    // Teslimatlar ofis sevk board'udur; saha kullanıcısı kendi portalına gider.
    // Yetki kontrolünden ÖNCE çalışır: şoför rolünde SIPARIS_READ olmasa bile
    // akış portalda devam eder.
    next('/saha-portali')
  } else if (to.meta.permission && !authStore.hasPermission(to.meta.permission)) {
    // Modül yetkisi yoksa erişim reddedilir. Saha/şoför rolleri kendi
    // akışlarına (beyaz listeye göre) devam eder.
    next('/yetki-reddi')
  } else if (authStore.isSaha && to.path !== '/yetki-reddi') {
    const sahaIzinli = [
      '/', // Yönlendirme dashboard'a gidecek oradan da portale düşecek
      '/saha-portali',
      '/stoklar',
      '/sohbet',
      '/ajanda',
      '/belgeler',
      '/notlar',
      '/hesap-ayarlari',
      '/durum',
      '/yasal'
    ]
    if (!sahaIzinli.includes(to.path) && !to.path.startsWith('/profil')
        && !to.path.startsWith('/qr-onay')) {
      next('/yetki-reddi')
    } else {
      next()
    }
  } else if (authStore.isDriver && to.path !== '/yetki-reddi') {
    const driverIzinli = [
      '/',
      '/saha-portali',
      '/sohbet',
      '/notlar',
      '/belgeler',
      '/hesap-ayarlari',
      '/durum',
      '/yasal'
    ]
    if (!driverIzinli.includes(to.path) && !to.path.startsWith('/profil')
        && !to.path.startsWith('/qr-onay')) {
      next('/yetki-reddi')
    } else if (to.path === '/') {
      next('/saha-portali')
    } else {
      next()
    }
  } else {
    next()
  }
})

// Sekme basligi registry'den yerellestirilir; eslesme yoksa yol parcasindan
// turetilir (parametreli/detay rotalari icin fallback).
router.afterEach((to) => {
  NProgress.done()
  // Sekme basligi: route meta basligi -> yol anahtari -> yol parcasi
  const son = to.path.split('/').filter(Boolean).pop()
  const anahtar = to.meta?.titleKey || rotaBasligi(to.path)
  const baslik = anahtar
    ? i18n.global.t(anahtar)
    : (son ? son.replace(/-/g, ' ').replace(/\b\w/g, (c) => c.toLocaleUpperCase('tr-TR')) : i18n.global.t('nav.dashboard'))
  document.title = `${baslik} · RasPel ERP`
})

/**
 * Bos zaman on-yukleme: kullanicinin gezinmesini beklemeden, tarayici bos
 * kaldiginda en sik kullanilan route chunk'larini arka planda indirir.
 * Boylece sayfa gecisleri aninda acilir (hizli program).
 */
function routeOnYukle() {
  const oncelikli = ['/', '/faturalar', '/cari-hesaplar', '/stoklar', '/hizli-satis', '/tahsilat', '/raporlar']
  const adlar = new Set(oncelikli)
  const indirilecek = routes.filter(
    (r) => r.component && typeof r.component === 'function' && adlar.has(r.path)
  )
  let i = 0
  const siradaki = () => {
    if (i >= indirilecek.length) return
    const r = indirilecek[i++]
    Promise.resolve(r.component()).catch(() => {}).finally(siradaki)
  }
  // requestIdleCallback varsa onu kullan, yoksa kucuk bir gecikmeyle baslat.
  if (typeof window !== 'undefined' && 'requestIdleCallback' in window) {
    window.requestIdleCallback(siradaki, { timeout: 4000 })
  } else {
    setTimeout(siradaki, 1500)
  }
}

if (typeof window !== 'undefined') {
  // Ilk sayfa tamamen yuklendikten sonra baslat.
  window.addEventListener('load', () => setTimeout(routeOnYukle, 500), { once: true })
}

export default router
