/**
 * Hesap Ayarları bilgi mimarisi tek kaynak.
 *
 * - AYAR_BOLUMLERI: Ayarlar kabuğundaki 8 iç bölüm (etiket/ikon/açıklama).
 * - YONETIM_BAGLANTILARI: Ayarlar'dan linklenen, ayrı sayfa olarak kalan
 *   yönetim/keşif sayfaları. Görünürlük authStore rol/izinleriyle belirlenir.
 */

export const AYAR_BOLUMLERI = [
  {
    key: 'profil',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.profil',
    ikon: 'pi pi-user',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.profilMetni',
    anahtar: ['profil', 'ad', 'avatar', 'foto', 'kullanici', 'firma']
  },
  {
    key: 'guvenlik',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.guvenlik',
    ikon: 'pi pi-shield',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.guvenlikMetni',
    durum: 'islemler',
    anahtar: ['guvenlik', 'güvenlik', '2fa', 'sifre', 'şifre', 'passkey', 'oturum', 'ip']
  },
  {
    key: 'gorunum',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.gorunum',
    ikon: 'pi pi-palette',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.gorunumMetni',
    durum: 'bilgi',
    anahtar: ['gorunum', 'görünüm', 'tema', 'renk', 'dil', 'tema modu']
  },
  {
    key: 'bildirimler',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.bildirimler',
    ikon: 'pi pi-bell',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.bildirimlerMetni',
    anahtar: ['bildirim', 'bildirimler', 'tercih', 'push', 'masaustu', 'masaüstü']
  },
  {
    key: 'entegrasyonlar',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.entegrasyonlar',
    ikon: 'pi pi-link',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.entegrasyonlarMetni',
    durum: 'islemler',
    anahtar: ['entegrasyon', 'ai', 'yapay zeka', 'api', 'token']
  },
  {
    key: 'yazdirma',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.yazdirma',
    ikon: 'pi pi-print',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.yazdirmaMetni',
    durum: 'islemler',
    anahtar: ['yazdirma', 'yazdırma', 'fatura sablonu', 'fatura şablonu', 'fis', 'fiş']
  },
  {
    key: 'sistem',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.sistem',
    ikon: 'pi pi-sync',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.sistemMetni',
    anahtar: ['sistem', 'guncelleme', 'güncelleme', 'surum', 'sürüm']
  },
  {
    key: 'marka',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.marka',
    ikon: 'pi pi-image',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.markaMetni',
    durum: 'islemler',
    anahtar: ['marka', 'logo', 'kurumsal']
  }
]

export const AYAR_BOLUM_ANAHTARLARI = AYAR_BOLUMLERI.map((bolum) => bolum.key)

// Marka ve Yazdirma bölümleri backend'de ADMIN, USER, MUHASEBE yetkisiyle
// (SirketController logo / fatura-sablonu / pos-fis-ayarlari PUT) calisir.
export const SIRKET_AYAR_ROLLERI = ['ADMIN', 'USER', 'MUHASEBE']

export function sirketAyarlariDuzenlenebilir(authStore) {
  return SIRKET_AYAR_ROLLERI.includes(authStore?.kullanici?.role)
}

export function ayarBolumuErisilebilir(anahtar, authStore) {
  if (anahtar === 'entegrasyonlar' || anahtar === 'sistem') return authStore?.isAdmin === true
  if (anahtar === 'marka' || anahtar === 'yazdirma') return sirketAyarlariDuzenlenebilir(authStore)
  return true
}

/**
 * Yönetim/keşif bağlantıları (ayrı sayfalar). Rol/izinler router guard ve
 * sidebar kurallarıyla aynıdır; admin olmayan kullanıcıya yetkisiz bağlantı
 * gösterilmez.
 */
export const YONETIM_BAGLANTILARI = [
  {
    key: 'sirketler',
    yol: '/sirketler',
    labelKey: 'nav.sirket',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.sirketler',
    ikon: 'pi pi-building',
    admin: true,
    permission: 'SISTEM_READ'
  },
  {
    key: 'kullanicilar',
    yol: '/kullanicilar',
    labelKey: 'nav.kullanici',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.kullanicilar',
    ikon: 'pi pi-users',
    admin: true,
    permission: 'SISTEM_READ'
  },
  {
    key: 'yetki-yonetimi',
    yol: '/yetki-yonetimi',
    labelKey: 'nav.yetkiler',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.yetkiYonetimi',
    ikon: 'pi pi-key',
    admin: true,
    permission: 'SISTEM_READ'
  },
  {
    key: 'subeler',
    yol: '/subeler',
    labelKey: 'nav.sube',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.subeler',
    ikon: 'pi pi-sitemap',
    permission: 'SISTEM_READ',
    anahtar: ['şube', 'sube', 'şubeler', 'subeler']
  },
  {
    key: 'donemler',
    yol: '/donemler',
    labelKey: 'nav.donem',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.donemler',
    ikon: 'pi pi-calendar',
    permission: 'SISTEM_READ'
  },
  {
    key: 'yedekler',
    yol: '/yedekler',
    labelKey: 'nav.yedek',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.yedekler',
    ikon: 'pi pi-save',
    admin: true,
    permission: 'SISTEM_READ'
  },
  {
    key: 'sistem-durum',
    yol: '/sistem-durum',
    labelKey: 'nav.sistemDurum',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.sistemDurum',
    ikon: 'pi pi-server',
    admin: true
  },
  {
    key: 'veri-aktar',
    yol: '/veri-aktar',
    labelKey: 'nav.veriAktar',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.veriAktar',
    ikon: 'pi pi-upload',
    permission: 'SISTEM_READ'
  },
  {
    key: 'onay-ayarlari',
    yol: '/onay-ayarlari',
    labelKey: 'nav.onayAyarlari',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.onayAyarlari',
    ikon: 'pi pi-sliders-h',
    permission: 'SISTEM_READ'
  },
  {
    key: 'anomaliler',
    yol: '/anomaliler',
    labelKey: 'hesapAyarlari.anomaliKurallari',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.anomaliler',
    ikon: 'pi pi-exclamation-triangle',
    permission: 'RAPOR_READ'
  }
]

export function yonetimBaglantisiGorunur(baglanti, authStore) {
  if (!baglanti || !authStore?.kullanici) return false
  if (baglanti.admin && !authStore.isAdmin) return false
  if (baglanti.permission && !authStore.hasPermission(baglanti.permission)) return false
  return true
}

export function yonetimBaglantilari(authStore) {
  return YONETIM_BAGLANTILARI.filter((baglanti) => yonetimBaglantisiGorunur(baglanti, authStore))
}
