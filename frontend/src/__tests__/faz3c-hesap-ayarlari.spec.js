import { describe, it, expect } from 'vitest'
import { readFileSync, existsSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Faz3C — Hesap Ayarları revizyonu (kaynak-tabanlı doğrulama).
 */

const SRC = join(process.cwd(), 'src')
const kod = readFileSync(join(SRC, 'views/HesapAyarlari.vue'), 'utf8')
const fisKod = readFileSync(join(SRC, 'components/FisYazdirmaAyarlari.vue'), 'utf8')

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

  it('bildirim tipleri BildirimZili ile hizalı (AJANDA dahil)', () => {
    expect(kod).toMatch(/value: 'AJANDA'/)
  })
})

describe('Faz 1 — URL senkronlu bölümler ve tekil kaydet', () => {
  it('bölüm state i ?bolum=<anahtar> query si ve sabit anahtar listesiyle yönetilir', () => {
    expect(kod).toMatch(/BOLUM_ANAHTARLARI\s*=\s*\[/)
    expect(kod).toMatch(/route\?\.query\?\.bolum/)
    expect(kod).toMatch(/router\.replace\(/)
    expect(kod).toMatch(/bolum:\s*'bildirimler'/)
    expect(kod).toMatch(/bolum:\s*'entegrasyonlar'/)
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
    expect(kod).toMatch(/const bildirimPasif = computed\(\(\) => !bildirimDirty\.value\)/)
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

  it('bildirim ToggleSwitch input-id ve label for ile eşleşir', () => {
    expect(kod).toMatch(/:input-id="`bildirim-\$\{tip\.value\}`"/)
    expect(kod).toMatch(/:for="`bildirim-\$\{tip\.value\}`"/)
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
