import { describe, it, expect, vi, afterEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { gridKolonSayisi } from '../utils/gridKolon.js'

/**
 * Hizli Satis kart modu: `vitrin` (cok kolonlu izgara) / `yogun` (tek kolon
 * liste). Kalici tercih degerleri korunur; CSS ve klavye gezinmesi bu iki
 * gorunume gore ayrisir.
 */
const KOK = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(KOK, p), 'utf8')
const posCss = oku('assets/pos-hizli-satis.css')
const appCss = oku('assets/app.css')
const hizliSatis = oku('views/HizliSatis.vue')

afterEach(() => {
  vi.restoreAllMocks()
})

describe('Yogun kart modu — tek kolon liste CSS', () => {
  it('vitrin modu cok kolonlu izgara olarak kalir', () => {
    expect(posCss).toMatch(/\.product-grid\s*\{[^}]*grid-template-columns:\s*repeat\(auto-fill,\s*minmax\(210px,\s*1fr\)\)/)
  })

  it('yogun modda grid tek kolona duser ve app.css mobil !important kuralini gecer', () => {
    expect(posCss).toMatch(
      /\.pos-container\.pos-kart-yogun\s+\.product-grid\s*\{[^}]*grid-template-columns:\s*1fr\s*!important/
    )
    // Izgara modu icin mobil responsive davranis korunur.
    expect(appCss).toMatch(
      /@media \(max-width: 900px\)\s*\{\s*\.pos-container \.product-grid\s*\{[^}]*grid-template-columns:\s*repeat\(auto-fill,\s*minmax\(min\(190px,\s*100%\),\s*1fr\)\)\s*!important/
    )
  })

  it('liste satiri: gorsel gizli, kart yatay satir, yildiz icin sag bosluk ayrilir', () => {
    expect(posCss).toMatch(
      /\.pos-container\.pos-kart-yogun\s+:deep\(\.product-gorsel\)\s*\{[^}]*display:\s*none/
    )
    expect(posCss).toMatch(
      /\.pos-container\.pos-kart-yogun\s+:deep\(\.product-card\)\s*\{[^}]*padding:[^;]*44px/
    )
    expect(posCss).toMatch(
      /\.pos-container\.pos-kart-yogun\s+:deep\(\.product-icerik\)\s*\{[^}]*flex-direction:\s*row/
    )
    expect(posCss).toMatch(
      /\.pos-container\.pos-kart-yogun\s+:deep\(\.favori-yildiz\)\s*\{[^}]*top:\s*50%/
    )
  })

  it('sepette rozeti listede akis icine alinir (yildizin solunda kalir)', () => {
    expect(posCss).toMatch(
      /\.pos-container\.pos-kart-yogun\s+:deep\(\.sepette-rozet\)\s*\{[^}]*position:\s*static/
    )
  })
})

describe('urunIzgaraHareket — liste/izgara kolon mantigi', () => {
  it('yogun modda tek kolon, vitrin modda gercek grid kolon sayisi kullanilir', () => {
    const blok = hizliSatis.slice(hizliSatis.indexOf('const urunIzgaraHareket'))
    expect(blok).toContain("kartModu.value === 'yogun' ? 1 : gridKolonSayisi(gridEl)")
    expect(hizliSatis).not.toContain('Math.floor(((gridEl?.clientWidth || 178) + 12) / 190)')
    expect(hizliSatis).toContain("import { gridKolonSayisi } from '../utils/gridKolon.js'")
  })

  it('gridKolonSayisi computed grid-template-columns track saysini verir', () => {
    vi.spyOn(window, 'getComputedStyle').mockReturnValue({
      gridTemplateColumns: '200px 200px 200px'
    })
    expect(gridKolonSayisi({})).toBe(3)

    vi.spyOn(window, 'getComputedStyle').mockReturnValue({
      gridTemplateColumns: 'minmax(0px, 1fr) minmax(0px, 1fr)'
    })
    expect(gridKolonSayisi({})).toBe(2)

    vi.spyOn(window, 'getComputedStyle').mockReturnValue({ gridTemplateColumns: 'none' })
    expect(gridKolonSayisi({})).toBe(1)

    vi.spyOn(window, 'getComputedStyle').mockReturnValue({ gridTemplateColumns: '' })
    expect(gridKolonSayisi({})).toBe(1)
  })

  it('grid elemani yoksa guvenli sekilde 1 kolon doner', () => {
    expect(gridKolonSayisi(null)).toBe(1)
  })
})
