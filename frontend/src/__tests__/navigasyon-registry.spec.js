import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  NAV_OGELERI,
  NAV_GRUPLARI,
  NAV_GRUP_SIRASI,
  ROTA_BASLIK_ANAHTARLARI,
  sidebarOgeleri,
  menuGruplari,
  rotaBasligi,
  rotaBilgisi
} from '../config/navigasyon.js'
import { YONETIM_BAGLANTILARI, YONETIM_GRUPLARI } from '../config/ayarlar.js'
import { ROTA_BASLIKLARI, ROTA_IZINLERI, rotaMetaBasligi } from '../config/rotaMeta.js'
import router from '../router/index.js'

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')
const json = (...yol) => JSON.parse(oku(...yol))
const tr = json('locales/tr.json')
const en = json('locales/en.json')
const deger = (nesne, yol) => yol.split('.').reduce((k, parca) => k?.[parca], nesne)

const SIDEBAR_SAYISI = 91
const GORUNUR_SAYISI = 90
// IA tekillestirme: 12 yonetim sayfasi sidebar'dan Ayarlar > Yonetim'e tasindi.
// Advanced: 39 - 10 (tasinan advanced sayfalar) + 1 (POS Kampanyalari) + 1 (Stok Zekasi) + 1 (Finans Zekasi) + 1 (Calisma) = 33.
const ADVANCED_SAYISI = 33
// Admin: 9 - 6 (sirketler, yeni-yil, kullanicilar, yetki-yonetimi, yedekler, sistem-durum) - 1 (denetim -> sistem) = 2.
const ADMIN_SAYISI = 2
// Permission: 53 + 2 (Abonelikler, Pazarlama) + 1 (Dijital Imzalar) + 2 (Teknik Servis, Tedarik Merkezi)
// + 3 (Kalite, Bakim, PLM) + 4 (Ozluk, Ise Alim, Performans, Filo) + 2 (Ozel Alanlar, Otomasyon)
// + 2 (e-Belge, VoIP) + 1 (Virman) + 1 (Avanslar) + 1 (Canli Saha Takibi)
// + 1 (Resmi IK) = 73.
// Demirbaslar permission degil roller (ADMIN/MUHASEBE) ile kisitlidir.
const PERMISSION_SAYISI = 73

describe('Navigasyon registry', () => {
  it('90 kayit / 89 gorunur menu ve bayrak sayilarini korur', () => {
    expect(NAV_OGELERI).toHaveLength(SIDEBAR_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.path !== '/')).toHaveLength(GORUNUR_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.advanced)).toHaveLength(ADVANCED_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.admin)).toHaveLength(ADMIN_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.permission)).toHaveLength(PERMISSION_SAYISI)
  })

  it('Belge Arşivi: /arsiv alias rotası /belgeler görünümüne çözülür', () => {
    const rota = router.resolve('/arsiv')
    expect(rota.name).toBe('Belgeler')
    expect(rota.meta.requiresAuth).toBe(true)
    expect(rota.meta.titleKey).toBe('nav.belgeler')
    expect(tr.nav.belgeler).toBe('Belge Arşivi')
    expect(en.nav.belgeler).toBe('Document Archive')
  })

  it('duplicate path yok', () => {
    const pathler = NAV_OGELERI.map((o) => o.path)
    expect(new Set(pathler).size).toBe(pathler.length)
  })

  it('her sidebar path routerda tanimli', () => {
    const routerPathleri = new Set(router.getRoutes().map((r) => r.path))
    for (const oge of NAV_OGELERI) {
      expect(routerPathleri.has(oge.path), `${oge.path} routerda yok`).toBe(true)
    }
  })

  it('tum labelKey ve grup etiketleri tr/en icinde var', () => {
    const anahtarlar = new Set([
      ...NAV_OGELERI.map((o) => o.labelKey),
      ...Object.values(NAV_GRUPLARI)
    ])
    for (const anahtar of anahtarlar) {
      expect(deger(tr, anahtar), `tr: ${anahtar}`).toBeTruthy()
      expect(deger(en, anahtar), `en: ${anahtar}`).toBeTruthy()
    }
  })

  it('sidebar permission degeri route meta ile celismiyor', () => {
    for (const oge of NAV_OGELERI) {
      const rota = router.getRoutes().find((r) => r.path === oge.path)
      const metaPermission = rota?.meta?.permission
      if (metaPermission && oge.permission) {
        expect(oge.permission, oge.path).toBe(metaPermission)
      }
    }
  })

  it('Y4: menü ↔ router izin paritesi tam (permission + admin + roller)', () => {
    for (const oge of NAV_OGELERI) {
      const rota = router.getRoutes().find((r) => r.path === oge.path)
      expect(rota, `${oge.path} routerda yok`).toBeTruthy()
      // İzin: menüde olan rota meta'sında da olmalı, olmayan menüde yok.
      expect(rota.meta?.permission ?? null, `${oge.path} permission`).toBe(oge.permission ?? null)
      // Admin kısıtı: menü `admin` bayrağı router `requiresAdmin` ile eşleşir.
      expect(rota.meta?.requiresAdmin === true, `${oge.path} requiresAdmin`).toBe(oge.admin === true)
      // Rol kısıtı: menü `roller` listesi route meta'sıyla aynı.
      expect(rota.meta?.roller ?? null, `${oge.path} roller`).toEqual(oge.roller ?? null)
    }
  })

  it('Y4: menü izin isteyen hiçbir rota izinsiz kalmaz', () => {
    // Router izin istiyor ama menü istemiyor (ya da tersi) durumunu yakalar.
    const menudeIzin = new Map(NAV_OGELERI.filter((o) => o.permission).map((o) => [o.path, o.permission]))
    for (const rota of router.getRoutes()) {
      const izin = rota.meta?.permission
      if (!izin) continue
      if (!menudeIzin.has(rota.path)) continue // menü dışı detay rotaları hariç
      expect(menudeIzin.get(rota.path), rota.path).toBe(izin)
    }
  })

  it('IA: tasinan yonetim sayfalari sidebar disinda, baslik/breadcrumb registrysinde', () => {
    const tasinan = [
      '/sirketler',
      '/yeni-yil-sihirbazi',
      '/donemler',
      '/kullanicilar',
      '/yetki-yonetimi',
      '/onay-ayarlari',
      '/kategoriler',
      '/veri-aktar',
      '/yasal',
      '/subeler'
    ]
    for (const path of tasinan) {
      expect(NAV_OGELERI.find((o) => o.path === path), `${path} sidebar'da kalmamali`).toBeUndefined()
      const anahtar = rotaBasligi(path)
      expect(anahtar, `${path} baslik anahtari`).toBeTruthy()
      expect(rotaBilgisi(path)?.labelKey, `${path} rota bilgisi`).toBe(anahtar)
      expect(rotaBilgisi(path)?.yonetim, `${path} yonetim kaydi`).toBe(true)
      const rota = router.getRoutes().find((r) => r.path === path)
      expect(rota?.meta?.titleKey, `${path} route meta titleKey`).toBe(anahtar)
    }
  })

  it('IA: kaldirilan sayfalarin breadcrumb ve sekme basliklari registryden cozulur', () => {
    const breadcrumb = oku('components/AppBreadcrumb.vue')
    expect(breadcrumb).toContain('rotaBasligi(path)')
    for (const [path, anahtar] of [
      ['/sirketler', 'nav.sirket'],
      ['/kullanicilar', 'nav.kullanici'],
      ['/yetki-yonetimi', 'nav.yetkiler'],
      ['/subeler', 'nav.sube'],
      ['/donemler', 'nav.donem'],
      ['/veri-aktar', 'nav.veriAktar'],
      ['/onay-ayarlari', 'nav.onayAyarlari'],
      ['/kategoriler', 'nav.kategori'],
      ['/yasal', 'nav.yasal'],
      ['/yeni-yil-sihirbazi', 'nav.yeniYil']
    ]) {
      expect(rotaBasligi(path), path).toBe(anahtar)
      expect(deger(tr, anahtar), `tr ${anahtar}`).toBeTruthy()
      expect(deger(en, anahtar), `en ${anahtar}`).toBeTruthy()
    }
  })

  it('IA: sidebar ve Ayarlar yonetim kayitlari cakisik path tasimaz (Sistem Merkezi tek ortak hedef)', () => {
    const sidebarYollari = new Set(NAV_OGELERI.map((o) => o.path))
    for (const baglanti of YONETIM_BAGLANTILARI) {
      if (baglanti.yol === '/sistem') continue
      expect(sidebarYollari.has(baglanti.yol), baglanti.yol).toBe(false)
    }
    const navYollari = NAV_OGELERI.map((o) => o.path)
    expect(new Set(navYollari).size).toBe(navYollari.length)
    const sistemBaglantilari = YONETIM_BAGLANTILARI.filter((b) => b.yol === '/sistem')
    expect(sistemBaglantilari).toHaveLength(1)
    expect(sistemBaglantilari[0].key).toBe('sistem-merkezi')
  })

  it('IA: yonetim grubu yalniz operasyonel IK kayitlarini tasir', () => {
    expect(NAV_GRUPLARI.yonetim).toBe('nav.insanKaynaklari')
    const yonetim = sidebarOgeleri().filter((o) => o.group === 'yonetim').map((o) => o.path)
    expect(yonetim).toEqual([
      '/personel',
      '/ozluk',
      '/ise-alim',
      '/performans',
      '/puantaj',
      '/izinler',
      '/projeler',
      '/maas-bordro',
      '/resmi-ik',
      '/vardiyalar',
      '/filo'
    ])
    expect(tr.nav.insanKaynaklari).toBe('İnsan Kaynakları')
    expect(en.nav.insanKaynaklari).toBe('Human Resources')
  })

  it('IA: Araclar grubu notlar, sifre kasasi ve kitapligi rapor grubundan sonra listeler', () => {
    expect(NAV_GRUPLARI.araclar).toBe('nav.araclar')
    expect(NAV_GRUP_SIRASI[NAV_GRUP_SIRASI.length - 1]).toBe('araclar')
    const araclar = sidebarOgeleri().filter((o) => o.group === 'araclar').map((o) => o.path)
    expect(araclar).toEqual(['/notlar', '/sifre-kasasi', '/kitaplik'])
    expect(tr.nav.araclar).toBe('Araçlar')
    expect(en.nav.araclar).toBe('Tools')
  })

  it('IA: /anomaliler yalniz rapor grubunda kalir; sistemde hesap-ayarlari ve sistem merkezi vardir', () => {
    const anomaliler = NAV_OGELERI.filter((o) => o.path === '/anomaliler')
    expect(anomaliler).toHaveLength(1)
    expect(anomaliler[0].group).toBe('rapor')
    expect(anomaliler[0].permission).toBe('RAPOR_READ')
    const sistem = sidebarOgeleri().filter((o) => o.group === 'sistem').map((o) => o.path)
    expect(sistem).toEqual(['/hesap-ayarlari', '/ozel-alanlar', '/otomasyon', '/sistem'])
    expect(NAV_OGELERI.find((o) => o.path === '/hesap-ayarlari')?.advanced).toBeFalsy()
    const merkez = NAV_OGELERI.find((o) => o.path === '/sistem')
    expect(merkez?.icon).toBe('pi pi-shield')
    expect(merkez?.advanced).toBe(true)
    expect(merkez?.permission).toBe('SISTEM_READ')
  })

  it('Denetim rotasi Sistem Merkezi Denetim sekmesine yonlendirilir', () => {
    const rota = router.getRoutes().find((r) => r.path === '/denetim')
    expect(rota).toBeTruthy()
    expect(rota.redirect).toBeTypeOf('function')
    expect(rota.redirect({ query: { kor: '1' } })).toEqual({
      path: '/sistem',
      query: { kor: '1', sekme: 'denetim' }
    })
    const merkez = router.getRoutes().find((r) => r.path === '/sistem')
    expect(merkez?.name).toBe('SistemMerkezi')
    expect(merkez?.meta?.permission).toBe('SISTEM_READ')
    expect(merkez?.meta?.requiresAuth).toBe(true)
  })

  it('IA: YONETIM_GRUPLARI 4 alt grup ve 11 baglanti tek kaynaktan gelir', () => {
    expect(YONETIM_GRUPLARI.map((g) => g.key)).toEqual([
      'organizasyon',
      'erisim',
      'veriSistem',
      'kurallar'
    ])
    expect(YONETIM_BAGLANTILARI).toHaveLength(11)
    expect(YONETIM_BAGLANTILARI.map((b) => b.yol)).not.toContain('/anomaliler')
    expect(YONETIM_BAGLANTILARI.map((b) => b.yol)).not.toContain('/yedekler')
    expect(YONETIM_BAGLANTILARI.map((b) => b.yol)).not.toContain('/sistem-durum')
    const merkez = YONETIM_BAGLANTILARI.find((b) => b.key === 'sistem-merkezi')
    expect(merkez?.yol).toBe('/sistem')
    expect(merkez?.labelKey).toBe('nav.sistemMerkezi')
    expect(merkez?.permission).toBe('SISTEM_READ')
    expect(merkez?.grup).toBe('veriSistem')
    for (const baglanti of YONETIM_BAGLANTILARI) {
      expect(rotaBasligi(baglanti.yol)).toBe(baglanti.labelKey)
    }
  })

  it('Eski Yedekler ve Sistem Durumu rotalari query koruyarak Sistem Merkezi sekmelerine yonlendirilir', () => {
    const yedek = router.getRoutes().find((r) => r.path === '/yedekler')
    expect(yedek).toBeTruthy()
    expect(yedek.name).toBe('Yedekler')
    expect(yedek.redirect).toBeTypeOf('function')
    expect(yedek.redirect({ query: { kor: '1' } })).toEqual({
      path: '/sistem',
      query: { kor: '1', sekme: 'yedekleme' }
    })
    expect(yedek.meta?.requiresAuth).toBe(true)
    expect(yedek.meta?.permission).toBe('SISTEM_READ')
    expect(yedek.meta?.requiresAdmin).toBeFalsy()

    const durum = router.getRoutes().find((r) => r.path === '/sistem-durum')
    expect(durum).toBeTruthy()
    expect(durum.name).toBe('SistemDurum')
    expect(durum.redirect).toBeTypeOf('function')
    expect(durum.redirect({ query: { kor: '1' } })).toEqual({
      path: '/sistem',
      query: { kor: '1', sekme: 'saglik' }
    })
    expect(durum.meta?.requiresAuth).toBe(true)
    expect(durum.meta?.permission).toBe('SISTEM_READ')
    expect(durum.meta?.requiresAdmin).toBeFalsy()
  })

  it('IA: yonetim baglantilari rol/izin kisitlari router meta ile ayni', () => {
    for (const baglanti of YONETIM_BAGLANTILARI) {
      const rota = router.getRoutes().find((r) => r.path === baglanti.yol)
      expect(rota, `${baglanti.yol} routerda yok`).toBeTruthy()
      expect(rota.meta?.requiresAdmin === true, `${baglanti.yol} requiresAdmin`).toBe(baglanti.admin === true)
      expect(rota.meta?.permission ?? null, `${baglanti.yol} permission`).toBe(baglanti.permission ?? null)
    }
  })

  it('temel modda (advanced haric) hesap-ayarlari gorunur', () => {
    // AppSidebar temel mod filtresi: `advanced` bayragi olanlar gizlenir.
    const temelSistem = sidebarOgeleri().filter(
      (o) => o.group === 'sistem' && !o.advanced && !o.admin && (!o.permission || o.permission === 'SISTEM_READ')
    )
    expect(temelSistem.map((o) => o.path)).toContain('/hesap-ayarlari')
  })

  it('menuGruplari 9 grubu ayni sira ve sayilarla dondurur', () => {
    const gruplar = menuGruplari()
    expect(gruplar.map((g) => g.id)).toEqual([
      'finans',
      'ticaret',
      'destek',
      'pazarlama',
      'envanter',
      'yonetim',
      'sistem',
      'rapor',
      'araclar'
    ])
    expect(gruplar.map((g) => g.items.length)).toEqual([19, 20, 3, 1, 12, 11, 4, 9, 3])
    expect(gruplar.reduce((toplam, g) => toplam + g.items.length, 0)).toBe(82)
  })

  it('e-Belge ve VoIP: grup, izin, benzersiz ikon, sira ve router paritesi', () => {
    const finans = sidebarOgeleri().filter((o) => o.group === 'finans').map((o) => o.path)
    expect(finans.indexOf('/e-belge')).toBe(finans.indexOf('/abonelikler') + 1)
    const destek = sidebarOgeleri().filter((o) => o.group === 'destek').map((o) => o.path)
    expect(destek.indexOf('/voip')).toBe(destek.indexOf('/bilgi-bankasi') + 1)

    const beklenen = [
      { path: '/e-belge', labelKey: 'nav.eBelge', permission: 'EBELGE_READ', icon: 'pi pi-file-arrow-up', name: 'EBelge', tr: 'e-Defter / e-SMM', en: 'e-Ledger / e-SMM' },
      { path: '/voip', labelKey: 'nav.voip', permission: 'VOIP_READ', icon: 'pi pi-phone', name: 'Voip', tr: 'Çağrı Merkezi (VoIP)', en: 'Call Center (VoIP)' }
    ]
    for (const kayit of beklenen) {
      const oge = NAV_OGELERI.find((o) => o.path === kayit.path)
      expect(oge, kayit.path).toBeTruthy()
      expect(oge.labelKey).toBe(kayit.labelKey)
      expect(oge.permission).toBe(kayit.permission)
      expect(oge.icon).toBe(kayit.icon)
      expect(oge.advanced).toBeFalsy()
      const rota = router.getRoutes().find((r) => r.path === kayit.path)
      expect(rota?.name).toBe(kayit.name)
      expect(rota?.meta?.requiresAuth).toBe(true)
      expect(rota?.meta?.permission).toBe(kayit.permission)
      expect(rotaBasligi(kayit.path)).toBe(kayit.labelKey)
      expect(ROTA_BASLIKLARI[kayit.path]).toBe(kayit.labelKey)
      expect(ROTA_IZINLERI[kayit.path]).toEqual([kayit.permission, null, 0])
      const anahtar = kayit.path === '/e-belge' ? 'eBelge' : 'voip'
      expect(tr.nav[anahtar]).toBe(kayit.tr)
      expect(en.nav[anahtar]).toBe(kayit.en)
    }
  })

  it('Kalite, Bakim ve PLM: envanter grubunda /uretim sonrasi, izin, benzersiz ikon ve router paritesi', () => {
    const envanter = sidebarOgeleri().filter((o) => o.group === 'envanter').map((o) => o.path)
    expect(envanter.indexOf('/kalite')).toBe(envanter.indexOf('/uretim') + 1)
    expect(envanter.indexOf('/bakim')).toBe(envanter.indexOf('/uretim') + 2)
    expect(envanter.indexOf('/plm')).toBe(envanter.indexOf('/uretim') + 3)

    const beklenen = [
      { path: '/kalite', labelKey: 'nav.kalite', permission: 'KALITE_READ', icon: 'pi pi-verified', name: 'Kalite', tr: 'Kalite Yönetimi', en: 'Quality Management' },
      { path: '/bakim', labelKey: 'nav.bakim', permission: 'BAKIM_READ', icon: 'pi pi-refresh', name: 'Bakim', tr: 'Bakım Yönetimi', en: 'Maintenance Management' },
      { path: '/plm', labelKey: 'nav.plm', permission: 'PLM_READ', icon: 'pi pi-code-branch', name: 'Plm', tr: 'PLM / Ürün Yaşam Döngüsü', en: 'PLM / Product Lifecycle' }
    ]
    for (const kayit of beklenen) {
      const oge = NAV_OGELERI.find((o) => o.path === kayit.path)
      expect(oge, kayit.path).toBeTruthy()
      expect(oge.group).toBe('envanter')
      expect(oge.labelKey).toBe(kayit.labelKey)
      expect(oge.permission).toBe(kayit.permission)
      expect(oge.icon).toBe(kayit.icon)
      expect(oge.advanced).toBeFalsy()
      const rota = router.getRoutes().find((r) => r.path === kayit.path)
      expect(rota?.name).toBe(kayit.name)
      expect(rota?.meta?.requiresAuth).toBe(true)
      expect(rota?.meta?.permission).toBe(kayit.permission)
      expect(tr.nav[kayit.path.slice(1)]).toBe(kayit.tr)
      expect(en.nav[kayit.path.slice(1)]).toBe(kayit.en)
    }
  })

  it('Ozluk, Ise Alim, Performans ve Filo: yonetim grubu, izin, benzersiz ikon ve router paritesi', () => {
    const yonetim = sidebarOgeleri().filter((o) => o.group === 'yonetim').map((o) => o.path)
    expect(yonetim.indexOf('/ozluk')).toBe(yonetim.indexOf('/personel') + 1)
    expect(yonetim.indexOf('/ise-alim')).toBe(yonetim.indexOf('/ozluk') + 1)
    expect(yonetim.indexOf('/performans')).toBe(yonetim.indexOf('/ise-alim') + 1)
    expect(yonetim.indexOf('/filo')).toBe(yonetim.length - 1)

    const beklenen = [
      { path: '/ozluk', labelKey: 'nav.ozluk', permission: 'OZLUK_READ', icon: 'pi pi-folder-plus', name: 'Ozluk', tr: 'Özlük Dosyaları', en: 'Employee Files' },
      { path: '/ise-alim', labelKey: 'nav.iseAlim', permission: 'ISEALIM_READ', icon: 'pi pi-user-plus', name: 'IseAlim', tr: 'İşe Alım', en: 'Recruitment' },
      { path: '/performans', labelKey: 'nav.performans', permission: 'PERFORMANS_READ', icon: 'pi pi-trophy', name: 'Performans', tr: 'Performans', en: 'Performance' },
      { path: '/filo', labelKey: 'nav.filo', permission: 'FILO_READ', icon: 'pi pi-car', name: 'Filo', tr: 'Filo Yönetimi', en: 'Fleet Management' }
    ]
    for (const kayit of beklenen) {
      const oge = NAV_OGELERI.find((o) => o.path === kayit.path)
      expect(oge, kayit.path).toBeTruthy()
      expect(oge.group).toBe('yonetim')
      expect(oge.labelKey).toBe(kayit.labelKey)
      expect(oge.permission).toBe(kayit.permission)
      expect(oge.icon).toBe(kayit.icon)
      expect(oge.advanced).toBeFalsy()
      const rota = router.getRoutes().find((r) => r.path === kayit.path)
      expect(rota?.name).toBe(kayit.name)
      expect(rota?.meta?.requiresAuth).toBe(true)
      expect(rota?.meta?.permission).toBe(kayit.permission)
      expect(rotaBasligi(kayit.path)).toBe(kayit.labelKey)
      expect(ROTA_BASLIKLARI[kayit.path]).toBe(kayit.labelKey)
      expect(ROTA_IZINLERI[kayit.path]).toEqual([kayit.permission, null, 0])
      expect(tr.nav[kayit.path === '/ise-alim' ? 'iseAlim' : kayit.path.slice(1)]).toBe(kayit.tr)
      expect(en.nav[kayit.path === '/ise-alim' ? 'iseAlim' : kayit.path.slice(1)]).toBe(kayit.en)
    }
  })

  it('Teknik Servis ve Tedarik Merkezi: ticaret grubu, izin, benzersiz ikon ve public teklif rotasi', () => {
    const ticaret = sidebarOgeleri().filter((o) => o.group === 'ticaret').map((o) => o.path)
    expect(ticaret.indexOf('/servis')).toBe(ticaret.indexOf('/saha-portali') + 1)
    expect(ticaret.indexOf('/tedarik')).toBe(ticaret.indexOf('/satinalma') + 1)

    const servis = NAV_OGELERI.find((o) => o.path === '/servis')
    expect(servis?.labelKey).toBe('nav.servis')
    expect(servis?.permission).toBe('SERVIS_READ')
    expect(servis?.icon).toBe('pi pi-hammer')
    expect(servis?.advanced).toBeFalsy()
    const rotaServis = router.getRoutes().find((r) => r.path === '/servis')
    expect(rotaServis?.name).toBe('Servis')
    expect(rotaServis?.meta?.requiresAuth).toBe(true)
    expect(rotaServis?.meta?.permission).toBe('SERVIS_READ')
    expect(tr.nav.servis).toBe('Teknik Servis')
    expect(en.nav.servis).toBe('Technical Service')

    const tedarik = NAV_OGELERI.find((o) => o.path === '/tedarik')
    expect(tedarik?.labelKey).toBe('nav.tedarikMerkezi')
    expect(tedarik?.permission).toBe('SATINALMA_READ')
    expect(tedarik?.icon).toBe('pi pi-cart-plus')
    expect(tedarik?.advanced).toBeFalsy()
    const rotaTedarik = router.getRoutes().find((r) => r.path === '/tedarik')
    expect(rotaTedarik?.name).toBe('Tedarik')
    expect(rotaTedarik?.meta?.requiresAuth).toBe(true)
    expect(rotaTedarik?.meta?.permission).toBe('SATINALMA_READ')
    expect(tr.nav.tedarikMerkezi).toBe('Tedarik Merkezi')
    expect(en.nav.tedarikMerkezi).toBe('Procurement Center')

    const teklif = router.getRoutes().find((r) => r.path === '/tedarik/teklif/:token')
    expect(teklif?.name).toBe('TedarikTeklif')
    expect(teklif?.meta?.requiresAuth).toBe(false)
    expect(teklif?.meta?.basitDuzen).toBe(true)
    expect(teklif?.meta?.titleKey).toBe('rotaBasliklari.tedarikTeklif')
    expect(deger(tr, 'rotaBasliklari.tedarikTeklif')).toBeTruthy()
    expect(deger(en, 'rotaBasliklari.tedarikTeklif')).toBeTruthy()
  })

  it('Destek grubu ticaretten sonra Yardim Masasi ve Bilgi Bankasi ogerelerini tasir', () => {
    expect(NAV_GRUPLARI.destek).toBe('nav.destekGrubu')
    const destek = sidebarOgeleri().filter((o) => o.group === 'destek').map((o) => o.path)
    expect(destek).toEqual(['/destek', '/bilgi-bankasi', '/voip'])
    expect(NAV_OGELERI.find((o) => o.path === '/destek')?.permission).toBe('DESTEK_READ')
    expect(NAV_OGELERI.find((o) => o.path === '/bilgi-bankasi')?.permission).toBe('BILGI_READ')
    const rota = router.getRoutes().find((r) => r.path === '/destek')
    expect(rota?.name).toBe('Destek')
    expect(rota?.meta?.permission).toBe('DESTEK_READ')
    const bilgi = router.getRoutes().find((r) => r.path === '/bilgi-bankasi')
    expect(bilgi?.name).toBe('BilgiBankasi')
    expect(bilgi?.meta?.permission).toBe('BILGI_READ')
    const portal = router.getRoutes().find((r) => r.path === '/destek/talep/:token')
    expect(portal?.name).toBe('DestekPortal')
    expect(portal?.meta?.requiresAuth).toBe(false)
    expect(portal?.meta?.basitDuzen).toBe(true)
    const canli = router.getRoutes().find((r) => r.path === '/canli-destek')
    expect(canli?.name).toBe('CanliDestek')
    expect(canli?.meta?.requiresAuth).toBe(false)
    expect(canli?.meta?.basitDuzen).toBe(true)
  })

  it('Dijital Imzalar: ust seviye menu, IMZA_READ, benzersiz ikon ve public imza rotasi', () => {
    const oge = NAV_OGELERI.find((o) => o.path === '/imzalar')
    expect(oge).toBeTruthy()
    expect(oge.labelKey).toBe('nav.imzalar')
    expect(oge.icon).toBe('pi pi-signature')
    expect(oge.group).toBeNull()
    expect(oge.permission).toBe('IMZA_READ')
    const navSirasi = NAV_OGELERI.map((o) => o.path)
    expect(navSirasi.indexOf('/imzalar')).toBe(navSirasi.indexOf('/belgeler') + 1)
    expect(tr.nav.imzalar).toBe('Dijital İmzalar')
    expect(en.nav.imzalar).toBe('Digital Signatures')
    const rota = router.getRoutes().find((r) => r.path === '/imzalar')
    expect(rota?.name).toBe('Imzalar')
    expect(rota?.meta?.requiresAuth).toBe(true)
    expect(rota?.meta?.permission).toBe('IMZA_READ')
    expect(rotaBasligi('/imzalar')).toBe('nav.imzalar')
    const onay = router.getRoutes().find((r) => r.path === '/imza/:token')
    expect(onay?.name).toBe('ImzaOnay')
    expect(onay?.meta?.requiresAuth).toBe(false)
    expect(onay?.meta?.basitDuzen).toBe(true)
    expect(onay?.meta?.titleKey).toBe('rotaBasliklari.imzaOnay')
    expect(deger(tr, 'rotaBasliklari.imzaOnay')).toBeTruthy()
    expect(deger(en, 'rotaBasliklari.imzaOnay')).toBeTruthy()
  })

  it('Abonelikler ve Pazarlama: group, izin, ikon ve router paritesi', () => {
    expect(NAV_GRUPLARI.pazarlama).toBe('nav.pazarlamaGrubu')
    expect(NAV_GRUP_SIRASI.indexOf('pazarlama')).toBe(NAV_GRUP_SIRASI.indexOf('destek') + 1)
    const finans = sidebarOgeleri().filter((o) => o.group === 'finans').map((o) => o.path)
    expect(finans.indexOf('/abonelikler')).toBe(finans.indexOf('/tekrarlayan-faturalar') + 1)
    const abonelik = NAV_OGELERI.find((o) => o.path === '/abonelikler')
    expect(abonelik?.permission).toBe('ABONELIK_READ')
    expect(abonelik?.advanced).toBeFalsy()
    expect(abonelik?.icon).toBe('pi pi-calendar-plus')
    const pazarlama = NAV_OGELERI.find((o) => o.path === '/pazarlama')
    expect(pazarlama?.permission).toBe('PAZARLAMA_READ')
    expect(pazarlama?.group).toBe('pazarlama')
    expect(pazarlama?.icon).toBe('pi pi-megaphone')
    const rotaAbonelik = router.getRoutes().find((r) => r.path === '/abonelikler')
    expect(rotaAbonelik?.name).toBe('Abonelikler')
    expect(rotaAbonelik?.meta?.permission).toBe('ABONELIK_READ')
    const rotaPazarlama = router.getRoutes().find((r) => r.path === '/pazarlama')
    expect(rotaPazarlama?.name).toBe('Pazarlama')
    expect(rotaPazarlama?.meta?.permission).toBe('PAZARLAMA_READ')
    expect(tr.nav.abonelikler).toBeTruthy()
    expect(en.nav.abonelikler).toBeTruthy()
    expect(tr.nav.pazarlamaGrubu).toBeTruthy()
    expect(en.nav.pazarlamaGrubu).toBeTruthy()
    expect(tr.nav.pazarlama).toBeTruthy()
    expect(en.nav.pazarlama).toBeTruthy()
  })

  it('Ozel Alanlar ve Otomasyon: sistem grubu, izin, benzersiz ikon ve router paritesi', () => {
    const sistem = sidebarOgeleri().filter((o) => o.group === 'sistem').map((o) => o.path)
    expect(sistem.indexOf('/ozel-alanlar')).toBe(sistem.indexOf('/hesap-ayarlari') + 1)
    expect(sistem.indexOf('/otomasyon')).toBe(sistem.indexOf('/ozel-alanlar') + 1)

    const beklenen = [
      { path: '/ozel-alanlar', labelKey: 'nav.ozelAlanlar', permission: 'OZEL_ALAN_READ', icon: 'pi pi-list', name: 'OzelAlanlar', tr: 'Özel Alanlar', en: 'Custom Fields' },
      { path: '/otomasyon', labelKey: 'nav.otomasyon', permission: 'OTOMASYON_READ', icon: 'pi pi-play-circle', name: 'Otomasyon', tr: 'Otomasyon', en: 'Automation' }
    ]
    for (const kayit of beklenen) {
      const oge = NAV_OGELERI.find((o) => o.path === kayit.path)
      expect(oge, kayit.path).toBeTruthy()
      expect(oge.group).toBe('sistem')
      expect(oge.labelKey).toBe(kayit.labelKey)
      expect(oge.permission).toBe(kayit.permission)
      expect(oge.icon).toBe(kayit.icon)
      expect(oge.advanced).toBeFalsy()
      const rota = router.getRoutes().find((r) => r.path === kayit.path)
      expect(rota?.name).toBe(kayit.name)
      expect(rota?.meta?.requiresAuth).toBe(true)
      expect(rota?.meta?.permission).toBe(kayit.permission)
      expect(rotaBasligi(kayit.path)).toBe(kayit.labelKey)
      expect(ROTA_BASLIKLARI[kayit.path]).toBe(kayit.labelKey)
      expect(ROTA_IZINLERI[kayit.path]).toEqual([kayit.permission, null, 0])
      expect(tr.nav[kayit.path === '/ozel-alanlar' ? 'ozelAlanlar' : 'otomasyon']).toBe(kayit.tr)
      expect(en.nav[kayit.path === '/ozel-alanlar' ? 'ozelAlanlar' : 'otomasyon']).toBe(kayit.en)
    }
  })

  it('sidebarOgeleri order ile sirali ve 90 kayit', () => {
    const ogeler = sidebarOgeleri()
    expect(ogeler).toHaveLength(SIDEBAR_SAYISI)
    for (let i = 1; i < ogeler.length; i += 1) {
      expect(ogeler[i].order).toBeGreaterThan(ogeler[i - 1].order)
    }
  })

  it('rotaBasligi bilinen pathleri registryden cozer', () => {
    expect(rotaBasligi('/faturalar')).toBe('nav.faturalar')
    expect(rotaBasligi('/raporlar/gorunumler-360')).toBe('nav.gorunum360')
    expect(rotaBasligi('/kullanim-sartlari')).toBe('nav.yasal')
    expect(rotaBasligi('/gizlilik-politikasi')).toBe('nav.yasal')
    expect(rotaBasligi('/bilinmeyen')).toBeNull()
    expect(Object.keys(ROTA_BASLIK_ANAHTARLARI)).toHaveLength(103)
    expect(rotaBasligi('/calisma')).toBe('nav.calisma')
  })

  it('parametreli fatura ve giris/404 rotalari anlamli baslik anahtari tasir', () => {
    expect(rotaBasligi('/faturalar/yeni')).toBe('rotaBasliklari.yeniFatura')
    expect(rotaBasligi('/faturalar/42/duzenle')).toBe('rotaBasliklari.faturaDuzenle')
    expect(rotaBasligi('/faturalar/42')).toBe('rotaBasliklari.faturaDetayi')

    const titleKeyler = {
      '/faturalar/yeni': 'rotaBasliklari.yeniFatura',
      '/faturalar/:id/duzenle': 'rotaBasliklari.faturaDuzenle',
      '/faturalar/:id': 'rotaBasliklari.faturaDetayi',
      '/giris': 'rotaBasliklari.giris'
    }
    for (const [path, key] of Object.entries(titleKeyler)) {
      const rota = router.getRoutes().find((r) => r.path === path)
      expect(rota?.meta?.titleKey, `${path} titleKey`).toBe(key)
      expect(deger(tr, key), `tr ${key}`).toBeTruthy()
      expect(deger(en, key), `en ${key}`).toBeTruthy()
    }
    const bulunamadi = router.getRoutes().find((r) => r.name === 'NotFound')
    expect(bulunamadi?.meta?.titleKey).toBe('rotaBasliklari.sayfaBulunamadi')
    expect(deger(tr, 'rotaBasliklari.sayfaBulunamadi')).toBe('Sayfa Bulunamadı')
    expect(deger(en, 'rotaBasliklari.sayfaBulunamadi')).toBe('Page Not Found')
  })

  it('rotaBilgisi menu ve ek route icin dogru kayit doner', () => {
    expect(rotaBilgisi('/faturalar')?.labelKey).toBe('nav.faturalar')
    expect(rotaBilgisi('/faturalar')?.group).toBe('finans')
    expect(rotaBilgisi('/kullanim-sartlari')?.labelKey).toBe('nav.yasal')
    expect(rotaBilgisi('/yok')).toBeNull()
  })

  it('router meta titleKey registryden set edilir', () => {
    const faturalar = router.getRoutes().find((r) => r.path === '/faturalar')
    const gorunum = router.getRoutes().find((r) => r.path === '/raporlar/gorunumler-360')
    expect(faturalar?.meta?.titleKey).toBe('nav.faturalar')
    expect(gorunum?.meta?.titleKey).toBe('nav.gorunum360')
  })

  it('router afterEach tam registry yerine hafif rotaMeta haritasini kullanir', () => {
    const kaynak = oku('router/index.js')
    expect(kaynak).toContain('rotaMetaBasligi(to.path)')
    expect(kaynak).not.toContain('ROTA_BASLIK_ANAHTARLARI')
    expect(kaynak).not.toContain("from '../config/navigasyon.js'")
  })

  it('hafif rotaMeta haritasi registry ile tam parite saglar', () => {
    expect(ROTA_BASLIKLARI).toEqual(ROTA_BASLIK_ANAHTARLARI)
    for (const [path, baslik] of Object.entries(ROTA_BASLIK_ANAHTARLARI)) {
      expect(rotaMetaBasligi(path), path).toBe(baslik)
      expect(rotaBasligi(path), path).toBe(baslik)
    }
    const beklenenIzinler = {}
    for (const oge of NAV_OGELERI) {
      const kayit = [oge.permission || '', oge.roller || null, oge.admin ? 1 : 0]
      if (kayit[0] || kayit[1] || kayit[2]) beklenenIzinler[oge.path] = kayit
    }
    expect(ROTA_IZINLERI).toEqual(beklenenIzinler)
    expect(rotaMetaBasligi('/faturalar/42/duzenle')).toBe('rotaBasliklari.faturaDuzenle')
    expect(rotaMetaBasligi('/bilinmeyen')).toBeNull()
  })

  it('AppSidebar yerel menu dizisi tutmaz; registry helper kullanir', () => {
    const kaynak = oku('components/AppSidebar.vue')
    expect(kaynak).toContain('sidebarOgeleri()')
    expect(kaynak).not.toMatch(/const tumMenuler = \[\s*\{ path:/)
  })

  it('AppBreadcrumb parametreli fatura rotalarinda ID yerine anlamli etiket kullanir', () => {
    const kaynak = oku('components/AppBreadcrumb.vue')
    expect(kaynak).toContain('rotaOzelBasligi(route.path)')
    expect(kaynak).toContain("route.name === 'NotFound'")
    expect(kaynak).toContain("t('rotaBasliklari.sayfaBulunamadi')")
  })

  it('menu ikonlari pi pi-<ad> formatinda ve primeicons setinde tanimli', () => {
    const css = readFileSync(join(process.cwd(), 'node_modules/primeicons/primeicons.css'), 'utf8')
    for (const oge of NAV_OGELERI) {
      expect(oge.icon, oge.path).toMatch(/^pi pi-[a-z0-9-]+$/)
      const ad = oge.icon.replace(/^pi pi-/, '')
      expect(css, `${oge.path} -> ${oge.icon} primeicons.css'te yok`).toContain(`.pi-${ad}:before`)
    }
  })

  it('menu ikonlari menu kayitlari arasinda benzersizdir', () => {
    // Istisna Merkezi, Kritik Stok ile ayni uyari ikonunu bilincli paylasir.
    const ikonlar = NAV_OGELERI
      .filter((o) => !['/kritik-stok', '/istisnalar'].includes(o.path))
      .map((o) => o.icon)
    expect(new Set(ikonlar).size).toBe(ikonlar.length)
    expect(NAV_OGELERI.find((o) => o.path === '/kritik-stok')?.icon).toBe('pi pi-exclamation-triangle')
    expect(NAV_OGELERI.find((o) => o.path === '/istisnalar')?.icon).toBe('pi pi-exclamation-triangle')
  })

  it('Istisna Merkezi ust seviye menu, rota meta ve yetki paritesi', () => {
    const oge = NAV_OGELERI.find((o) => o.path === '/istisnalar')
    expect(oge).toBeTruthy()
    expect(oge.labelKey).toBe('nav.istisnaMerkezi')
    expect(oge.group).toBeNull()
    expect(oge.permission).toBe('ISTISNA_READ')
    expect(tr.nav.istisnaMerkezi).toBe('İstisna Merkezi')
    expect(en.nav.istisnaMerkezi).toBe('Exception Center')
    const rota = router.getRoutes().find((r) => r.path === '/istisnalar')
    expect(rota?.name).toBe('IstisnaMerkezi')
    expect(rota?.meta?.permission).toBe('ISTISNA_READ')
    const detay = router.getRoutes().find((r) => r.path === '/istisnalar/:id')
    expect(detay?.name).toBe('IstisnaDetay')
    expect(detay?.meta?.permission).toBe('ISTISNA_READ')
    expect(rotaBasligi('/istisnalar/42')).toBe('rotaBasliklari.istisnaDetayi')
  })

  it('Avans Merkezi: finans grubunda /tahsilat sonrasi, izin, ikon ve router paritesi', () => {
    const finans = sidebarOgeleri().filter((o) => o.group === 'finans').map((o) => o.path)
    expect(finans.indexOf('/avanslar')).toBe(finans.indexOf('/tahsilat') + 1)
    const oge = NAV_OGELERI.find((o) => o.path === '/avanslar')
    expect(oge?.labelKey).toBe('nav.avanslar')
    expect(oge?.permission).toBe('FINANS_READ')
    expect(oge?.icon).toBe('pi pi-turkish-lira')
    expect(oge?.advanced).toBeFalsy()
    const rota = router.getRoutes().find((r) => r.path === '/avanslar')
    expect(rota?.name).toBe('Avanslar')
    expect(rota?.meta?.requiresAuth).toBe(true)
    expect(rota?.meta?.permission).toBe('FINANS_READ')
    expect(rotaBasligi('/avanslar')).toBe('nav.avanslar')
    expect(ROTA_BASLIKLARI['/avanslar']).toBe('nav.avanslar')
    expect(ROTA_IZINLERI['/avanslar']).toEqual(['FINANS_READ', null, 0])
    expect(tr.nav.avanslar).toBe('Avans Merkezi')
    expect(en.nav.avanslar).toBe('Advance Center')
  })

  it('onaylanan menu ikon eslemeleri korunur', () => {
    const beklenen = {
      '/demirbaslar': 'pi pi-database',
      '/bankalar': 'pi pi-building-columns',
      '/maas-bordro': 'pi pi-calculator',
      '/pos-terminalleri': 'pi pi-credit-card',
      '/crm-merkezi': 'pi pi-user-edit',
      '/cari-hesaplar': 'pi pi-users',
      '/taksit-takvimi': 'pi pi-calendar-clock',
      '/izinler': 'pi pi-calendar-minus',
      '/ajanda': 'pi pi-calendar',
      '/vardiyalar': 'pi pi-stopwatch',
      '/puantaj': 'pi pi-clock',
      '/uretim': 'pi pi-wrench',
      '/hesap-ayarlari': 'pi pi-cog',
      '/anomaliler': 'pi pi-exclamation-circle',
      '/kritik-stok': 'pi pi-exclamation-triangle',
      '/saha-portali': 'pi pi-map-marker',
      '/raporlar/gorunumler-360': 'pi pi-globe',
      '/vergi-raporlari': 'pi pi-file-check',
      '/teklifler': 'pi pi-file-edit',
      '/cek-senet': 'pi pi-briefcase',
      '/masraflar': 'pi pi-money-bill',
      '/hizli-satis': 'pi pi-bolt',
      '/yonetici-kokpiti': 'pi pi-gauge',
      '/teslimatlar': 'pi pi-truck',
      '/irsaliyeler': 'pi pi-file-export',
      '/sube-transferleri': 'pi pi-arrows-h',
      '/butceler': 'pi pi-list-check',
      '/raporlar': 'pi pi-chart-bar'
    }
    for (const [path, icon] of Object.entries(beklenen)) {
      expect(NAV_OGELERI.find((o) => o.path === path)?.icon, path).toBe(icon)
    }
  })
})
