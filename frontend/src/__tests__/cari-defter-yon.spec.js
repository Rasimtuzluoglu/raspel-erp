import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import tr from '../locales/tr.json'
import en from '../locales/en.json'
import {
  CARI_TUR_ANAHTARLARI,
  cariAlacakYonlu,
  cariBorcYonlu,
  cariRozetSinifi,
  cariTurKodu,
  cariTutarIsareti,
  cariTutarSinifi,
  otomatikHareket
} from '../utils/cariDefter.js'

/**
 * Cari defter tür/yön sözleşmesi.
 *
 * Backend ekstre satırlarını kaynak belgeye göre ayrıştırıyor
 * (SATIS_FATURA, ALIS_FATURA, SATIS_IADE, ALIS_IADE) ve elle alacak kaydı
 * ALACAK olarak geliyor. Yön kuralı `Hareket.bakiyeArtirir()` ile aynı olmalı:
 * TAHSILAT/ALACAK/ALIS_FATURA/SATIS_IADE alacak, ODEME/BORC/SATIS_FATURA/
 * ALIS_IADE borç.
 */

const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')

const ALACAK_YONLU = ['TAHSILAT', 'ALACAK', 'ALIS_FATURA', 'SATIS_IADE']
const BORC_YONLU = ['ODEME', 'BORC', 'SATIS_FATURA', 'ALIS_IADE']
const TUM_TURLER = [...ALACAK_YONLU, ...BORC_YONLU]

describe('cariDefter - yön eşlemesi', () => {
  it('alacak yönlü türler doğru işaretlenir', () => {
    for (const tur of ALACAK_YONLU) {
      expect(cariAlacakYonlu(tur), tur).toBe(true)
      expect(cariBorcYonlu(tur), tur).toBe(false)
      expect(cariTutarIsareti(tur), tur).toBe('+')
      expect(cariTutarSinifi(tur), tur).toBe('positive')
      expect(cariRozetSinifi(tur), tur).toBe('tahsilat')
    }
  })

  it('borç yönlü türler doğru işaretlenir', () => {
    for (const tur of BORC_YONLU) {
      expect(cariBorcYonlu(tur), tur).toBe(true)
      expect(cariAlacakYonlu(tur), tur).toBe(false)
      expect(cariTutarIsareti(tur), tur).toBe('-')
      expect(cariTutarSinifi(tur), tur).toBe('negative')
      expect(cariRozetSinifi(tur), tur).toBe('odeme')
    }
  })

  it('sentetik ve bilinmeyen türlerde işaret uydurulmaz', () => {
    for (const tur of ['DEVIR', 'KAPANIS', '', null, undefined, 'BILINMEYEN']) {
      expect(cariTutarIsareti(tur)).toBe('')
      expect(cariTutarSinifi(tur)).toBe('')
    }
  })

  it('tür kodu büyük harfe normalize edilir, dropdown nesnesi çözülür', () => {
    expect(cariTurKodu('tahsilat')).toBe('TAHSILAT')
    expect(cariTurKodu({ value: 'alis_iade' })).toBe('ALIS_IADE')
    expect(cariTurKodu({ label: 'x' })).toBe('')
    expect(cariTurKodu(null)).toBe('')
  })
})

describe('cariDefter - otomatik satır tespiti', () => {
  it('kaynakTip dolu satır otomatiktir', () => {
    expect(otomatikHareket({ kaynakTip: 'FATURA', kaynakId: 12 })).toBe(true)
    expect(otomatikHareket({ kaynakTip: 'IADE' })).toBe(true)
  })

  it('elle girilen satır otomatik değildir', () => {
    expect(otomatikHareket({ kaynakTip: null })).toBe(false)
    expect(otomatikHareket({ kaynakTip: '' })).toBe(false)
    expect(otomatikHareket({ kaynakTip: '   ' })).toBe(false)
    expect(otomatikHareket(null)).toBe(false)
  })
})

describe('cariDefter - i18n anahtarları', () => {
  it('her tür için tr/en karşılığı simetrik tanımlı', () => {
    const umulan = {
      TAHSILAT: 'tahsilat',
      ODEME: 'odeme',
      BORC: 'borclandirma',
      ALACAK: 'alacaklandirma',
      SATIS_FATURA: 'satisFatura',
      ALIS_FATURA: 'alisFatura',
      SATIS_IADE: 'satisIade',
      ALIS_IADE: 'alisIade',
      DEVIR: 'devir',
      KAPANIS: 'kapanis'
    }
    expect(CARI_TUR_ANAHTARLARI).toEqual(umulan)

    // Elle girilebilen türler hareketler ekranında da etiketlenir.
    const elleGirilen = ['TAHSILAT', 'ODEME', 'BORC', 'ALACAK']
    for (const tur of TUM_TURLER) {
      const anahtar = umulan[tur]
      const raporAnahtari = tur === 'ALIS_FATURA' ? 'alimFatura' : anahtar
      expect(tr.cariHesaplar[anahtar], `cariHesaplar.${anahtar}`).toBeTruthy()
      expect(en.cariHesaplar[anahtar], `cariHesaplar.${anahtar}`).toBeTruthy()
      expect(tr.raporlar[raporAnahtari], `raporlar.${raporAnahtari}`).toBeTruthy()
      expect(en.raporlar[raporAnahtari], `raporlar.${raporAnahtari}`).toBeTruthy()
      if (elleGirilen.includes(tur)) {
        expect(tr.hareketler[anahtar], `hareketler.${anahtar}`).toBeTruthy()
        expect(en.hareketler[anahtar], `hareketler.${anahtar}`).toBeTruthy()
      }
    }

    // Sentetik satır türleri.
    for (const anahtar of ['devir', 'kapanis']) {
      expect(tr.cariHesaplar[anahtar], anahtar).toBeTruthy()
      expect(en.cariHesaplar[anahtar], anahtar).toBeTruthy()
      expect(tr.raporlar[anahtar], anahtar).toBeTruthy()
      expect(en.raporlar[anahtar], anahtar).toBeTruthy()
    }
  })

  it('ekstre/defter tür anahtarları Türkçe ve İngilizce aynı', () => {
    for (const anahtar of ['satisIade', 'alisIade', 'alacaklandirma']) {
      expect(tr.raporlar[anahtar], anahtar).toBeTruthy()
      expect(en.raporlar[anahtar], anahtar).toBeTruthy()
      expect(tr.cariHesaplar[anahtar], anahtar).toBeTruthy()
      expect(en.cariHesaplar[anahtar], anahtar).toBeTruthy()
    }
  })
})

describe('ekranlar ortak eşlemeyi kullanır', () => {
  it('Raporlar ekstre etiketi/sınıfı ortak yardımcıdan gelir', () => {
    const kod = oku('views', 'Raporlar.vue')
    expect(kod).toMatch(/from '\.\.\/utils\/cariDefter\.js'/)
    expect(kod).toMatch(/const ekstreTurLabel = \(tur\) =>/)
    expect(kod).toMatch(/const ekstreTurSinif = \(tur\) => cariRozetSinifi\(tur\)/)
    // Eski eksik eşleme kalmamalı.
    expect(kod).not.toMatch(/TAHSILAT: 'tahsilat', ALIS_FATURA: 'tahsilat'/)
  })

  it('CariHesaplar ekstre yazdırma yönü tür eşlemesinden gelir', () => {
    const kod = oku('views', 'CariHesaplar.vue')
    expect(kod).toMatch(/const hareketDelta = \(h\) => \(cariAlacakYonlu\(h\.tur\)/)
    expect(kod).toMatch(/const hareketTuruEtiketi = \(tur\) =>/)
    // Ekstre çıktısında ham tür kodu yazılmaz.
    expect(kod).not.toMatch(/escapeHtml\(h\.tur \|\| ''\)/)
  })

  it('Hareketler listesi otomatik satırlarda aksiyon göstermez', () => {
    const kod = oku('views', 'Hareketler.vue')
    expect(kod).toMatch(/v-if="!otomatikHareket\(slotProps\.data\)"/)
    expect(kod).toMatch(/otomatikHareket\(h\)\s*\n\s*\? \[\]/)
    // Savunmacı hata yolu: sunucu mesajı toast'a taşınır.
    expect(kod).toMatch(/error\?\.response\?\.data\?\.message \|\| t\('hareketler\.silmeHata'\)/)
  })
})
