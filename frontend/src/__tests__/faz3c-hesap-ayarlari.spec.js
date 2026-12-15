import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Faz3C — Hesap Ayarları revizyonu (kaynak-tabanlı doğrulama).
 */

const SRC = join(process.cwd(), 'src')
const kod = readFileSync(join(SRC, 'views/HesapAyarlari.vue'), 'utf8')

describe('Faz3C — Hesap Ayarları', () => {
  it('Kişisel / Sistem sol dikey gezinme var', () => {
    expect(kod).toMatch(/const navGruplari\s*=/)
    expect(kod).toMatch(/class="ayarlar-nav"/)
    expect(kod).toMatch(/grupKisisel/)
    expect(kod).toMatch(/grupSistem/)
  })

  it('şifre değiştirme tek kaynaktan (PasswordChangeModal)', () => {
    expect(kod).toMatch(/import PasswordChangeModal from '\.\.\/components\/PasswordChangeModal\.vue'/)
    expect(kod).toMatch(/<PasswordChangeModal v-model:visible="sifreModalAcik"/)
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
