import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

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

  it('favori butonlari router-link disinda, gecerli HTML icinde durur', () => {
    const routerLinkBloklari = [...kaynak.matchAll(/<router-link[\s\S]*?<\/router-link>/g)].map((m) => m[0])
    expect(routerLinkBloklari.length).toBeGreaterThan(0)
    for (const blok of routerLinkBloklari) {
      expect(blok).not.toContain('<button')
      expect(blok).not.toContain('pi-star')
    }
    expect(kaynak).toMatch(/class="menu-satir"/)
  })
})
