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

const yetkili = (role, perms = []) => ({
  kullanici: { id: 1, role },
  isAdmin: role === 'ADMIN',
  isSaha: false,
  isDriver: false,
  yetkiler: perms,
  yetkiYuklendi: true,
  hasPermission: (kod) => perms.includes(kod)
})

describe('Resmî İK Bildirimleri — rota ve navigasyon sözleşmesi', () => {
  it('/resmi-ik rotası IK_READ ve ADMIN/MUHASEBE korumalı, lazy yüklenir', () => {
    const rota = router.resolve('/resmi-ik')
    expect(rota.name).toBe('ResmiIk')
    expect(rota.meta.requiresAuth).toBe(true)
    expect(rota.meta.permission).toBe('IK_READ')
    expect(rota.meta.roller).toEqual(['ADMIN', 'MUHASEBE'])
    expect(rota.meta.titleKey).toBe('nav.resmiIk')
    expect(oku('router/index.js')).toContain("import('../views/ResmiIk.vue')")
  })

  it('navigasyon registry: yonetim grubunda, IK_READ izni ve ADMIN/MUHASEBE rolleri', () => {
    const oge = NAV_OGELERI.find((o) => o.path === '/resmi-ik')
    expect(oge).toBeTruthy()
    expect(oge.labelKey).toBe('nav.resmiIk')
    expect(oge.icon).toBe('pi pi-file-plus')
    expect(oge.group).toBe('yonetim')
    expect(oge.permission).toBe('IK_READ')
    expect(oge.roller).toEqual(['ADMIN', 'MUHASEBE'])
    expect(oge.advanced).toBeFalsy()

    const yonetim = sidebarOgeleri().filter((o) => o.group === 'yonetim').map((o) => o.path)
    expect(yonetim.indexOf('/resmi-ik')).toBe(yonetim.indexOf('/maas-bordro') + 1)

    expect(rotaBasligi('/resmi-ik')).toBe('nav.resmiIk')
    expect(ROTA_BASLIKLARI['/resmi-ik']).toBe('nav.resmiIk')
    expect(ROTA_IZINLERI['/resmi-ik']).toEqual(['IK_READ', ['ADMIN', 'MUHASEBE'], 0])
    expect(rotaMetaBasligi('/resmi-ik')).toBe('nav.resmiIk')
  })

  it('saha/şoför erişemez; kullanıcı rolü ve admin/muhasebe erişim kuralları', () => {
    const erisim = oku('config/rotaErisim.js')
    expect(erisim).not.toContain('/resmi-ik')
    expect(
      rotaErisilebilirMi(
        { ...yetkili('USER', ['IK_READ']), isSaha: true },
        '/resmi-ik'
      )
    ).toBe(false)
    expect(
      rotaErisilebilirMi(
        { ...yetkili('DRIVER', ['IK_READ']), isDriver: true },
        '/resmi-ik'
      )
    ).toBe(false)
    expect(rotaErisilebilirMi(yetkili('ADMIN', []), '/resmi-ik')).toBe(true)
    expect(rotaErisilebilirMi(yetkili('MUHASEBE', ['IK_READ']), '/resmi-ik')).toBe(true)
    expect(rotaErisilebilirMi(yetkili('USER', ['IK_READ']), '/resmi-ik')).toBe(false)
  })

  it('i18n: nav.resmiIk ve resmiIk namespace anahtarları tr/en simetrik', () => {
    expect(tr.nav.resmiIk).toBe('Resmî İK')
    expect(en.nav.resmiIk).toBe('Official HR')
    expect(tr.resmiIk.baslik).toBeTruthy()
    expect(en.resmiIk.baslik).toBeTruthy()

    const trAnahtarlar = Object.keys(tr.resmiIk).sort()
    const enAnahtarlar = Object.keys(en.resmiIk).sort()
    expect(enAnahtarlar).toEqual(trAnahtarlar)
    expect(trAnahtarlar.length).toBeGreaterThanOrEqual(90)
    for (const anahtar of trAnahtarlar) {
      expect(typeof tr.resmiIk[anahtar], `tr.resmiIk.${anahtar}`).toBe('string')
      expect(tr.resmiIk[anahtar].length, `tr.resmiIk.${anahtar}`).toBeGreaterThan(0)
      expect(typeof en.resmiIk[anahtar], `en.resmiIk.${anahtar}`).toBe('string')
      expect(en.resmiIk[anahtar].length, `en.resmiIk.${anahtar}`).toBeGreaterThan(0)
    }
    for (const dil of [tr, en]) {
      expect(deger(dil, 'personel.bolumResmi')).toBeTruthy()
      expect(deger(dil, 'personel.meslekKodu')).toBeTruthy()
      expect(deger(dil, 'personel.calismaTuru')).toBeTruthy()
      expect(deger(dil, 'personel.sigortaNo')).toBeTruthy()
      expect(deger(dil, 'personel.cikisKodu')).toBeTruthy()
      expect(deger(dil, 'personel.uyruk')).toBeTruthy()
    }
  })

  it('route-namespaces ResmiIk paketini ve all listesini içerir', () => {
    expect(routeNamespaces.routes.ResmiIk).toEqual(['resmiIk'])
    expect(routeNamespaces.all).toContain('resmiIk')
  })

  it('Personel formu SGK alanlarını içerir; ekran manuel e-Devlet bilgisini gösterir', () => {
    const personel = oku('views/Personel.vue')
    for (const alan of ['sigortaNo', 'meslekKodu', 'calismaTuru', 'cikisKodu', 'uyruk']) {
      expect(personel, `personel.${alan}`).toContain(alan)
    }
    expect(personel).toContain("t('personel.bolumResmi')")

    const ekran = oku('views/ResmiIk.vue')
    expect(ekran).toContain("t('resmiIk.manuelBilgi')")
    expect(ekran).toContain("t('resmiIk.ebildirgeOlustur')")
    expect(ekran).toContain("t('resmiIk.aksiyonYazdir')")
    expect(ekran).not.toContain('<select')
    expect(ekran).not.toContain('type="date"')
  })
})
