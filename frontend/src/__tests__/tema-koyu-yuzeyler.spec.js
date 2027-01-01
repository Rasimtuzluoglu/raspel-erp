import { describe, it, expect, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { semantikRenkSemasi, yuklemeBilesenSemasi } from '../primevueTemaSemasi.js'
import { useTheme } from '../composables/useTheme.js'

/**
 * Koyu tema sayfa gecisi / yukleme yuzeyleri sozlesmesi.
 *
 * - PrimeVue koyu semasi `.p-dark` sinifiyla etkinlesir (darkModeSelector).
 * - Semantik light/dark token'lari app.css paletine (`var(--...)`) baglanir;
 *   boylece iskelet, tablo maskesi, overlay ve spinner yuzeyleri koyu temada
 *   acik renk kalmaz.
 * - `.main-content` taban zemini her zaman tema arka planidir.
 */

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')

const appCss = oku('assets/app.css')
const mainJs = oku('main.js')
const appVue = oku('App.vue')
const temaModulu = oku('primevueTemaSemasi.js')

const toplananTokenlar = (nesne) => {
  const adlar = new Set()
  const gez = (deger) => {
    if (typeof deger === 'string') {
      for (const eslesme of deger.matchAll(/var\((--[\w-]+)\)/g)) adlar.add(eslesme[1])
    } else if (deger && typeof deger === 'object') {
      Object.values(deger).forEach(gez)
    }
  }
  gez(nesne)
  return [...adlar]
}

describe('PrimeVue koyu sema — darkModeSelector', () => {
  it("main.js koyu semayi '.p-dark' sinifiyla etkinlestirir", () => {
    expect(mainJs).toContain("darkModeSelector: '.p-dark'")
    expect(mainJs).not.toMatch(/darkModeSelector:\s*false/)
  })

  it('RaspelPreset semantik renk semasini ve yukleme bilesen semasini kullanir', () => {
    expect(mainJs).toContain('semantikRenkSemasi')
    expect(mainJs).toContain('yuklemeBilesenSemasi')
    expect(mainJs).toMatch(/colorScheme:\s*semantikRenkSemasi/)
    expect(mainJs).toMatch(/components:\s*yuklemeBilesenSemasi/)
  })
})

describe('semantik colorScheme token sozlesmesi (light + dark)', () => {
  const olcek = [0, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 950]

  for (const semaAdi of ['light', 'dark']) {
    it(`${semaAdi} semasi yuzey, metin, icerik, primary ve overlay token'larini app.css'e baglar`, () => {
      const sema = semantikRenkSemasi[semaAdi]
      for (const anahtar of ['surface', 'primary', 'text', 'content', 'overlay', 'formField', 'highlight']) {
        expect(sema[anahtar], `${semaAdi}.${anahtar}`).toBeTruthy()
      }
      for (const n of olcek) {
        expect(sema.surface[n], `${semaAdi}.surface.${n}`).toMatch(/^var\(--[\w-]+\)$/)
      }
      expect(sema.content.background).toBe('var(--bg-card)')
      expect(sema.content.borderColor).toBe('var(--border)')
      expect(sema.content.color).toBe('var(--text-primary)')
      expect(sema.text.color).toBe('var(--text-primary)')
      expect(sema.text.mutedColor).toBe('var(--text-muted)')
      expect(sema.primary.color).toBe('var(--accent)')
      expect(sema.primary.contrastColor).toBe('var(--accent-contrast)')
      for (const tur of ['select', 'popover', 'modal']) {
        expect(sema.overlay[tur].background).toBe('var(--bg-card)')
        expect(sema.overlay[tur].borderColor).toBe('var(--border)')
      }
    })
  }

  it('koyu yuzey olcegi app.css koyu paletine map edilir (0 acik -> 950 koyu)', () => {
    const koyu = semantikRenkSemasi.dark.surface
    expect(koyu[0]).toBe('var(--white)')
    expect(koyu[600]).toBe('var(--border-strong)')
    expect(koyu[700]).toBe('var(--border)')
    expect(koyu[800]).toBe('var(--bg-muted)')
    expect(koyu[900]).toBe('var(--bg-card)')
    expect(koyu[950]).toBe('var(--bg-primary)')
    expect(new Set([koyu[800], koyu[900], koyu[950]]).size).toBe(3)
  })

  it('acik yuzey olcegi app.css acik tokenlarina map edilir', () => {
    const acik = semantikRenkSemasi.light.surface
    expect(acik[0]).toBe('var(--white)')
    expect(acik[200]).toBe('var(--border)')
    expect(acik[600]).toBe('var(--text-secondary)')
    expect(acik[700]).toBe('var(--text-primary)')
  })

  it('semantik token degerleri ham renk (hex/rgba) icermez', () => {
    const degerler = []
    const gez = (deger) => {
      if (typeof deger === 'string') degerler.push(deger)
      else if (deger && typeof deger === 'object') Object.values(deger).forEach(gez)
    }
    gez({ semantikRenkSemasi, yuklemeBilesenSemasi })
    for (const deger of degerler) {
      expect(deger, deger).not.toMatch(/#[0-9a-f]{3,8}|rgba?\(/i)
    }
  })

  it('referans verilen tum CSS tokenlari app.css icinde tanimli', () => {
    const tokenlar = toplananTokenlar({ semantikRenkSemasi, yuklemeBilesenSemasi })
    expect(tokenlar.length).toBeGreaterThan(0)
    for (const token of tokenlar) {
      expect(appCss, token).toContain(`${token}:`)
    }
  })

  it('skeleton koyu semada app.css paletine baglanir (acik iskelet yok)', () => {
    const koyuIskelet = yuklemeBilesenSemasi.skeleton.colorScheme.dark.root
    expect(koyuIskelet.background).toBe('var(--bg-muted)')
    expect(koyuIskelet.animationBackground).toBe('var(--border-strong)')
    expect(temaModulu).not.toMatch(/rgba\(255,\s*255,\s*255/)
  })
})

describe('sayfa gecisinde taban zemin ve sure', () => {
  it('.main-content her zaman tema arka planini kullanir', () => {
    const bas = appCss.indexOf('.main-content {')
    expect(bas).toBeGreaterThan(-1)
    const blok = appCss.slice(bas, appCss.indexOf('}', bas) + 1)
    expect(blok).toMatch(/background:\s*var\(--bg-primary\)/)
  })

  it('sayfa gecisi kisa surer ve token kullanir', () => {
    expect(appCss).toMatch(/--dur-gecis:\s*0\.12s/)
    expect(appVue).toMatch(
      /\.sayfa-gecis-enter-active[\s\S]*?opacity\s+var\(--dur-gecis[\s\S]*?transform\s+var\(--dur-gecis/
    )
    const blok = appVue.slice(
      appVue.indexOf('.sayfa-gecis-enter-active'),
      appVue.indexOf('.sayfa-gecis-enter-from')
    )
    expect(blok).not.toMatch(/0\.2s/)
  })
})

describe('tema gecisi: html uzerinde .p-dark ve data-theme', () => {
  afterEach(() => {
    const { applyMode } = useTheme()
    applyMode('light')
    localStorage.clear()
  })

  it('applyMode koyu temada .p-dark ekler, acik temada kaldirir', () => {
    const { applyMode } = useTheme()
    applyMode('dark')
    expect(document.documentElement.classList.contains('p-dark')).toBe(true)
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark')

    applyMode('light')
    expect(document.documentElement.classList.contains('p-dark')).toBe(false)
    expect(document.documentElement.getAttribute('data-theme')).toBe('light')
  })

  it('erken tema scripti koyu tercihte .p-dark sinifini ilk boyamadan once ekler', () => {
    const kok = document.documentElement
    localStorage.setItem('raspel_erp_theme', 'dark')
    kok.classList.remove('p-dark')
    kok.removeAttribute('data-theme')

    const erken = readFileSync(join(process.cwd(), 'public', 'tema-erken.js'), 'utf8')
    new Function(erken)()

    expect(kok.classList.contains('p-dark')).toBe(true)
    expect(kok.getAttribute('data-theme')).toBe('dark')
  })
})
