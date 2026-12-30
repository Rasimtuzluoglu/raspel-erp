import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

const bankalar = oku('views', 'Bankalar.vue')
const hareketler = oku('views', 'Hareketler.vue')
const finans = oku('api', 'modules', 'finans.js')
const tr = JSON.parse(oku('locales', 'tr.json'))
const en = JSON.parse(oku('locales', 'en.json'))

describe('Bankalar — manuel hareket ekleme / silme', () => {
  it('Drawer başlığında yetkiye bağlı Hareket Ekle butonu yer alır', () => {
    expect(bankalar).toContain("data-test=\"banka-hareket-ekle\"")
    expect(bankalar).toMatch(/v-if="yazmaYetkisi"[\s\S]*?bankalar\.hareketEkle[\s\S]*?@click="manuelDialogAc"/)
    expect(bankalar).toMatch(/const yazmaYetkisi = computed\(\(\) =>[\s\S]*?\['ADMIN', 'MUHASEBE'\]\.includes\(authStore\?\.kullanici\?\.role\)[\s\S]*?hasPermission\('FINANS_WRITE'\)/)
  })

  it('manuel hareket dialogu AppDialog + FormField ve erişilebilir alanlarla kurulur', () => {
    expect(bankalar).toMatch(/<AppDialog[\s\S]*?v-model:visible="manuelDialog"[\s\S]*?bankalar\.manuelHareketBaslik/)
    expect(bankalar).toContain("import FormField from '../components/FormField.vue'")
    expect(bankalar).toMatch(/<FormField[\s\S]*?bankalar\.yon[\s\S]*?role="group"[\s\S]*?:aria-labelledby="etiketId"/)
    expect(bankalar).toMatch(/<FormField[\s\S]*?:label="manuelTutarEtiketi"[\s\S]*?:error="manuelHatalar\.tutar"/)
    expect(bankalar).toMatch(/<InputNumber[\s\S]*?v-model="manuelForm\.tutar"[\s\S]*?:min="0\.01"[\s\S]*?:max-fraction-digits="2"/)
    expect(bankalar).toMatch(/<DatePicker[\s\S]*?v-model="manuelForm\.tarih"[\s\S]*?data-test="manuel-tarih"/)
    expect(bankalar).toMatch(/<DatePicker[\s\S]*?v-model="manuelForm\.valorTarihi"[\s\S]*?data-test="manuel-valor"/)
    expect(bankalar).toMatch(/<Textarea[\s\S]*?v-model="manuelForm\.aciklama"[\s\S]*?maxlength="500"/)
    expect(bankalar).toContain('role="alert"')
  })

  it('manuel form doğrulaması ve ISO tarihli payload üretir', () => {
    expect(bankalar).toMatch(/const manuelDogrula = \(\) => \{[\s\S]*?tutar[^\n]*<= 0[\s\S]*?bankalar\.tutarZorunlu/)
    expect(bankalar).toMatch(/if \(!\(manuelForm\.value\.aciklama \|\| ''\)\.trim\(\)\) h\.aciklama = t\('bankalar\.aciklamaZorunlu'\)/)
    expect(bankalar).toMatch(/tarih: getLocalDateString\(manuelForm\.value\.tarih\)/)
    expect(bankalar).toMatch(/borc: manuelForm\.value\.yon === 'CIKIS' \? tutar : 0/)
    expect(bankalar).toMatch(/alacak: manuelForm\.value\.yon === 'GIRIS' \? tutar : 0/)
    expect(bankalar).toMatch(/if \(manuelForm\.value\.valorTarihi\) \{\s*govde\.valorTarihi = getLocalDateString\(manuelForm\.value\.valorTarihi\)/)
    expect(bankalar).toMatch(/await bankaAPI\.addHareket\(detayBanka\.value\.id, govde\)/)
    expect(bankalar).toMatch(/if \(manuelKaydediliyor\.value\) return/)
  })

  it('başarıda banka listesi, özet ve drawer hareketleri yenilenir', () => {
    expect(bankalar).toMatch(/const manuelSonrasiYenile = async \(\) => \{[\s\S]*?await bankaStore\.getAllBankalar\(\)[\s\S]*?ozetYukle\(\)[\s\S]*?await hareketleriYenile\(detayBanka\.value\)/)
    expect(bankalar).toMatch(/toastBildirim\.basarili\(t\('bankalar\.hareketEklendi'\)\)/)
    expect(bankalar).toMatch(/toastBildirim\.hata\(mesaj\)/)
    expect(bankalar).toMatch(/manuelHata\.value = mesaj/)
  })

  it('drawer tablosunda sil butonu yalnız manuel defter satırında görünür', () => {
    expect(bankalar).toMatch(/const manuelSatir = \(hareket\) =>\s*hareket\?\.kaynak === 'DEFTER' && hareket\?\.kaynakTip === 'MANUEL'/)
    expect(bankalar).toMatch(/v-if="manuelSatir\(s\.data\)"[\s\S]*?data-test="banka-hareket-sil"[\s\S]*?@click="hareketSilOnay\(s\.data\)"/)
    expect(bankalar).toMatch(/const hareketSilOnay = \(hareket\) => \{[\s\S]*?if \(!manuelSatir\(hareket\) \|\| !detayBanka\.value\?\.id\) return[\s\S]*?confirm\.require\(\{[\s\S]*?await bankaAPI\.deleteHareket\(detayBanka\.value\.id, hareket\.id\)[\s\S]*?await manuelSonrasiYenile\(\)/)
    expect(bankalar).toContain('bankalar.hareketSil')
    expect(bankalar).toContain('bankalar.hareketSilOnay')
  })

  it('API modülü manuel hareket uçlarını doğru tanımlar', () => {
    expect(finans).toMatch(/addHareket\(bankaId, data\)\s*\{[\s\S]*?apiClient\.post\(`\/bankalar\/\$\{bankaId\}\/hareketler`, data\)/)
    expect(finans).toMatch(/deleteHareket\(bankaId, hareketId\)\s*\{[\s\S]*?apiClient\.delete\(`\/bankalar\/\$\{bankaId\}\/hareketler\/\$\{hareketId\}`\)/)
  })

  it('Hareketler görünümü cariHesapId query filtresini okur', () => {
    expect(hareketler).toContain("const cariHesapIdFiltresi = computed(() => {")
    expect(hareketler).toContain('route?.query?.cariHesapId')
    expect(hareketler).toContain('const gorunenHareketler = computed(() => {')
    expect(hareketler).toContain('hareketAPI.filtrele({ cariHesapId: cariHesapIdFiltresi.value, size: 500 })')
    expect(hareketler).toMatch(/:value="gorunenHareketler"/)
  })

  it('i18n yeni bankalar anahtarları tr/en simetrik', () => {
    for (const k of [
      'hareketEkle',
      'manuelHareketBaslik',
      'yon',
      'giris',
      'cikis',
      'tutar',
      'tutarZorunlu',
      'tarih',
      'tarihZorunlu',
      'degerTarihiOpsiyonel',
      'aciklama',
      'aciklamaZorunlu',
      'hareketEklendi',
      'hareketSil',
      'hareketSilOnay',
      'hareketSilindi',
      'manuel'
    ]) {
      expect(tr.bankalar[k], `tr ${k}`).toBeTruthy()
      expect(en.bankalar[k], `en ${k}`).toBeTruthy()
    }
  })
})
