import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import routeNamespaces from '../../locales/route-namespaces.json'

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')
const json = (...yol) => JSON.parse(oku(...yol))
const tr = json('locales/tr.json')
const en = json('locales/en.json')

describe('CRM Zekasi & public anket baglantilari', () => {
  it('router yeni sayfalari dogru yetki ve duzenle tanimlar', () => {
    const router = oku('router', 'index.js')
    expect(router).toMatch(/path:\s*'\/crm-zekasi'/)
    expect(router).toContain("import('../views/CrmZekasi.vue')")
    expect(router).toMatch(/path:\s*'\/crm-zekasi'[\s\S]{0,260}permission:\s*'SIPARIS_READ'/)

    expect(router).toMatch(/path:\s*'\/anket\/:token'/)
    expect(router).toContain("import('../views/CrmAnketDoldur.vue')")
    expect(router).toMatch(/path:\s*'\/anket\/:token'[\s\S]{0,320}requiresAuth:\s*false/)
    expect(router).toMatch(/path:\s*'\/anket\/:token'[\s\S]{0,320}basitDuzen:\s*true/)
    expect(router).toContain("path.startsWith('/anket/')")
  })

  it('route-namespaces yeni route adlarini ve paketleri icerir', () => {
    expect(routeNamespaces.routes.CrmZekasi).toEqual(['crmZeka'])
    expect(routeNamespaces.routes.CrmAnketDoldur).toEqual(['crmAnket'])
    expect(routeNamespaces.all).toContain('crmZeka')
    expect(routeNamespaces.all).toContain('crmAnket')
  })

  it('App kabugu basit duzenli public sayfada gizler', () => {
    const app = oku('App.vue')
    expect(app).toContain('basitDuzen')
    expect(app).toMatch(/authStore\.isLoggedIn\s*&&\s*!basitDuzen/)
  })

  it('Crm, CrmMerkezi ve CariHesaplar yeni sayfaya baglanir', () => {
    const crm = oku('views', 'Crm.vue')
    expect(crm).toContain("t('crm.zekaButonu')")
    expect(crm).toContain('/crm-zekasi')
    expect(crm).toContain("t('crm.churnDetayAnaliz')")
    expect(crm).toContain('data.beklenenAralikGun')
    expect(crm).toContain('data.gecikmeOrani')
    expect(crm).toContain('data.guven')

    const merkez = oku('views', 'CrmMerkezi.vue')
    expect(merkez).toContain("t('crmMerkezi.zekaBaglantisi')")
    expect(merkez).toContain("router.push('/crm-zekasi')")

    const cari = oku('views', 'CariHesaplar.vue')
    expect(cari).toContain("t('cariHesaplar.crmZekasi')")
    expect(cari).toMatch(/path:\s*'\/crm-zekasi'[\s\S]{0,80}query:\s*\{\s*cariId/)
  })

  it('baglanti ve ek bilgi anahtarlari tr/en icinde tamdir', () => {
    const anahtarlar = [
      ['crm', 'zekaButonu'],
      ['crm', 'churnDetayAnaliz'],
      ['crm', 'churnEkBilgi'],
      ['crm', 'churnBeklenenAralik'],
      ['crm', 'churnGecikmeOrani'],
      ['crm', 'churnGuven'],
      ['crm', 'churnGuvenDUSUK'],
      ['crm', 'churnGuvenORTA'],
      ['crm', 'churnGuvenYUKSEK'],
      ['crmMerkezi', 'zekaBaglantisi'],
      ['cariHesaplar', 'crmZekasi']
    ]
    for (const [ns, k] of anahtarlar) {
      expect(tr[ns]?.[k], `tr ${ns}.${k}`).toBeTruthy()
      expect(en[ns]?.[k], `en ${ns}.${k}`).toBeTruthy()
    }
    expect(tr.crmZeka.sekmeGenel).toBe('Genel Bakış')
    expect(en.crmZeka.sekmeGenel).toBeTruthy()
    expect(tr.crmAnket.gonder).toBe('Gönder')
    expect(en.crmAnket.gonder).toBeTruthy()
  })
})
