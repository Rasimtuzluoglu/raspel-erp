import { describe, it, expect } from 'vitest'
import fs from 'node:fs'
import path from 'node:path'
import routeNamespaces from '../locales/route-namespaces.json'
import trKok from '../locales/tr.json'
import enKok from '../locales/en.json'

const LOCALES = path.resolve(process.cwd(), 'src/locales')

const oku = (dil, ad) =>
  JSON.parse(fs.readFileSync(path.join(LOCALES, dil, `${ad}.json`), 'utf8'))

const birlestir = (dil, adlar) =>
  adlar.reduce((toplam, ad) => ({ ...toplam, ...oku(dil, ad) }), {})

describe('i18n paket bolumu', () => {
  it.each(['tr', 'en'])('%s paketleri birlestiginde kok sozlukle ayni', (dil) => {
    const kok = dil === 'tr' ? trKok : enKok
    const adlar = ['core', ...(routeNamespaces.all || [])]
    const birlestik = birlestir(dil, adlar)
    expect(birlestik).toEqual(kok)
  })

  it.each(['tr', 'en'])('%s: ajanda kaynak ve giris yonlendirme anahtarlari tanimli', (dil) => {
    const kok = dil === 'tr' ? trKok : enKok
    for (const anahtar of [
      'kaynak',
      'kaynakCrmRisk',
      'kaynakCrmDogumGunu',
      'kaynakCrmOzelGun',
      'kaynakCrm',
      'kaynakOtomatik'
    ]) {
      expect(typeof kok.ajanda?.[anahtar], `${dil}.ajanda.${anahtar}`).toBe('string')
      expect(kok.ajanda[anahtar].length).toBeGreaterThan(0)
    }
    expect(typeof kok.giris?.yonlendiriliyor, `${dil}.giris.yonlendiriliyor`).toBe('string')
    expect(kok.giris.yonlendiriliyor.length).toBeGreaterThan(0)
  })

  it.each(['tr', 'en'])('%s: cari bakiye yon anahtarlari tanimli', (dil) => {
    const kok = dil === 'tr' ? trKok : enKok
    for (const anahtar of ['bizeBorclu', 'bizBorcluyuz', 'bakiyeNotr', 'acilisTutarYardim']) {
      expect(typeof kok.cariHesaplar?.[anahtar], `${dil}.cariHesaplar.${anahtar}`).toBe('string')
      expect(kok.cariHesaplar[anahtar].length, `${dil}.cariHesaplar.${anahtar}`).toBeGreaterThan(0)
    }
  })

  it('route haritasindaki tum paketler mevcut ve core ile cakismiyor', () => {
    const core = new Set(routeNamespaces.core)
    for (const adlar of Object.values(routeNamespaces.routes)) {
      for (const ad of adlar) {
        expect(core.has(ad), `${ad} core icinde olmamali`).toBe(false)
        for (const dil of ['tr', 'en']) {
          expect(fs.existsSync(path.join(LOCALES, dil, `${ad}.json`)), `${dil}/${ad}.json`).toBe(true)
        }
      }
    }
  })
})
