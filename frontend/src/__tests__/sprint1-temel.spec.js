import { describe, it, expect } from 'vitest'
import { existsSync, readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Sprint 1 guardrail: PrimeFlex entry'den cikti, Inter kendi originimizden
 * servis ediliyor. Bu testler geri donusu (tekrar CDN/PrimeFlex importu)
 * CI'da yakalar.
 */

const KOK = process.cwd()
const oku = (p) => readFileSync(join(KOK, p), 'utf8')

describe('Sprint 1 — font ve CSS temeli', () => {
  it('PrimeFlex entry paketine geri girmez', () => {
    const main = oku('src/main.js')
    expect(main).not.toContain("import 'primeflex/primeflex.css'")
    expect(main).toContain("import './assets/fonts.css'")
  })

  it('Google Fonts yerine self-host Inter kullanilir', () => {
    const index = oku('index.html')
    expect(index).not.toContain('fonts.googleapis.com')
    expect(index).not.toContain('fonts.gstatic.com')
    expect(index).toContain('/fonts/inter-latin.woff2')
    expect(index).toContain('/fonts/inter-latin-ext.woff2')

    for (const dosya of ['inter-latin.woff2', 'inter-latin-ext.woff2', 'OFL.txt']) {
      expect(existsSync(join(KOK, 'public/fonts', dosya))).toBe(true)
    }
  })

  it('font-face optional ile CLS onlenir, latin/latin-ext kapsamasi tanimli', () => {
    const fonts = oku('src/assets/fonts.css')
    expect(fonts).toContain('font-display: optional')
    expect(fonts).toContain('latin-ext')
    expect(fonts).toContain('U+0131')
  })

  it('service worker ucuncu taraf font rotasini tasimaz', () => {
    const sw = oku('src/sw.js')
    expect(sw).not.toContain('fonts.googleapis')
    expect(sw).not.toContain('google-fonts')
  })
})
