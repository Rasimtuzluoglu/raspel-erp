import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const cari = readFileSync(join(process.cwd(), 'src', 'views', 'CariHesaplar.vue'), 'utf8')
const filtre = readFileSync(join(process.cwd(), 'src', 'components', 'cari', 'CariFiltreCubugu.vue'), 'utf8')
const kisayollar = readFileSync(join(process.cwd(), 'src', 'composables', 'useKisayollar.js'), 'utf8')
const tr = JSON.parse(readFileSync(join(process.cwd(), 'src', 'locales', 'tr.json'), 'utf8'))
const en = JSON.parse(readFileSync(join(process.cwd(), 'src', 'locales', 'en.json'), 'utf8'))

describe('Ctrl+K tek sahiplik — QuickSearch', () => {
  it('useKisayollar Ctrl+K dinlemez', () => {
    expect(kisayollar).not.toMatch(/key\s*===\s*['"]k['"]/)
    expect(kisayollar).not.toContain("calistir('ara')")
    expect(kisayollar).not.toMatch(/@param \{Function\} \[secenek\.ara\]/)
  })

  it('CariHesaplar yerel Ctrl+K arama kisayolu kaydetmez', () => {
    expect(cari).not.toContain("t('cariHesaplar.aramaPlaceholder')")
    expect(cari).not.toMatch(/useKisayollar\(\{[\s\S]*?\bara\s*:/)
    expect(cari).not.toContain('filtreCubuguRef')
  })

  it('cari arama placeholder kısayol iddiası taşımaz', () => {
    expect(filtre).toContain("t('cariHesaplar.aramaPlaceholder')")
    expect(tr.cariHesaplar.aramaPlaceholder).toBe('Cari ara...')
    expect(en.cariHesaplar.aramaPlaceholder).toBe('Search accounts...')
  })

  it('klavye kısayolları ekranı Ctrl+K için global aramayı anlatır', () => {
    expect(tr.shortcuts.search).toContain('Global arama')
    expect(en.shortcuts.search).toMatch(/Global search/i)
  })
})
