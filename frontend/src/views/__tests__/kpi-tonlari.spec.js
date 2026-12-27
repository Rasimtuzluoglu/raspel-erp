import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

describe('KPI semantik tonları — ham renk yerine ton propu', () => {
  it('Satis KPI kartları vurgu/tehlike tonlarını kullanır', () => {
    const satis = oku('views', 'Satis.vue')
    const kpiBlogu = satis.slice(satis.indexOf('<div class="kpi-serit">'), satis.indexOf('</div>', satis.indexOf('<div class="kpi-serit">') + 2000))
    const blok = satis.slice(satis.indexOf('<div class="kpi-serit">'), satis.indexOf('<div class="filtre-cubugu">'))
    expect(blok.match(/ton="vurgu"/g)?.length).toBe(3)
    expect(blok.match(/ton="tehlike"/g)?.length).toBe(1)
    expect(blok).not.toMatch(/\brenk="var\(--/)
    expect(kpiBlogu).toBeTruthy()
  })

  it('Kasa KPI kartları bilgi/basari/tehlike tonlarını kullanır', () => {
    const kasa = oku('views', 'Kasa.vue')
    const blok = kasa.slice(kasa.indexOf('<div class="kpi-grid">'), kasa.indexOf('<div', kasa.indexOf('<div class="kpi-grid">') + 1800))
    expect(blok).toContain('ton="bilgi"')
    expect(blok.match(/ton="basari"/g)?.length).toBe(2)
    expect(blok).toContain('ton="tehlike"')
    expect(blok).not.toMatch(/\brenk="var\(--/)
  })

  it('TaksitTakvimi KPI kartları uyari/tehlike/bilgi/basari tonlarını kullanır', () => {
    const taksit = oku('views', 'TaksitTakvimi.vue')
    const blok = taksit.slice(taksit.indexOf('<div class="kpi-satiri">'), taksit.indexOf('<TabView'))
    expect(blok).toContain('ton="uyari"')
    expect(blok).toContain('ton="tehlike"')
    expect(blok.match(/ton="bilgi"/g)?.length).toBe(1)
    expect(blok.match(/ton="basari"/g)?.length).toBe(1)
    expect(blok).not.toMatch(/\brenk="var\(--/)
  })

  it('KpiKart eski renk davranışını diğer ekranlar için korur', () => {
    const kpi = oku('components', 'KpiKart.vue')
    expect(kpi).toContain("renk: { type: String, default: 'var(--accent)' }")
    expect(kpi).toContain('const ikonStili = computed(')
    expect(kpi).toMatch(/if \(props\.ton \|\| premium\.value\) return null/)
  })
})
