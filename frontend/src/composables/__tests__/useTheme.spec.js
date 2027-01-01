import { describe, it, expect, beforeEach, vi } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  useTheme,
  aksanMetinRengi,
  kontrastOrani,
  sirketPaletIndeksi,
  SIRKET_PALETLERI,
  TEMA_PALETLERI
} from '../useTheme.js'

const hexDizi = (hex) => {
  const h = String(hex).replace('#', '')
  return [0, 2, 4].map((i) => parseInt(h.substring(i, i + 2), 16))
}
const karistir = (a, b, oran) => a.map((v, i) => v + (b[i] - v) * oran)
const rgbHex = (dizi) => '#' + dizi.map((v) => Math.round(v).toString(16).padStart(2, '0')).join('')
/** `useTheme` ile ayni yumusak aksan zemini: %18 aksan + kart. */
const yumusakZemin = (renk, koyu) => rgbHex(
  karistir(koyu ? [22, 32, 51] : [255, 255, 255], hexDizi(renk), 0.28)
)

describe('useTheme', () => {
  beforeEach(() => {
    localStorage.clear()
    // Modul seviyesindeki ref'ler testler arasinda paylasilir; bilinen
    // baslangic durumuna don (ardindan storage'i temizle).
    const { applyMode, applyColor } = useTheme()
    applyColor('#0f766e')
    applyMode('dark')
    localStorage.clear()
  })

  it('kayitli tercih yoksa acik temayla baslar (varsayilan)', async () => {
    localStorage.clear()
    vi.resetModules()
    const taze = await import('../useTheme.js')
    const { mode, isDark } = taze.useTheme()
    expect(mode.value).toBe('light')
    expect(isDark.value).toBe(false)
  })

  it('tema-color meta degerini temaya gore senkronlar', () => {
    const { applyMode } = useTheme()
    applyMode('light')
    const oku = () =>
      document.querySelector('meta[name="theme-color"]:not([media])')?.getAttribute('content')
    expect(oku()).toBe('#f5f7fa')
    applyMode('dark')
    expect(oku()).toBe('#0f172a')
  })

  it('switches to light mode and persists', () => {
    const { mode, isDark, applyMode } = useTheme()
    applyMode('light')
    expect(mode.value).toBe('light')
    expect(isDark.value).toBe(false)
    expect(localStorage.getItem('raspel_erp_theme')).toBe('light')
  })

  it('applies accent color and persists', () => {
    const { accentColor, applyColor } = useTheme()
    applyColor('#ff0000')
    expect(accentColor.value).toBe('#ff0000')
    expect(localStorage.getItem('raspel_primary_color')).toBe('#ff0000')
    expect(localStorage.getItem('raspel_primary_color_user')).toBe('1')
    expect(document.documentElement.style.getPropertyValue('--primary-color')).toBe('#ff0000')
  })

  it('derives an AA primary button label for mid-tone accents', () => {
    const { applyColor } = useTheme()
    applyColor('#14b8a6')
    const stil = document.documentElement.style
    const zemin = stil.getPropertyValue('--p-button-primary-background')
    const metin = stil.getPropertyValue('--p-button-primary-color')

    expect(zemin).toBe('#14b8a6')
    expect(metin).toBe('#0f172a')
    expect(kontrastOrani(metin, zemin)).toBeGreaterThanOrEqual(4.5)
  })

  it('ignores empty color', () => {
    const { accentColor, applyColor } = useTheme()
    const onceki = accentColor.value
    applyColor('')
    expect(accentColor.value).toBe(onceki)
  })

  it('system mode persists and resolves isDark from media query', () => {
    const { mode, applyMode } = useTheme()
    applyMode('system')
    expect(mode.value).toBe('system')
    expect(localStorage.getItem('raspel_erp_theme')).toBe('system')
    expect(typeof useTheme().isDark.value).toBe('boolean')
  })
})

describe('tema paletleri tek kaynak', () => {
  it('TEMA_PALETLERI 6 tekil secenek sunar; SIRKET_PALETLERI ayni kaynaktan turetilir', () => {
    expect(TEMA_PALETLERI).toHaveLength(6)
    expect(new Set(TEMA_PALETLERI.map((p) => p.id)).size).toBe(6)
    expect(new Set(TEMA_PALETLERI.map((p) => p.accent)).size).toBe(6)
    expect(SIRKET_PALETLERI).toEqual(
      TEMA_PALETLERI.map(({ accent, accentHover }) => ({ accent, accentHover }))
    )
    // Sirket paleti indeksi `id % 6`: varsayilan demo sirketi (id 4) petrol.
    expect(SIRKET_PALETLERI[4]).toEqual({ accent: '#0f766e', accentHover: '#0d9488' })
  })

  it('tum palet etiket anahtarlari tr/en sozluklerinde tanimli', () => {
    const tr = JSON.parse(readFileSync(join(process.cwd(), 'src/locales/tr.json'), 'utf8'))
    const en = JSON.parse(readFileSync(join(process.cwd(), 'src/locales/en.json'), 'utf8'))
    const oku = (nesne, yol) => yol.split('.').reduce((k, parca) => k?.[parca], nesne)
    for (const palet of TEMA_PALETLERI) {
      expect(oku(tr, palet.labelKey), `tr ${palet.labelKey}`).toBeTruthy()
      expect(oku(en, palet.labelKey), `en ${palet.labelKey}`).toBeTruthy()
    }
  })
})

describe('sirket paletleri', () => {
  for (const koyu of [true, false]) {
    it(`${koyu ? 'koyu' : 'acik'} temada 6 palet AA verir`, () => {
      const { applyMode, applySirketPaleti } = useTheme()
      applyMode(koyu ? 'dark' : 'light')
      for (const palet of SIRKET_PALETLERI) {
        applySirketPaleti(palet.accent, palet.accentHover)
        const stil = document.documentElement.style
        const accent = stil.getPropertyValue('--accent')
        const kontrast = stil.getPropertyValue('--accent-contrast')
        const metin = stil.getPropertyValue('--accent-text')
        expect(accent).toBe(palet.accent)
        expect(
          kontrastOrani(kontrast, accent),
          `${palet.accent} -> ${kontrast}`
        ).toBeGreaterThanOrEqual(4.5)
        expect(
          kontrastOrani(metin, yumusakZemin(accent, koyu)),
          `${palet.accent} -> ${metin}`
        ).toBeGreaterThanOrEqual(4.6)
      }
    })
  }

  it('sirket paleti localStorage ve kullanici accentColor degerini degistirmez', () => {
    const { accentColor, etkinAksan, applySirketPaleti } = useTheme()
    const onceki = accentColor.value
    applySirketPaleti('#3b82f6', '#2563eb')
    expect(accentColor.value).toBe(onceki)
    // Ekrana uygulanan aksan sirket paletini izler; UI aktif isareti bunu kullanir.
    expect(etkinAksan.value).toBe('#3b82f6')
    expect(localStorage.getItem('raspel_primary_color')).toBeNull()
    expect(localStorage.getItem('raspel_primary_color_user')).toBeNull()
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#3b82f6')
  })

  it('tema degisince accent tokenlari yeniden uygulanir', () => {
    const { applyMode, applySirketPaleti } = useTheme()
    applyMode('dark')
    applySirketPaleti('#3b82f6', '#2563eb')
    const koyuMetin = document.documentElement.style.getPropertyValue('--accent-text')
    const koyuButon = document.documentElement.style.getPropertyValue('--p-button-primary-background')
    applyMode('light')
    const acikMetin = document.documentElement.style.getPropertyValue('--accent-text')
    const acikButon = document.documentElement.style.getPropertyValue('--p-button-primary-background')
    expect(acikMetin).not.toBe(koyuMetin)
    expect(koyuButon).toBe('#3b82f6')
    expect(acikButon).toBe('#3b82f6')
    expect(kontrastOrani(acikMetin, yumusakZemin('#3b82f6', false))).toBeGreaterThanOrEqual(4.6)
  })

  it('initTheme color key yazmaz; sirket paleti uygulanabilir kalir', () => {
    localStorage.clear()
    const { initTheme, applySirketPaleti } = useTheme()
    initTheme()
    expect(localStorage.getItem('raspel_primary_color')).toBeNull()
    expect(localStorage.getItem('raspel_primary_color_user')).toBeNull()
    applySirketPaleti('#3b82f6', '#2563eb')
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#3b82f6')
    expect(localStorage.getItem('raspel_primary_color')).toBeNull()
  })

  it('initTheme tekrar cagrilinca sirket paletini ezmez', () => {
    const { initTheme, applySirketPaleti } = useTheme()
    applySirketPaleti('#ec4899', '#db2777')
    initTheme()
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#ec4899')
    expect(localStorage.getItem('raspel_primary_color')).toBeNull()
  })
})

describe('sirket paleti uygulama yardimcilari', () => {
  beforeEach(() => {
    localStorage.clear()
    useTheme().applyMode('dark')
  })

  it('sirketPaletIndeksi id -> indeks eslemesini deterministik yapar', () => {
    expect(sirketPaletIndeksi(0)).toBe(0)
    expect(sirketPaletIndeksi(4)).toBe(4)
    expect(sirketPaletIndeksi(6)).toBe(0)
    expect(sirketPaletIndeksi(7)).toBe(1)
    expect(sirketPaletIndeksi('13')).toBe(1)
    expect(sirketPaletIndeksi(3)).toBe(3)
    expect(sirketPaletIndeksi(-3)).toBe(3)
    expect(sirketPaletIndeksi('abc')).toBe(0)
    expect(sirketPaletIndeksi(null)).toBe(0)
  })

  it('sirketPaletiUygula id paletini kalici olmadan uygular', () => {
    const { sirketPaletiUygula } = useTheme()
    const uygulandi = sirketPaletiUygula(7)
    expect(uygulandi).toBe(true)
    const stil = document.documentElement.style
    expect(stil.getPropertyValue('--accent')).toBe(SIRKET_PALETLERI[1].accent)
    expect(stil.getPropertyValue('--accent-hover')).toBe(SIRKET_PALETLERI[1].accentHover)
    expect(localStorage.getItem('raspel_primary_color')).toBeNull()
    expect(localStorage.getItem('raspel_primary_color_user')).toBeNull()
  })

  it('sirketPaletiUygula explicit kullanici rengini ezmez', () => {
    const { applyColor, sirketPaletiUygula } = useTheme()
    applyColor('#175cd3')
    expect(sirketPaletiUygula(2)).toBe(false)
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#175cd3')
    expect(localStorage.getItem('raspel_primary_color')).toBe('#175cd3')
  })

  it('paletIndeksiUygula verilen indeksi uygular; gecersiz indeks yok sayilir', () => {
    const { paletIndeksiUygula } = useTheme()
    expect(paletIndeksiUygula(2)).toBe(true)
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe(
      SIRKET_PALETLERI[2].accent
    )
    expect(paletIndeksiUygula(9)).toBe(false)
    expect(paletIndeksiUygula(-1)).toBe(false)
    expect(paletIndeksiUygula(null)).toBe(false)
    expect(paletIndeksiUygula(undefined)).toBe(false)
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe(
      SIRKET_PALETLERI[2].accent
    )
  })

  it('paletIndeksiUygula explicit kullanici rengini ezmez', () => {
    const { applyColor, paletIndeksiUygula } = useTheme()
    applyColor('#175cd3')
    expect(paletIndeksiUygula(3)).toBe(false)
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#175cd3')
  })

  it('varsayilanPaletUygula petrol paletine doner; explicit rengi ezmez', () => {
    const { paletIndeksiUygula, varsayilanPaletUygula, applyColor } = useTheme()
    paletIndeksiUygula(1)
    expect(varsayilanPaletUygula()).toBe(true)
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#0f766e')

    applyColor('#175cd3')
    expect(varsayilanPaletUygula()).toBe(false)
    expect(document.documentElement.style.getPropertyValue('--accent')).toBe('#175cd3')
  })
})

describe('aksen metin rengi (WCAG)', () => {
  const renkler = ['#000000', '#ffffff', '#0f766e', '#3b82f6', '#8b5cf6', '#f59e0b']

  for (const koyu of [true, false]) {
    it(`${koyu ? 'koyu' : 'acik'} temada marka renkleri >= 4.6 kontrast verir`, () => {
      for (const renk of renkler) {
        const metin = aksanMetinRengi(renk, koyu)
        expect(metin).toMatch(/^#[0-9a-f]{6}$/)
        expect(
          kontrastOrani(metin, yumusakZemin(renk, koyu)),
          `${renk} -> ${metin}`
        ).toBeGreaterThanOrEqual(4.6)
      }
    })
  }

  it('gecersiz renkte guvenli varsayilana duser', () => {
    expect(aksanMetinRengi('', true)).toBe('#2dd4bf')
    expect(aksanMetinRengi('', false)).toBe('#115e59')
    expect(kontrastOrani('gecersiz', '#ffffff')).toBe(0)
  })

  it('tema degisince inline --accent-text guncellenir', () => {
    const { applyColor, applyMode } = useTheme()
    applyColor('#0f766e')
    applyMode('dark')
    const koyu = document.documentElement.style.getPropertyValue('--accent-text')
    applyMode('light')
    const acik = document.documentElement.style.getPropertyValue('--accent-text')
    expect(koyu).toMatch(/^#[0-9a-f]{6}$/)
    expect(acik).toMatch(/^#[0-9a-f]{6}$/)
    expect(acik).not.toBe(koyu)
    expect(kontrastOrani(acik, '#ffffff')).toBeGreaterThanOrEqual(4.5)
  })
})

describe('6 sirket paleti x 2 tema kontrast matrisi (WCAG AA)', () => {
  const rgbOku = (deger) => {
    const m = String(deger).match(/rgba?\(\s*(\d+),\s*(\d+),\s*(\d+)(?:,\s*([0-9.]+))?\s*\)/)
    if (!m) return null
    return { rgb: [Number(m[1]), Number(m[2]), Number(m[3])], a: m[4] === undefined ? 1 : Number(m[4]) }
  }
  const katmanliZemin = (katman, zeminHex) => {
    const zemin = hexDizi(zeminHex)
    return katman.rgb.map((v, i) => Math.round(v * katman.a + zemin[i] * (1 - katman.a)))
  }

  for (const palet of TEMA_PALETLERI) {
    for (const koyu of [true, false]) {
      it(`${palet.id} / ${koyu ? 'koyu' : 'acik'}: --accent, --accent-contrast ve --accent-text AA`, () => {
        const { applyMode, applySirketPaleti } = useTheme()
        applyMode(koyu ? 'dark' : 'light')
        applySirketPaleti(palet.accent, palet.accentHover)
        const stil = document.documentElement.style
        const accent = stil.getPropertyValue('--accent')
        const contrast = stil.getPropertyValue('--accent-contrast')
        const metin = stil.getPropertyValue('--accent-text')
        const kart = koyu ? '#162033' : '#ffffff'

        expect(accent).toBe(palet.accent)
        expect(contrast).toMatch(/^#[0-9a-f]{6}$/)
        expect(metin).toMatch(/^#[0-9a-f]{6}$/)

        // Dolu aksan (buton/checkbox) uzerindeki metin: normal metin AA 4.5:1.
        expect(
          kontrastOrani(contrast, accent),
          `${palet.id} accent-contrast/accent`
        ).toBeGreaterThanOrEqual(4.5)
        // Hover tonu da AA metin rengini korumali (gerekirse runtime turetilir).
        expect(
          kontrastOrani(contrast, stil.getPropertyValue('--accent-hover')),
          `${palet.id} accent-contrast/accent-hover`
        ).toBeGreaterThanOrEqual(4.5)
        // Yumusak aksan yuzeyleri (--accent-soft / --accent-soft-strong) icin
        // runtime'da uretilen gercek rgba degerleri kullanilir.
        for (const token of ['--accent-soft', '--accent-soft-strong']) {
          const katman = rgbOku(stil.getPropertyValue(token))
          expect(katman, token).not.toBeNull()
          const zemin = katmanliZemin(katman, kart)
          expect(
            blokKontrast(metin, zemin),
            `${palet.id} ${token} accent-text`
          ).toBeGreaterThanOrEqual(4.5)
        }
        // Accent metni dogrudan kart uzerinde de okunabilir olmali.
        expect(
          kontrastOrani(metin, kart),
          `${palet.id} accent-text/kart`
        ).toBeGreaterThanOrEqual(4.5)
      })
    }
  }

  function blokKontrast(hex, rgb) {
    const dizi = hexDizi(hex)
    const [l1, l2] = [parlaklik(dizi), parlaklik(rgb)].sort((a, b) => b - a)
    return (l1 + 0.05) / (l2 + 0.05)
  }
  function parlaklik(dizi) {
    const kanal = (v) => {
      const s = v / 255
      return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * kanal(dizi[0]) + 0.7152 * kanal(dizi[1]) + 0.0722 * kanal(dizi[2])
  }
})
