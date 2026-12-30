import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import {
  PARA_BIRIMLERI,
  paraBirimiNormalize,
  dovizliMi,
  tlHesapMi
} from '../utils/paraBirimi.js'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

const bankalar = oku('views', 'Bankalar.vue')
const kasa = oku('views', 'Kasa.vue')
const mutabakat = oku('views', 'BankaMutabakat.vue')
const virman = oku('views', 'Virman.vue')
const tahsilatGir = oku('components', 'TahsilatGirDialog.vue')
const odemeGir = oku('components', 'cari', 'OdemeGirDialog.vue')
const masraflar = oku('views', 'Masraflar.vue')
const tr = JSON.parse(oku('locales', 'tr.json'))
const en = JSON.parse(oku('locales', 'en.json'))

describe('Para birimi yardimcilari', () => {
  it('para birimi normalize / dovizli / TL ayrimi yapar', () => {
    expect(PARA_BIRIMLERI).toEqual(['TRY', 'USD', 'EUR', 'GBP'])
    expect(paraBirimiNormalize(null)).toBe('TRY')
    expect(paraBirimiNormalize('usd')).toBe('USD')
    expect(dovizliMi({ paraBirimi: 'USD' })).toBe(true)
    expect(dovizliMi({ paraBirimi: 'TRY' })).toBe(false)
    expect(dovizliMi({})).toBe(false)
    expect(tlHesapMi({ paraBirimi: 'EUR' })).toBe(false)
    expect(tlHesapMi({ paraBirimi: 'TRY' })).toBe(true)
    expect(tlHesapMi(null)).toBe(true)
  })
})

describe('Bankalar — dovizli hesap arayuzu', () => {
  it('para birimi secimi TRY/USD/EUR/GBP; duzenlemede disabled + not', () => {
    expect(bankalar).toContain('const paraBirimiSecenekleri = PARA_BIRIMLERI.map')
    expect(bankalar).toMatch(/v-model="form\.paraBirimi"[\s\S]*?input-id="banka-para-birimi"[\s\S]*?:disabled="!!editingId"/)
    expect(bankalar).toContain('bankalar.paraBirimiDegistirilemez')
    expect(bankalar).toContain('data-test="banka-para-birimi"')
  })

  it('acilis bakiyesi etiketi secili para birimine gore dinamik', () => {
    expect(bankalar).toMatch(/const acilisBakiyesiEtiketi = computed/)
    expect(bankalar).toContain("bankalar.acilisBakiyesiDoviz")
    expect(bankalar).toMatch(/<label for="banka-acilis-bakiye">\{\{ acilisBakiyesiEtiketi \}\}<\/label>/)
    expect(bankalar).toContain('bankalar.acilisBakiyesiKurNotu')
  })

  it('olusturma payload paraBirimi gonderir; guncelleme paraBirimi gondermez', () => {
    expect(bankalar).toMatch(/addBanka\(\{[\s\S]*?paraBirimi: paraBirimiNormalize\(form\.value\.paraBirimi\)/)
    expect(bankalar).not.toMatch(/updateBanka\(editingId\.value,\s*\{[^}]*paraBirimi/)
  })

  it('dovizli bakiyede doviz + kod ve TL karsiligi gosterilir, gizle her ikisini kapatir', () => {
    expect(bankalar).toContain("formatDoviz(s.data.dovizBakiye, s.data.paraBirimi)")
    expect(bankalar).toContain('formatYaklasikTl(s.data.bakiye)')
    expect(bankalar).toContain('formatDoviz(b.dovizBakiye, b.paraBirimi)')
    expect(bankalar).toContain('formatDoviz(detayBanka.dovizBakiye, detayBanka.paraBirimi)')
    expect(bankalar).toMatch(/v-if="bakiyeGorunur && dovizliMi\(b\)"/)
  })

  it('manuel hareket dialogunda dinamik tutar etiketi, doviz notu ve ayni payload', () => {
    expect(bankalar).toMatch(/const manuelTutarEtiketi = computed/)
    expect(bankalar).toMatch(/detayDovizli\.value[\s\S]*?bankalar\.tutarDoviz/)
    expect(bankalar).toContain("t('bankalar.manuelHareketDovizNotu')")
    expect(bankalar).toMatch(/borc: manuelForm\.value\.yon === 'CIKIS' \? tutar : 0/)
    expect(bankalar).toMatch(/alacak: manuelForm\.value\.yon === 'GIRIS' \? tutar : 0/)
  })

  it('drawer hareket satirinda dovizTutar/kur bilgisi gosterilir', () => {
    expect(bankalar).toMatch(/const dovizHareketMetni = \(hareket\) =>/)
    expect(bankalar).toContain("formatDovizKur(hareket.dovizTutar, hareket.paraBirimi, hareket.kur)")
    expect(bankalar).toContain('data-test="banka-hareket-doviz"')
  })
})

describe('Kasa — dovizli kasa arayuzu', () => {
  it('para birimi secimi + duzenlemede disabled + dinamik acilis bakiyesi', () => {
    expect(kasa).toContain('const paraBirimiSecenekleri = PARA_BIRIMLERI.map')
    expect(kasa).toMatch(/v-model="kasaForm\.paraBirimi"[\s\S]*?input-id="kasa-para-birimi"[\s\S]*?:disabled="!!editingKasaId"/)
    expect(kasa).toContain('kasa.paraBirimiDegistirilemez')
    expect(kasa).toMatch(/const acilisBakiyesiEtiketi = computed/)
    expect(kasa).toContain('kasa.acilisBakiyesiDoviz')
    expect(kasa).toContain('kasa.acilisBakiyesiKurNotu')
  })

  it('olusturma paraBirimi gonderir; guncelleme yalnizca ad gonderir', () => {
    expect(kasa).toMatch(/addKasa\(\{[\s\S]*?paraBirimi: paraBirimiNormalize\(kasaForm\.value\.paraBirimi\)/)
    expect(kasa).toMatch(/updateKasa\(editingKasaId\.value, \{ ad: kasaForm\.value\.ad \}\)/)
  })

  it('kartta dovizli bakiye + TL karsilik, bakiye gizle uyumlu', () => {
    expect(kasa).toMatch(/v-if="bakiyeGorunur && dovizliMi\(kasa\)"/)
    expect(kasa).toContain('formatDoviz(kasa.dovizBakiye, kasa.paraBirimi)')
    expect(kasa).toContain('formatYaklasikTl(kasa.bakiye)')
    expect(kasa).toContain('data-test="kasa-tl-karsilik"')
  })

  it('hareket dialogunda dinamik tutar etiketi + doviz notu', () => {
    expect(kasa).toMatch(/const hareketTutarEtiketi = computed/)
    expect(kasa).toContain('kasa.tutarDoviz')
    expect(kasa).toContain('kasa.hareketDovizNotu')
    expect(kasa).toMatch(/kasaAPI\.addHareket\(seciliKasaId\.value, \{[\s\S]*?tur: hareketTur\.value[\s\S]*?tutar: hareketForm\.value\.tutar/)
  })

  it('transfer dialoglari yalnizca TL hesaplari listeler ve dovizli secimi engeller', () => {
    expect(kasa).toContain('const tlKasalar = computed(() => kasaStore.kasalar.filter(tlHesapMi))')
    expect(kasa).toContain('const tlBankalar = computed(() => bankalar.value.filter(tlHesapMi))')
    expect(kasa).toMatch(/:options="tlKasalar"/)
    expect(kasa).toMatch(/:options="tlBankalar"/)
    expect(kasa).toContain('kasa.transferDovizNotu')
    expect(kasa).toContain('kasa.dovizliHesapDesteklenmiyor')
    expect(kasa).toMatch(/if \(!tlKasaMi\(aktarForm\.value\.kaynakKasaId\) \|\| !tlKasaMi\(aktarForm\.value\.hedefKasaId\)\)/)
    expect(kasa).toMatch(/if \(!tlBankaMi\(bankadanAktarForm\.value\.bankaId\) \|\| !tlKasaMi\(bankadanAktarForm\.value\.kasaId\)\)/)
    expect(kasa).toMatch(/if \(!tlKasaMi\(bankaAktarForm\.value\.kasaId\) \|\| !tlBankaMi\(bankaAktarForm\.value\.bankaId\)\)/)
  })
})

describe('BankaMutabakat — dovizli banka uyarisi', () => {
  it('dovizli bankada uyari gosterilir, yukle/otomatik eslestir devre disi kalir', () => {
    expect(mutabakat).toContain('const dovizliBanka = computed(() => dovizliMi(seciliBankaObj.value))')
    expect(mutabakat).toContain('data-test="mutabakat-doviz-uyari"')
    expect(mutabakat).toContain('bankaMutabakat.dovizDesteklenmiyor')
    expect(mutabakat).toMatch(/:disabled="!seciliBanka \|\| dovizliBanka"/)
  })

  it('satir aksiyonlari dovizli bankada gizlenir; liste gorunur kalir', () => {
    expect(mutabakat).toMatch(/v-if="dovizliBanka"[\s\S]*?data-test="mutabakat-doviz-pasif"/)
    expect(mutabakat).toContain('bankaMutabakat.dovizSatirPasif')
    expect(mutabakat).toMatch(/if \(!duzenleyebilir\.value \|\| !seciliBanka\.value \|\| dovizliBanka\.value\) return/)
    expect(mutabakat).toMatch(/const otomatikEslestir = async \(\) => \{\s*if \(dovizliBanka\.value\) return/)
    expect(mutabakat).toMatch(/if \(!file \|\| dovizliBanka\.value\) return/)
  })
})

describe('Virman — dovizli transfer kurallari', () => {
  it('hesap secenek etiketinde para birimi + doviz bakiyesi + TL karsilik gosterilir', () => {
    expect(virman).toContain('const hesapEtiketi = (h) =>')
    expect(virman).toMatch(/\$\{h\.ad\} \(\$\{pb\}\) — \$\{formatDoviz\(h\.dovizBakiye, pb\)\} \/ \$\{formatCurrency\(h\.bakiye\)\}/)
  })

  it('dovizli tarafta bilgi notu + kurla doviz karsiligi onizlemesi', () => {
    expect(virman).toContain('data-test="virman-doviz-notu"')
    expect(virman).toContain('virman.dovizNotu')
    expect(virman).toMatch(/const dovizKarsiligiMetni = \(hesap\) =>/)
    expect(virman).toContain('≈ ${formatDoviz(tutar.value / kurDegeri, pb)}')
  })

  it('BANKA_BANKA dovizli ve farkli para birimi engellenir', () => {
    expect(virman).toMatch(/const dovizEngelMetni = computed/)
    expect(virman).toContain('virman.bankaBankaDovizDesteklenmiyor')
    expect(virman).toContain('virman.farkliParaBirimiDesteklenmiyor')
    expect(virman).toMatch(/if \(dovizEngelMetni\.value\) \{\s*toastBildirim\.uyari\(dovizEngelMetni\.value\)/)
    expect(virman).toMatch(/:disabled="yetersizBakiye \|\| Boolean\(dovizEngelMetni\)"/)
  })

  it('dovizli kaynakta yetersiz bakiye kontrolu backend e birakilir', () => {
    expect(virman).toMatch(/if \(kaynakDovizli\.value\) return false/)
  })

  it('liste/detay tutar hucresinde doviz karsiligi gosterilir', () => {
    expect(virman).toMatch(/const virmanDovizMetni = \(kayit\) =>/)
    expect(virman).toContain('data-test="virman-doviz-alt"')
    expect(virman).toContain('data-test="virman-detay-doviz"')
    expect(virman).toContain('virman.dovizKarsiligi')
  })
})

describe('TL akis filtreleri — dovizli hesaplar secilemez', () => {
  it('Tahsilat ve Odeme dialoglari kasa/banka seceneklerini TL ile sinirlar', () => {
    expect(tahsilatGir).toContain('unwrapList(r).filter(tlHesapMi)')
    expect(tahsilatGir).toContain('tahsilat.sadeceTlHesap')
    expect(odemeGir).toContain('unwrapList(await kasaAPI.getAll()).filter(tlHesapMi)')
    expect(odemeGir).toContain('unwrapList(await bankaAPI.getAll()).filter(tlHesapMi)')
    expect(odemeGir).toContain('odeme.sadeceTlHesap')
  })

  it('Masraflar formu yalnizca TL kasa/banka listeler', () => {
    expect(masraflar).toContain('const tlKasalar = computed(() => kasalar.value.filter(tlHesapMi))')
    expect(masraflar).toContain('const tlBankalar = computed(() => bankalar.value.filter(tlHesapMi))')
    expect(masraflar).toMatch(/:options="tlKasalar"/)
    expect(masraflar).toMatch(/:options="tlBankalar"/)
    expect(masraflar).toContain('masraflar.sadeceTlHesap')
  })
})

describe('i18n dovizli hesap anahtarlari tr/en simetrik', () => {
  const anahtarlar = {
    bankalar: [
      'paraBirimi',
      'paraBirimiDegistirilemez',
      'acilisBakiyesiDoviz',
      'acilisBakiyesiKurNotu',
      'tutarDoviz',
      'manuelHareketDovizNotu'
    ],
    kasa: [
      'paraBirimi',
      'paraBirimiDegistirilemez',
      'acilisBakiyesiDoviz',
      'acilisBakiyesiKurNotu',
      'tutarDoviz',
      'hareketDovizNotu',
      'transferDovizNotu',
      'dovizliHesapDesteklenmiyor'
    ],
    bankaMutabakat: ['dovizDesteklenmiyor', 'dovizSatirPasif'],
    virman: [
      'dovizNotu',
      'bankaBankaDovizDesteklenmiyor',
      'farkliParaBirimiDesteklenmiyor',
      'dovizKarsiligi'
    ],
    tahsilat: ['sadeceTlHesap'],
    odeme: ['sadeceTlHesap'],
    masraflar: ['sadeceTlHesap']
  }
  for (const [ns, liste] of Object.entries(anahtarlar)) {
    it(`${ns} anahtarlari tr/en dolu`, () => {
      for (const k of liste) {
        expect(tr[ns][k], `tr ${ns}.${k}`).toBeTruthy()
        expect(en[ns][k], `en ${ns}.${k}`).toBeTruthy()
      }
    })
  }
})
