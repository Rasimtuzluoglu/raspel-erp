import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const kaynak = readFileSync(join(process.cwd(), 'src', 'views', 'FaturaDetay.vue'), 'utf8')

describe('FaturaDetay — mobil tablo kirpilmasini onleme', () => {
  it('fatura tablosu yatay kaydirilabilir sarmalayici icinde durur', () => {
    expect(kaynak).toContain('class="fatura-tablo-sarmal"')
    expect(kaynak).toMatch(
      /\.fatura-tablo-sarmal\s*\{[\s\S]*?overflow-x:\s*auto/
    )
    expect(kaynak).toMatch(
      /\.fatura-tablo-sarmal\s*\{[\s\S]*?-webkit-overflow-scrolling:\s*touch/
    )
  })

  it('fatura basligi mobilde guvenli sarar', () => {
    expect(kaynak).toMatch(/\.fatura-baslik\s*\{[\s\S]*?flex-wrap:\s*wrap/)
    expect(kaynak).toMatch(/\.fatura-baslik\s*\{[\s\S]*?gap:\s*16px/)
    expect(kaynak).toMatch(/@media \(max-width: 600px\)[\s\S]*?\.fatura-baslik\s*\{[\s\S]*?flex-direction:\s*column/)
  })

  it('yazdirmada sarmalayici kaydirma davranisi kapanir', () => {
    const printBlogu = kaynak.slice(kaynak.indexOf('@media print'))
    expect(printBlogu).toMatch(/\.fatura-tablo-sarmal\s*\{[\s\S]*?overflow:\s*visible/)
    expect(printBlogu).toMatch(/\.fatura-kagit \.fatura-tablo thead[\s\S]*?display:\s*table-header-group/)
  })
})
