import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Sipariş Takibi revizyonu — kaynak-tabanlı doğrulama
 * (KPI stat şeridi + aşama segmenti + EmptyState + sıralama/sayfalama +
 *  kompakt ilerleme + Drawer detay + Excel).
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')

const takip = oku('views/SiparisTakip.vue')
const drawer = oku('components/SiparisTakipDetayDrawer.vue')
const ticaretApi = oku('api/modules/ticaret.js')
const dosyaApi = oku('api/modules/dosya.js')

describe('Sipariş Takibi revizyonu', () => {
  it('KPI özeti (/siparis-takip/ozet) + PageHeader', () => {
    expect(takip).toMatch(/<PageHeader/)
    // KPI'lar kompakt stat şeridi olarak kalır (tek satır, tıklanabilir).
    expect(takip).toMatch(/class="stat-serit"/)
    expect(takip).toMatch(/const metrikler = computed/)
    expect(ticaretApi).toMatch(/ozet\(\)\s*\{[\s\S]*?\/siparis-takip\/ozet/)
    expect(takip).toMatch(/siparisTakipAPI\.ozet\(/)
  })

  it('aşama segmenti + sunucu parametreleri', () => {
    expect(takip).toMatch(/const asamaSecenekleri = computed/)
    expect(takip).toMatch(/const asamaDegisti/)
    expect(takip).toMatch(/class="asama-segment"/)
    expect(takip).toMatch(/params\.geciken = true/)
    expect(takip).toMatch(/params\.uretimde = true/)
  })

  it('EmptyState + sıralama + sayfa boyutu hatırlama', () => {
    expect(takip).toMatch(/<EmptyState/)
    expect(takip).toMatch(/const siralamaSecenekleri = computed/)
    expect(takip).toMatch(/SAYFA_BOYUTU_ANAHTAR/)
    expect(takip).toMatch(/localStorage\.setItem\(SAYFA_BOYUTU_ANAHTAR/)
  })

  it('kompakt ilerleme + Drawer detay', () => {
    expect(takip).toMatch(/<SiparisTakipDetayDrawer/)
    expect(takip).toMatch(/const satirAc/)
    // Adım başına ayrı Tag yok: tek durum etiketi + kompakt 4 adımlı ilerleme.
    expect(takip).toMatch(/const akisAdimlari = \(s\)/)
    expect(takip).toMatch(/akis-adim--/)
    expect(drawer).toMatch(/zaman-cizelgesi/)
    expect(drawer).toMatch(/const adimlar = computed/)
    expect(drawer).toMatch(/gecikme-uyari/)
  })

  it('Excel export (uç + bildirim)', () => {
    expect(dosyaApi).toMatch(/siparisTakip\(params\)\s*\{[\s\S]*?\/exports\/siparis-takip/)
    expect(takip).toMatch(/excelYukleniyor/)
    expect(takip).toMatch(/excelAPI\.siparisTakip\(/)
    expect(takip).toMatch(/siparisTakip\.excelIndirildi/)
    expect(takip).toMatch(/siparisTakip\.excelHata/)
  })

  it('filtre parametreleri liste ve Excel için ortak', () => {
    expect(takip).toMatch(/const filtreParams = \(\)/)
    // Excel de ayni filtreleri gonderir.
    expect(takip).toMatch(/excelAPI\.siparisTakip\(filtreParams\(\)\)/)
  })
})
