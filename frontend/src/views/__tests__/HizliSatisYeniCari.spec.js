import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * HizliSatis — hizli "Yeni Cari Hesap Ekle" diyalogu (kaynak sozlesmesi).
 * View'i mount etmek agir oldugu icin baglanti ve payload alan adlari
 * kaynak uzerinden sabitlenir.
 */

const KOK = join(process.cwd(), 'src')
const posKod = readFileSync(join(KOK, 'views/HizliSatis.vue'), 'utf8')

const yorumsuz = (s) =>
  s
    .replace(/<!--[\s\S]*?-->/g, '')
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .split(/\r?\n/)
    .map((satir) => satir.replace(/(^|\s)\/\/.*$/, ''))
    .join('\n')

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

const posScript = yorumsuz(posKod)
const posTemplate = yorumsuz(posKod.slice(0, posKod.indexOf('<script setup>')))
const bosMusteriBlok = blokBul(posScript, 'const bosYeniMusteri =')
const musteriKaydetBlok = blokBul(posScript, 'const musteriKaydet =')

describe('HizliSatis — yeni cari hesap modali', () => {
  it('vergi alanini backend adiyla (vergiNumarasi) baglar, vergiNo kullanmaz', () => {
    expect(posTemplate).toContain('v-model="yeniMusteri.vergiNumarasi"')
    expect(posTemplate).toContain('data-test="ym-vergi"')
    expect(posTemplate).not.toContain('vergiNo')
    expect(posScript).not.toContain('vergiNo')
  })

  it('yeni alanlari template icinde bulundurur', () => {
    for (const alan of [
      'vergiDairesi',
      'yetkiliKisi',
      'yetkiliTelefon',
      'il',
      'ilce',
      'iban',
      'paraBirimi',
      'krediLimiti',
      'odemeVadesi',
      'etiketler',
      'notlar',
      'mersisNo',
      'ticaretSicilNo',
      'webSitesi',
      'kepAdresi',
      'eFaturaMukellefi',
      'eArsivMukellefi'
    ]) {
      expect(posTemplate).toContain(`yeniMusteri.${alan}`)
    }
    expect(posTemplate).toContain('size="lg"')
    expect(posTemplate).toContain('data-test="ym-mersis"')
    expect(posTemplate).toContain('data-test="ym-efatura"')
    expect(posTemplate).toContain('v-model="yeniMusteri.eFaturaMukellefi"')
    expect(posTemplate).toContain('v-model="yeniMusteri.eArsivMukellefi"')
  })

  it('detay toggle davranisini ve mevcut test kancalarini korur', () => {
    expect(posTemplate).toContain('data-test="ym-ad"')
    expect(posTemplate).toContain('data-test="ym-telefon"')
    expect(posTemplate).toContain('data-test="ym-detay-toggle"')
    expect(posTemplate).toContain("t('hizliSatis.detayliBilgiler')")
    expect(posTemplate).toContain('v-show="yeniMusteriDetayAcik"')
  })

  it('bosYeniMusteri tum alanlari dogru varsayilanlarla tanimlar', () => {
    expect(bosMusteriBlok).not.toBe('')
    for (const alan of [
      'ad',
      'telefon',
      'email',
      'adres',
      'vergiNumarasi',
      'vergiDairesi',
      'tur',
      'yetkiliKisi',
      'yetkiliTelefon',
      'il',
      'ilce',
      'iban',
      'paraBirimi',
      'krediLimiti',
      'odemeVadesi',
      'etiketler',
      'notlar',
      'mersisNo',
      'ticaretSicilNo',
      'webSitesi',
      'kepAdresi',
      'eFaturaMukellefi',
      'eArsivMukellefi'
    ]) {
      expect(bosMusteriBlok).toContain(`${alan}:`)
    }
    expect(bosMusteriBlok).toContain("tur: 'Musteri'")
    expect(bosMusteriBlok).toContain("paraBirimi: 'TRY'")
    expect(bosMusteriBlok).toContain('krediLimiti: null')
    expect(bosMusteriBlok).toContain('odemeVadesi: 0')
    expect(bosMusteriBlok).toContain('eFaturaMukellefi: false')
    expect(bosMusteriBlok).toContain('eArsivMukellefi: false')
    const stateBaslangic = 'const yeniMusteri = ref(bosYeniMusteri())'
    expect(posScript).toContain(stateBaslangic)
  })

  it('musteriKaydet ortak dogrulamayi calistirir ve tum formu APIye gonderir', () => {
    expect(musteriKaydetBlok).toContain('cariFormDogrula({')
    expect(musteriKaydetBlok).toContain('ibanGecerli: ibanGecerliMi(yeniMusteri.value.iban)')
    expect(musteriKaydetBlok).toContain('cariHesapAPI.create(yeniMusteri.value)')
    expect(musteriKaydetBlok).toContain('yeniMusteri.value = bosYeniMusteri()')
    expect(musteriKaydetBlok).toContain('musteriTazele(r.data?.id)')
    expect(musteriKaydetBlok).toContain('vergiNumarasi:')
  })

  it('ortak dogrulama ve IBAN yardimcisi import edilir', () => {
    expect(posScript).toContain("import { cariFormDogrula, ibanGecerliMi } from '../composables/cariFormDogrulama.js'")
  })
})
