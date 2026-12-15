import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  YONETIM_BAGLANTILARI,
  AYAR_BOLUMLERI,
  ayarBolumuErisilebilir,
  yonetimBaglantilari
} from '../config/ayarlar.js'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')
const tr = JSON.parse(oku('locales/tr.json'))
const en = JSON.parse(oku('locales/en.json'))

const yetkili = (rol, isAdmin, yetkiler = []) => ({
  kullanici: { role: rol },
  isAdmin,
  hasPermission: (kod) => {
    if (isAdmin) return true
    if (!kod) return true
    return yetkiler.includes(kod)
  }
})

describe('Faz 4 — Ayarlar bilgi mimarisi ve keşif', () => {
  it('Yönetim bağlantıları istenen sayfaları ve rol/izin kurallarını taşır', () => {
    const yol = (key) => YONETIM_BAGLANTILARI.find((b) => b.key === key)
    expect(yol('sirketler')?.admin).toBe(true)
    expect(yol('kullanicilar')?.admin).toBe(true)
    expect(yol('yetki-yonetimi')?.admin).toBe(true)
    expect(yol('yedekler')?.admin).toBe(true)
    expect(yol('sistem-durum')?.admin).toBe(true)
    expect(yol('subeler')?.permission).toBe('SISTEM_READ')
    expect(yol('donemler')?.permission).toBe('SISTEM_READ')
    expect(yol('veri-aktar')?.permission).toBe('SISTEM_READ')
    expect(yol('onay-ayarlari')?.permission).toBe('SISTEM_READ')
    expect(yol('anomaliler')?.permission).toBe('RAPOR_READ')
  })

  it('yonetimBaglantilari admin/izin filtrelemesini tutarlı uygular', () => {
    expect(yonetimBaglantilari(yetkili('ADMIN', true, []))).toHaveLength(10)
    expect(yonetimBaglantilari(yetkili('USER', false, ['SISTEM_READ'])).map((b) => b.key)).toEqual([
      'subeler',
      'donemler',
      'veri-aktar',
      'onay-ayarlari'
    ])
    expect(
      yonetimBaglantilari(yetkili('USER', false, ['SISTEM_READ', 'RAPOR_READ'])).map((b) => b.key)
    ).toContain('anomaliler')
    expect(yonetimBaglantilari(yetkili('USER', false, []))).toHaveLength(0)
  })

  it('Ayarlar bölüm görünürlüğü tek yardımcıdan gelir', () => {
    expect(AYAR_BOLUMLERI).toHaveLength(8)
    expect(ayarBolumuErisilebilir('entegrasyonlar', yetkili('USER', false, []))).toBe(false)
    expect(ayarBolumuErisilebilir('entegrasyonlar', yetkili('ADMIN', true, []))).toBe(true)
    expect(ayarBolumuErisilebilir('marka', yetkili('USER', false, []))).toBe(true)
    expect(ayarBolumuErisilebilir('yazdirma', yetkili('MUHASEBE', false, []))).toBe(true)
    expect(ayarBolumuErisilebilir('yazdirma', yetkili('DRIVER', false, []))).toBe(false)
  })

  it('Hesap Ayarlari Yönetim grubu ve mobil listeyi gösterir; mükerrer hızlı bağlantı kartı yoktur', () => {
    const kod = oku('views/HesapAyarlari.vue')
    expect(kod).toMatch(/import \{[\s\S]*?AYAR_BOLUMLERI,[\s\S]*?\} from '\.\.\/config\/ayarlar\.js'/)
    expect(kod).toContain('yonetimBaglantilari(authStore)')
    expect(kod).toContain("t('hesapAyarlari.grupYonetim')")
    expect(kod).toMatch(/class="ayarlar-nav-baglanti"/)
    expect(kod).toMatch(/class="yonetim-mobil"/)
    expect(kod).not.toContain('hizliBaglantilar')
    expect(kod).not.toContain('ozet-baglanti')
  })

  it('Onay Ayarlari ve Sistem Durumu sayfaları Ayarlar bağlantısı taşır', () => {
    const onay = oku('views/OnayAyarlari.vue')
    const sistem = oku('views/SistemDurum.vue')
    expect(onay).toContain('data-test="onay-ayarlari-ayarlar"')
    expect(onay).toContain("router.push('/hesap-ayarlari')")
    expect(sistem).toContain('data-test="sistem-durum-ayarlar"')
    expect(sistem).toContain("router.push('/hesap-ayarlari')")
  })

  it('QuickSearch Ayarlar alt bölümleri ve yönetim sayfalarını yetkiyle arar', () => {
    const qs = oku('components/QuickSearch.vue')
    expect(qs).toContain('AYAR_BOLUMLERI')
    expect(qs).toContain('ayarBolumuErisilebilir')
    expect(qs).toContain('yonetimBaglantilari(authStore)')
    expect(qs).toMatch(/\/hesap-ayarlari\?bolum=\$\{bolum\.key\}/)
  })

  it('Metin tutarsızlıkları giderildi (tr/en simetrik)', () => {
    for (const dil of [tr, en]) {
      expect(dil.dashboard.aiYapilandirilmadi).toMatch(/Entegrasyonlar|Integrations/)
      expect(dil.hesapAyarlari.tokenAciklama).not.toMatch(/^ye /)
      expect(dil.hesapAyarlari.tokenAciklama.length).toBeGreaterThan(30)
      expect(dil.hesapAyarlari.introText).not.toMatch(/2FA/)
      expect(dil.hesapAyarlari.ipListesi).toBeTruthy()
      expect(dil.hesapAyarlari.ipListesiAciklama).toBeTruthy()
      expect(dil.hesapAyarlari.grupYonetim).toBeTruthy()
      expect(dil.hesapAyarlari.yonetimAciklamalari).toBeTruthy()
    }
    expect(tr.onayAyarlari.sil).toBe('Sıfırla')
    expect(en.onayAyarlari.sil).toBe('Reset')
    expect(tr.nav.hesapAyarlari).toBe('Ayarlar')
    expect(en.nav.hesapAyarlari).toBe('Settings')
    expect(tr.mobilMenu.hesap).toBe('Ayarlar')
    expect(en.mobilMenu.hesap).toBe('Settings')
    const trYonetim = Object.keys(tr.hesapAyarlari.yonetimAciklamalari).sort()
    const enYonetim = Object.keys(en.hesapAyarlari.yonetimAciklamalari).sort()
    expect(trYonetim).toEqual(enYonetim)
    expect(trYonetim).toHaveLength(10)
  })

  it('IP listesi hesapAyarlari anahtarlarını kullanır ve anomali bağlantısı içerir', () => {
    const ip = oku('components/anomali/IpWhitelistAyarlari.vue')
    expect(ip).toContain("t('hesapAyarlari.ipListesi')")
    expect(ip).toContain("t('hesapAyarlari.ipListesiAciklama')")
    expect(ip).not.toContain("t('anomaliler.ipListesi')")
    expect(ip).toContain('data-test="ip-anomali-kurallari"')
    expect(ip).toMatch(/router\?\.push\('\/anomaliler'\)/)
  })

  it('Onay Ayarlari sıfırlama diliyle tutarlı ve SIPARIS desteklenmeyen modül listesinden çıkarıldı', () => {
    const onay = oku('views/OnayAyarlari.vue')
    expect(onay).toContain('icon="pi pi-refresh"')
    expect(onay).toMatch(/TUM_MODULLER = \['MASRAF', 'SATINALMA', 'IZIN'\]/)
    expect(onay).not.toContain('SIPARIS:')
  })
})
