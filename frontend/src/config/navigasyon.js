/**
 * Navigasyon tek kaynak (IA tekilleştirme).
 *
 * Router basliklari, AppSidebar menu listesi ve AppBreadcrumb etiketleri bu
 * dosyadan turetilir. Sol menu operasyonel calisma alanlaridir; yapilandirma
 * sayfalari Ayarlar > Yonetim altinda `config/ayarlar.js` kaydindan gelir.
 * Bu yuzden yonetim sayfalarinin route basliklari asagida YONETIM_BAGLANTILARI
 * uzerinden ayni registry'ye katilir (kopya kayit yoktur).
 */

import { YONETIM_BAGLANTILARI } from './ayarlar.js'

/** Grup kimligi -> i18n etiket anahtari. */
export const NAV_GRUPLARI = {
  finans: 'nav.finans',
  ticaret: 'nav.ticaret',
  destek: 'nav.destekGrubu',
  pazarlama: 'nav.pazarlamaGrubu',
  envanter: 'nav.envanter',
  yonetim: 'nav.insanKaynaklari',
  sistem: 'nav.sistem',
  rapor: 'nav.rapor',
  araclar: 'nav.araclar'
}

/** Sidebar'da grup basliklarinin gorunme sirasi. */
export const NAV_GRUP_SIRASI = ['finans', 'ticaret', 'destek', 'pazarlama', 'envanter', 'yonetim', 'sistem', 'rapor', 'araclar']

/**
 * Menu tanimlari. `order` alanlari asagidaki map sirasindan uretilir.
 * `group: null` = grupsuz (ust bolum).
 */
const MENU_TANIMLARI = [
  { path: '/', labelKey: 'nav.dashboard', icon: 'pi pi-home', group: null },
  { path: '/sohbet', labelKey: 'nav.sohbet', icon: 'pi pi-comments', group: null },
  { path: '/calisma', labelKey: 'nav.calisma', icon: 'pi pi-clipboard', group: null, advanced: true },
  { path: '/ajanda', labelKey: 'nav.ajanda', icon: 'pi pi-calendar', group: null },
  { path: '/iletisim', labelKey: 'nav.iletisim', icon: 'pi pi-envelope', group: null },
  { path: '/onaylar', labelKey: 'nav.onaylar', icon: 'pi pi-check-circle', group: null },
  { path: '/istisnalar', labelKey: 'nav.istisnaMerkezi', icon: 'pi pi-exclamation-triangle', group: null, permission: 'ISTISNA_READ' },
  { path: '/belgeler', labelKey: 'nav.belgeler', icon: 'pi pi-folder-open', group: null },
  { path: '/imzalar', labelKey: 'nav.imzalar', icon: 'pi pi-signature', group: null, permission: 'IMZA_READ' },

  { path: '/muhasebe', labelKey: 'nav.muhasebe', icon: 'pi pi-book', group: 'finans', permission: 'FINANS_READ', advanced: true },
  { path: '/demirbaslar', labelKey: 'nav.demirbaslar', icon: 'pi pi-database', group: 'finans', roller: ['ADMIN', 'MUHASEBE'] },
  { path: '/cari-hesaplar', labelKey: 'nav.cari', icon: 'pi pi-users', group: 'finans', permission: 'CARI_READ' },
  { path: '/faturalar', labelKey: 'nav.faturalar', icon: 'pi pi-file', group: 'finans', permission: 'FATURA_READ' },
  { path: '/tekrarlayan-faturalar', labelKey: 'nav.tekrarlayanFaturalar', icon: 'pi pi-sync', group: 'finans', permission: 'FATURA_READ' },
  { path: '/abonelikler', labelKey: 'nav.abonelikler', icon: 'pi pi-calendar-plus', group: 'finans', permission: 'ABONELIK_READ' },
  { path: '/e-belge', labelKey: 'nav.eBelge', icon: 'pi pi-file-arrow-up', group: 'finans', permission: 'EBELGE_READ' },
  { path: '/bankalar', labelKey: 'nav.banka', icon: 'pi pi-building-columns', group: 'finans', permission: 'FINANS_READ' },
  { path: '/kasa', labelKey: 'nav.kasa', icon: 'pi pi-wallet', group: 'finans', permission: 'FINANS_READ' },
  { path: '/virman', labelKey: 'nav.virman', icon: 'pi pi-arrow-right-arrow-left', group: 'finans', permission: 'FINANS_READ' },
  { path: '/banka-mutabakat', labelKey: 'nav.bankaMutabakat', icon: 'pi pi-link', group: 'finans', permission: 'FINANS_READ', advanced: true },
  { path: '/cek-senet', labelKey: 'nav.ceksenet', icon: 'pi pi-briefcase', group: 'finans', permission: 'FINANS_READ', advanced: true },
  { path: '/tahsilat', labelKey: 'nav.tahsilat', icon: 'pi pi-dollar', group: 'finans', permission: 'FINANS_READ' },
  { path: '/avanslar', labelKey: 'nav.avanslar', icon: 'pi pi-turkish-lira', group: 'finans', permission: 'FINANS_READ' },
  { path: '/taksit-takvimi', labelKey: 'nav.taksitTakvimi', icon: 'pi pi-calendar-clock', group: 'finans', permission: 'FINANS_READ' },
  { path: '/pos-terminalleri', labelKey: 'nav.posTerminalleri', icon: 'pi pi-credit-card', group: 'finans', permission: 'FINANS_READ', advanced: true },
  { path: '/butceler', labelKey: 'nav.butce', icon: 'pi pi-list-check', group: 'finans', admin: true, advanced: true },
  { path: '/masraflar', labelKey: 'nav.masraf', icon: 'pi pi-money-bill', group: 'finans', permission: 'FINANS_READ', advanced: true },
  { path: '/finans-zekasi', labelKey: 'nav.finansZekasi', icon: 'pi pi-sparkles', group: 'finans', permission: 'FINANS_READ', advanced: true },

  { path: '/satislar', labelKey: 'nav.satis', icon: 'pi pi-shopping-cart', group: 'ticaret', permission: 'SIPARIS_READ', advanced: true },
  { path: '/hizli-satis', labelKey: 'nav.hizliSatis', icon: 'pi pi-bolt', group: 'ticaret', permission: 'SIPARIS_READ' },
  { path: '/saha-portali', labelKey: 'nav.sahaPortali', icon: 'pi pi-map-marker', group: 'ticaret' },
  { path: '/servis', labelKey: 'nav.servis', icon: 'pi pi-hammer', group: 'ticaret', permission: 'SERVIS_READ' },
  { path: '/teklifler', labelKey: 'nav.teklifler', icon: 'pi pi-file-edit', group: 'ticaret', permission: 'SIPARIS_READ' },
  { path: '/crm', labelKey: 'nav.crm', icon: 'pi pi-bullseye', group: 'ticaret', permission: 'SIPARIS_READ', advanced: true },
  { path: '/crm-merkezi', labelKey: 'nav.crmMerkezi', icon: 'pi pi-user-edit', group: 'ticaret', permission: 'SIPARIS_READ', advanced: true },
  { path: '/adres-defteri', labelKey: 'nav.adresDefteri', icon: 'pi pi-address-book', group: 'ticaret', permission: 'CARI_READ' },
  { path: '/e-fatura', labelKey: 'nav.eFatura', icon: 'pi pi-file-pdf', group: 'ticaret', permission: 'FATURA_READ', advanced: true },
  { path: '/satinalma', labelKey: 'nav.satinalma', icon: 'pi pi-shopping-bag', group: 'ticaret', permission: 'SATINALMA_READ', advanced: true },
  { path: '/tedarik', labelKey: 'nav.tedarikMerkezi', icon: 'pi pi-cart-plus', group: 'ticaret', permission: 'SATINALMA_READ' },
  { path: '/siparisler', labelKey: 'nav.siparis', icon: 'pi pi-receipt', group: 'ticaret', permission: 'SIPARIS_READ', advanced: true },
  { path: '/siparis-takip', labelKey: 'nav.siparisTakip', icon: 'pi pi-sitemap', group: 'ticaret', permission: 'SIPARIS_READ' },
  { path: '/teslimatlar', labelKey: 'nav.teslimatlar', icon: 'pi pi-truck', group: 'ticaret', permission: 'SIPARIS_READ' },
  { path: '/saha-takip', labelKey: 'nav.sahaTakip', icon: 'pi pi-map', group: 'ticaret', permission: 'SIPARIS_READ' },
  { path: '/irsaliyeler', labelKey: 'nav.irsaliye', icon: 'pi pi-file-export', group: 'ticaret', permission: 'IRSALIYE_READ', advanced: true },
  { path: '/fiyat-listesi', labelKey: 'nav.fiyatListesi', icon: 'pi pi-tag', group: 'ticaret', permission: 'STOK_READ', advanced: true },
  { path: '/iskonto-kurallari', labelKey: 'nav.iskontoKurallari', icon: 'pi pi-percentage', group: 'ticaret', permission: 'STOK_READ', advanced: true },
  {
    path: '/pos-kampanyalar',
    labelKey: 'nav.posKampanyalar',
    icon: 'pi pi-ticket',
    group: 'ticaret',
    roller: ['ADMIN', 'MUHASEBE'],
    advanced: true
  },
  { path: '/iadeler', labelKey: 'nav.iade', icon: 'pi pi-replay', group: 'ticaret', permission: 'SIPARIS_READ', advanced: true },

  // Destek: yardim masasi (talep + canli destek) ve bilgi bankasi/wiki.
  { path: '/destek', labelKey: 'nav.destekMerkezi', icon: 'pi pi-headphones', group: 'destek', permission: 'DESTEK_READ' },
  { path: '/bilgi-bankasi', labelKey: 'nav.bilgiBankasi', icon: 'pi pi-question-circle', group: 'destek', permission: 'BILGI_READ' },
  { path: '/voip', labelKey: 'nav.voip', icon: 'pi pi-phone', group: 'destek', permission: 'VOIP_READ' },

  // Pazarlama: kampanya studyosu (e-posta/SMS), segmentler, izinler, otomasyonlar.
  { path: '/pazarlama', labelKey: 'nav.pazarlama', icon: 'pi pi-megaphone', group: 'pazarlama', permission: 'PAZARLAMA_READ' },

  { path: '/stoklar', labelKey: 'nav.stok', icon: 'pi pi-box', group: 'envanter', permission: 'STOK_READ' },
  { path: '/kritik-stok', labelKey: 'nav.kritikStok', icon: 'pi pi-exclamation-triangle', group: 'envanter', permission: 'STOK_READ', advanced: true },
  { path: '/depolar', labelKey: 'nav.depo', icon: 'pi pi-warehouse', group: 'envanter', permission: 'STOK_READ', advanced: true },
  { path: '/stok-seriler', labelKey: 'nav.serilot', icon: 'pi pi-qrcode', group: 'envanter', permission: 'STOK_READ', advanced: true },
  { path: '/stok-sayim', labelKey: 'nav.stokSayim', icon: 'pi pi-sort-alt', group: 'envanter', permission: 'STOK_READ', advanced: true },
  { path: '/stok-zekasi', labelKey: 'nav.stokZekasi', icon: 'pi pi-lightbulb', group: 'envanter', permission: 'STOK_READ', advanced: true },
  { path: '/stok-duzeltmeler', labelKey: 'nav.stokDuzeltmeler', icon: 'pi pi-sliders-h', group: 'envanter', permission: 'STOK_READ', advanced: true },
  { path: '/sube-transferleri', labelKey: 'nav.subeTransferleri', icon: 'pi pi-arrows-h', group: 'envanter', permission: 'STOK_READ' },
  { path: '/uretim', labelKey: 'nav.uretim', icon: 'pi pi-wrench', group: 'envanter' },
  { path: '/kalite', labelKey: 'nav.kalite', icon: 'pi pi-verified', group: 'envanter', permission: 'KALITE_READ' },
  { path: '/bakim', labelKey: 'nav.bakim', icon: 'pi pi-refresh', group: 'envanter', permission: 'BAKIM_READ' },
  { path: '/plm', labelKey: 'nav.plm', icon: 'pi pi-code-branch', group: 'envanter', permission: 'PLM_READ' },

  { path: '/personel', labelKey: 'nav.personel', icon: 'pi pi-id-card', group: 'yonetim', permission: 'IK_READ' },
  { path: '/ozluk', labelKey: 'nav.ozluk', icon: 'pi pi-folder-plus', group: 'yonetim', permission: 'OZLUK_READ' },
  { path: '/ise-alim', labelKey: 'nav.iseAlim', icon: 'pi pi-user-plus', group: 'yonetim', permission: 'ISEALIM_READ' },
  { path: '/performans', labelKey: 'nav.performans', icon: 'pi pi-trophy', group: 'yonetim', permission: 'PERFORMANS_READ' },
  { path: '/puantaj', labelKey: 'nav.puantaj', icon: 'pi pi-clock', group: 'yonetim', permission: 'IK_READ', advanced: true },
  { path: '/izinler', labelKey: 'nav.izin', icon: 'pi pi-calendar-minus', group: 'yonetim', permission: 'IK_READ', advanced: true },
  { path: '/projeler', labelKey: 'nav.proje', icon: 'pi pi-folder', group: 'yonetim', advanced: true },
  {
    path: '/maas-bordro',
    labelKey: 'nav.maasBordro',
    icon: 'pi pi-calculator',
    group: 'yonetim',
    permission: 'IK_READ',
    roller: ['ADMIN', 'MUHASEBE'],
    advanced: true
  },
  {
    path: '/resmi-ik',
    labelKey: 'nav.resmiIk',
    icon: 'pi pi-file-plus',
    group: 'yonetim',
    permission: 'IK_READ',
    roller: ['ADMIN', 'MUHASEBE']
  },
  { path: '/vardiyalar', labelKey: 'nav.vardiya', icon: 'pi pi-stopwatch', group: 'yonetim', permission: 'IK_READ', advanced: true },
  { path: '/filo', labelKey: 'nav.filo', icon: 'pi pi-car', group: 'yonetim', permission: 'FILO_READ' },

  // Ayarlar disindaki yonetim/kesif sayfalari Ayarlar > Yonetim'de listelenir
  // (bkz. config/ayarlar.js); sidebar'da yalniz Ayarlar girisi kalir.
  // Ayarlar temel modda da erisilebilir olmali (advanced kaldirildi).
  { path: '/hesap-ayarlari', labelKey: 'nav.hesapAyarlari', icon: 'pi pi-cog', group: 'sistem' },
  { path: '/ozel-alanlar', labelKey: 'nav.ozelAlanlar', icon: 'pi pi-list', group: 'sistem', permission: 'OZEL_ALAN_READ' },
  { path: '/otomasyon', labelKey: 'nav.otomasyon', icon: 'pi pi-play-circle', group: 'sistem', permission: 'OTOMASYON_READ' },
  { path: '/sistem', labelKey: 'nav.sistemMerkezi', icon: 'pi pi-shield', group: 'sistem', permission: 'SISTEM_READ', advanced: true },

  { path: '/yonetici-kokpiti', labelKey: 'nav.yoneticiKokpiti', icon: 'pi pi-gauge', group: 'rapor', admin: true },
  { path: '/raporlar', labelKey: 'nav.rapor', icon: 'pi pi-chart-bar', group: 'rapor', permission: 'RAPOR_READ' },
  { path: '/raporlar/gorunumler-360', labelKey: 'nav.gorunum360', icon: 'pi pi-globe', group: 'rapor', permission: 'RAPOR_READ' },
  { path: '/raporlar/karlilik-analizi', labelKey: 'nav.karlilikAnalizi', icon: 'pi pi-chart-pie', group: 'rapor', permission: 'RAPOR_READ' },
  { path: '/raporlar/fatura-gecmis', labelKey: 'nav.faturaGecmisRaporu', icon: 'pi pi-history', group: 'rapor', permission: 'RAPOR_READ' },
  { path: '/perakende-raporlari', labelKey: 'nav.perakendeRaporlari', icon: 'pi pi-shop', group: 'rapor', permission: 'RAPOR_READ' },
  { path: '/vergi-raporlari', labelKey: 'nav.vergiRaporlari', icon: 'pi pi-file-check', group: 'rapor', permission: 'RAPOR_READ', advanced: true },
  { path: '/anomaliler', labelKey: 'nav.anomaliler', icon: 'pi pi-exclamation-circle', group: 'rapor', permission: 'RAPOR_READ', advanced: true },
  { path: '/hareketler', labelKey: 'nav.hareket', icon: 'pi pi-chart-line', group: 'rapor', permission: 'RAPOR_READ' },

  // Araclar: gunluk kisisel calisma araclari (rapor grubundan sonra en altta).
  { path: '/notlar', labelKey: 'nav.notlar', icon: 'pi pi-pen-to-square', group: 'araclar' },
  { path: '/sifre-kasasi', labelKey: 'nav.sifreKasasi', icon: 'pi pi-lock', group: 'araclar' },
  { path: '/kitaplik', labelKey: 'nav.kitaplik', icon: 'pi pi-bookmark', group: 'araclar' }
]

/** Registry kayitlari; `order` menu dizisindeki siradan uretilir. */
export const NAV_OGELERI = MENU_TANIMLARI.map((oge, indeks) => ({
  ...oge,
  order: indeks + 1
}))

/**
 * Menu olmayan ama baslik haritasinda yer alan route'lar.
 * (Yasal metin alias'lari.)
 */
export const EK_ROTA_BASLIKLARI = {
  '/kullanim-sartlari': 'nav.yasal',
  '/gizlilik-politikasi': 'nav.yasal'
}

/** Router'in ihtiyac duydugu path -> i18n titleKey haritasi. */
export const ROTA_BASLIK_ANAHTARLARI = {
  ...NAV_OGELERI.reduce((harita, oge) => {
    if (oge.labelKey) harita[oge.path] = oge.labelKey
    return harita
  }, {}),
  // Sidebar'dan Ayarlar > Yonetim'e tasinan sayfalar ayni kaynaktan gelir.
  ...YONETIM_BAGLANTILARI.reduce((harita, baglanti) => {
    harita[baglanti.yol] = baglanti.labelKey
    return harita
  }, {}),
  ...EK_ROTA_BASLIKLARI
}

/**
 * Parametreli/dinamik rotalar icin baslik desenleri.
 * `ROTA_BASLIK_ANAHTARLARI` birebir path eslesmelerine ayrilmistir (miktar
 * sozlesmesi korunur); dinamik rotalar bu ayri listeden cozulur.
 */
export const OZEL_ROTA_BASLIKLARI = [
  {
    desen: /^\/faturalar\/yeni$/,
    labelKey: 'rotaBasliklari.yeniFatura',
    ustYol: '/faturalar'
  },
  {
    desen: /^\/faturalar\/[^/]+\/duzenle$/,
    labelKey: 'rotaBasliklari.faturaDuzenle',
    ustYol: '/faturalar'
  },
  {
    desen: /^\/faturalar\/[^/]+$/,
    labelKey: 'rotaBasliklari.faturaDetayi',
    ustYol: '/faturalar'
  },
  {
    desen: /^\/istisnalar\/[^/]+$/,
    labelKey: 'rotaBasliklari.istisnaDetayi',
    ustYol: '/istisnalar'
  }
]

/** Dinamik rota eslesmesi; bulunamazsa null. */
export function rotaOzelBasligi(path) {
  return OZEL_ROTA_BASLIKLARI.find((kayit) => kayit.desen.test(path)) || null
}

/** Sidebar icin sirali kayitlar. */
export function sidebarOgeleri() {
  return [...NAV_OGELERI].sort((a, b) => a.order - b.order)
}

/** Bir path'in i18n baslik anahtari; bilinmiyorsa null. */
export function rotaBasligi(path) {
  return ROTA_BASLIK_ANAHTARLARI[path] || rotaOzelBasligi(path)?.labelKey || null
}

/** Bir path'in registry bilgisi; menu degilse yonetim veya baslik-only kayit. */
export function rotaBilgisi(path) {
  const oge = NAV_OGELERI.find((kayit) => kayit.path === path)
  if (oge) return oge
  const yonetim = YONETIM_BAGLANTILARI.find((baglanti) => baglanti.yol === path)
  if (yonetim) {
    return {
      path: yonetim.yol,
      labelKey: yonetim.labelKey,
      group: 'yonetim',
      yonetim: true
    }
  }
  const labelKey = EK_ROTA_BASLIKLARI[path]
  return labelKey ? { path, labelKey } : null
}

/** Grup etiketi i18n anahtari. */
export function grupEtiketi(group) {
  return NAV_GRUPLARI[group] || ''
}

/**
 * Verilen ogeleri grup basliklarina gore paketler (sira korunur).
 * Varsayilan: tum sidebar ogeleri.
 */
export function menuGruplari(ogeler = sidebarOgeleri()) {
  const harita = new Map(
    NAV_GRUP_SIRASI.map((id) => [id, { id, labelKey: NAV_GRUPLARI[id], items: [] }])
  )
  for (const oge of ogeler) {
    if (oge.group && harita.has(oge.group)) harita.get(oge.group).items.push(oge)
  }
  return [...harita.values()].filter((grup) => grup.items.length > 0)
}
