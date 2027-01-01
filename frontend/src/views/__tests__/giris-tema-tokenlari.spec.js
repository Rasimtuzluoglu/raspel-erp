import { describe, it, expect, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { useTheme, SIRKET_PALETLERI, kontrastOrani } from '../../composables/useTheme.js'

const girisKaynak = readFileSync(join(process.cwd(), 'src/views/Giris.vue'), 'utf8')
const previewKaynak = readFileSync(join(process.cwd(), 'src/components/LoginPreview.vue'), 'utf8')

const blokAl = (kaynak, seciciRegex) => {
  const m = kaynak.match(seciciRegex)
  return m ? m[0] : ''
}

describe('Giris.vue aksan token sozlesmesi', () => {
  it('aksan ve buton tokenlari runtime --accent ailesine baglanir', () => {
    expect(girisKaynak).toMatch(/--giris-aksan:\s*var\(--accent\b/)
    expect(girisKaynak).toMatch(/--giris-aksan-parlak:\s*var\(--accent-text\b/)
    expect(girisKaynak).toMatch(/--giris-aksan-koyu:\s*var\(--accent-hover\b/)
    expect(girisKaynak).toMatch(/--giris-buton-1:\s*var\(--accent\b/)
    expect(girisKaynak).toMatch(/--giris-buton-2:\s*var\(--accent-hover\b/)
    expect(girisKaynak).toMatch(/--giris-buton-metin:\s*var\(--accent-contrast\b/)
  })

  it('sabit teal aksan/buton override kalmadi', () => {
    expect(girisKaynak).not.toMatch(/--giris-buton-[12]:\s*var\(--teal/)
    expect(girisKaynak).not.toMatch(/--giris-aksan(?:-[\w-]+)?:\s*var\(--teal/)
    expect(girisKaynak).not.toMatch(/--giris-aksan(?:-[\w-]+)?:\s*color-mix\(\s*in srgb,\s*var\(--teal-700\)/)
    expect(girisKaynak).not.toMatch(/--giris-tint-\d+:\s*color-mix\([^)]*--teal/)
    // Aksan/buton degiskenleri yalnizca taban .giris-sayfasi blogunda tanimli.
    const acikBlok = blokAl(girisKaynak, /\[data-theme='light'\]\s+\.giris-sayfasi\s*\{[^}]*\}/s)
    expect(acikBlok).toBeTruthy()
    expect(acikBlok).not.toMatch(/--giris-aksan[\w-]*\s*:/)
    expect(acikBlok).not.toMatch(/--giris-buton[\w-]*\s*:/)
    expect(acikBlok).not.toContain('--teal')
  })

  it('tint degiskenleri accent tabanli color-mix ile tanimli', () => {
    for (const oran of [14, 16, 18, 25, 28, 30, 40, 50, 55]) {
      const satir = `--giris-tint-${oran}: color-mix(in srgb, var(--accent) ${oran}%, transparent);`
      expect(girisKaynak, `--giris-tint-${oran}`).toContain(satir)
    }
  })

  it('mesh radialleri ve LoginPreview fallbackleri accent izler', () => {
    const meshBloklari = girisKaynak.match(/\.giris-mesh\s*\{[^}]*\}/gs) || []
    expect(meshBloklari.length).toBeGreaterThanOrEqual(2)
    for (const blok of meshBloklari) {
      expect(blok).toMatch(/var\(--accent\)/)
      expect(blok).not.toContain('--teal-')
    }

    expect(previewKaynak).not.toMatch(/var\(--giris-[^\n;]*emerald/)
    expect(previewKaynak).not.toMatch(/var\(--giris-[^\n;]*teal-500/)
    expect(previewKaynak).toMatch(
      /var\(--giris-tint-\d+,\s*color-mix\(in srgb,\s*var\(--accent\)\s*\d+%,\s*transparent\)\)/
    )
    expect(previewKaynak).toMatch(/var\(--giris-aksan,\s*var\(--accent\)\)/)
  })
})

describe('Giris ekrani 6 palet x 2 tema kontrast olcumu (WCAG AA)', () => {
  // Giris kart yuzeyleri (Giris.vue token karsiliklari):
  // koyu: --giris-yuzey ~ navy-900 / --giris-yuzey-3 slate-875
  // acik: --giris-yuzey #ffffff / --giris-yuzey-3 slate-35
  const yuzeyler = {
    dark: ['#162033', '#1b2538'],
    light: ['#ffffff', '#f7f8fa']
  }

  beforeEach(() => {
    localStorage.clear()
  })

  for (const koyu of [true, false]) {
    it(`${koyu ? 'koyu' : 'acik'} temada 6 paletin buton ve aksan metni AA`, () => {
      const tema = koyu ? 'dark' : 'light'
      const { applyMode, paletIndeksiUygula } = useTheme()
      applyMode(tema)
      const stil = document.documentElement.style
      const sonuclar = []

      SIRKET_PALETLERI.forEach((palet, indeks) => {
        expect(paletIndeksiUygula(indeks)).toBe(true)
        const accent = stil.getPropertyValue('--accent')
        const hover = stil.getPropertyValue('--accent-hover')
        const butonMetni = stil.getPropertyValue('--accent-contrast')
        const aksanMetni = stil.getPropertyValue('--accent-text')

        for (const zemin of [accent, hover]) {
          const oran = kontrastOrani(butonMetni, zemin)
          sonuclar.push({ palet: palet.accent, olcum: 'buton', oran })
          expect(oran, `${tema} ${palet.accent} buton/zemin ${butonMetni}/${zemin}`).toBeGreaterThanOrEqual(4.5)
        }
        for (const yuzey of yuzeyler[tema]) {
          const oran = kontrastOrani(aksanMetni, yuzey)
          sonuclar.push({ palet: palet.accent, olcum: 'aksan-metin', oran })
          expect(oran, `${tema} ${palet.accent} aksan-metin/yuzey ${aksanMetni}/${yuzey}`).toBeGreaterThanOrEqual(4.5)
        }
      })

      const enDusuk = Math.min(...sonuclar.map((s) => s.oran))
      expect(enDusuk).toBeGreaterThanOrEqual(4.5)
    })
  }
})
