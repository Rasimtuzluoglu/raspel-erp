import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const dosyalar = ['Siparisler.vue', 'Satinalma.vue', 'Kasa.vue', 'Stoklar.vue']
const oku = (ad) => readFileSync(join(SRC, 'views', ad), 'utf8')

describe('Form etiketleri — görünür label → input bağlantısı', () => {
  it.each(dosyalar)('%s içindeki tüm label\'lar for taşır ve hedef id/input-id şablonu vardır', (ad) => {
    const kaynak = oku(ad)
    const sablon = kaynak.slice(0, kaynak.indexOf('<script'))
    const etiketler = [...sablon.matchAll(/<label\b([^>]*)>/g)]
    expect(etiketler.length).toBeGreaterThan(0)

    const hedefler = new Set()
    for (const m of sablon.matchAll(/\b(?:id|input-id)="([^"]+)"/g)) hedefler.add(m[1])
    // Dinamik fiyat satırı: :id="'stok-fiyat-ad-' + fiyatIdx"
    if (ad === 'Stoklar.vue' && sablon.includes(":id=\"'stok-fiyat-ad-' + fiyatIdx\"")) {
      hedefler.add('stok-fiyat-ad-0')
    }

    for (const [, attrs] of etiketler) {
      const forEslesme = attrs.match(/\bfor="([^"]+)"/)
      expect(forEslesme, `<label${attrs}> for eksik`).toBeTruthy()
      const hedef = forEslesme[1]
      expect(hedefler.has(hedef), `${ad}: for="${hedef}" hedefi bulunamadı`).toBe(true)
    }
  })

  it('filtre/arama kutuları aria-label taşır (Stoklar + Kasa)', () => {
    const stoklar = oku('Stoklar.vue')
    for (const anahtar of ['filtreArama', 'filtreKategori', 'filtreMarka', 'filtreStokGrubu', 'filtreDepo', 'minFiyat', 'maxFiyat']) {
      expect(stoklar).toContain(`:aria-label="t('stoklar.${anahtar}')"`)
    }
    const kasa = oku('Kasa.vue')
    expect(kasa).toContain(':aria-label="t(\'kasa.tur\')"')
    expect(kasa).toContain(':aria-label="t(\'kasa.tarihAraligi\')"')
  })

  it('mevcut aria-label değerleri korunur (hazırlanma/teslim tarihleri)', () => {
    expect(oku('Siparisler.vue')).toContain(':aria-label="t(\'siparisler.hazirlanmaSonTarihi\')"')
    expect(oku('Satinalma.vue')).toContain(':aria-label="t(\'satinalma.beklenenTeslimTarihi\')"')
  })
})
