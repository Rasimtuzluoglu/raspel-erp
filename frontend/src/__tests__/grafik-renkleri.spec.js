import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  GRAFIK,
  SERI,
  DURUM_RENK,
  GRAFIK_TOKENLARI,
  GRAFIK_SERI_TOKENLARI,
  DURUM_TOKENLARI,
  temaGrafikPaleti
} from '../utils/grafikRenkleri.js'

/**
 * Grafik/KPI renk paleti sözleşmesi: renkler tek modülde ve app.css
 * token'larıyla birebir aynı. Ekran dosyalarında stil dışı hex kalmaz.
 */

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')
const appCss = oku('assets/app.css')

const acikBlokBas = appCss.search(/\n\[data-theme='light'\]\s*\{/)
const acikBlok = appCss.slice(acikBlokBas, appCss.indexOf('\n}', acikBlokBas))
const tokenDegeri = (ad) => {
  const eslesme = acikBlok.match(new RegExp(`${ad}:\\s*(#[0-9a-fA-F]{6})`))
  return eslesme ? eslesme[1].toLowerCase() : null
}

const HEDEF_DOSYALAR = [
  'views/Tahsilat.vue',
  'views/Raporlar.vue',
  'views/CekSenet.vue',
  'views/Muhasebe.vue',
  'views/Ajanda.vue',
  'views/Anomaliler.vue',
  'views/KarlilikAnalizi.vue',
  'components/StokDetayDialog.vue'
]

const stilOncesi = (kaynak) => kaynak.split('<style')[0]

describe('Grafik paleti', () => {
  it('semantik renkler app.css token değerleriyle aynı', () => {
    expect(GRAFIK.yesil).toBe(tokenDegeri('--success'))
    expect(GRAFIK.kirmizi).toBe(tokenDegeri('--danger'))
    expect(GRAFIK.amber).toBe(tokenDegeri('--warning'))
    expect(GRAFIK.mavi).toBe(tokenDegeri('--info'))
    expect(GRAFIK.mor).toBe(tokenDegeri('--purple'))
  })

  it('çok serili grafik paleti 7 ayrı renk sunar', () => {
    expect(SERI).toHaveLength(7)
    expect(new Set(SERI).size).toBe(7)
  })

  it('durum eşlemesi tüm seviyeleri kapsar', () => {
    expect(Object.keys(DURUM_RENK).sort()).toEqual(['basarili', 'bilgi', 'hata', 'notr', 'uyari'])
  })

  it('tema grafik paleti CSS degiskenlerinden cozulur', () => {
    const okunan = {
      '--info': '#1111ff',
      '--success': '#11aa11',
      '--warning': '#ffaa00',
      '--danger': '#ff1111',
      '--purple': '#aa11ff',
      '--accent': '#00aaaa',
      '--text-muted': '#777777'
    }
    const tema = temaGrafikPaleti((token, yedek) => okunan[token] || yedek)
    expect(tema.renkler.mavi).toBe('#1111ff')
    expect(tema.renkler.yesil).toBe('#11aa11')
    expect(tema.renkler.teal).toBe('#00aaaa')
    expect(tema.seri).toEqual([
      '#1111ff', '#11aa11', '#ffaa00', '#aa11ff', '#ff1111', '#00aaaa', '#777777'
    ])
    expect(Object.keys(tema.durum).sort()).toEqual(['basarili', 'bilgi', 'hata', 'notr', 'uyari'])
    expect(tema.durum.basarili).toBe('#11aa11')
  })

  it('CSS degiskeni yoksa GRAFIK sabitlerine duser', () => {
    const tema = temaGrafikPaleti((token, yedek) => yedek)
    expect(tema.renkler.mavi).toBe(GRAFIK.mavi)
    expect(tema.seri[0]).toBe(SERI[0])
    expect(tema.durum.hata).toBe(DURUM_RENK.hata)
    expect(Object.keys(GRAFIK_TOKENLARI)).toContain('teal')
    expect(GRAFIK_SERI_TOKENLARI).toHaveLength(7)
    expect(DURUM_TOKENLARI.notr).toBe('--text-muted')
  })
})

describe('Grafik renkleri ekranlara dağılmaz', () => {
  for (const dosya of HEDEF_DOSYALAR) {
    it(`${dosya} stil dışında hex renk taşımaz`, () => {
      const kalan = stilOncesi(oku(dosya)).match(/#[0-9a-fA-F]{6}\b/g) || []
      expect(kalan, `${dosya}: ${kalan.join(', ')}`).toEqual([])
    })
  }

  it('hedef dosyalar palet modülünü kullanır', () => {
    const kullanan = HEDEF_DOSYALAR.filter((d) => {
      const kaynak = oku(d)
      return kaynak.includes('grafikRenkleri.js') || kaynak.includes('useChartTema.js')
    })
    expect(kullanan.length).toBeGreaterThanOrEqual(6)
  })

  it('Raporlar ve Muhasebe grafikleri useChartTema kullanir, sabit GRAFIK kalmaz', () => {
    for (const dosya of ['views/Raporlar.vue', 'views/Muhasebe.vue']) {
      const kod = stilOncesi(oku(dosya))
      expect(kod, dosya).toContain('useChartTema')
      expect(kod, dosya).not.toMatch(/\bGRAFIK\b/)
      expect(kod, dosya).not.toMatch(/rgba\(\s*\d+\s*,\s*\d+\s*,\s*\d+/)
    }
  })
})
