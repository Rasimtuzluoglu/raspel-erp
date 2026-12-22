import { describe, it, expect } from 'vitest'
import { readFileSync, existsSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Global Lighthouse best-practices/SEO: kaldırılan `unload` olayı, robots.txt
 * ve llms.txt.
 */

const KOK = process.cwd()
const oku = (p) => readFileSync(join(KOK, p), 'utf8')

describe('Global BP/SEO', () => {
  it('unload yaması uygulama açılışında kurulur', () => {
    const main = oku('src/main.js')
    // Ilk boyayi bloklamamak icin yama tembel yuklenir; cagri korunur.
    expect(main).toMatch(/import\(['"]\.\/utils\/unloadUyumlulugu\.js['"]\)/)
    expect(main).toContain('unloadDinleyicileriniKapat()')
  })

  it('robots.txt geçerli ve API/oturum yollarını kapatır', () => {
    const yol = join(KOK, 'public/robots.txt')
    expect(existsSync(yol)).toBe(true)
    const robots = oku('public/robots.txt')
    expect(robots.startsWith('User-agent: *')).toBe(true)
    expect(robots).toContain('Disallow: /api/')
    expect(robots).toContain('Disallow: /giris')
    expect(robots).not.toContain('<html')
  })

  it('llms.txt H1 ile başlar ve tanıtım bilgisi taşır', () => {
    const yol = join(KOK, 'public/llms.txt')
    expect(existsSync(yol)).toBe(true)
    const llms = oku('public/llms.txt')
    expect(llms.startsWith('# RasPel ERP')).toBe(true)
    expect(llms).toContain('## Ürün')
    expect(llms).not.toContain('<html')
  })

  it('ARD manifesti geçerli identifier ve entries taşır', () => {
    const yol = join(KOK, 'public/.well-known/ard.json')
    expect(existsSync(yol)).toBe(true)
    const ard = JSON.parse(oku('public/.well-known/ard.json'))
    expect(Array.isArray(ard.entries)).toBe(true)
    expect(ard.entries.length).toBeGreaterThanOrEqual(1)
    for (const e of ard.entries) {
      expect(e.identifier).toMatch(/^urn:air:[a-zA-Z0-9.-]+:[a-zA-Z0-9._~!$&'()*+,;=@/-]+/)
      expect(e.displayName).toBeTruthy()
      expect(e.type).toBeTruthy()
      expect((e.url ? 1 : 0) + (e.data ? 1 : 0)).toBe(1)
      expect(e.representativeQueries.length).toBeGreaterThanOrEqual(2)
      expect(e.representativeQueries.length).toBeLessThanOrEqual(5)
    }
  })
})
