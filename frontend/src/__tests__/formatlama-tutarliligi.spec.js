import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const SRC = join(process.cwd(), 'src')
const oku = (...parca) => readFileSync(join(SRC, ...parca), 'utf8')

describe('Biçimlendirme tutarlılığı — sabit tr-TR / literal TL kalmadı', () => {
  it('KpiKart yüzde/sayı için ortak yardımcıları kullanır', () => {
    const kpi = oku('components', 'KpiKart.vue')
    expect(kpi).toContain("formatYuzde(deger, { maksimumBasamak: 1 })")
    expect(kpi).toContain('formatSayi(Math.round(deger), { maximumFractionDigits: 0 })')
    expect(kpi).toContain("formatYuzde(sayi, { isaret: true, maksimumBasamak: 1 })")
    expect(kpi).not.toContain("toLocaleString('tr-TR'")
    expect(kpi).not.toContain('toFixed(1)')
    expect(kpi).toContain("common.kritik")
  })

  it('FinansOzetBandi yuzde bicimlerini formatYuzde uzerinden uretir', () => {
    const finans = oku('components', 'dashboard', 'kokpit', 'FinansOzetBandi.vue')
    expect(finans).toContain('formatYuzde(')
    expect(finans).not.toContain("toLocaleString('tr-TR'")
    expect(finans).not.toContain('toFixed(1)')
  })

  it('KokpitAkis tarih bicimini formatDate ile aktif dile baglar', () => {
    const akis = oku('components', 'dashboard', 'kokpit', 'KokpitAkis.vue')
    expect(akis).toContain("import { formatDate, formatPara } from '../../../utils/format.js'")
    expect(akis).toContain('return formatDate(zaman)')
    expect(akis).not.toContain("toLocaleDateString('tr-TR')")
  })

  it('BankaMutabakat, QuickSearch ve Faturalar sabit tr-TR / literal TL kullanmaz', () => {
    const banka = oku('views', 'BankaMutabakat.vue')
    expect(banka).not.toContain("Intl.NumberFormat('tr-TR'")
    expect(banka).toContain("formatPara(v ?? 0, 'TRY')")
    expect(banka).toContain('formatYuzde(')

    const qs = oku('components', 'QuickSearch.vue')
    expect(qs).not.toContain("new Intl.NumberFormat('tr-TR', { style: 'currency'")
    expect(qs).toContain("formatPara(v ?? 0, 'TRY')")

    const fatura = oku('views', 'Faturalar.vue')
    expect(fatura).not.toContain("+ ' TL'")
    expect(fatura).not.toContain("toLocaleString('tr-TR'")
    expect(fatura).toContain("formatPara(fatura.genelToplam, 'TRY')")
    expect(fatura).toContain("formatTarihSaat(f.sonYazdirmaTarihi, '')")
  })
})

describe('Kontrast — aksan metin/ikon tokenı', () => {
  it('style bloklarında tam color: var(--accent) kalmadı; border/background değişmedi', () => {
    const dosyalar = [
      ['assets', 'app.css'],
      ['components', 'KpiKart.vue'],
      ['components', 'AppSidebar.vue'],
      ['views', 'Raporlar.vue'],
      ['views', 'Satis.vue']
    ]
    for (const parca of dosyalar) {
      const icerik = oku(...parca)
      const stil = parca[1].endsWith('.css')
        ? icerik
        : [...icerik.matchAll(/<style[^>]*>([\s\S]*?)<\/style>/g)].map((m) => m[1]).join('\n')
      expect(stil, parca.join('/')).not.toMatch(/(^|[;{\s])color\s*:\s*var\(--accent\)(\s*!important)?/m)
    }
    const appCss = oku('assets', 'app.css')
    expect(appCss).toMatch(/--accent-text:\s*#5eead4/)
    expect(appCss).toMatch(/\.metin-vurgu\s*\{[^}]*color:\s*var\(--accent-text\)/)
  })

  it('accent-color ve border-color gibi diğer özellikler korunur', () => {
    expect(oku('views', 'YetkiYonetimi.vue')).toContain('accent-color: var(--accent);')
    expect(oku('views', 'Donemler.vue')).toContain('border-color: var(--accent);')
    expect(oku('views', 'Kasa.vue')).toMatch(/\.kasa-card\.active\s*\{[^}]*border-color:\s*var\(--accent\)/)
  })
})
