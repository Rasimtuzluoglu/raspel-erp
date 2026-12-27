import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

describe('Klavyeyle erişilebilir tıklanabilir yüzeyler', () => {
  it('Kasa kartı klavye ile seçilebilir (role=button, tabindex, Enter/Space)', () => {
    const kasa = oku('views', 'Kasa.vue')
    const kart = kasa.slice(kasa.indexOf('class="kasa-card"'), kasa.indexOf('class="kasa-card"') + 380)
    expect(kart).toContain('role="button"')
    expect(kart).toContain('tabindex="0"')
    expect(kart).toContain(':aria-pressed="seciliKasaId === kasa.id"')
    expect(kart).toContain('@keydown.enter.self.prevent="kasaSec(kasa)"')
    expect(kart).toContain('@keydown.space.self.prevent="kasaSec(kasa)"')
    expect(kasa).toContain('.kasa-card:focus-visible')
  })

  it('StokSayim mobil kartı klavye ile açılabilir', () => {
    const sayim = oku('views', 'StokSayim.vue')
    const kart = sayim.slice(sayim.indexOf('class="sayim-mobil-kart"'), sayim.indexOf('class="sayim-mobil-kart"') + 280)
    expect(kart).toContain('role="button"')
    expect(kart).toContain('tabindex="0"')
    expect(kart).toContain('@keydown.enter.self.prevent="detayAc(s)"')
    expect(kart).toContain('@keydown.space.self.prevent="detayAc(s)"')
    expect(sayim).toContain('.sayim-mobil-kart:focus-visible')
  })

  it('Faturalar ve Satis teslimat etiketi gerçek buton içinde tıklanır', () => {
    for (const ad of ['Faturalar.vue', 'Satis.vue']) {
      const kaynak = oku('views', ad)
      expect(kaynak).toContain('class="teslimat-tag-btn"')
      expect(kaynak).toMatch(/<button[\s\S]{0,160}class="teslimat-tag-btn"[\s\S]{0,220}@click="router\.push\(\{ name: 'Teslimatlar' \}\)"/)
      expect(kaynak).toContain('.teslimat-tag-btn:focus-visible')
      // Tag'in kendisinde çıplak @click kalmadı.
      expect(kaynak).not.toMatch(/<Tag[\s\S]{0,250}@click="router\.push\(\{ name: 'Teslimatlar' \}\)"/)
    }
  })
})
