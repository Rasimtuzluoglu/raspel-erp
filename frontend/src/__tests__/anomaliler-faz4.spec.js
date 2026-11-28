import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Anomaliler — Faz 4: mobil, erişilebilirlik ve hareket.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')
const view = oku('views/Anomaliler.vue')

describe('Anomaliler — Faz 4', () => {
  it('mobilde tablo satır listesine dönüşür', () => {
    expect(view).toMatch(/@media \(max-width: 768px\)/)
    expect(view).toContain('.anomali-tablo thead')
    expect(view).toContain('display: none')
    expect(view).toContain('.anomali-mobil-kaynak')
    expect(view).toContain('anomali-satir')
  })

  it('dokunma hedefleri en az 44px', () => {
    expect(view).toContain('--anomali-dokunma: calc(44px')
    expect(view).toContain('min-height: var(--anomali-dokunma)')
    expect(view).toContain('.anomali-ac')
  })

  it('hata ve boş durumları erişilebilir biçimde ayrılır', () => {
    expect(view).toContain('role="alert"')
    expect(view).toContain('aria-live="polite"')
    expect(view).toContain('data-test="anomali-hata"')
    expect(view).toContain('data-test="anomali-bos"')
    expect(view).toContain('data-test="anomali-filtre-bos"')
  })

  it('reduced-motion desteği vardır', () => {
    expect(view).toContain('@media (prefers-reduced-motion: reduce)')
  })
})
