import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  NAV_OGELERI,
  NAV_GRUPLARI,
  ROTA_BASLIK_ANAHTARLARI,
  sidebarOgeleri,
  menuGruplari,
  rotaBasligi,
  rotaBilgisi
} from '../config/navigasyon.js'
import router from '../router/index.js'

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')
const json = (...yol) => JSON.parse(oku(...yol))
const tr = json('locales/tr.json')
const en = json('locales/en.json')
const deger = (nesne, yol) => yol.split('.').reduce((k, parca) => k?.[parca], nesne)

const SIDEBAR_SAYISI = 73
const GORUNUR_SAYISI = 72
const ADVANCED_SAYISI = 40
const ADMIN_SAYISI = 9
// K2 + Y4: hassas ekranlar (/onay-ayarlari, /masraflar, /kritik-stok) ve
// router'da izin isteyen menü öğeleri (/crm, /crm-merkezi, /adres-defteri,
// /e-fatura, /teslimatlar) registry'ye eklendi: 46 -> 54.
const PERMISSION_SAYISI = 54

describe('Navigasyon registry', () => {
  it('73 kayit / 72 gorunur menu ve bayrak sayilarini korur', () => {
    expect(NAV_OGELERI).toHaveLength(SIDEBAR_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.path !== '/')).toHaveLength(GORUNUR_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.advanced)).toHaveLength(ADVANCED_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.admin)).toHaveLength(ADMIN_SAYISI)
    expect(NAV_OGELERI.filter((o) => o.permission)).toHaveLength(PERMISSION_SAYISI)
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

  it('menuGruplari 6 grubu ayni sira ve sayilarla dondurur', () => {
    const gruplar = menuGruplari()
    expect(gruplar.map((g) => g.id)).toEqual([
      'finans',
      'ticaret',
      'envanter',
      'yonetim',
      'sistem',
      'rapor'
    ])
    expect(gruplar.map((g) => g.items.length)).toEqual([13, 16, 7, 7, 13, 9])
    expect(gruplar.reduce((toplam, g) => toplam + g.items.length, 0)).toBe(65)
  })

  it('sidebarOgeleri order ile sirali ve 73 kayit', () => {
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
    expect(Object.keys(ROTA_BASLIK_ANAHTARLARI)).toHaveLength(75)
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

  it('router afterEach yerel baslik haritasi yerine registry kullanir', () => {
    const kaynak = oku('router/index.js')
    expect(kaynak).toContain('rotaBasligi(to.path)')
    expect(kaynak).not.toContain('ROTA_BASLIK_ANAHTARLARI')
  })

  it('AppSidebar yerel menu dizisi tutmaz; registry helper kullanir', () => {
    const kaynak = oku('components/AppSidebar.vue')
    expect(kaynak).toContain('sidebarOgeleri()')
    expect(kaynak).not.toMatch(/const tumMenuler = \[\s*\{ path:/)
  })
})
