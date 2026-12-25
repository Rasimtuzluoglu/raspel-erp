import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  YONETIM_GRUPLARI,
  YONETIM_BAGLANTILARI,
  AYAR_BOLUMLERI,
  ayarBolumuErisilebilir,
  yonetimBaglantilari,
  yonetimGruplari
} from '../config/ayarlar.js'
import { KISAYOL_KATALOGU } from '../utils/dashboardKisayollar.js'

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
  it('Yönetim bağlantıları 4 alt grupta istenen sayfaları ve rol/izin kurallarını taşır', () => {
    const yol = (key) => YONETIM_BAGLANTILARI.find((b) => b.key === key)
    expect(YONETIM_GRUPLARI.map((g) => g.key)).toEqual([
      'organizasyon',
      'erisim',
      'veriSistem',
      'kurallar'
    ])
    expect(YONETIM_BAGLANTILARI).toHaveLength(11)
    expect(yol('anomaliler')).toBeUndefined()
    expect(yol('yedekler')).toBeUndefined()
    expect(yol('sistem-durum')).toBeUndefined()
    // Organizasyon
    expect(yol('sirketler')?.admin).toBe(true)
    expect(yol('subeler')?.permission).toBe('SISTEM_READ')
    expect(yol('donemler')?.permission).toBe('SISTEM_READ')
    expect(yol('yeni-yil-sihirbazi')?.admin).toBe(true)
    // Erişim & Yetki
    expect(yol('kullanicilar')?.admin).toBe(true)
    expect(yol('yetki-yonetimi')?.admin).toBe(true)
    // Veri & Sistem
    expect(yol('veri-aktar')?.permission).toBe('SISTEM_READ')
    expect(yol('sistem-merkezi')?.yol).toBe('/sistem')
    expect(yol('sistem-merkezi')?.permission).toBe('SISTEM_READ')
    expect(yol('sistem-merkezi')?.grup).toBe('veriSistem')
    expect(yol('sistem-merkezi')?.labelKey).toBe('nav.sistemMerkezi')
    // Kurallar & Tanımlar
    expect(yol('onay-ayarlari')?.permission).toBe('SISTEM_READ')
    expect(yol('kategoriler')?.permission).toBe('STOK_READ')
    expect(yol('yasal')?.admin).toBeUndefined()
    expect(yol('yasal')?.permission).toBeUndefined()
    for (const baglanti of YONETIM_BAGLANTILARI) {
      expect(baglanti.grup, baglanti.key).toBeTruthy()
    }
  })

  it('yonetimBaglantilari admin/izin filtrelemesini tutarlı uygular', () => {
    expect(yonetimBaglantilari(yetkili('ADMIN', true, []))).toHaveLength(11)
    expect(yonetimBaglantilari(yetkili('USER', false, ['SISTEM_READ'])).map((b) => b.key)).toEqual([
      'subeler',
      'donemler',
      'veri-aktar',
      'sistem-merkezi',
      'onay-ayarlari',
      'yasal'
    ])
    expect(
      yonetimBaglantilari(yetkili('USER', false, ['SISTEM_READ', 'RAPOR_READ'])).map((b) => b.key)
    ).not.toContain('anomaliler')
    expect(yonetimBaglantilari(yetkili('USER', false, ['SISTEM_READ', 'STOK_READ'])).map((b) => b.key))
      .toContain('kategoriler')
    expect(yonetimBaglantilari(yetkili('USER', false, [])).map((b) => b.key)).toEqual(['yasal'])
  })

  it('yonetimGruplari boş grupları eleyerek görünür bağlantıları gruplar', () => {
    const admin = yonetimGruplari(yetkili('ADMIN', true, []))
    expect(admin.map((g) => g.key)).toEqual(['organizasyon', 'erisim', 'veriSistem', 'kurallar'])
    expect(admin.map((g) => g.baglantilar.length)).toEqual([4, 2, 2, 3])
    const kullanici = yonetimGruplari(yetkili('USER', false, ['SISTEM_READ']))
    expect(kullanici.map((g) => g.key)).toEqual(['organizasyon', 'veriSistem', 'kurallar'])
    expect(kullanici.find((g) => g.key === 'yonetim')).toBeUndefined()
    expect(kullanici.every((g) => g.baglantilar.length > 0)).toBe(true)
  })

  it('Ayarlar bölüm görünürlüğü tek yardımcıdan gelir', () => {
    expect(AYAR_BOLUMLERI).toHaveLength(7)
    expect(AYAR_BOLUMLERI.map((b) => b.key)).not.toContain('sistem')
    expect(ayarBolumuErisilebilir('entegrasyonlar', yetkili('USER', false, []))).toBe(false)
    expect(ayarBolumuErisilebilir('entegrasyonlar', yetkili('ADMIN', true, []))).toBe(true)
    expect(ayarBolumuErisilebilir('sistem', yetkili('USER', false, []))).toBe(true)
    expect(ayarBolumuErisilebilir('marka', yetkili('USER', false, []))).toBe(true)
    expect(ayarBolumuErisilebilir('yazdirma', yetkili('MUHASEBE', false, []))).toBe(true)
    expect(ayarBolumuErisilebilir('yazdirma', yetkili('DRIVER', false, []))).toBe(false)
  })

  it('Hesap Ayarlari Yönetim grubunu 4 alt grupta gösterir; mükerrer hızlı bağlantı kartı yoktur', () => {
    const kod = oku('views/HesapAyarlari.vue')
    expect(kod).toMatch(/import \{[\s\S]*?AYAR_BOLUMLERI,[\s\S]*?\} from '\.\.\/config\/ayarlar\.js'/)
    expect(kod).toContain('yonetimGruplari(authStore)')
    expect(kod).toContain("t('hesapAyarlari.grupYonetim')")
    expect(kod).toMatch(/class="ayarlar-nav-baglanti"/)
    expect(kod).toMatch(/class="ayarlar-nav-alt-grup"/)
    expect(kod).toMatch(/class="yonetim-mobil"/)
    expect(kod).not.toContain('hizliBaglantilar')
    expect(kod).not.toContain('ozet-baglanti')
  })

  it('Taşınan yönetim sayfaları PageHeader üzerinden tek merkezî Ayarlar dönüşü taşır', () => {
    const ph = oku('components/PageHeader.vue')
    expect(ph).toContain('YONETIM_BAGLANTILARI')
    expect(ph).toContain("'/hesap-ayarlari'")
    expect(ph).toContain('pi pi-arrow-left')
    expect(ph).toContain('data-test="page-header-ayarlar"')
    for (const dosya of [
      'Sirketler.vue',
      'Subeler.vue',
      'Donemler.vue',
      'YeniYilSihirbazi.vue',
      'Kullanicilar.vue',
      'YetkiYonetimi.vue',
      'Yedekler.vue',
      'VeriImport.vue',
      'SistemDurum.vue',
      'OnayAyarlari.vue',
      'Kategoriler.vue',
      'YasalMetinler.vue'
    ]) {
      expect(oku('views', dosya), dosya).toMatch(/<PageHeader/)
    }
    const onay = oku('views/OnayAyarlari.vue')
    const sistem = oku('views/SistemDurum.vue')
    expect(onay).not.toContain('data-test="onay-ayarlari-ayarlar"')
    expect(onay).not.toContain("router.push('/hesap-ayarlari')")
    expect(sistem).not.toContain('data-test="sistem-durum-ayarlar"')
    expect(sistem).not.toContain("router.push('/hesap-ayarlari')")
  })

  it('QuickSearch Ayarlar alt bölümleri, taşınan yönetim sayfalarını ve araçları yetkiyle arar', () => {
    const qs = oku('components/QuickSearch.vue')
    expect(qs).toContain('AYAR_BOLUMLERI')
    expect(qs).toContain('ayarBolumuErisilebilir')
    expect(qs).toContain('yonetimBaglantilari(authStore)')
    expect(qs).toContain('NAV_OGELERI')
    expect(qs).toContain("'/notlar'")
    expect(qs).toContain("'/sifre-kasasi'")
    expect(qs).toContain("'/kitaplik'")
    expect(qs).toContain("'/anomaliler'")
    expect(qs).toMatch(/\/hesap-ayarlari\?bolum=\$\{bolum\.key\}/)
  })

  it('Marka ve Şirketler logo akışı ortak useSirketLogosu kullanır; admin yönlendirmesi nettir', () => {
    const hesap = oku('views/HesapAyarlari.vue')
    const sirket = oku('views/Sirketler.vue')
    expect(hesap).toMatch(/from '\.\.\/composables\/useSirketLogosu\.js'/)
    expect(sirket).toMatch(/from '\.\.\/composables\/useSirketLogosu\.js'/)
    expect(hesap).toMatch(/sirketLogosuDosyadanYukle\(/)
    expect(hesap).toMatch(/sirketLogosuKaldir\(/)
    expect(sirket).toMatch(/sirketLogosuDosyadanYukle\(/)
    expect(sirket).toMatch(/sirketLogosuKaldir\(/)
    expect(hesap).toContain("t('hesapAyarlari.markaDigerSirketlerNotu')")
    expect(hesap).toContain('data-test="marka-sirketler-baglanti"')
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
      expect(dil.hesapAyarlari.guncellemeAciklama).toBeUndefined()
      expect(dil.hesapAyarlari.bolumAcinlamalari.sistemMetni).toBeUndefined()
    }
    expect(tr.onayAyarlari.sil).toBe('Sıfırla')
    expect(en.onayAyarlari.sil).toBe('Reset')
    expect(tr.nav.hesapAyarlari).toBe('Ayarlar')
    expect(en.nav.hesapAyarlari).toBe('Settings')
    expect(tr.mobilMenu.hesap).toBe('Ayarlar')
    expect(en.mobilMenu.hesap).toBe('Settings')
    expect(tr.hesapAyarlari.markaDigerSirketlerNotu).toBeTruthy()
    expect(en.hesapAyarlari.markaDigerSirketlerNotu).toBeTruthy()
    const trYonetim = Object.keys(tr.hesapAyarlari.yonetimAciklamalari).sort()
    const enYonetim = Object.keys(en.hesapAyarlari.yonetimAciklamalari).sort()
    expect(trYonetim).toEqual(enYonetim)
    expect(trYonetim).toHaveLength(11)
    expect(trYonetim).not.toContain('anomaliler')
    expect(trYonetim).not.toContain('yedekler')
    expect(trYonetim).not.toContain('sistemDurum')
    expect(trYonetim).toContain('sistemMerkezi')
    expect(trYonetim).toEqual(expect.arrayContaining(['kategoriler', 'yasal', 'yeniYil']))
    expect(Object.keys(tr.hesapAyarlari.yonetimGruplari).sort()).toEqual([
      'erisim',
      'kurallar',
      'organizasyon',
      'veriSistem'
    ])
    expect(Object.keys(en.hesapAyarlari.yonetimGruplari).sort()).toEqual(
      Object.keys(tr.hesapAyarlari.yonetimGruplari).sort()
    )
  })

  it('Dashboard yedek kisayolu ve Yeni Yil sihirbazi Sistem Merkezi derin linklerine baglanir', () => {
    const yedek = KISAYOL_KATALOGU.find((k) => k.key === 'yedekler')
    expect(yedek?.to).toBe('/sistem?sekme=yedekleme')
    const yeniYil = oku('views/YeniYilSihirbazi.vue')
    expect(yeniYil).not.toContain('/sistem-durumu')
    expect(yeniYil).toMatch(/query:\s*\{\s*sekme:\s*'saglik'\s*\}/)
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
