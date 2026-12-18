import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { teraziSepetParametreleri, teraziTipiBelirle } from '../../utils/posTerazi.js'

/**
 * Terazi barkodu akisi:
 *  - cozum -> sepete enjekte edilecek parametreler (`utils/posTerazi.js`)
 *  - `HizliSatis.vue` `barkodTarandi`: yerel katalog eslesmesi yoksa once
 *    `stokAPI.barkodCozumle`, hata/404'te mevcut arama akisina duser.
 */

const t = (k) => k
const stok = (ek = {}) => ({
  id: 10,
  ad: 'Elma',
  satisFiyati: 40,
  miktar: 50,
  birim: 'Kg',
  teraziTipi: 'AGIRLIK',
  pluKodu: '12345',
  ...ek
})

describe('posTerazi - cozumden sepet parametreleri', () => {
  it('AGIRLIK: miktar kg, birim fiyat urun fiyati, adet 1', () => {
    const p = teraziSepetParametreleri(
      { barkod: '2123450234002', terazi: true, stok: stok(), miktar: 0.234, birimFiyat: 40, pluKodu: '12345' },
      5,
      t
    )
    expect(p.adet).toBe(1)
    expect(p.secenekler).toMatchObject({
      terazi: true,
      tip: 'AGIRLIK',
      plu: '12345',
      birimFiyat: 40,
      birim: 'kg',
      sabitMiktar: 0.234,
      fiyatTipi: 'hizliSatis.fiyatTerazi'
    })
  })

  it('FIYAT: adet korunur, gomulu fiyat birim fiyat olur, sabit miktar yok', () => {
    const p = teraziSepetParametreleri(
      {
        terazi: true,
        stok: stok({ teraziTipi: 'FIYAT', satisFiyati: 10 }),
        miktar: 1,
        birimFiyat: 12.5,
        pluKodu: '555'
      },
      3,
      t
    )
    expect(p.adet).toBe(3)
    expect(p.secenekler.tip).toBe('FIYAT')
    expect(p.secenekler.birimFiyat).toBe(12.5)
    expect(p.secenekler.birim).toBe('adet')
    expect(p.secenekler.sabitMiktar).toBeUndefined()
  })

  it('birimFiyat yoksa urunun satis fiyatina duser; teraziTipi yoksa gomulu miktardan cikarilir', () => {
    const p = teraziSepetParametreleri(
      { terazi: true, stok: stok({ teraziTipi: null }), miktar: 0.5, birimFiyat: null, pluKodu: null },
      1,
      t
    )
    expect(teraziTipiBelirle({ stok: stok({ teraziTipi: null }), miktar: 0.5 })).toBe('AGIRLIK')
    expect(p.secenekler.tip).toBe('AGIRLIK')
    expect(p.secenekler.birimFiyat).toBe(40)
    expect(p.secenekler.plu).toBe('12345')
  })

  it('stok yoksa null doner', () => {
    expect(teraziSepetParametreleri({ terazi: true }, 1, t)).toBeNull()
  })
})

describe('HizliSatis - barkod cozumleme akisi (kaynak sozlesmesi)', () => {
  const kaynak = readFileSync(join(process.cwd(), 'src/views/HizliSatis.vue'), 'utf8')

  it('barkodTarandi yerel eslesme yoksa once barkodCozumle cagirir', () => {
    const bas = kaynak.indexOf('const barkodTarandi = async')
    expect(bas).toBeGreaterThan(-1)
    const govde = kaynak.slice(bas, bas + 4500)
    const cozumIdx = govde.indexOf('stokAPI.barkodCozumle(')
    const araIdx = govde.indexOf('stokAPI.ara(')
    expect(cozumIdx).toBeGreaterThan(-1)
    expect(araIdx).toBeGreaterThan(-1)
    expect(cozumIdx).toBeLessThan(araIdx)
    expect(govde).toMatch(/if\s*\(cozum\.terazi\)\s*await teraziSepeteEkle\(cozum, adet\)/)
  })

  it('teraziSepeteEkle yardimcisi saf parametre ureticisi ile calisir', () => {
    expect(kaynak).toContain('teraziSepetParametreleri')
    expect(kaynak).toMatch(/sepeteEkle\(parametre\.urun, parametre\.adet, parametre\.secenekler\)/)
  })
})
