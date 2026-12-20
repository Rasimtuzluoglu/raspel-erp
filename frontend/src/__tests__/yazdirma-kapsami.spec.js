import { describe, it, expect } from 'vitest'
import { readdirSync, readFileSync } from 'node:fs'
import { join, relative } from 'node:path'
import { parse } from '@vue/compiler-sfc'

const SRC = join(process.cwd(), 'src')

function vueDosyalari(dizin = SRC) {
  const sonuc = []
  for (const girdi of readdirSync(dizin, { withFileTypes: true })) {
    const yol = join(dizin, girdi.name)
    if (girdi.isDirectory()) sonuc.push(...vueDosyalari(yol))
    else if (girdi.name.endsWith('.vue')) sonuc.push(yol)
  }
  return sonuc
}

function stilBloklari(kaynak) {
  const { descriptor } = parse(kaynak, { filename: 'bilesen.vue' })
  return descriptor.styles
    .filter((stil) => stil.content.trim())
    .map((stil) => ({ icerik: stil.content, scoped: !!stil.scoped }))
}

describe('yazdirma CSS kapsami', () => {
  const dosyalar = vueDosyalari()

  it('hicbir bilesen global body * visibility kurali tanimlamaz', () => {
    const ihlaller = []
    for (const dosya of dosyalar) {
      const kaynak = readFileSync(dosya, 'utf8')
      for (const blok of stilBloklari(kaynak)) {
        const temiz = blok.icerik.replace(/\/\*[\s\S]*?\*\//g, '')
        if (/\bbody\s*\*/.test(temiz) || /:global\(\s*body\s*\*\s*\)/.test(temiz)) {
          ihlaller.push(relative(SRC, dosya))
        }
      }
    }
    expect(ihlaller).toEqual([])
  })

  it('unscoped @media print bloklarinda body secicileri sinifla sinirlanir', () => {
    const ihlaller = []
    for (const dosya of dosyalar) {
      const kaynak = readFileSync(dosya, 'utf8')
      for (const blok of stilBloklari(kaynak)) {
        if (blok.scoped) continue
        const temiz = blok.icerik.replace(/\/\*[\s\S]*?\*\//g, '')
        if (!/@media\s+print/.test(temiz)) continue
        if (/\bbody(?!\.[\w-])/.test(temiz)) {
          ihlaller.push(relative(SRC, dosya))
        }
      }
    }
    expect(ihlaller).toEqual([])
  })
})
