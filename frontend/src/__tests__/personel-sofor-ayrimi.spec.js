import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Personel–şoför ayrımı (frontend sözleşmesi).
 *
 * Backend'de şoför kimliği artık aktif `rol=SOFOR` Personel kaydıdır ve
 * `teslimatAPI.suruculer()` `{ id: personelId, ad, rol: "SOFOR" }` döner.
 * Personel formundaki Kullanıcı Hesabı alanı isteğe bağlıdır; hiçbir şoför
 * seçicide eski `rol !== 'DRIVER'` uyarısı gösterilmez. İrsaliye sevk şoför
 * listesi sipariş takip isimleri yerine personel şoförlerinden gelir.
 */

const KOK = join(process.cwd(), 'src')
const oku = (rel) => readFileSync(join(KOK, rel), 'utf8')

describe('Personel formu — kullanici hesabi istege bagli', () => {
  const personel = oku('views/Personel.vue')

  it('SOFOR icin zorunlu hissi veren kullaniciSec yerine opsiyonel ipucu kullanilir', () => {
    expect(personel).not.toContain("personel.kullaniciSec")
    expect(personel).toContain("t('personel.kullaniciOpsiyonel')")
  })

  it('kullanici hesabi alani ve kullanici listesi korunur', () => {
    expect(personel).toContain('personelForm.kullaniciId')
    expect(personel).toContain('kullanicilariYukle')
    expect(personel).toContain('kullaniciId: null')
  })

  it('SOFOR rolu hala rol seceneklerinde', () => {
    expect(personel).toContain("value: 'SOFOR'")
  })
})

describe('Sofor seciciler — eski DRIVER rol uyarisi kaldirildi', () => {
  const dosyalar = [
    'components/SoforAtaDialog.vue',
    'components/PosMusteriPaneli.vue',
    'views/Satis.vue',
    'views/FaturaFormEkrani.vue'
  ]

  for (const dosya of dosyalar) {
    it(`${dosya} SOFOR/DRIVER icin yanlis uyari gostermez`, () => {
      const icerik = oku(dosya)
      expect(icerik).not.toContain("rol !== 'DRIVER'")
      expect(icerik).not.toContain('soforRolUyari')
    })
  }
})

describe('Irsaliyeler — sevk sofuru personel kaydindan gelir', () => {
  const irsaliye = oku('views/Irsaliyeler.vue')

  it('teslimatAPI.suruculer kullanilir, siparisTakipAPI.soforler kaldirildi', () => {
    expect(irsaliye).toContain('teslimatAPI.suruculer()')
    expect(irsaliye).not.toContain('siparisTakipAPI.soforler()')
    expect(irsaliye).not.toContain('siparisTakipAPI')
  })
})

describe('i18n — olu sofor rol uyari ve zorunlu kullanici anahtarlari temizlendi', () => {
  const tr = JSON.parse(oku('locales/tr.json'))
  const en = JSON.parse(oku('locales/en.json'))
  const trHizli = JSON.parse(oku('locales/tr/hizliSatis.json'))
  const enHizli = JSON.parse(oku('locales/en/hizliSatis.json'))
  const trPersonel = JSON.parse(oku('locales/tr/personel.json'))
  const enPersonel = JSON.parse(oku('locales/en/personel.json'))

  it('soforRolUyari kaldirildi', () => {
    expect(tr.hizliSatis.soforRolUyari).toBeUndefined()
    expect(en.hizliSatis.soforRolUyari).toBeUndefined()
    expect(trHizli.hizliSatis.soforRolUyari).toBeUndefined()
    expect(enHizli.hizliSatis.soforRolUyari).toBeUndefined()
  })

  it('personel.kullaniciSec kaldirildi, kullaniciOpsiyonel korunur', () => {
    expect(tr.personel.kullaniciSec).toBeUndefined()
    expect(en.personel.kullaniciSec).toBeUndefined()
    expect(trPersonel.personel.kullaniciSec).toBeUndefined()
    expect(enPersonel.personel.kullaniciSec).toBeUndefined()
    expect(trPersonel.personel.kullaniciOpsiyonel).toBeTruthy()
    expect(enPersonel.personel.kullaniciOpsiyonel).toBeTruthy()
  })
})
