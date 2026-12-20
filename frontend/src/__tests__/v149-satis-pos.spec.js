import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * v1.49.0 - Satis & Hizli Satis (POS) paketi kaynak sozlesmesi.
 *
 * Davranissal kurallar composable/bilesen testlerinde sabitlenir
 * (`useOdemeTenderlari`, `usePosOdemeTender`, `usePosFavoriler`,
 * `OdemeTenderListesi`, `PosIadeDegisimDialog`, backend `FaturaServiceTest`).
 * Bu dosya, ozelliklerin ilgili ekranlara gercekten baglandigini dogrular.
 */

const KOK = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(KOK, p), 'utf8')

const hizliSatis = oku('views/HizliSatis.vue')
const satis = oku('views/Satis.vue')
const overlay = oku('components/PosOdemeOverlay.vue')
const kisayollar = oku('composables/usePosKisayollar.js')

describe('v1.49 - Hizli Satis (POS) baglantilari', () => {
  it('karma odeme tender listesi overlay ve view arasinda baglidir', () => {
    expect(overlay).toContain('OdemeTenderListesi')
    expect(overlay).toContain('karma-baslat')
    expect(hizliSatis).toContain(':tender-kullan="tenderKullaniliyor"')
    expect(hizliSatis).toContain('@tender-ekle="tenderEkleVeyaBaslat"')
    expect(hizliSatis).toContain('@tender-guncelle="tenderGuncelle"')
    expect(hizliSatis).toContain('@tender-kalan-aktar="tenderKalanAktar"')
    expect(hizliSatis).toContain('satisVerisi.odemeler = tenderOdemeSatirlari.value')
  })

  it('sepet parklari kalici depoya baglanir', () => {
    expect(hizliSatis).toContain('POS_PARK_MAGAZA')
    expect(hizliSatis).toContain('usePosSepetParklari({ maks: 5, depo: parkDeposu })')
    expect(hizliSatis).toContain('sepetParklariYukle()')
  })

  it('favori urun tuslari ve Alt+1..9 kisayolu baglidir', () => {
    expect(hizliSatis).toContain('PosFavoriGrid')
    expect(hizliSatis).toContain('usePosFavoriler')
    expect(hizliSatis).toContain('POS_FAVORI_MAGAZA')
    expect(hizliSatis).toContain('favoriKisayolu')
    expect(hizliSatis).toContain('@favori-toggle="favoriDegistir(u)"')
    expect(kisayollar).toContain('favoriKisayollari')
    expect(kisayollar).toContain('c.favoriKisayolu(Number(e.key))')
  })

  it('gunluk satis listesinden POS ici iade/degisim baslatilir', () => {
    expect(hizliSatis).toContain('PosIadeDegisimDialog')
    expect(hizliSatis).toContain('@iade-degisim="iadeDegisimAc"')
    expect(hizliSatis).toContain('@tamamlandi="iadeDegisimTamamlandi"')
    expect(oku('components/PosBugunkuSatislarDialog.vue')).toContain('iade-degisim')
    expect(oku('components/PosBugunkuSatislarDialog.vue')).toContain('filtreliSatislar')
  })
})

describe('v1.49 - Satis (B2B) ekrani baglantilari', () => {
  it('paylasilan coklu odeme tender listesi kullanilir', () => {
    expect(satis).toContain('useOdemeTenderlari')
    expect(satis).toContain('OdemeTenderListesi')
    expect(satis).toContain('odemeler: tenderOdemeSatirlari.value')
    expect(satis).toContain("izinliYontemler: ['NAKIT', 'KART', 'HAVALE', 'VERESIYE']")
  })

  it('taksit/vade alanlari ve backend alanlari gonderilir', () => {
    expect(satis).toContain('taksitKurum')
    expect(satis).toContain('taksitSayisi')
    expect(satis).toContain('vadeTarihi')
    expect(satis).toContain("odemeYontemi.value === 'TAKSIT'")
    expect(satis).toContain("odemeYontemi.value === 'VERESIYE'")
  })

  it('kampanya / kupon / hediye ceki / sadakat / degisim kredisi ortak motordan gelir', () => {
    expect(satis).toContain('usePosKampanya')
    expect(satis).toContain('PosYoneticiOnayDialog')
    expect(satis).toContain('faturaAlanlari()')
    expect(satis).toContain('sadakatKullanPuan')
    expect(satis).toContain('degisimKredisiUygulanan')
    expect(satis).toContain('degisimKrediId')
    expect(satis).toContain('yoneticiOnayGonder')
  })

  it('barkod/arama kutusu, otomatik taslak ve TASLAK kaydetme baglidir', () => {
    expect(satis).toContain('satis-barkod')
    expect(satis).toContain('barkodAramaEnter')
    expect(satis).toContain('localStorage.setItem(')
    expect(satis).toContain('TASLAK_ANAHTARI')
    expect(satis).toContain('satisTaslakKaydet')
    expect(satis).toContain("durum: 'TASLAK'")
    expect(satis).toContain('taslakGeriYukle')
  })
})
