import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { satisPayloadUret } from '../../utils/satisPayload.js'

/**
 * HizliSatis — hizli musteri / veresiye / sadakat puani entegrasyonu
 * (kaynak sozlesmesi). Davranissal kurallar `usePosOdemeSadakat.spec.js`,
 * bileşen testleri ve Cypress spec'inde sabitlenir; burada view'daki
 * baglantilarin yerinde kaldigi ve gizli veri kurallarinin korundugu dogrulanir.
 */

const KOK = join(process.cwd(), 'src')
const posKod = readFileSync(join(KOK, 'views/HizliSatis.vue'), 'utf8')
const odemeKod = readFileSync(join(KOK, 'composables/usePosOdeme.js'), 'utf8')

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
const tamamlaOnaysiz = blokBul(posScript, 'const satisiTamamlaOnaysiz =')
const engelBlok = blokBul(posScript, 'const satisOncesiKampanyaEngeli =')
const satisBasariliBlok = blokBul(posScript, 'const satisBasarili =')

describe('HizliSatis — veresiye ve sadakat puani baglantisi', () => {
  it('usePosOdeme musteri varligi ve sadakat puani ile beslenir', () => {
    expect(posScript).toContain('musteriVar: musteriVarMi')
    expect(posScript).toContain('sadakatPuan: musteriSadakatPuan')
    expect(posScript).toContain('sadakatKullanPuan')
    expect(posScript).toContain('maksimumPuan')
    expect(posTemplate).toContain('v-model:sadakat-kullan-puan="sadakatKullanPuan"')
    expect(posTemplate).toContain(':maksimum-puan="maksimumPuan"')
  })

  it('usePosOdeme VERESIYE yontemini ve puan indirimini icerir', () => {
    expect(odemeKod).toContain("'VERESIYE'")
    expect(odemeKod).toContain('sadakatKullanPuan')
    expect(odemeKod).toContain('maksimumPuan')
    expect(odemeKod).toContain('puanIndirimi')
  })

  it('fatura payload sadakatKullanPuan alanini yalniz >0 iken ekler', () => {
    expect(tamamlaOnaysiz).toContain('puanKullanimi > 0 ? { sadakatKullanPuan: puanKullanimi } : {}')
    expect(tamamlaOnaysiz).toContain('odenenTutar: veresiyeMi ? 0 : odenenTutar.value')
    expect(tamamlaOnaysiz).toContain("odemeYontemi: odemeYontemi.value")
  })

  it('veresiye yalniz gercek cari seciliyken tamamlanir', () => {
    const blok = blokBul(posScript, 'const satisiTamamlaOnaysiz =')
    expect(blok).toContain("odemeYontemi.value === 'VERESIYE' && !musteriVarMi.value")
  })

  it('sadakatKullanPuan satisPayloadUret ile payloada tasinir', () => {
    const payload = satisPayloadUret({ sadakatKullanPuan: 12, kalemler: [] })
    expect(payload.sadakatKullanPuan).toBe(12)
    expect(satisPayloadUret({ kalemler: [] })).not.toHaveProperty('sadakatKullanPuan')
  })

  it('puan kullanimi taze onizleme yoksa satis/odeme kapisinda engellenir', () => {
    expect(engelBlok).toContain('puanIndirimi.value > 0 && !onizlemeGecerli.value')
    expect(engelBlok).toContain("'hizliSatis.cevrimdisiPuanEngel'")
  })

  it('cevrimdisi kuyrukta puan kullanimi ve veresiye engellenir', () => {
    const ekBlok = blokBul(posScript, 'const cevrimdisiEkEngeli =')
    expect(ekBlok).toContain("'hizliSatis.cevrimdisiPuanEngel'")
    expect(ekBlok).toContain("'hizliSatis.cevrimdisiVeresiyeEngel'")
    expect(tamamlaOnaysiz).toContain('cevrimdisiEkEngeli(kuyrukEngeli, puanKullanimi, veresiyeMi)')
    expect(tamamlaOnaysiz).toContain('cevrimdisiEkEngeli(kuyrukEngeli2, puanKullanimi, veresiyeMi)')
  })

  it('satis yanitindaki puanlar fis ozetine ve satis ozetine yazilir', () => {
    expect(satisBasariliBlok).toContain('yanit?.data?.sadakatKullanilanPuan')
    expect(satisBasariliBlok).toContain('yanit?.data?.sadakatKazanilanPuan')
    expect(satisBasariliBlok).toContain('sadakatKullanilanPuan: kullanilanPuan')
    expect(satisBasariliBlok).toContain('sadakatKazanilanPuan: kazanilanPuan')
    expect(posTemplate).toContain(':sadakat-kullanilan-puan="fisOzeti.sadakatKullanilanPuan || 0"')
    expect(posTemplate).toContain(':sadakat-kazanilan-puan="fisOzeti.sadakatKazanilanPuan || 0"')
  })

  it('musteri seciminde bakiye ve sadakat puani sunucudan tazelenir', () => {
    const blok = blokBul(posScript, 'const musteriTazele =')
    expect(blok).toContain('cariHesapAPI.getById(cariId)')
    expect(blok).toContain('seciliMusteri.value = { ...seciliMusteri.value, ...r.data }')
    const secBlok = blokBul(posScript, 'const musteriSec =')
    expect(secBlok).toContain('musteriTazele(secilen?.id)')
  })

  it('hizli musteri diyalogu ad + telefonu onde tutar, ticari detaylari katlar', () => {
    expect(posTemplate).toContain('data-test="ym-ad"')
    expect(posTemplate).toContain('data-test="ym-telefon"')
    expect(posTemplate).toContain('data-test="ym-detay-toggle"')
    expect(posTemplate).toContain("t('hizliSatis.ticariFinansal')")
    expect(posTemplate).toContain('v-show="yeniMusteriDetayAcik"')
  })
})
