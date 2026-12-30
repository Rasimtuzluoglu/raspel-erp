import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

const kaynak = oku('views', 'BankaMutabakat.vue')
const finans = oku('api', 'modules', 'finans.js')
const tr = JSON.parse(oku('locales', 'tr.json'))
const en = JSON.parse(oku('locales', 'en.json'))

describe('BankaMutabakat — ekstre satırı işleme / geri alma', () => {
  it('API: isle, islemGeriAl, addHareket, deleteHareket uçları tanımlı', () => {
    expect(finans).toMatch(/isle\(bankaId, hareketId, data\)\s*\{[\s\S]*?\/bankalar\/\$\{bankaId\}\/mutabakat\/\$\{hareketId\}\/isle/)
    expect(finans).toMatch(/islemGeriAl\(bankaId, hareketId\)\s*\{[\s\S]*?\/bankalar\/\$\{bankaId\}\/mutabakat\/\$\{hareketId\}\/islem-geri-al/)
    expect(finans).toMatch(/addHareket\(bankaId, data\)\s*\{[\s\S]*?apiClient\.post\(`\/bankalar\/\$\{bankaId\}\/hareketler`/)
    expect(finans).toMatch(/deleteHareket\(bankaId, hareketId\)\s*\{[\s\S]*?apiClient\.delete\(`\/bankalar\/\$\{bankaId\}\/hareketler\/\$\{hareketId\}`\)/)
  })

  it('işlenmemiş ekstre satırında "İşle" aksiyonu ve dialog entegrasyonu vardır', () => {
    expect(kaynak).toMatch(/const islenmemisEkstre = \(data\) =>\s*!data\?\.eslestirildi && data\?\.kaynak !== 'DEFTER'/)
    expect(kaynak).toMatch(/data-test="mutabakat-isle"[\s\S]*?@click="islemAc\(data\)"/)
    expect(kaynak).toContain("import BankaHareketiIslemDialog from '../components/banka/BankaHareketiIslemDialog.vue'")
    expect(kaynak).toMatch(/<BankaHareketiIslemDialog[\s\S]*?v-model:visible="islemDialog"[\s\S]*?:banka="seciliBankaObj"[\s\S]*?:hareket="islemHareket"[\s\S]*?@isledi="islemTamamlandi"/)
    expect(kaynak).toMatch(/const islemAc = \(hareket\) => \{[\s\S]*?islemHareket\.value = hareket[\s\S]*?islemDialog\.value = true/)
    expect(kaynak).toMatch(/const islemTamamlandi = async \(\) => \{\s*await yukle\(\)/)
  })

  it('işlenmiş satırda "İşlemi Geri Al" onay + API çağrısı + liste yenileme yapar', () => {
    expect(kaynak).toContain("const ISLENMIS_TIPLER = ['CARI_TAHSILAT', 'CARI_ODEME', 'MASRAF', 'BANKA_GELIRI', 'EKSTRE_VIRMAN']")
    expect(kaynak).toMatch(/const islenmisTip = \(data\) =>\s*!!data\?\.eslestirildi && ISLENMIS_TIPLER\.includes\(data\?\.kaynakTip\)/)
    expect(kaynak).toMatch(/data-test="mutabakat-geri-al"[\s\S]*?@click="islemGeriAl\(data\)"/)
    expect(kaynak).toMatch(/const islemGeriAl = \(hareket\) => \{[\s\S]*?confirm\.require\(\{[\s\S]*?bankaMutabakatAPI\.islemGeriAl\(seciliBanka\.value, hareket\.id\)[\s\S]*?await yukle\(\)/)
  })

  it('eski mutabakat satırlarında eslestirmeyiKaldir korunur; defter satırlarında gösterilmez', () => {
    expect(kaynak).toMatch(/const eskiEslesme = \(data\) =>\s*!!data\?\.eslestirildi && !islenmisTip\(data\) && data\?\.kaynak !== 'DEFTER'/)
    expect(kaynak).toMatch(/v-else-if="eskiEslesme\(data\)"[\s\S]*?eslestirmeyiKaldir\(data\)/)
    expect(kaynak).toMatch(/bankaMutabakatAPI\.eslestirmeyiKaldir\(seciliBanka\.value, hareket\.id\)/)
  })

  it('kaynak rozetleri tüm işlenmiş tipler için çeviriden gelir', () => {
    for (const [tip, anahtar] of [
      ['CARI_TAHSILAT', 'kaynakCariTahsilat'],
      ['CARI_ODEME', 'kaynakCariOdeme'],
      ['MASRAF', 'kaynakMasraf'],
      ['BANKA_GELIRI', 'kaynakBankaGeliri'],
      ['EKSTRE_VIRMAN', 'kaynakVirman'],
      ['MANUEL', 'kaynakManuel']
    ]) {
      expect(kaynak).toContain(`${tip}: '${anahtar}'`)
      expect(tr.bankaMutabakat[anahtar]).toBeTruthy()
      expect(en.bankaMutabakat[anahtar]).toBeTruthy()
    }
    expect(kaynak).toMatch(/class="kaynak-rozet"[\s\S]*?:data-kaynak="data\.kaynakTip"/)
  })

  it('kaynağa git linki cari hareketleri ve masraflar rotalarına gider', () => {
    expect(kaynak).toMatch(/if \(\['CARI_TAHSILAT', 'CARI_ODEME'\]\.includes\(data\.kaynakTip\) && data\.kaynakCariId\)/)
    expect(kaynak).toMatch(/return \{ path: '\/hareketler', query: \{ cariHesapId: String\(data\.kaynakCariId\) \} \}/)
    expect(kaynak).toMatch(/if \(data\.kaynakTip === 'MASRAF'\) return \{ path: '\/masraflar' \}/)
    expect(kaynak).toContain('data-test="mutabakat-kaynaga-git"')
    expect(kaynak).toContain("{{ t('bankaMutabakat.kaynagaGit') }}")
  })

  it('i18n yeni anahtarlar tr/en simetrik', () => {
    for (const k of [
      'isle',
      'isleBaslik',
      'islemGeriAl',
      'geriAlOnayMesaj',
      'geriAlindi',
      'geriAlindiDetay',
      'kaynagaGit',
      'yon',
      'giris',
      'cikis',
      'islemTuru',
      'turCariTahsilat',
      'turCariOdeme',
      'turMasraf',
      'turBankaGeliri',
      'turVirman',
      'faturaBaglamaAvans',
      'yetersizBakiye'
    ]) {
      expect(tr.bankaMutabakat[k], `tr ${k}`).toBeTruthy()
      expect(en.bankaMutabakat[k], `en ${k}`).toBeTruthy()
    }
  })
})
