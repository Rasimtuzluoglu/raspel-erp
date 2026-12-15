import { describe, it, expect } from 'vitest'
import { readFileSync, existsSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Faz3C — Hesap Ayarları revizyonu (kaynak-tabanlı doğrulama).
 */

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')
const kod = oku('views/HesapAyarlari.vue')
const fisKod = oku('components/FisYazdirmaAyarlari.vue')
const tercihKod = oku('composables/useBildirimTercihleri.js')
const zilKod = oku('components/BildirimZili.vue')
const tercihListesiKod = oku('components/BildirimTercihListesi.vue')
const temaKod = oku('composables/useTheme.js')
const switcherKod = oku('components/ThemeSwitcher.vue')

describe('Faz3C — Hesap Ayarları', () => {
  it('Kişisel / Sistem sol dikey gezinme var', () => {
    expect(kod).toMatch(/const navGruplari\s*=/)
    expect(kod).toMatch(/class="ayarlar-nav"/)
    expect(kod).toMatch(/grupKisisel/)
    expect(kod).toMatch(/grupSistem/)
  })

  it('şifre değiştirme tek kaynaktan (PasswordChangeModal) ve tembel yüklenir', () => {
    expect(kod).toMatch(/defineAsyncComponent\(\(\) => import\('\.\.\/components\/PasswordChangeModal\.vue'\)\)/)
    expect(kod).toMatch(/<PasswordChangeModal[\s\S]*?v-model:visible="sifreModalAcik"/)
    // Eski satır içi şifre formu kaldırıldı (duplikasyon yok).
    expect(kod).not.toMatch(/sifreForm\.mevcutSifre/)
  })

  it('avatar yükleme akışı var (dosya -> URL)', () => {
    expect(kod).toMatch(/const avatarSec\s*=/)
    expect(kod).toMatch(/uploadAPI\.foto\(/)
  })

  it('bildirim tipleri tek ortak kaynaktan gelir (AJANDA dahil)', () => {
    expect(tercihKod).toMatch(/tur: 'AJANDA'/)
    expect(tercihKod).toMatch(/export const BILDIRIM_TIPLERI/)
    // Kopya tip listesi Ayarlar ve zilde kalmadi.
    expect(kod).not.toMatch(/value: 'STOK'/)
    expect(zilKod).not.toMatch(/tur: 'STOK'/)
    expect(kod).toMatch(/<BildirimTercihListesi/)
    expect(zilKod).toMatch(/<BildirimTercihListesi/)
  })
})

describe('Faz 1 — URL senkronlu bölümler ve tekil kaydet', () => {
  it('bölüm state i ?bolum=<anahtar> query si ve sabit anahtar listesiyle yönetilir', () => {
    const ayarConfig = oku('config/ayarlar.js')
    expect(ayarConfig).toMatch(/export const AYAR_BOLUMLERI\s*=\s*\[/)
    expect(ayarConfig).toMatch(/export const AYAR_BOLUM_ANAHTARLARI = AYAR_BOLUMLERI\.map/)
    expect(kod).toMatch(/AYAR_BOLUM_ANAHTARLARI\.includes\(deger\)/)
    expect(kod).toMatch(/route\?\.query\?\.bolum/)
    expect(kod).toMatch(/router\.replace\(/)
    expect(ayarConfig).toMatch(/key: 'bildirimler'/)
    expect(ayarConfig).toMatch(/key: 'entegrasyonlar'/)
  })

  it('sabit indexli bölüm seçimi kalmadı', () => {
    expect(kod).not.toMatch(/bolumSec\(\d+\)/)
    expect(kod).not.toMatch(/bolum:\s*\d/)
  })

  it('profil ve bildirim kartlarında kopya Kaydet footer ı yok; sticky cubuk tek kaynak', () => {
    expect(kod).not.toMatch(/@click="profilKaydet"/)
    expect(kod).not.toMatch(/@click="tercihleriKaydet"/)
    expect(kod).toMatch(/data-test="bolum-kaydet"/)
  })

  it('kaydet butonu dirty durumuna bağlı engelli bayrağı taşır', () => {
    expect(kod).toMatch(/:disabled="bolumAksiyonEngelli"/)
    expect(kod).toMatch(/const profilPasif = computed\(\(\) => !profilDirty\.value\)/)
    expect(tercihKod).toMatch(/const pasif = computed\(\(\) => !dirty\.value\)/)
    expect(kod).toMatch(/engelli:\s*profilPasif/)
    expect(kod).toMatch(/engelli:\s*bildirimPasif/)
  })
})

describe('Faz 2 — yapı ve rol tutarlılığı', () => {
  it('gizli TabView/TabPanel ve tablist kalıntısı yok', () => {
    expect(kod).not.toMatch(/TabView|TabPanel/)
    expect(kod).not.toMatch(/p-tabview/)
    expect(kod).not.toMatch(/bolumler\[\d\]/)
  })

  it('bölüm erişimi anahtar ve role bağlı; admin uçları koşullu', () => {
    expect(kod).toMatch(/const bolumErisilebilir\s*=/)
    expect(kod).toMatch(/bolumYetkisiz/)
    expect(kod).toMatch(/const bolumVerileriniYukle\s*=/)
    expect(kod).toMatch(/if \(!anahtar \|\| !bolumErisilebilir\(anahtar\)\) return/)
  })

  it('ağır modallar tembel yüklenir', () => {
    expect(kod).toMatch(/defineAsyncComponent\(\(\) => import\('\.\.\/components\/FaturaTasarimModal\.vue'\)\)/)
    expect(kod).not.toMatch(/import FaturaTasarimModal from/)
    expect(kod).not.toMatch(/import PasswordChangeModal from/)
  })

  it('bildirim ToggleSwitch input-id ve label for ile eşleşir (ortak liste bileşeni)', () => {
    expect(tercihListesiKod).toMatch(/:input-id="`\$\{idOnek\}-\$\{tip\.tur\}`"/)
    expect(tercihListesiKod).toMatch(/:for="`\$\{idOnek\}-\$\{tip\.tur\}`"/)
    expect(kod).toMatch(/id-onek="bildirim"/)
  })

  it('FisYazdirmaAyarlari sessiz hata yutmez ve kopya ai-aciklama sınıfı kalmaz', () => {
    expect(fisKod).not.toMatch(/\.ai-aciklama/)
    expect(fisKod).toMatch(/fisKayitHata/)
    expect(fisKod).toMatch(/data-test="fis-kayit-hata"/)
    expect(fisKod).toMatch(/toastBildirim\.hata\(/)
    expect(fisKod).toMatch(/fis-durum/)
  })

  it('kullanılmayan SettingsCard bileşeni kaldırıldı', () => {
    expect(existsSync(join(SRC, 'components/SettingsCard.vue'))).toBe(false)
  })
})

describe('Faz 3 — tekilleştirme', () => {
  it('bildirim tercihleri zilde anlık, Ayarlar da toplu kaydetme ile aynı kaynağı kullanır', () => {
    expect(tercihListesiKod).toMatch(/otomatikKaydet/)
    expect(tercihListesiKod).toMatch(/tercihAyarla/)
    expect(kod).toMatch(/useBildirimTercihleri\(\)/)
    expect(zilKod).toMatch(/useBildirimTercihleri\(\)/)
    expect(zilKod).toMatch(/varyant="zil"/)
    expect(zilKod).toMatch(/:otomatik-kaydet="true"/)
    // Zilde masaüstü/PWA push izin yönetimi kopyası yok; tüm ayarlar bağlantısı var.
    expect(zilKod).not.toMatch(/usePushBildirim/)
    expect(zilKod).not.toMatch(/pushIzinIste|pushKapat|masaustuIzinVer/)
    expect(zilKod).toMatch(/data-test="bildirim-tum-ayarlar"/)
    expect(zilKod).toMatch(/'\/hesap-ayarlari'[\s\S]*?bolum:\s*'bildirimler'/)
  })

  it('kanal yönetimi Ayarlar Bildirimler bölümüne taşındı', () => {
    expect(kod).toMatch(/<BildirimKanallari\s*\/>/)
    expect(oku('components/BildirimKanallari.vue')).toMatch(/usePushBildirim\(\)/)
    expect(oku('components/BildirimKanallari.vue')).toMatch(/useMasaustuBildirim\(\)/)
  })

  it('tema paletleri tek kaynaktan gelir; kopya renk listesi yok', () => {
    expect(temaKod).toMatch(/export const TEMA_PALETLERI\s*=\s*\[/)
    expect(temaKod).toMatch(/export const SIRKET_PALETLERI = TEMA_PALETLERI\.map/)
    expect(kod).toMatch(/import \{ useTheme, TEMA_PALETLERI \} from '\.\.\/composables\/useTheme\.js'/)
    expect(kod).not.toMatch(/const renkler = \[/)
    expect(switcherKod).toMatch(/TEMA_PALETLERI/)
    expect(switcherKod).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
  })

  it('ThemeSwitcher erişilebilir kapatma düğmesi, Escape ve 44px hedefler içerir', () => {
    expect(switcherKod).toMatch(/<button[\s\S]*?class="close-btn"[\s\S]*?:aria-label="\$t\('common\.close'\)"/)
    expect(switcherKod).toMatch(/Escape/)
    expect(switcherKod).toMatch(/toggleRef\.value\?\.focus/)
    expect(switcherKod).toMatch(/width:\s*44px/)
    expect(switcherKod).toMatch(/height:\s*44px/)
  })

  it('logo yazma yolu tek kaynak (useSirketLogosu) üzerinden yürür', () => {
    const logoKod = oku('composables/useSirketLogosu.js')
    expect(logoKod).toMatch(/uploadAPI\.uploadSirketLogo\(/)
    expect(logoKod).toMatch(/sirketAPI\.updateLogo\(/)
    expect(kod).toMatch(/sirketLogosuDosyadanYukle/)
    expect(oku('views/Sirketler.vue')).toMatch(/sirketLogosuDosyadanYukle/)
    expect(oku('views/Sirketler.vue')).not.toMatch(/form\.value\.logoUrl = res\.data\.url/)
  })
})
