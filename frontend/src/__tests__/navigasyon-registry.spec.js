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

const SIDEBAR_SAYISI = 68
const GORUNUR_SAYISI = 67
// IA tekillestirme: 12 yonetim sayfasi sidebar'dan Ayarlar > Yonetim'e tasindi.
// Advanced: 39 - 10 (tasinan advanced sayfalar) + 1 (POS Kampanyalari) + 1 (Stok Zekasi) + 1 (Finans Zekasi) + 1 (Calisma) = 33.
const ADVANCED_SAYISI = 33
// Admin: 9 - 6 (sirketler, yeni-yil, kullanicilar, yetki-yonetimi, yedekler, sistem-durum) - 1 (denetim -> sistem) = 2.
const ADMIN_SAYISI = 2
// Permission: 54 - 9 (tasinan izinli sayfalar) + 2 (Sube Transferleri, Perakende Raporlari) + 1 (Stok Zekasi) + 1 (Finans Zekasi) + 1 (Sistem Merkezi) = 50.
// Demirbaslar permission degil roller (ADMIN/MUHASEBE) ile kisitlidir.
const PERMISSION_SAYISI = 50

describe('Navigasyon registry', () => {
  it('68 kayit / 67 gorunur menu ve bayrak sayilarini korur', () => {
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
      '/yedekler',
      '/sistem-durum',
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
      ['/yedekler', 'nav.yedek'],
      ['/veri-aktar', 'nav.veriAktar'],
      ['/sistem-durum', 'nav.sistemDurum'],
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

  it('IA: sidebar ve Ayarlar yonetim kayitlari cakisik path tasimaz', () => {
    const sidebarYollari = new Set(NAV_OGELERI.map((o) => o.path))
    for (const baglanti of YONETIM_BAGLANTILARI) {
      expect(sidebarYollari.has(baglanti.yol), baglanti.yol).toBe(false)
    }
    const navYollari = NAV_OGELERI.map((o) => o.path)
    expect(new Set(navYollari).size).toBe(navYollari.length)
  })

  it('IA: yonetim grubu yalniz operasyonel IK kayitlarini tasir', () => {
    expect(NAV_GRUPLARI.yonetim).toBe('nav.insanKaynaklari')
    const yonetim = sidebarOgeleri().filter((o) => o.group === 'yonetim').map((o) => o.path)
    expect(yonetim).toEqual([
      '/personel',
      '/puantaj',
      '/izinler',
      '/projeler',
      '/maas-bordro',
      '/vardiyalar'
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
    expect(sistem).toEqual(['/hesap-ayarlari', '/sistem'])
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

  it('IA: YONETIM_GRUPLARI 4 alt grup ve 12 baglanti tek kaynaktan gelir', () => {
    expect(YONETIM_GRUPLARI.map((g) => g.key)).toEqual([
      'organizasyon',
      'erisim',
      'veriSistem',
      'kurallar'
    ])
    expect(YONETIM_BAGLANTILARI).toHaveLength(12)
    expect(YONETIM_BAGLANTILARI.map((b) => b.yol)).not.toContain('/anomaliler')
    for (const baglanti of YONETIM_BAGLANTILARI) {
      expect(rotaBasligi(baglanti.yol)).toBe(baglanti.labelKey)
    }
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

  it('menuGruplari 7 grubu ayni sira ve sayilarla dondurur', () => {
    const gruplar = menuGruplari()
    expect(gruplar.map((g) => g.id)).toEqual([
      'finans',
      'ticaret',
      'envanter',
      'yonetim',
      'sistem',
      'rapor',
      'araclar'
    ])
    expect(gruplar.map((g) => g.items.length)).toEqual([15, 17, 9, 6, 2, 9, 3])
    expect(gruplar.reduce((toplam, g) => toplam + g.items.length, 0)).toBe(61)
  })

  it('sidebarOgeleri order ile sirali ve 68 kayit', () => {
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
    expect(Object.keys(ROTA_BASLIK_ANAHTARLARI)).toHaveLength(82)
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
    const ikonlar = NAV_OGELERI.map((o) => o.icon)
    expect(new Set(ikonlar).size).toBe(ikonlar.length)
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
