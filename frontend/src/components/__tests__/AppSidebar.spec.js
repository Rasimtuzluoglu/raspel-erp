import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'

const { ajandaGorevlerMock } = vi.hoisted(() => ({ ajandaGorevlerMock: vi.fn() }))

vi.mock('../../api/index.js', () => ({
  apiClient: { get: vi.fn().mockResolvedValue({ data: [] }), post: vi.fn(), put: vi.fn() },
  sirketAPI: { getById: vi.fn().mockResolvedValue({ data: {} }) },
  kullaniciAPI: {
    giris: vi.fn(),
    girisSirket: vi.fn(),
    giris2fa: vi.fn(),
    ben: vi.fn().mockResolvedValue({ data: {} }),
    sirketlerim: vi.fn().mockResolvedValue({ data: [] }),
    sirketDegistir: vi.fn(),
    cikis: vi.fn().mockResolvedValue({}),
    oturumUzat: vi.fn()
  },
  onaySayilariAPI: { get: vi.fn().mockResolvedValue({ data: {} }) },
  sohbetAPI: { okunmamis: vi.fn().mockResolvedValue({ data: { okunmamis: 0 } }) },
  sohbetOdaAPI: { odalar: vi.fn().mockResolvedValue({ data: [] }) },
  ajandaAPI: { gorevler: ajandaGorevlerMock },
  sifreKasaAPI: { ozet: vi.fn().mockResolvedValue({ data: { uyari: 0 } }) }
}))

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    useRoute: () => ({ path: '/', meta: {} }),
    useRouter: () => ({ currentRoute: { value: { path: '/' } }, push: vi.fn() })
  }
})

vi.mock('../../composables/useToastBildirim.js', () => ({
  useToastBildirim: () => ({ hata: vi.fn(), basarili: vi.fn(), uyari: vi.fn(), bilgi: vi.fn() })
}))

vi.mock('../AppDialog.vue', () => ({ default: { name: 'AppDialog', template: '<div><slot /></div>' } }))
vi.mock('../SubeSecici.vue', () => ({ default: { name: 'SubeSecici', template: '<div />' } }))
vi.mock('../BildirimZili.vue', () => ({ default: { name: 'BildirimZili', template: '<div />' } }))
vi.mock('../ThemeSwitcher.vue', () => ({ default: { name: 'ThemeSwitcher', template: '<div />' } }))

import AppSidebar from '../AppSidebar.vue'

const kaynak = readFileSync(join(process.cwd(), 'src', 'components', 'AppSidebar.vue'), 'utf8')

describe('AppSidebar erisilebilirlik', () => {
  it('menu linklerindeki dekoratif ikonlar aria-hidden tasir', () => {
    const menuIkonlari = [...kaynak.matchAll(/<i[^>]*:class="m\.icon"[^>]*\/>/g)]
    expect(menuIkonlari).toHaveLength(2)
    for (const [etiket] of menuIkonlari) {
      expect(etiket).toContain('aria-hidden="true"')
    }
    expect(kaynak).toMatch(/<i\s+class="pi pi-home"\s+aria-hidden="true"\s*\/>/)
  })

  it('favori yildizlari erisilebilir butondur', () => {
    const yildizButonlari = [...kaynak.matchAll(/<button\s+type="button"\s+class="pi pi-star menu-favori"[\s\S]*?\/>/g)]
    expect(yildizButonlari).toHaveLength(2)
    for (const [etiket] of yildizButonlari) {
      expect(etiket).toContain(':aria-pressed="isFav(m.path)"')
      expect(etiket).toMatch(
        /:aria-label="isFav\(m\.path\) \? \$t\('nav\.favoridenCikar', \{ ad: \$t\(m\.labelKey\) \}\) : \$t\('nav\.favoriEkle', \{ ad: \$t\(m\.labelKey\) \}\)"/
      )
      expect(etiket).toContain('@click.prevent.stop="toggleFav(m.path)"')
    }
    // Tiklanabilir dekoratif <i> yildizi kalmadi.
    expect(kaynak).not.toMatch(/<i\s+class="pi pi-star"/)
  })

  it('uzun menu etiketleri tasmaz: link metni ellipsis ile kesilir ve title ipucu vardir', () => {
    const stil = readFileSync(join(process.cwd(), 'src', 'assets', 'app.css'), 'utf8')
    expect(stil).toMatch(/\.sidebar-menu a > span:not\(\.menu-sayac\)\s*\{[^}]*overflow:\s*hidden/)
    expect(stil).toMatch(/\.sidebar-menu a > span:not\(\.menu-sayac\)\s*\{[^}]*text-overflow:\s*ellipsis/)
    expect(stil).toMatch(/\.sidebar-menu a > span:not\(\.menu-sayac\)\s*\{[^}]*white-space:\s*nowrap/)
    const tr = JSON.parse(readFileSync(join(process.cwd(), 'src', 'locales', 'tr.json'), 'utf8'))
    const en = JSON.parse(readFileSync(join(process.cwd(), 'src', 'locales', 'en.json'), 'utf8'))
    expect(tr.nav.tekrarlayanFaturalar).toBe('Tekrarlayan Fatura')
    expect(en.nav.tekrarlayanFaturalar).toBe('Recurring Invoice')
    // Menu linklerinde title etiketi korunur.
    expect(kaynak).toMatch(/:title="\$t\(m\.labelKey\)"/)
  })

  it('rozet yoklamasi sessiz meta ile cagrilir ve gizli sekmede atlanir', () => {
    expect(kaynak).toContain('const SESSIZ_ISTEK = { meta: { sessiz: true } }')
    for (const cagri of [
      'onaySayilariAPI.get(SESSIZ_ISTEK)',
      'sifreKasaAPI.ozet(SESSIZ_ISTEK)',
      'sohbetOdaAPI.odalar(SESSIZ_ISTEK)',
      'sohbetAPI.okunmamis(SESSIZ_ISTEK)',
      'ajandaAPI.gorevler(SESSIZ_ISTEK)'
    ]) {
      expect(kaynak).toContain(cagri)
    }
    expect(kaynak).toMatch(/if \(typeof document !== 'undefined' && document\.hidden\) return/)
    expect(kaynak).toContain('Promise.allSettled')
  })

  it('favori butonlari router-link disinda, gecerli HTML icinde durur', () => {
    const routerLinkBloklari = [...kaynak.matchAll(/<router-link[\s\S]*?<\/router-link>/g)].map((m) => m[0])
    expect(routerLinkBloklari.length).toBeGreaterThan(0)
    for (const blok of routerLinkBloklari) {
      expect(blok).not.toContain('<button')
      expect(blok).not.toContain('pi-star')
    }
    expect(kaynak).toMatch(/class="menu-satir"/)
  })

  it('hamburger dugmesi aciklayici etiket, genisletme durumu ve menu iliskisi tasir', () => {
    const hamburger = kaynak.slice(kaynak.indexOf('class="hamburger-btn"') - 220, kaynak.indexOf('class="hamburger-btn"') + 500)
    expect(hamburger).toContain('type="button"')
    expect(hamburger).toContain(':aria-label="mobilMenuAcik ? $t(\'nav.menuKapat\') : $t(\'nav.menuAc\')"')
    expect(hamburger).toContain(':aria-expanded="mobilMenuAcik"')
    expect(hamburger).toContain('aria-controls="sidebar-menu"')
    expect(kaynak).toContain('id="sidebar-menu"')
  })

  it('cekmece acilinca odaklanir, Escape/Tab ile hapsedilir ve kapaninca hamburger\'a doner', () => {
    expect(kaynak).toContain('ref="asideRef"')
    expect(kaynak).toContain('@keydown="cekmeceKlavye"')
    expect(kaynak).toContain('const cekmeceKlavye = (e) => {')
    expect(kaynak).toContain("if (e.key === 'Escape')")
    expect(kaynak).toContain("if (e.key !== 'Tab') return")
    expect(kaynak).toContain('hamburgerBtn.value?.focus?.()')
    expect(kaynak).toMatch(/watch\(mobilMenuAcik,[\s\S]*?sidebarMenuEl\.value\?\.querySelectorAll[\s\S]*?\.focus\?\.\(\)/)
  })

  it('mod degistirme, grup katlama ve arama tetikleyicisi gercek butondur', () => {
    expect(kaynak).toMatch(/<button\s+type="button"\s+class="menu-grup gelismis-mod-btn"/)
    expect(kaynak).toMatch(/<button[\s\S]{0,200}class="menu-grup menu-grup-toggle"/)
    expect(kaynak).toMatch(/<button\s+type="button"\s+class="sidebar-arama"/)
    // Tiklanabilir div/span kalmadi.
    expect(kaynak).not.toMatch(/<div\s+class="menu-grup gelismis-mod-btn"/)
    expect(kaynak).not.toMatch(/<div\s+class="sidebar-arama"/)
    // Gercek butonlar icin gorunur odak / sifirlama stilleri global CSS'te.
    const stil = readFileSync(join(process.cwd(), 'src', 'assets', 'app.css'), 'utf8')
    expect(stil).toMatch(/button\.menu-grup\s*\{[\s\S]*?background:\s*transparent/)
    expect(stil).toMatch(/\.sidebar-arama\s*\{[\s\S]*?width:\s*100%/)
  })

  it('dokunmatikte sidebar linkleri ve favori yildizlari 44px hedefe ve gorunur yildiza sahiptir', () => {
    const stil = readFileSync(join(process.cwd(), 'src', 'assets', 'app.css'), 'utf8')
    const eslesme = stil.match(/@media \(pointer: coarse\) \{\s*\.sidebar-arama[\s\S]*?\n\}/)
    expect(eslesme).toBeTruthy()
    const blok = eslesme[0]
    expect(blok).toMatch(/\.sidebar-menu a[\s\S]*?min-height:\s*var\(--dokunma-hedef\)/)
    expect(blok).toMatch(/\.sidebar-menu \.pi-star\s*\{[\s\S]*?height:\s*var\(--dokunma-hedef\)/)
    expect(blok).toMatch(/\.sidebar-menu \.pi-star\s*\{[\s\S]*?width:\s*var\(--dokunma-hedef\) !important/)
    expect(blok).toMatch(/\.sidebar-menu \.pi-star\s*\{[\s\S]*?opacity:\s*1/)
  })

  it('ajanda rozeti yalnizca durum=BEKLIYOR gorevleri sayar (TAMAMLANDI/IPTAL sayilmaz)', () => {
    expect(kaynak).toContain("g?.durum ? g.durum === 'BEKLIYOR' : g?.tamamlandi !== true")
    expect(kaynak).not.toContain('gorevler.filter((g) => g?.tamamlandi !== true)')
  })

  it('raspel:ajanda-guncelle olayi dinlenir ve unmountta kaldirilir', () => {
    expect(kaynak).toContain("window.addEventListener('raspel:ajanda-guncelle', rozetleriYukle)")
    expect(kaynak).toContain("window.removeEventListener('raspel:ajanda-guncelle', rozetleriYukle)")
  })
})

describe('AppSidebar ajanda rozeti davranisi', () => {
  beforeEach(() => {
    localStorage.clear()
    ajandaGorevlerMock.mockReset()
  })

  const kur = async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const w = mount(AppSidebar, {
      global: {
        plugins: [pinia, i18n],
        stubs: {
          'router-link': {
            props: ['to'],
            template: '<a :href="typeof to === \'string\' ? to : to.path"><slot /></a>'
          }
        }
      }
    })
    await flushPromises()
    return w
  }

  it('BEKLIYOR gorevleri sayar, TAMAMLANDI ve IPTAL gorevleri saymaz', async () => {
    ajandaGorevlerMock.mockResolvedValue({
      data: [
        { id: 1, durum: 'BEKLIYOR' },
        { id: 2, durum: 'TAMAMLANDI' },
        { id: 3, durum: 'IPTAL' },
        { id: 4, durum: 'BEKLIYOR' }
      ]
    })
    const w = await kur()
    const link = w.find('a[href="/ajanda"]')
    expect(link.exists()).toBe(true)
    expect(link.find('.menu-sayac').text()).toBe('2')
    w.unmount()
  })

  it('raspel:ajanda-guncelle olayi rozeti aninda tazeler; unmount sonrasi dinlemez', async () => {
    ajandaGorevlerMock.mockResolvedValue({ data: [{ id: 1, durum: 'BEKLIYOR' }] })
    const w = await kur()
    expect(w.find('a[href="/ajanda"] .menu-sayac').text()).toBe('1')

    ajandaGorevlerMock.mockResolvedValue({ data: [{ id: 1, durum: 'TAMAMLANDI' }] })
    window.dispatchEvent(new Event('raspel:ajanda-guncelle'))
    await flushPromises()
    expect(w.find('a[href="/ajanda"] .menu-sayac').exists()).toBe(false)

    w.unmount()
    ajandaGorevlerMock.mockClear()
    window.dispatchEvent(new Event('raspel:ajanda-guncelle'))
    await flushPromises()
    expect(ajandaGorevlerMock).not.toHaveBeenCalled()
  })
})
