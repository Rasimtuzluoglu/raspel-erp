import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Y5 / Y6 / K3 — POS satış tamamlama dayanıklılığı.
 *
 * Kaynak koda bakan (davranışsal olmayan) testler: buradaki kurallar
 * `HizliSatis.vue` içinde tekrar bozulmasın diye kilitlenir.
 */

const KOK = join(process.cwd(), 'src')
const posKod = readFileSync(join(KOK, 'views/HizliSatis.vue'), 'utf8')
const formKod = readFileSync(join(KOK, 'composables/useFaturaForm.js'), 'utf8')
const kuyrukKod = readFileSync(join(KOK, 'composables/useOfflineSatisKuyrugu.js'), 'utf8')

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

const posScript = scriptKodu(posKod)
const tamamlaOnaysiz = blokBul(posScript, 'const satisiTamamlaOnaysiz =')

describe('Y5 — idempotency anahtarı satış başlarken üretilir', () => {
  it('anahtar payload/istek öncesinde üretilir', () => {
    expect(tamamlaOnaysiz).toContain('idempotencyAnahtari()')
    const anahtarIdx = tamamlaOnaysiz.indexOf('const satisAnahtari = idempotencyAnahtari()')
    const istekIdx = tamamlaOnaysiz.indexOf('faturaAPI.create(satisVerisi, satisAnahtari)')
    expect(anahtarIdx).toBeGreaterThan(-1)
    expect(istekIdx).toBeGreaterThan(anahtarIdx)
  })

  it('ilk POST anahtarı gönderir', () => {
    expect(tamamlaOnaysiz).toContain('faturaAPI.create(satisVerisi, satisAnahtari)')
    // Anahtarsız çağrı kalmamalı (kuyrukta yeni anahtar üretilmesine yol açar).
    expect(tamamlaOnaysiz).not.toContain('faturaAPI.create(satisVerisi)')
  })

  it('kuyruk kaydı ilk POST ile AYNI anahtarı taşır', () => {
    expect(tamamlaOnaysiz).toContain('offlineKuyruk.ekle(satisVerisi, teslimatMetaUret(), satisAnahtari)')
  })

  it('kredi limiti onaylı deneme ayrı anahtar kullanır', () => {
    expect(tamamlaOnaysiz).toContain('${satisAnahtari}-kredi')
    expect(tamamlaOnaysiz).toContain('faturaAPI.create(krediVerisi, krediOnayAnahtari)')
  })
})

describe('Y6 — kuyruğa yazma hatası sessizce satış yutmaz', () => {
  it('kuyruk yazımı try/catch içinde ve hata bloklayıcı diyaloğa gider', () => {
    const ekleIdx = tamamlaOnaysiz.indexOf('offlineKuyruk.ekle(satisVerisi')
    const catchIdx = tamamlaOnaysiz.indexOf('kuyrukHatasiAc(satisVerisi, satisAnahtari)')
    expect(ekleIdx).toBeGreaterThan(-1)
    expect(catchIdx).toBeGreaterThan(ekleIdx)
  })

  it('sepet ve "kuyruğa alındı" mesajı yalnızca YAZIM BAŞARILIYSA', () => {
    const catchIdx = tamamlaOnaysiz.indexOf('kuyrukHatasiAc(satisVerisi, satisAnahtari)')
    const bayrakIdx = tamamlaOnaysiz.indexOf('if (kuyruklandi)')
    expect(catchIdx).toBeGreaterThan(-1)
    expect(bayrakIdx).toBeGreaterThan(catchIdx)
    // Bildirim + fiş + sepet temizliği yalnızca `if (kuyruklandi)` bloğunda.
    const basariliBlok = tamamlaOnaysiz.slice(bayrakIdx, bayrakIdx + 500)
    expect(basariliBlok).toContain('hizliSatis.cevrimdisiKuyruk')
    expect(basariliBlok).toContain('sepetiTemizle()')
  })

  it('bloklayıcı diyalog ve tekrar dene eylemi tanımlı', () => {
    expect(posKod).toContain('kuyrukHatasiDialog')
    expect(posKod).toContain('kuyrukHatasiTekrarDene')
    // Diyalog açıkken POS kısayolları susar.
    const overlay = blokBul(posScript, 'const overlayAcik = computed')
    expect(overlay).toContain('kuyrukHatasiDialog.value')
  })

  it('localStorage yazımı composable içinde korunuyor ve hata fırlatıyor', () => {
    const yaz = blokBul(kuyrukKod, 'function kuyruguYaz')
    expect(yaz).toContain('try {')
    expect(yaz).toContain('throw hata')
    expect(kuyrukKod).toContain('KUYRUK_YAZMA_HATASI')
  })
})

describe('K3 — kredi limiti kodu metne bağımlı değil', () => {
  it('POS ekranı yardımcı fonksiyonu kullanır', () => {
    expect(tamamlaOnaysiz).toContain('krediLimitiHatasiMi(e)')
    expect(tamamlaOnaysiz).not.toContain("includes('Kredi limiti')")
  })

  it('fatura formu yardımcı fonksiyonu kullanır', () => {
    expect(formKod).toContain('krediLimitiHatasiMi(err)')
    expect(formKod).not.toContain("msg.includes('Kredi limiti')")
  })

  it('yardımcı fonksiyon önce kodu, sonra metni kontrol eder', () => {
    const yardimci = readFileSync(join(KOK, 'utils/hataKodu.js'), 'utf8')
    const kodIdx = yardimci.indexOf("hataKodu(hata) === 'KREDI_LIMITI'")
    const metinIdx = yardimci.indexOf("mesaj.includes('Kredi limiti')")
    expect(kodIdx).toBeGreaterThan(-1)
    expect(metinIdx).toBeGreaterThan(kodIdx)
  })
})

describe('Satış sonrası "yeni satışa hazır" anı — sıra ve odak', () => {
  const basarili = blokBul(posScript, 'const satisBasarili =')

  it('önce anlık görüntü ve sonuç kaydı, sonra sepeti temizle', () => {
    const snapshotIdx = basarili.indexOf('sonFisOzet.value = {')
    const sonucIdx = basarili.indexOf('satisSonucunuKaydet(yanit,')
    const temizleIdx = basarili.indexOf('sepetiTemizle()')
    expect(snapshotIdx).toBeGreaterThan(-1)
    expect(sonucIdx).toBeGreaterThan(snapshotIdx)
    expect(temizleIdx).toBeGreaterThan(sonucIdx)
  })

  it('teslimat meta\'sı sepet temizlenmeden önce yakalanır', () => {
    // sepetiTemizle() seciliSofor/teslimatAdresi'ni sifirlar; meta sonradan
    // uretilirse teslimat kaydi sessizce kaybolur.
    const metaIdx = basarili.indexOf('const teslimatMeta = teslimatMetaUret()')
    const temizleIdx = basarili.indexOf('sepetiTemizle()')
    expect(metaIdx).toBeGreaterThan(-1)
    expect(temizleIdx).toBeGreaterThan(-1)
    expect(metaIdx).toBeLessThan(temizleIdx)
  })

  it('sepet temizlendikten sonra odak barkod/komut kutusuna döner', () => {
    const temizleIdx = basarili.indexOf('sepetiTemizle()')
    const nextTickIdx = basarili.indexOf('nextTick(() => {')
    const odakIdx = basarili.indexOf('odakla(barkodInputRef)')
    expect(nextTickIdx).toBeGreaterThan(temizleIdx)
    expect(odakIdx).toBeGreaterThan(nextTickIdx)
  })

  it('fiş yazdırma ve arka plan tazelemeleri UI hazır olduktan sonra çalışır', () => {
    const nextTickIdx = basarili.indexOf('nextTick(() => {')
    expect(nextTickIdx).toBeGreaterThan(-1)
    const uiSonrasi = basarili.slice(nextTickIdx)
    expect(uiSonrasi).toContain('fisiYazdir(yanit.data?.faturaNumarasi)')
    expect(uiSonrasi).toContain('teslimatKaydiniOlustur(yanit.data?.id, teslimatMeta)')
    expect(uiSonrasi).toContain('gunlukSatislariYukle()')
    expect(uiSonrasi).toContain('kasalariYukle()')
    // Otomatik yazdirma tercihi korunur.
    expect(uiSonrasi).toContain('if (otomatikYazdir.value)')
  })

  it('fiş yazdırma sepet temizlendikten sonra snapshot üzerinden çağrılır', () => {
    const temizleIdx = basarili.indexOf('sepetiTemizle()')
    const yazdirIdx = basarili.indexOf('fisiYazdir(yanit.data?.faturaNumarasi)')
    expect(temizleIdx).toBeGreaterThan(-1)
    expect(yazdirIdx).toBeGreaterThan(temizleIdx)
  })
})
