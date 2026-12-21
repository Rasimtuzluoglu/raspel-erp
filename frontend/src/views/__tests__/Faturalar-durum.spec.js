import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Durum sutunu: rozetler hizali (ust uste binme yok).
 */

const src = readFileSync(join(process.cwd(), 'src/views/Faturalar.vue'), 'utf8')
const detay = readFileSync(join(process.cwd(), 'src/views/FaturaDetay.vue'), 'utf8')

describe('Fatura durum rozetleri', () => {
  it('durum hucresi flex konteyner kullanir', () => {
    expect(src).toContain('durum-hucre')
    expect(src).toMatch(/\.durum-hucre\s*\{[^}]*display:\s*flex/)
  })

  it('durum/odeme/tur rozetleri nowrap ve inline-flex', () => {
    expect(src).toMatch(/\.durum-badge\s*\{[^}]*white-space:\s*nowrap/)
    expect(src).toMatch(/\.odeme-badge\s*\{[^}]*white-space:\s*nowrap/)
    expect(src).toMatch(/\.badge\s*\{[^}]*white-space:\s*nowrap/)
  })

  it('fatura detay rozetleri de hizali', () => {
    expect(detay).toMatch(/\.durum-badge\s*\{[^}]*display:\s*inline-flex/)
  })

  it('iptal faturalar soluk satir/kart sinifiyla isaretlenir, aksiyonlar korunur', () => {
    expect(src).toContain(':row-class="faturaSatirSinifi"')
    expect(src).toMatch(/const faturaSatirSinifi = \(fatura\) => \(fatura\?\.durum === 'IPTAL' \? 'iptal-satir' : ''\)/)
    expect(src).toMatch(/\.table-container :deep\(tr\.iptal-satir > td\)\s*\{[^}]*color:\s*var\(--text-muted\)/)
    expect(src).toMatch(/\.table-container :deep\(tr\.iptal-satir > td\)\s*\{[^}]*background:\s*var\(--bg-muted\)/)
    expect(src).toMatch(/\.fatura-kart\.iptal-kart\s*\{[^}]*background:\s*var\(--bg-muted\)/)
    // Satir aksiyonlari (goruntule / tahsilat) calismaya devam eder.
    expect(src).toContain('@click="viewFatura(s.data.id)"')
    expect(src).toContain('data-test="fatura-tahsilat"')
    expect(src).toContain(':title="t(\'faturalar.goruntule\')"')
    expect(src).toContain(':aria-label="t(\'faturalar.goruntule\')"')
  })

  it('filtre cubugunda tek Filtreler denetimi vardir; dekoratif ikonlar aria-hidden tasir', () => {
    expect(src.match(/class="pi pi-filter"/g) || []).toHaveLength(1)
    expect(src.match(/class="filtre-gelismis-btn"/g) || []).toHaveLength(1)
    expect(src).not.toMatch(/<i class="pi [^"]+" \/>/)
  })
})
