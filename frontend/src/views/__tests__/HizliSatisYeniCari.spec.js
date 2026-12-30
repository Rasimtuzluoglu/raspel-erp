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
const ticariBas = posTemplate.indexOf('id="ym-ticari-bolum"')
const ticariBlok = ticariBas === -1
  ? ''
  : posTemplate.slice(ticariBas, posTemplate.indexOf('<template #footer>', ticariBas))

const TEST_KANCALARI = [
  'ym-ad',
  'ym-telefon',
  'ym-tur',
  'ym-vergi',
  'ym-vergi-dairesi',
  'ym-detay-toggle',
  'ym-email',
  'ym-yetkili',
  'ym-yetkili-telefon',
  'ym-il',
  'ym-ilce',
  'ym-iban',
  'ym-para-birimi',
  'ym-kredi-limiti',
  'ym-odeme-vadesi',
  'ym-etiketler',
  'ym-mersis',
  'ym-ticaret-sicil',
  'ym-web-sitesi',
  'ym-kep',
  'ym-efatura',
  'ym-earsiv',
  'ym-adres',
  'ym-notlar'
]

describe('HizliSatis — yeni cari hesap modali', () => {
  it('vergi alanini backend adiyla (vergiNumarasi) baglar, vergiNo kullanmaz', () => {
    expect(posTemplate).toContain('v-model="yeniMusteri.vergiNumarasi"')
    expect(posTemplate).toContain('data-test="ym-vergi"')
    expect(posTemplate).not.toContain('vergiNo')
    expect(posScript).not.toContain('vergiNo')
  })

  it('tum form alanlarini ve test kancalarini korur', () => {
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
    for (const kanca of TEST_KANCALARI) {
      expect(posTemplate, kanca).toContain(kanca)
    }
    expect(posTemplate).toContain('size="xl"')
    expect(posTemplate).toContain('data-test="ym-mersis"')
    expect(posTemplate).toContain('data-test="ym-efatura"')
    expect(posTemplate).toContain('v-model="yeniMusteri.eFaturaMukellefi"')
    expect(posTemplate).toContain('v-model="yeniMusteri.eArsivMukellefi"')
  })

  it('il/ilce paylasilan IlIlceSecici ile ilk bolumde, detayin disinda durur', () => {
    expect(posTemplate).toContain('<IlIlceSecici')
    expect(posTemplate).toContain('v-model:il="yeniMusteri.il"')
    expect(posTemplate).toContain('v-model:ilce="yeniMusteri.ilce"')
    expect(posTemplate).toContain('il-data-test="ym-il"')
    expect(posTemplate).toContain('ilce-data-test="ym-ilce"')
    expect(posTemplate).toContain("t('hizliSatis.ilSeciniz')")
    expect(posTemplate).toContain("t('hizliSatis.ilceSeciniz')")
    expect(posTemplate).toContain("t('hizliSatis.ilceOnceIl')")
    // Il/Ilce bolumu ticari detaydan ONCE gelir ve detay icinde tekrar etmez.
    const ilIdx = posTemplate.indexOf('<IlIlceSecici')
    expect(ilIdx).toBeGreaterThan(-1)
    expect(ticariBas).toBeGreaterThan(ilIdx)
    expect(ticariBlok).not.toBe('')
    expect(ticariBlok).not.toContain('ym-il"')
    expect(ticariBlok).not.toContain('ym-ilce"')
    expect(ticariBlok).not.toContain('IlIlceSecici')
  })

  it('uc kartli bolum yapisi (temel, adres/iletisim, ticari) ve baslik slotu vardir', () => {
    expect(posTemplate).toContain('<template #header>')
    expect(posTemplate).toContain('ym-modal-baslik')
    expect(posTemplate).toContain('ym-modal-alt-baslik')
    expect(posTemplate).toContain("t('hizliSatis.yeniCariAltBaslik')")
    expect(posTemplate).toContain("t('hizliSatis.temelBilgiler')")
    expect(posTemplate).toContain("t('hizliSatis.adresIletisim')")
    expect(posTemplate).toContain("t('hizliSatis.ticariFinansal')")
    expect(posTemplate).toContain("t('hizliSatis.ticariFinansalAlt')")
  })

  it('ticari bolum katlanir: aria-expanded, aria-controls, v-show ve donen ok', () => {
    expect(posTemplate).toContain('data-test="ym-detay-toggle"')
    expect(posTemplate).toContain(':aria-expanded="yeniMusteriDetayAcik"')
    expect(posTemplate).toContain('aria-controls="ym-ticari-bolum"')
    expect(posTemplate).toContain('v-show="yeniMusteriDetayAcik"')
    expect(posTemplate).toContain('id="ym-ticari-bolum"')
    expect(posTemplate).toContain('ym-ticari-ok')
    expect(posTemplate).toContain("'ym-ticari-ok--acik': yeniMusteriDetayAcik")
  })

  it('il ve ilce butonlari label/id baglarini dogru kurar', () => {
    expect(posTemplate).toContain('label-id="ym-tur"')
    expect(posTemplate).toContain('aria-labelledby="ym-tur-etiket"')
    expect(posTemplate).toContain('label-id="ym-para-birimi"')
    expect(posTemplate).toContain('aria-labelledby="ym-para-birimi-etiket"')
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

  it('IlIlceSecici bileseni import edilir', () => {
    expect(posScript).toContain("import IlIlceSecici from '../components/cari/IlIlceSecici.vue'")
  })
})
