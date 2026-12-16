import { describe, it, expect } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

/**
 * Faz 4 — Raporlar ve Muhasebe grafikleri (kaynak tabanli dogrulama):
 * tema duyarli palet, kisa eksen tutarlari, yerel ay etiketi, bos veri
 * gizleme ve mobil yerlesim.
 */

const SRC = join(process.cwd(), 'src')
const oku = (p) => readFileSync(join(SRC, p), 'utf8')

const raporlar = oku('views/Raporlar.vue')
const muhasebe = oku('views/Muhasebe.vue')

describe('Faz 4 — grafik tema uyumu', () => {
  it('Raporlar grafik verisi ve secenekleri tema paletine bagli computed', () => {
    expect(raporlar).toMatch(/const \{ palet, lejant, renkler \} = useChartTema\(\)/)
    expect(raporlar).toMatch(/const barOpt = computed\(\(\) => \{/)
    expect(raporlar).toMatch(/const doughnutOpt = computed\(\(\) => \(\{/)
    expect(raporlar).toMatch(/backgroundColor: liste\.map\(\(x\) => \(\(Number\(x\.net\) \|\| 0\) < 0 \? renkler\.value\.kirmizi : renkler\.value\.yesil\)\)/)
    expect(raporlar).toContain('backgroundColor: [renkler.value.mavi, renkler.value.amber]')
    expect(raporlar).toMatch(/legend: lejant\(\)/)
    expect(raporlar).toContain('backgroundColor: paletDeger.yuzey')
    expect(raporlar).toMatch(/grid: \{ color: paletDeger\.izgara \}/)
    expect(raporlar).toMatch(/ticks: \{\s*color: paletDeger\.metin,/)
  })

  it('Muhasebe grafik verisi ve secenekleri tema paletine bagli computed', () => {
    expect(muhasebe).toMatch(/const \{ palet, lejant, renkler \} = useChartTema\(\)/)
    expect(muhasebe).toMatch(/const bilancoOptions = computed\(\(\) => \(\{/)
    expect(muhasebe).toMatch(/const karZararOptions = computed\(\(\) => \{/)
    expect(muhasebe).toContain('renkler.value.mavi')
    expect(muhasebe).toContain('renkler.value.yesil')
    expect(muhasebe).toMatch(/legend: lejant\(\)/)
    expect(muhasebe).toContain('backgroundColor: paletDeger.yuzey')
    expect(muhasebe).toMatch(/grid: \{ color: paletDeger\.izgara \}/)
  })

  it('eksenler kisa tutar, tooltip ve ozet tam tutar bicimini korur', () => {
    expect(raporlar).toMatch(/formatCompactPara\([^\n]*\{ sembol: false \}\)/)
    expect(muhasebe).toMatch(/formatCompactPara\([^\n]*\{ sembol: false \}\)/)
    expect(raporlar).not.toMatch(/callback: \(v\) => formatCurrency\(v\)/)
    expect(raporlar).toContain('formatPara(dovizCevir(v), paraBirimi.value)')
    expect(muhasebe).toMatch(/formatPara\(ctx\.raw \|\| 0, 'TRY'\)/)
  })

  it('gelir-gider x ekseni ham ISO ay yerine yerel kisa ay kullanir', () => {
    expect(raporlar).toContain('formatAyKisa')
    expect(raporlar).not.toMatch(/labels: liste\.map\(\(x\) => x\.ay\)/)
    expect(raporlar).toMatch(/const aylikEtiketler = \(liste\) =>/)
    expect(raporlar).toMatch(/yillar\.size > 1/)
  })

  it('grafik bilesenleri tema duyarli seceneklere bagli', () => {
    expect(raporlar).toContain(':options="barOpt"')
    expect(raporlar).toContain(':options="doughnutOpt"')
    expect(muhasebe).toContain(':options="bilancoOptions"')
    expect(muhasebe).toContain(':options="karZararOptions"')
  })

  it('bos veya sifir veride grafik gizlenir', () => {
    expect(raporlar).toMatch(/v-if="ggGrafikVar"/)
    expect(raporlar).toMatch(/v-if="ckGrafikVar"/)
    expect(muhasebe).toMatch(/v-if="bilancoGrafikVar"/)
    expect(muhasebe).toMatch(/v-if="karZararGrafikVar"/)
    expect(raporlar).toMatch(/const ggGrafikVar = computed\(\(\) => ggChartData\.value\.labels\.length > 0\)/)
    expect(raporlar).toMatch(/const ckGrafikVar = computed\(\(\) => ckChartData\.value\.labels\.length > 0\)/)
    expect(muhasebe).toMatch(/const bilancoGrafikVar = computed\(\(\) =>[\s\S]*\(Number\(v\) \|\| 0\) !== 0/)
    expect(muhasebe).toMatch(/const karZararGrafikVar = computed\(\(\) =>[\s\S]*\(Number\(v\) \|\| 0\) !== 0/)
  })

  it('baslik sirasi erisilebilir (finansal bolum basliklari h2)', () => {
    expect(muhasebe).toMatch(/<h2 class="finansal-baslik">/)
    expect(muhasebe).not.toMatch(/<h3/)
  })

  it('mobilde grafik kaplari tasmaz', () => {
    expect(raporlar).toMatch(/@media \(max-width: 640px\)[\s\S]*\.rapor-grafik-daire \{[\s\S]*height: 260px/)
    expect(muhasebe).toMatch(/@media \(max-width: 768px\)[\s\S]*\.grafik-kutu \{[\s\S]*padding: var\(--space-4\)/)
  })
})
