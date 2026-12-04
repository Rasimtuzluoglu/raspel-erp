import { describe, it, expect } from 'vitest'
import fs from 'node:fs'
import path from 'node:path'

/**
 * Cozy tipografi guard'i: gorunur uygulama yuzeylerinde etkin metin <12px
 * olmamali. Print/fis/onizleme gibi mesru istisnalar allowlist'te tutulur.
 */
const SRC = path.join(process.cwd(), 'src')
const ALLOWLIST = new Set([
  // Fatura tasarim onizleme/print olcegi (kullaniciya urun ciktisi).
  'components/FaturaTasarimModal.vue',
  // POS fis onizleme/print olcegi.
  'components/PosFisOnizleme.vue',
  // Giris ekranindaki dekoratif uygulama mock'u: sahte tarayici cercevesi,
  // grafik ekseni ve ornek tablo hucreleri gercek is metni degil. Mock icindeki
  // gercek etkilesimli sekmeler (.preview-tab) 12px'e sabitlendi.
  'components/LoginPreview.vue'
])

function walk(dir, out = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const file = path.join(dir, entry.name)
    if (entry.isDirectory()) walk(file, out)
    else if (/\.(vue|css)$/.test(entry.name)) out.push(file)
  }
  return out
}

/** @media print { ... } bloklarini karakter araligi olarak dondurur. */
function printRanges(text) {
  const ranges = []
  const re = /@media[^{]*print[^{]*\{/gi
  let match
  while ((match = re.exec(text))) {
    let i = re.lastIndex - 1
    let depth = 0
    for (; i < text.length; i += 1) {
      if (text[i] === '{') depth += 1
      else if (text[i] === '}') {
        depth -= 1
        if (depth === 0) {
          ranges.push([match.index, i])
          break
        }
      }
    }
  }
  return ranges
}

const inRange = (index, ranges) => ranges.some(([start, end]) => index >= start && index <= end)
const lineOf = (text, index) => text.slice(0, index).split('\n').length

describe('Tipografi minimumu (12px)', () => {
  it('allowlist dosyalari mevcut (sessiz skip yok)', () => {
    for (const rel of ALLOWLIST) {
      expect(fs.existsSync(path.join(SRC, rel)), rel).toBe(true)
    }
  })

  it('allowlist ve @media print disinda font-size < 12px yok', () => {
    const violations = []
    for (const file of walk(SRC)) {
      const rel = path.relative(SRC, file).replace(/\\/g, '/')
      if (ALLOWLIST.has(rel)) continue
      const text = fs.readFileSync(file, 'utf8')
      const ranges = printRanges(text)
      const re = /font-size\s*:\s*([0-9]*\.?[0-9]+)(px|rem)/gi
      let match
      while ((match = re.exec(text))) {
        const deger = match[2].toLowerCase() === 'rem'
          ? Number(match[1]) * 16
          : Number(match[1])
        if (deger < 12 && !inRange(match.index, ranges)) {
          violations.push(`${rel}:${lineOf(text, match.index)} -> ${match[0]} (${deger}px)`)
        }
      }
    }
    expect(
      violations,
      `12px altinda font-size bulundu:\n${violations.join('\n')}`
    ).toEqual([])
  })

  it('tipografi tokenlari 12px altina inmez', () => {
    const appCss = fs.readFileSync(path.join(SRC, 'assets/app.css'), 'utf8')
    for (const token of ['--font-2xs', '--font-xs']) {
      const eslesme = appCss.match(new RegExp(`${token}:\\s*([0-9.]+)px`))
      expect(eslesme, `${token} tanimi`).toBeTruthy()
      expect(Number(eslesme[1]), token).toBeGreaterThanOrEqual(12)
    }
  })
})
