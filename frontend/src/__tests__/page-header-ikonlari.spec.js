import { describe, it, expect } from 'vitest'
import { readdirSync, readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * PageHeader ikon kapsami sozlesmesi.
 * - Sayfa basliklarinda gorsel capa olarak ikon kullanilir (Ajanda ornegi).
 * - views/ altinda `<PageHeader>` kullanan her sayfa `icon` (veya `:icon`) prop'u vermelidir.
 * - Kontrol yalnizca acilis etiketine bakar; `template #actions` icindeki Button
 *   icon'lari acilis etiketi kapsaminda degildir.
 */
const VIEWS = join(process.cwd(), 'src', 'views')

const pageHeaderSayfalari = () =>
  readdirSync(VIEWS)
    .filter((ad) => ad.endsWith('.vue'))
    .map((ad) => ({ ad, kaynak: readFileSync(join(VIEWS, ad), 'utf8') }))
    .filter(({ kaynak }) => kaynak.includes('<PageHeader'))

/**
 * `<PageHeader` acilis etiketlerini dondurur. Etiket `>` karakteri ile biter;
 * attribute degerleri icindeki `>` karakteri (or. `:title="a > b"`) kapanis
 * sayilmaz, bu yuzden tirnak durumu takip edilir.
 */
const pageHeaderAcilisEtiketleri = (kaynak) => {
  const etiketler = []
  const arama = /<PageHeader\b/g
  let eslesme
  while ((eslesme = arama.exec(kaynak))) {
    const bas = eslesme.index
    let tirnak = null
    let son = -1
    for (let i = bas; i < kaynak.length; i++) {
      const karakter = kaynak[i]
      if (tirnak) {
        if (karakter === tirnak) tirnak = null
        continue
      }
      if (karakter === '"' || karakter === "'") {
        tirnak = karakter
        continue
      }
      if (karakter === '>') {
        son = i
        break
      }
    }
    if (son === -1) break
    etiketler.push(kaynak.slice(bas, son + 1))
    arama.lastIndex = son + 1
  }
  return etiketler
}

const ikonVarMi = (etiket) => /\s(?::icon|v-bind:icon|icon)\s*=/.test(etiket)

describe('PageHeader ikon kapsami', () => {
  it('PageHeader kullanan sayfa bulunur (bos kapsam testi yanlis gecmesin)', () => {
    expect(pageHeaderSayfalari().length).toBeGreaterThan(50)
  })

  it('PageHeader kullanan tum sayfalarda icon prop vardir', () => {
    const eksikler = []
    for (const { ad, kaynak } of pageHeaderSayfalari()) {
      const etiketler = pageHeaderAcilisEtiketleri(kaynak)
      if (!etiketler.length) {
        eksikler.push(`${ad}: acilis etiketi okunamadi`)
        continue
      }
      if (etiketler.some((etiket) => !ikonVarMi(etiket))) {
        eksikler.push(ad)
      }
    }
    expect(eksikler).toEqual([])
  })

  it('ikon degeri pi pi-* sinifidir ve actions icindeki Button iconu ile karismaz', () => {
    for (const { ad, kaynak } of pageHeaderSayfalari()) {
      for (const etiket of pageHeaderAcilisEtiketleri(kaynak)) {
        const deger = etiket.match(/\sicon="([^"]*)"/)
        if (deger) {
          expect(deger[1], `${ad} PageHeader icon degeri`).toMatch(/^pi pi-[a-z0-9-]+$/)
        }
      }
    }
  })

  it('Notlar sayfasi kalem ikonu kullanir', () => {
    const kaynak = readFileSync(join(VIEWS, 'Notlar.vue'), 'utf8')
    const [etiket] = pageHeaderAcilisEtiketleri(kaynak)
    expect(etiket).toContain('icon="pi pi-pen-to-square"')
  })

  it('Raporlar sayfasi cubuk grafik ikonu kullanir', () => {
    const kaynak = readFileSync(join(VIEWS, 'Raporlar.vue'), 'utf8')
    const [etiket] = pageHeaderAcilisEtiketleri(kaynak)
    expect(etiket).toContain('icon="pi pi-chart-bar"')
  })

  it('Ajanda ornek sayfa olarak takvim ikonunu korur', () => {
    const kaynak = readFileSync(join(VIEWS, 'Ajanda.vue'), 'utf8')
    const [etiket] = pageHeaderAcilisEtiketleri(kaynak)
    expect(etiket).toContain('icon="pi pi-calendar"')
  })
})
