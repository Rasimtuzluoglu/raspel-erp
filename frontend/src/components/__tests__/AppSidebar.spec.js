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
