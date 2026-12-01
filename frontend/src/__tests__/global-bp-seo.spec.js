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
    expect(main).toContain("import { unloadDinleyicileriniKapat } from './utils/unloadUyumlulugu.js'")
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
})
