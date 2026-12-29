import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Regresyon: Tailwind v4 `@theme inline` renk tokenlarından üretilen
 * `.text-primary/.text-secondary/.text-muted/.text-accent` utility'leri,
 * app.css'teki aynı adlı semantik sınıfları eziyor (ör. `.text-muted` arka
 * plan rengine çözünüyor, metin görünmez oluyor). Uygulama metin sınıfları
 * bu yüzden çakışmayan `metin-*` adlarını kullanır.
 */

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

describe('Metin sınıfı çakışması — Tailwind renk utility’leriyle aynı ad kullanılmaz', () => {
  it('app.css çakışan .text-primary/.text-secondary/.text-muted/.text-accent tanımlamaz', () => {
    const appCss = oku('assets', 'app.css')
    expect(appCss).not.toMatch(/\.text-(primary|secondary|muted|accent)\s*\{/)
  })

  it('yeni metin-* sınıfları doğru semantik tokenlara bağlanır', () => {
    const appCss = oku('assets', 'app.css')
    expect(appCss).toMatch(/\.metin-birincil\s*\{[^}]*color:\s*var\(--text-primary\)/)
    expect(appCss).toMatch(/\.metin-ikincil\s*\{[^}]*color:\s*var\(--text-secondary\)/)
    expect(appCss).toMatch(/\.metin-soluk\s*\{[^}]*color:\s*var\(--text-muted\)/)
    expect(appCss).toMatch(/\.metin-vurgu\s*\{[^}]*color:\s*var\(--accent-text\)/)
  })

  it('uygulama kodunda class attribute’larında eski adlar kalmaz', () => {
    const dosyalar = [
      ['views', 'Stoklar.vue'],
      ['components', 'StokDetayDialog.vue'],
      ['views', 'Teklifler.vue'],
      ['components', 'TeklifListesi.vue'],
      ['views', 'YetkiYonetimi.vue'],
      ['views', 'HesapAyarlari.vue'],
      ['views', 'Sirketler.vue']
    ]
    const eskiSinif = /class="[^"]*\btext-(primary|secondary|muted|accent)\b/
    for (const parca of dosyalar) {
      expect(oku(...parca), parca.join('/')).not.toMatch(eskiSinif)
    }
  })

  it('Stoklar açılır satır boş mesajları metin-ikincil, “-” yer tutucuları metin-soluk kullanır', () => {
    const stoklar = oku('views', 'Stoklar.vue')
    expect(stoklar).toMatch(/class="metin-ikincil"\s*>\{\{\s*t\('stoklar\.depoYok'\)\s*\}\}/)
    expect(stoklar).toMatch(/class="metin-ikincil"\s*>\{\{\s*t\('stoklar\.ozelFiyatYok'\)\s*\}\}/)
    const solukSayisi = (stoklar.match(/class="metin-soluk"/g) || []).length
    expect(solukSayisi).toBeGreaterThanOrEqual(3)
  })

  it('StokDetayDialog boş fiyat mesajı metin-ikincil, “-” yer tutucusu metin-soluk kullanır', () => {
    const detay = oku('components', 'StokDetayDialog.vue')
    expect(detay).toMatch(/class="metin-ikincil"\s*>\{\{\s*\$t\('stoklar\.ozelFiyatYok'\)\s*\}\}/)
    expect(detay).toMatch(/class="metin-soluk"\s*>-<\/span>/)
  })
})
