/**
 * Hesap Ayarları bilgi mimarisi tek kaynak.
 *
 * - AYAR_BOLUMLERI: Ayarlar kabuğundaki 7 iç bölüm (etiket/ikon/açıklama).
 *   `kayit` bölümün kaydetme modelini, `ustNotKey` ise üst çubuktaki durum
 *   notunu tek yerden belirler:
 *   - toplu: kart içi değişiklikler üst çubuktaki Kaydet ile gönderilir.
 *   - aninda: seçim/işlem yapıldığı anda uygulanır.
 *   - otomatik: alan değişince kendiliğinden kaydedilir.
 *   - kartIci: kaydetme ilgili kartın kendi aksiyonuyla yapılır.
 * - YONETIM_GRUPLARI / YONETIM_BAGLANTILARI: Ayarlar'dan linklenen, ayrı
 *   sayfa olarak kalan yönetim sayfaları. Navigasyon başlık registry'si,
 *   Ayarlar ekranı ve QuickSearch aynı kaydı kullanır. Görünürlük authStore
 *   rol/izinleriyle belirlenir; kısıtlar router meta/guard ile aynıdır.
 */

export const AYAR_KAYIT_TIPLERI = ['toplu', 'aninda', 'otomatik', 'kartIci']

export const AYAR_BOLUMLERI = [
  {
    key: 'profil',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.profil',
    ikon: 'pi pi-user',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.profilMetni',
    kayit: 'toplu',
    anahtar: ['profil', 'ad', 'avatar', 'foto', 'kullanici', 'firma']
  },
  {
    key: 'guvenlik',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.guvenlik',
    ikon: 'pi pi-shield',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.guvenlikMetni',
    kayit: 'aninda',
    ustNotKey: 'hesapAyarlari.bolumNotlari.guvenlikNotu',
    anahtar: ['guvenlik', 'güvenlik', '2fa', 'sifre', 'şifre', 'passkey', 'oturum', 'ip']
  },
  {
    key: 'gorunum',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.gorunum',
    ikon: 'pi pi-palette',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.gorunumMetni',
    kayit: 'aninda',
    ustNotKey: 'hesapAyarlari.anindaUygulanir',
    anahtar: ['gorunum', 'görünüm', 'tema', 'renk', 'dil', 'tema modu']
  },
  {
    key: 'bildirimler',
    grup: 'kisisel',
    labelKey: 'hesapAyarlari.bildirimler',
    ikon: 'pi pi-bell',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.bildirimlerMetni',
    kayit: 'toplu',
    anahtar: ['bildirim', 'bildirimler', 'tercih', 'push', 'masaustu', 'masaüstü']
  },
  {
    key: 'entegrasyonlar',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.entegrasyonlar',
    ikon: 'pi pi-link',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.entegrasyonlarMetni',
    kayit: 'kartIci',
    ustNotKey: 'hesapAyarlari.bolumNotlari.entegrasyonlarNotu',
    anahtar: ['entegrasyon', 'ai', 'yapay zeka', 'api', 'token']
  },
  {
    key: 'yazdirma',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.yazdirma',
    ikon: 'pi pi-print',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.yazdirmaMetni',
    kayit: 'otomatik',
    ustNotKey: 'hesapAyarlari.bolumNotlari.yazdirmaNotu',
    anahtar: ['yazdirma', 'yazdırma', 'fatura sablonu', 'fatura şablonu', 'fis', 'fiş']
  },
  {
    key: 'marka',
    grup: 'sistem',
    labelKey: 'hesapAyarlari.marka',
    ikon: 'pi pi-image',
    aciklamaKey: 'hesapAyarlari.bolumAcinlamalari.markaMetni',
    kayit: 'aninda',
    ustNotKey: 'hesapAyarlari.bolumNotlari.markaNotu',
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
  if (anahtar === 'entegrasyonlar') return authStore?.isAdmin === true
  if (anahtar === 'marka' || anahtar === 'yazdirma') return sirketAyarlariDuzenlenebilir(authStore)
  return true
}

/** Yönetim bağlantılarının alt grupları (sıra ve etiket tek kaynak). */
export const YONETIM_GRUPLARI = [
  { key: 'organizasyon', labelKey: 'hesapAyarlari.yonetimGruplari.organizasyon' },
  { key: 'erisim', labelKey: 'hesapAyarlari.yonetimGruplari.erisim' },
  { key: 'veriSistem', labelKey: 'hesapAyarlari.yonetimGruplari.veriSistem' },
  { key: 'kurallar', labelKey: 'hesapAyarlari.yonetimGruplari.kurallar' }
]

/**
 * Yönetim bağlantıları (ayrı sayfalar) — 4 alt grupta tek kaynak.
 * Rol/izin kısıtları router meta/guard ile aynıdır; admin olmayan veya
 * izni olmayan kullanıcıya bağlantı gösterilmez.
 */
export const YONETIM_BAGLANTILARI = [
  {
    key: 'sirketler',
    yol: '/sirketler',
    labelKey: 'nav.sirket',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.sirketler',
    ikon: 'pi pi-building',
    admin: true,
    grup: 'organizasyon'
  },
  {
    key: 'subeler',
    yol: '/subeler',
    labelKey: 'nav.sube',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.subeler',
    ikon: 'pi pi-sitemap',
    permission: 'SISTEM_READ',
    grup: 'organizasyon',
    anahtar: ['şube', 'sube', 'şubeler', 'subeler']
  },
  {
    key: 'donemler',
    yol: '/donemler',
    labelKey: 'nav.donem',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.donemler',
    ikon: 'pi pi-calendar',
    permission: 'SISTEM_READ',
    grup: 'organizasyon'
  },
  {
    key: 'yeni-yil-sihirbazi',
    yol: '/yeni-yil-sihirbazi',
    labelKey: 'nav.yeniYil',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.yeniYil',
    ikon: 'pi pi-sparkles',
    admin: true,
    grup: 'organizasyon',
    anahtar: ['yeni yıl', 'yeni yil', 'sihirbaz', 'yıl kapanışı', 'yil kapanisi']
  },
  {
    key: 'kullanicilar',
    yol: '/kullanicilar',
    labelKey: 'nav.kullanici',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.kullanicilar',
    ikon: 'pi pi-users',
    admin: true,
    grup: 'erisim'
  },
  {
    key: 'yetki-yonetimi',
    yol: '/yetki-yonetimi',
    labelKey: 'nav.yetkiler',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.yetkiYonetimi',
    ikon: 'pi pi-key',
    admin: true,
    grup: 'erisim',
    anahtar: ['yetki', 'yetkiler', 'rol', 'roller', 'izin']
  },
  {
    key: 'veri-aktar',
    yol: '/veri-aktar',
    labelKey: 'nav.veriAktar',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.veriAktar',
    ikon: 'pi pi-upload',
    permission: 'SISTEM_READ',
    grup: 'veriSistem'
  },
  {
    key: 'sistem-merkezi',
    yol: '/sistem',
    labelKey: 'nav.sistemMerkezi',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.sistemMerkezi',
    ikon: 'pi pi-shield',
    permission: 'SISTEM_READ',
    grup: 'veriSistem',
    anahtar: [
      'sistem',
      'sistem merkezi',
      'sistem durumu',
      'saglik',
      'sağlık',
      'yedekleme',
      'yedek',
      'denetim',
      'hata',
      'guncelleme',
      'güncelleme'
    ]
  },
  {
    key: 'onay-ayarlari',
    yol: '/onay-ayarlari',
    labelKey: 'nav.onayAyarlari',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.onayAyarlari',
    ikon: 'pi pi-sliders-h',
    permission: 'SISTEM_READ',
    grup: 'kurallar'
  },
  {
    key: 'kategoriler',
    yol: '/kategoriler',
    labelKey: 'nav.kategori',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.kategoriler',
    ikon: 'pi pi-tags',
    permission: 'STOK_READ',
    grup: 'kurallar',
    anahtar: ['kategori', 'kategoriler', 'ürün kategorisi', 'urun kategorisi']
  },
  {
    key: 'yasal',
    yol: '/yasal',
    labelKey: 'nav.yasal',
    aciklamaKey: 'hesapAyarlari.yonetimAciklamalari.yasal',
    ikon: 'pi pi-file-check',
    grup: 'kurallar',
    anahtar: ['yasal', 'metin', 'kullanım şartları', 'gizlilik', 'kvkk']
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

/** Görünür yönetim bağlantılarını alt gruplara paketler; boş gruplar düşer. */
export function yonetimGruplari(authStore) {
  const gorunur = yonetimBaglantilari(authStore)
  return YONETIM_GRUPLARI
    .map((grup) => ({
      ...grup,
      baglantilar: gorunur.filter((baglanti) => baglanti.grup === grup.key)
    }))
    .filter((grup) => grup.baglantilar.length > 0)
}
