import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Bos durum + baslik kapsami sozlesmesi.
 * - FiyatListesi / BankaMutabakat / Uretim: bos listede tutarli EmptyState + CTA
 * - Kategoriler: ListeDurumu + eylem etiketi korunur
 * - FaturaDetay / YetkiReddi: tek ve erisilebilir h1 hiyerarsisi
 * - Giris / Hizli Satis gibi ozel ekranlar kendi basliklarini korur.
 */
const SRC = join(process.cwd(), 'src')
const oku = (...yol) => readFileSync(join(SRC, ...yol), 'utf8')

describe('Bos durum ve PageHeader kapsami', () => {
  it('FiyatListesi bos durumda birincil CTA ile EmptyState sunar', () => {
    const kaynak = oku('views', 'FiyatListesi.vue')
    expect(kaynak).toContain('<EmptyState')
    expect(kaynak).toMatch(/<EmptyState[\s\S]*?fiyatListesi\.empty[\s\S]*?:action-label="t\('fiyatListesi\.yeniFiyat'\)"[\s\S]*?@action="dialogAc\(\)"/)
    expect(kaynak).toContain("import EmptyState from '../components/EmptyState.vue'")
  })

  it('BankaMutabakat bos durumunda yetkiye duyarli yukleme CTA sunar', () => {
    const kaynak = oku('views', 'BankaMutabakat.vue')
    expect(kaynak).toMatch(/<EmptyState[\s\S]*?bankaMutabakat\.empty[\s\S]*?bankaMutabakat\.hesapOzetiYukle[\s\S]*?@action="dosyaSec"/)
    expect(kaynak).toContain('const dosyaSec = ()')
    expect(kaynak).toContain("import EmptyState from '../components/EmptyState.vue'")
  })

  it('Uretim mobil emir bos durumu masaustu gibi CTA sunar', () => {
    const kaynak = oku('views', 'Uretim.vue')
    expect(kaynak).toMatch(/<EmptyState[\s\S]*?emirFiltreVar \? t\('uretim\.emirFiltreYok'\) : t\('uretim\.emirYok'\)[\s\S]*?:action-label="t\('uretim\.yeniEmir'\)"[\s\S]*?@action="emirDialogAc\(\)"/)
  })

  it('Kategoriler liste bos durumunda ListeDurumu + eylem etiketi kullanir', () => {
    const kaynak = oku('views', 'Kategoriler.vue')
    expect(kaynak).toContain('<ListeDurumu')
    expect(kaynak).toMatch(/:eylem-etiketi="filtreVar \? '' : t\('kategoriler\.yeniKategori'\)"/)
    expect(kaynak).toMatch(/@eylem="yeniAc\(\)"/)
  })

  it('FaturaFormEkrani kalem bos durumu kompakt ve hizli ekleme CTA korunur', () => {
    const kalemler = oku('components', 'FaturaKalemleri.vue')
    expect(kalemler).toContain('kalem-yok-tablo')
    expect(kalemler).toMatch(/data-test="fatura-kalem-hizli-ekle"|<Button[\s\S]*?faturaKalemleri\.ekle/)
  })

  it('FaturaDetay tek h1 kullanir ve fatura turu basligi h1 degildir', () => {
    const kaynak = oku('views', 'FaturaDetay.vue')
    expect(kaynak).toContain('<h1 class="detay-baslik">')
    expect(kaynak).toContain('{{ sayfaBasligi }}')
    expect(kaynak).not.toMatch(/<h1>\{\{ fatura\.tur/)
    expect(kaynak).toContain('class="fatura-tur-baslik"')
    expect(kaynak).toContain("t('rotaBasliklari.faturaDetayi')")
  })

  it('YetkiReddi erisilebilir h1 iliskisi ve dekoratif ikon icerir', () => {
    const kaynak = oku('views', 'YetkiReddi.vue')
    expect(kaynak).toContain('aria-labelledby="yetki-reddi-baslik"')
    expect(kaynak).toMatch(/<h1 id="yetki-reddi-baslik">/)
    expect(kaynak).toMatch(/class="pi pi-lock hata-icon"[\s\S]*?aria-hidden="true"/)
  })

  it('Giris ve Hizli Satis ozel ekran basliklarini (PageHeader zorlamadan) korur', () => {
    const girisKarti = oku('components', 'GirisFormKarti.vue')
    expect(girisKarti).toContain('<h1 class="gk-baslik">')
    const hizliSatis = oku('views', 'HizliSatis.vue')
    expect(hizliSatis).toContain('<h1 class="product-baslik">')
    expect(hizliSatis).not.toContain('<PageHeader')
  })
})
