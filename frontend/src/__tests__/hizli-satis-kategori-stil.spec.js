import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Hizli Satis C1 (viewport'a bagli kasa, >1280px) duzeni: `.product-section`
 * dikey flex kolondur. Ust bloklar `flex: 0 1 auto` ile kuculurse
 * `.kategori-cipler` 17px'e kirpiliyor ve kategori cipleri gorunmuyordu.
 * Bu test sabit bloklarin kuculmedigini, kaydirmanin yalnizca `.product-grid`
 * icinde kaldigini garanti eder.
 */
const css = readFileSync(join(process.cwd(), 'src', 'assets', 'pos-hizli-satis.css'), 'utf8')
const C1 = css.slice(css.indexOf("C1: VIEWPORT'A BAGLI KASA"))

describe('Hizli Satis C1 viewport kilidi', () => {
  it('urun basligi, kategori satiri, daha-fazla ve favori bolumu kuculmez', () => {
    expect(C1).toContain('.product-header')
    expect(C1).toContain('.kategori-cipler')
    expect(C1).toContain('.daha-fazla')
    expect(C1).toContain('.pos-left :deep(.favori-section)')
    expect(C1).toMatch(
      /\.product-header,\s*\.kategori-cipler,\s*\.daha-fazla,\s*\.pos-left :deep\(\.favori-section\)\s*\{[^}]*flex:\s*0 0 auto/
    )
  })

  it('kategori satiri yatay kaydirmada yuksekligini korur', () => {
    expect(C1).toMatch(/\.kategori-cipler\s*\{[^}]*min-height:\s*fit-content/)
  })

  it('kalan alani urun izgarasi kullanir ve kendi icinde kaydirilir', () => {
    expect(C1).toMatch(/\.product-grid\s*\{[^}]*flex:\s*1 1 auto/)
    expect(C1).toMatch(/\.product-grid\s*\{[^}]*min-height:\s*0/)
    expect(C1).toMatch(/\.product-grid\s*\{[^}]*overflow-y:\s*auto/)
  })
})
