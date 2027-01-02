import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * POS sepet parklari — view baglantisi ve veri kaybi kurallari.
 *
 * Davranissal kurallar `usePosSepetParklari.spec.js` icinde (dolu aktif sepetle
 * degistirme, limit dolu olsa bile slot acma, depo kaliciligi) dogrulanir.
 * Bu dosya `HizliSatis.vue`'nun bu akisi dogru bagladigini ve eski "uyarisiz
 * ezme" davranisina geri donulmedigini kaynak sozlesmesiyle sabitler.
 */

const KOK = join(process.cwd(), 'src')
const posKod = readFileSync(join(KOK, 'views/HizliSatis.vue'), 'utf8')
const parkKod = readFileSync(join(KOK, 'composables/usePosSepetParklari.js'), 'utf8')

const yorumsuz = (s) =>
  s
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .split(/\r?\n/)
    .map((satir) => satir.replace(/(^|\s)\/\/.*$/, ''))
    .join('\n')

const scriptKodu = (s) => {
  const bas = s.indexOf('<script setup>')
  const son = s.lastIndexOf('</script>')
  return bas === -1 || son <= bas ? '' : yorumsuz(s.slice(bas, son))
}

const blokBul = (kod, anchor) => {
  const bas = kod.indexOf(anchor)
  if (bas === -1) return ''
  const suAc = kod.indexOf('{', bas)
  if (suAc === -1) return ''
  let derinlik = 0
  for (let i = suAc; i < kod.length; i++) {
    if (kod[i] === '{') derinlik++
    else if (kod[i] === '}') {
      derinlik--
      if (derinlik === 0) return kod.slice(bas, i + 1)
    }
  }
  return kod.slice(bas)
}

const script = scriptKodu(posKod)

describe('POS sepet parklari — dolu aktif sepet ezilmez', () => {
  it('HizliSatis parkDegistir metodunu kullanir', () => {
    expect(script).toContain('parkDegistir: sepetParkDegistir')
    expect(script).not.toContain('sepetParkDevamAl')
  })

  it('sepetParkDevam once mevcut sepeti park eder, sonra hedefi yukler', () => {
    const blok = blokBul(script, 'const sepetParkDevam =')
    expect(blok).toContain('sepetParkDegistir({')
    expect(blok).toContain('baslik: aktifDolu ? sepetParkBasligi() :')
    expect(blok).toContain('sepet: sepet.value')
    expect(blok).toContain('musteri: aktifDolu ? seciliMusteri.value : null')
    expect(blok).toContain('sepet.value = uidTamamla(kayit.sepet')
    expect(blok).toContain('seciliMusteri.value = yeniMusteri')
    expect(blok).toContain("musteriModu.value = yeniMusteri ? 'musteri' : 'perakende'")
    expect(blok).toContain("sonuc.durum === 'degistirildi'")
    expect(blok).toContain("t('hizliSatis.parkDegistirildi')")
    expect(blok).toContain("t('hizliSatis.parkGeriAlindi')")
    expect(blok).toContain("sonuc.durum === 'hata'")
  })

  it('park esigi ve baslik bilgisi korunur', () => {
    const baslikBlok = blokBul(script, 'const sepetParkBasligi =')
    expect(baslikBlok).toContain('seciliMusteri.value?.ad')
    expect(baslikBlok).toContain("t('hizliSatis.perakende')")
    const parkBlok = blokBul(script, 'const sepetiParkEt =')
    expect(parkBlok).toContain('baslik: sepetParkBasligi()')
    expect(parkBlok).toContain('musteri: seciliMusteri.value')
    expect(parkBlok).toContain('sepetiParkEtKaydet(')
  })

  it('parkDegistir once devamEt ile slot acar, parkEt basarisizsa hedefi geri koyar', () => {
    const komp = yorumsuz(parkKod)
    expect(komp).toContain('const hedef = devamEt(id)')
    expect(komp).toContain('const parkEdilen = parkEt({ baslik, sepet, musteri })')
    expect(komp).toContain('geriKoy(hedef)')
    expect(komp).toContain("durum: 'hata'")
    expect(komp).toContain('const geriKoy =')
  })

  it('yeni toast anahtari moduler tr/en sozluklerinde tanimli', () => {
    for (const dil of ['tr', 'en']) {
      const sozluk = JSON.parse(
        readFileSync(join(KOK, 'locales', dil, 'hizliSatis.json'), 'utf8')
      )
      expect(typeof sozluk.hizliSatis.parkDegistirildi, `${dil} parkDegistirildi`).toBe(
        'string'
      )
      expect(sozluk.hizliSatis.parkDegistirildi.length).toBeGreaterThan(0)
    }
  })
})

describe('POS sepet yukleme — satir uid leri tamamlanir', () => {
  it('kayitli sepet yuklenirken uidTamamla cagrilir', () => {
    const blok = blokBul(script, 'const sepetYukle =')
    expect(blok).toContain('sepet.value = uidTamamla(kayit)')
  })

  it('PosSepetPaneli satir anahtari uid kullanir (fiyat tipi degisimi DOM u kurmaz)', () => {
    const panel = readFileSync(join(KOK, 'components/PosSepetPaneli.vue'), 'utf8')
    expect(panel).toContain(':key="item.uid ||')
    expect(panel).not.toContain(':key="`${item.id}-${item.fiyatTipi}`"')
  })
})
