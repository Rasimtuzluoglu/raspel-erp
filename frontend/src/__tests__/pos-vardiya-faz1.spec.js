import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Kasiyer Vardiyasi + Kasa Sayimi (Faz 1 / Is Paketi 1) — kaynak sozlesmesi.
 * Davranis testleri bilesen spec'lerinde; burada entegrasyon noktalari,
 * uc sozlesmesi, token disiplini ve i18n simetrisi sabitlenir.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')

const apiModul = oku('api/modules/finans.js')
const apiIndex = oku('api/index.js')
const hizliSatis = oku('views/HizliSatis.vue')
const kasa = oku('views/Kasa.vue')

const YENI_DOSYALAR = [
  'api/modules/finans.js',
  'composables/usePosVardiya.js',
  'utils/posKupur.js',
  'components/PosKupurSayimGrid.vue',
  'components/PosVardiyaRozet.vue',
  'components/PosVardiyaBaslatDialog.vue',
  'components/PosVardiyaKapatDialog.vue',
  'components/PosVardiyaRaporDialog.vue',
  'components/PosVardiyaPanel.vue'
]

describe('posVardiyaAPI — uc sozlesmesi', () => {
  it('tum uclar finans.js icinde tanimli', () => {
    expect(apiModul).toMatch(/export const posVardiyaAPI = \{/)
    expect(apiModul).toMatch(/post\('\/pos-vardiyalar\/ac'/)
    expect(apiModul).toMatch(/get\('\/pos-vardiyalar', \{ params \}\)/)
    expect(apiModul).toMatch(/get\('\/pos-vardiyalar\/aktif', \{ params: \{ kasaId \} \}\)/)
    expect(apiModul).toMatch(/get\(`\/pos-vardiyalar\/\$\{id\}`\)/)
    expect(apiModul).toMatch(/post\(`\/pos-vardiyalar\/\$\{id\}\/kapat`/)
    expect(apiModul).toMatch(/post\(`\/pos-vardiyalar\/\$\{id\}\/nakit-hareket`/)
    expect(apiModul).toMatch(/get\(`\/pos-vardiyalar\/\$\{id\}\/x-raporu`\)/)
    expect(apiModul).toMatch(/get\(`\/pos-vardiyalar\/\$\{id\}\/z-raporu`\)/)
  })

  it('api/index.js uzerinden disa aktarilir', () => {
    expect(apiIndex).toMatch(/posVardiyaAPI,/)
  })
})

describe('HizliSatis — header rozeti ve panel entegrasyonu', () => {
  it('rozett kullanici bilgisinden ONCE gelir', () => {
    const rozetIndex = hizliSatis.indexOf('<PosVardiyaRozet')
    const kullaniciIndex = hizliSatis.indexOf('class="user-info"')
    expect(rozetIndex).toBeGreaterThan(-1)
    expect(kullaniciIndex).toBeGreaterThan(-1)
    expect(rozetIndex).toBeLessThan(kullaniciIndex)
    expect(hizliSatis).toMatch(/<PosVardiyaRozet[\s\S]*?:aktif="aktifVardiya"/)
    expect(hizliSatis).toMatch(/<PosVardiyaRozet[\s\S]*?@ac="vardiyaPanelAcik = true"/)
  })

  it('panel secili kasa ve kasa listesiyle baglanir; kasa degisince aktif vardiya tazelenir', () => {
    expect(hizliSatis).toMatch(/<PosVardiyaPanel/)
    expect(hizliSatis).toMatch(/:kasa-id="seciliKasa"/)
    expect(hizliSatis).toMatch(/:kasalar="kasalar"/)
    expect(hizliSatis).toMatch(/@degisti="aktifVardiyaYukle\(seciliKasa\)"/)
    expect(hizliSatis).toMatch(/import \{ usePosVardiya \} from '\.\.\/composables\/usePosVardiya\.js'/)
    expect(hizliSatis).toMatch(/watch\(\s*seciliKasa,[\s\S]*?aktifVardiyaYukle\(kasaId\)/)
  })

  it('vardiya yokken satis engellenmez (yalniz gosterge/uyari)', () => {
    // odemeAc ve satisiTamamla vardiya kontroluyle kisitlanmamis olmali
    expect(hizliSatis).not.toMatch(/aktifVardiya[\s\S]{0,80}(return|disabled)/)
    expect(hizliSatis).not.toMatch(/!aktifVardiya/)
  })
})

describe('Kasa — vardiya gecmisi entegrasyonu', () => {
  it('gecmis modunda panel ve kart menusu ogdesi var', () => {
    expect(kasa).toMatch(/<PosVardiyaPanel/)
    expect(kasa).toMatch(/mode="gecmis"/)
    expect(kasa).toMatch(/:kasa-id="vardiyaKasaId"/)
    expect(kasa).toMatch(/posVardiya\.gecmisVardiyalar/)
    expect(kasa).toMatch(/import PosVardiyaPanel from '\.\.\/components\/PosVardiyaPanel\.vue'/)
  })
})

describe('Kapatma + fark akisi sözlesmesi', () => {
  const kapatDialog = oku('components/PosVardiyaKapatDialog.vue')
  const panel = oku('components/PosVardiyaPanel.vue')
  const baslat = oku('components/PosVardiyaBaslatDialog.vue')

  it('fark aciklamasi trim >= 3 zorunlu; fark 0 ise gonderilmez', () => {
    expect(kapatDialog).toMatch(/farkAciklamaGecerli/)
    expect(kapatDialog).toMatch(/farkAciklamaGerekli\.value/) // payload kosulu
    expect(kapatDialog).toMatch(/if \(farkAciklamaGerekli\.value\) payload\.farkAciklama = farkAciklama\.value\.trim\(\)/)
    expect(kapatDialog).toMatch(/:disabled="!gecerli"/)
  })

  it('kupurlu modda kupurler + toplam, toplam modunda yalniz kapanisSayim gider', () => {
    expect(baslat).toMatch(/payload\.acilisSayim = kupurToplam\(kupurModel\.value\)/)
    expect(baslat).toMatch(/if \(kalemler\) payload\.kupurler = kalemler/)
    expect(kapatDialog).toMatch(/payload\.kapanisSayim = kupurToplam\(kupurModel\.value\)/)
    expect(kapatDialog).toMatch(/payload\.kapanisSayim = sayilan\.value/)
  })

  it('kapatma sonrasi Z raporu otomatik acilir, hata sessizce yutulur', () => {
    expect(panel).toMatch(/const kapatildi = async/)
    expect(panel).toMatch(/zRaporunuAc\(kapatilan\?\.id\)/)
    expect(panel).toMatch(/const zRaporunuAc = async[\s\S]*?catch \{\s*\/\* sessiz \*\/\s*\}/)
    expect(panel).toMatch(/posVardiyaAPI\.zRaporu\(id\)/)
  })
})

describe('Tasarim token disiplini — yeni dosyalarda ham deger yok', () => {
  const KONTROLLER = [
    [/#[0-9a-fA-F]{3,8}\b/, 'ham hex renk'],
    [/rgba?\(/, 'ham rgb/rgba'],
    [/font-size\s*:\s*[0-9]*\.?[0-9]+(?:px|rem)/, 'ham font-size'],
    [/border-radius\s*:\s*[0-9]+px/, 'ham border-radius']
  ]
  for (const dosya of YENI_DOSYALAR) {
    it(dosya, () => {
      const icerik = oku(dosya)
      for (const [re, ad] of KONTROLLER) {
        expect(re.test(icerik), `${dosya}: ${ad}`).toBe(false)
      }
    })
  }

  it('kupur izgarasi ve panel gerekli bilesenleri kullanir', () => {
    const grid = oku('components/PosKupurSayimGrid.vue')
    expect(grid).toMatch(/<InputNumber/)
    expect(grid).toMatch(/aria-live="polite"/)
    expect(grid).toMatch(/role="group"/)
    const panel = oku('components/PosVardiyaPanel.vue')
    expect(panel).toMatch(/<AppDialog/)
    expect(panel).toMatch(/<AppSegment/)
    expect(panel).toMatch(/<EmptyState/)
    expect(panel).toMatch(/<Textarea/)
  })
})

describe('i18n — posVardiya tr/en simetrisi', () => {
  const tr = JSON.parse(readFileSync(join(SRC, 'locales', 'tr.json'), 'utf8'))
  const en = JSON.parse(readFileSync(join(SRC, 'locales', 'en.json'), 'utf8'))

  it('iki dilde ayni anahtar kumesi', () => {
    expect(tr.posVardiya).toBeTruthy()
    expect(en.posVardiya).toBeTruthy()
    expect(Object.keys(tr.posVardiya).sort()).toEqual(Object.keys(en.posVardiya).sort())
    expect(Object.keys(tr.posVardiya).length).toBeGreaterThan(30)
  })

  it('degerler bos degil; kacissiz @ ve literal | yok', () => {
    for (const [dil, ns] of [['tr', tr.posVardiya], ['en', en.posVardiya]]) {
      for (const [k, v] of Object.entries(ns)) {
        expect(typeof v, `${dil}.${k}`).toBe('string')
        expect(v.trim().length, `${dil}.${k}`).toBeGreaterThan(0)
        expect(v.replace(/\{'@'\}/g, '').includes('@'), `${dil}.${k}`).toBe(false)
        expect(v.includes('|'), `${dil}.${k}`).toBe(false)
      }
    }
  })

  it('yeni bilesenlerdeki tum posVardiya.* anahtarlari tr dosyasinda tanimli', () => {
    const kullanilan = new Set()
    for (const dosya of YENI_DOSYALAR) {
      const kod = oku(dosya)
      for (const m of kod.matchAll(/t\(\s*['"`](posVardiya\.[A-Za-z0-9]+)['"`]/g)) kullanilan.add(m[1])
    }
    expect(kullanilan.size).toBeGreaterThan(30)
    for (const anahtar of kullanilan) {
      const kisa = anahtar.slice('posVardiya.'.length)
      expect(tr.posVardiya[kisa], `eksik: ${anahtar}`).toBeTruthy()
      expect(en.posVardiya[kisa], `eksik (en): ${anahtar}`).toBeTruthy()
    }
  })
})
