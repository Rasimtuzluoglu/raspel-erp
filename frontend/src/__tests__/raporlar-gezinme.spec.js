import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { aramaNormalize, raporlariFiltrele } from '../utils/raporKatalog.js'

/**
 * Raporlar gezinme katmanı:
 * - nav araması (Türkçe karakter duyarsız),
 * - mobilde etiketli Select ile rapor değişimi,
 * - aktif başlık + tek favori kontrolü,
 * - başlığa odak + yumuşak kaydırma.
 */

const SRC = join(process.cwd(), 'src')
const raporlar = readFileSync(join(SRC, 'views/Raporlar.vue'), 'utf8')

const ORNEK_GRUPLAR = [
  {
    key: 'finans',
    baslik: 'Finans',
    bolumler: [
      { key: 'cariKarlilik', ad: 'Cari Karlılık' },
      { key: 'kdv', ad: 'KDV Raporu' }
    ]
  },
  {
    key: 'stok',
    baslik: 'Stok & Ürün',
    bolumler: [{ key: 'urunKarlilik', ad: 'Ürün Kârlılığı' }]
  }
]

describe('Raporlar — nav araması', () => {
  it('Türkçe karakterleri katlar ve boşlukları kırpar', () => {
    expect(aramaNormalize('  Kârlılık  ')).toBe('karlilik')
    expect(aramaNormalize('ÜRÜN')).toBe('urun')
    expect(aramaNormalize('Yaşlandırma')).toBe('yaslandirma')
  })

  it('eşleşen raporları gruplarıyla döndürür, boş grupları atar', () => {
    const sonuc = raporlariFiltrele(ORNEK_GRUPLAR, 'karlilik')
    expect(sonuc).toHaveLength(2)
    expect(sonuc[0].bolumler.map((b) => b.key)).toEqual(['cariKarlilik'])
    expect(sonuc[1].bolumler.map((b) => b.key)).toEqual(['urunKarlilik'])

    expect(raporlariFiltrele(ORNEK_GRUPLAR, 'kdv')).toHaveLength(1)
    expect(raporlariFiltrele(ORNEK_GRUPLAR, 'yok-boyle-rapor')).toEqual([])
    expect(raporlariFiltrele(ORNEK_GRUPLAR, '   ')).toBe(ORNEK_GRUPLAR)
  })

  it('arama girdisi nav içinde ve filtreli listeye bağlı', () => {
    expect(raporlar).toMatch(/v-model="raporArama"/)
    expect(raporlar).toMatch(/:placeholder="t\('raporlar\.raporAra'\)"/)
    expect(raporlar).toMatch(/const filtreliNavGruplari = computed\(\(\) => raporlariFiltrele\(RAPOR_NAV_GRUPLARI\.value, raporArama\.value\)\)/)
    expect(raporlar).toMatch(/v-for="g in filtreliNavGruplari"/)
    expect(raporlar).toMatch(/role="navigation"[\s\S]{0,80}:aria-label="t\('raporlar\.raporKatalogu'\)"/)
  })
})

describe('Raporlar — mobil rapor seçimi', () => {
  it('etiketli Select genel bakışı ve raporları listeler', () => {
    expect(raporlar).toMatch(/<label for="rapor-sec">\{\{ t\('raporlar\.raporSec'\) \}\}<\/label>/)
    // Select "Genel Bakış" + 10 raporu tek listede sunar; seçim state'i
    // genelBakis ile aktifSekme arasında eşlenir (mobilSecim).
    expect(raporlar).toMatch(/<Select[\s\S]{0,160}v-model="mobilSecim"/)
    expect(raporlar).toMatch(/:options="MOBIL_SECENEKLER"[\s\S]{0,80}option-label="ad"[\s\S]{0,40}option-value="index"/)
    expect(raporlar).toMatch(/const MOBIL_SECENEKLER = computed\(\(\) => \[\s*\{\s*key: 'genelBakis'/)
  })

  it('1023px altında nav gizlenir, Select görünür', () => {
    const mobil = raporlar.slice(raporlar.indexOf('@media (max-width: 1023px)'))
    expect(mobil).toMatch(/\.raporlar-nav \{\s*display: none;/)
    expect(mobil).toMatch(/\.rapor-mobil-secim \{\s*display: block;/)
  })
})

describe('Raporlar — tek başlık, tek favori', () => {
  it('aktif rapor başlığı ve açıklaması katalogdan gelir', () => {
    expect(raporlar).toMatch(/const aktifRapor = computed\(\(\) => RAPOR_SEKMELERI\.value\[aktifSekme\.value\]/)
    expect(raporlar).toMatch(/raporAciklama\.\$\{aktifRapor\.key\}Metni/)
  })

  it('favori yıldızı yalnızca içerik başlığında; nav/sekme/toolbar kopyası yok', () => {
    // Şablonda tek favori tıklama noktası.
    expect((raporlar.match(/@click="raporFavoriDegistir/g) || []).length).toBe(1)
    // Eski nav yıldızı ve sekme başlığı şeridi kaldırıldı.
    expect(raporlar).not.toMatch(/raporlar-nav-yildiz/)
    expect(raporlar).not.toMatch(/rapor-sekme-baslik/)
    // Nav öğesinde yıldız ikonu yok (yalnızca rapor ikonu).
    expect(raporlar).toMatch(/<span>\{\{ b\.ad \}\}<\/span>\s*<\/button>/)
  })

  it('tek favori butonu aria-pressed ve durum duyurur', () => {
    expect(raporlar).toMatch(/class="rapor-favori"[\s\S]{0,260}:aria-pressed="raporFavori\(aktifRapor\.key\)/)
    expect(raporlar).toMatch(/:aria-label="raporFavori\(aktifRapor\.key\) \? t\('raporlar\.favoridenCikar'\) : t\('raporlar\.favorilereEkle'\)"/)
  })
})

describe('Raporlar — bölüm değişiminde odak', () => {
  it('başlığa odaklanır ve hareket azaltma tercihine uyarak kaydırır', () => {
    expect(raporlar).toMatch(/ref="baslikEl"/)
    expect(raporlar).toMatch(/await nextTick\(\)/)
    expect(raporlar).toMatch(/el\.focus\?\.\(\{ preventScroll: true \}\)/)
    expect(raporlar).toMatch(/scrollIntoView\?\./)
    expect(raporlar).toMatch(/prefers-reduced-motion: reduce/)
  })
})
