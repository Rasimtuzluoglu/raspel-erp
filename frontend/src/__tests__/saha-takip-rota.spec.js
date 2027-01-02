import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import router from '../router/index.js'
import { NAV_OGELERI, sidebarOgeleri, rotaBasligi } from '../config/navigasyon.js'
import { ROTA_BASLIKLARI, ROTA_IZINLERI, rotaMetaBasligi } from '../config/rotaMeta.js'
import { rotaErisilebilirMi } from '../config/rotaErisim.js'
import routeNamespaces from '../locales/route-namespaces.json'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')
const json = (...parca) => JSON.parse(oku(...parca))
const tr = json('locales/tr.json')
const en = json('locales/en.json')
const deger = (nesne, yol) => yol.split('.').reduce((k, parca) => k?.[parca], nesne)

const yetkili = (perms = [], { saha = false, driver = false } = {}) => ({
  kullanici: { id: 1, role: driver ? 'DRIVER' : 'USER' },
  isAdmin: false,
  isSaha: saha,
  isDriver: driver,
  yetkiler: perms,
  yetkiYuklendi: true,
  hasPermission: (kod) => perms.includes(kod)
})

describe('Canlı Saha Takibi — rota ve navigasyon sözleşmesi', () => {
  it('/saha-takip rotası SIPARIS_READ korumalı ve lazy yüklenir', () => {
    const rota = router.resolve('/saha-takip')
    expect(rota.name).toBe('SahaTakip')
    expect(rota.meta.requiresAuth).toBe(true)
    expect(rota.meta.permission).toBe('SIPARIS_READ')
    expect(rota.meta.titleKey).toBe('nav.sahaTakip')

    const kayit = router.getRoutes().find((r) => r.path === '/saha-takip')
    expect(kayit).toBeTruthy()
    expect(kayit.name).toBe('SahaTakip')
    expect(kayit.meta.permission).toBe('SIPARIS_READ')
    expect(kayit.components?.default || kayit.component).toBeTruthy()
    expect(oku('router/index.js')).toContain("path: '/saha-takip'")
    expect(oku('router/index.js')).toContain("import('../views/SahaTakip.vue')")
  })

  it('navigasyon registry: ticaret grubunda /teslimatlar yanında, pi pi-map ikonu ve SIPARIS_READ izni', () => {
    const oge = NAV_OGELERI.find((o) => o.path === '/saha-takip')
    expect(oge).toBeTruthy()
    expect(oge.labelKey).toBe('nav.sahaTakip')
    expect(oge.icon).toBe('pi pi-map')
    expect(oge.group).toBe('ticaret')
    expect(oge.permission).toBe('SIPARIS_READ')
    expect(oge.advanced).toBeFalsy()

    const ticaret = sidebarOgeleri().filter((o) => o.group === 'ticaret').map((o) => o.path)
    expect(ticaret.indexOf('/saha-takip')).toBe(ticaret.indexOf('/teslimatlar') + 1)

    expect(rotaBasligi('/saha-takip')).toBe('nav.sahaTakip')
    expect(ROTA_BASLIKLARI['/saha-takip']).toBe('nav.sahaTakip')
    expect(ROTA_IZINLERI['/saha-takip']).toEqual(['SIPARIS_READ', null, 0])
    expect(rotaMetaBasligi('/saha-takip')).toBe('nav.sahaTakip')
  })

  it('saha/şoför erişim listelerinde yoktur; ofis kullanıcısı SIPARIS_READ ile erişir', () => {
    expect(rotaErisilebilirMi(yetkili([], { saha: true }), '/saha-takip')).toBe(false)
    expect(rotaErisilebilirMi(yetkili(['SIPARIS_READ'], { driver: true }), '/saha-takip')).toBe(false)
    expect(rotaErisilebilirMi(yetkili(['SIPARIS_READ']), '/saha-takip')).toBe(true)
    expect(rotaErisilebilirMi(yetkili([]), '/saha-takip')).toBe(false)

    const erisim = oku('config/rotaErisim.js')
    expect(erisim).not.toContain('/saha-takip')
  })

  it('i18n: nav.sahaTakip ve sahaTakip namespace anahtarları tr/en simetrik', () => {
    expect(tr.nav.sahaTakip).toBe('Canlı Saha Takibi')
    expect(en.nav.sahaTakip).toBe('Live Field Tracking')
    expect(tr.sahaTakip.baslik).toBe('Canlı Saha Takibi')
    expect(en.sahaTakip.baslik).toBe('Live Field Tracking')

    const trAnahtarlar = Object.keys(tr.sahaTakip).sort()
    const enAnahtarlar = Object.keys(en.sahaTakip).sort()
    expect(enAnahtarlar).toEqual(trAnahtarlar)
    expect(trAnahtarlar.length).toBeGreaterThanOrEqual(30)
    for (const anahtar of trAnahtarlar) {
      expect(typeof tr.sahaTakip[anahtar], `tr.sahaTakip.${anahtar}`).toBe('string')
      expect(tr.sahaTakip[anahtar].length, `tr.sahaTakip.${anahtar}`).toBeGreaterThan(0)
      expect(typeof en.sahaTakip[anahtar], `en.sahaTakip.${anahtar}`).toBe('string')
      expect(en.sahaTakip[anahtar].length, `en.sahaTakip.${anahtar}`).toBeGreaterThan(0)
    }
    for (const dil of [tr, en]) {
      expect(deger(dil, 'sahaPortali.konumUyarisiBaslik')).toBeTruthy()
      expect(deger(dil, 'sahaPortali.konumIzniReddedildi')).toBeTruthy()
      expect(deger(dil, 'sahaTakip.haritaKatki')).toContain('OpenStreetMap')
    }
  })

  it('route-namespaces SahaTakip paketini ve all listesini içerir', () => {
    expect(routeNamespaces.routes.SahaTakip).toEqual(['sahaTakip'])
    expect(routeNamespaces.all).toContain('sahaTakip')
  })

  it('harita bileşeni lazy yüklenir; Leaflet ve CSS yalnız harita bileşeninde içe aktarılır', () => {
    const takip = oku('views/SahaTakip.vue')
    expect(takip).toContain('defineAsyncComponent')
    expect(takip).toContain("import('../components/saha/SahaHarita.vue')")
    expect(takip).not.toContain("from 'leaflet'")
    expect(takip).not.toContain('leaflet/dist/leaflet.css')

    const harita = oku('components/saha/SahaHarita.vue')
    expect(harita).toContain("import L from 'leaflet'")
    expect(harita).toContain("import 'leaflet/dist/leaflet.css'")
    expect(harita).toContain('VITE_OSM_TILE_URL')
    expect(harita).toContain('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png')
    expect(harita).toContain('openstreetmap')
  })

  it('kullanıcı verisi popup HTML stringine enjekte edilmez', () => {
    const harita = oku('components/saha/SahaHarita.vue')
    expect(harita).not.toContain('innerHTML')
    expect(harita).toContain('createElement')
    expect(harita).toContain('textContent')
  })
})
