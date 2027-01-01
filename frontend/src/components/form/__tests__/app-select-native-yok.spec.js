import { describe, it, expect } from 'vitest'
import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join, relative } from 'node:path'

/**
 * Native `<select>` kullanimi kalmadi: form secimleri ortak AppSelect
 * bileseninden gecer (tema, 44px dokunma hedefi, erisilebilirlik ve
 * yuksek kontrast tek yerde). Bu test yeni bir native select eklenmesini
 * engeller.
 */
const SRC = join(process.cwd(), 'src')
const NATIVE_SELECT = /<select\b/

function vueDosyalari(dizin, sonuc = []) {
  for (const giris of readdirSync(dizin)) {
    const tamYol = join(dizin, giris)
    if (statSync(tamYol).isDirectory()) {
      if (giris === 'locales') continue
      vueDosyalari(tamYol, sonuc)
    } else if (giris.endsWith('.vue')) {
      sonuc.push(tamYol)
    }
  }
  return sonuc
}

describe('native <select> yok', () => {
  it('src altindaki hicbir Vue dosyasinda native select kullanilmaz', () => {
    const ihlaller = vueDosyalari(SRC)
      .filter((dosya) => NATIVE_SELECT.test(readFileSync(dosya, 'utf8')))
      .map((dosya) => relative(SRC, dosya))

    expect(ihlaller).toEqual([])
  })
})
