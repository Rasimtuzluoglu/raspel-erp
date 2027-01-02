import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import i18n from '../../i18n.js'
import { formatCompactPara } from '../../utils/format.js'
import BuyukGrafik from '../dashboard/kokpit/BuyukGrafik.vue'

const mountGrafik = (props = {}) => mount(BuyukGrafik, {
  global: { plugins: [i18n] },
  props: {
    etiketler: ['Oca', 'Şub', 'Mar'],
    seriler: [
      { ad: 'Ciro', degerler: [1000, 2000, 1500], renk: 'var(--accent)' },
      { ad: 'Kâr', degerler: [200, 500, 300], renk: 'var(--success)' }
    ],
    yukseklik: 190,
    paraBirimi: 'TRY',
    ariaLabel: 'Test grafik',
    dataTest: 'test-grafik',
    ...props
  }
})

describe('BuyukGrafik', () => {
  it('cizgi serilerini, eksen etiketlerini ve legendi gosterir', () => {
    const wrapper = mountGrafik()

    expect(wrapper.attributes('data-test')).toBe('test-grafik')
    expect(wrapper.attributes('aria-label')).toBe('Test grafik')
    expect(wrapper.find('svg').exists()).toBe(true)
    expect(wrapper.findAll('polyline')).toHaveLength(2)
    expect(wrapper.findAll('.buyuk-grafik-y-etiket')).toHaveLength(5)
    expect(wrapper.findAll('.buyuk-grafik-x span')).toHaveLength(3)
    expect(wrapper.text()).toContain('Ciro')
    expect(wrapper.text()).toContain('Kâr')
  })

  it('bar tipinde her seri icin cubuk cizer ve ekseni sifirdan baslatir', () => {
    const wrapper = mountGrafik({ tip: 'bar' })

    expect(wrapper.findAll('rect[fill="currentColor"]')).toHaveLength(6)
    expect(wrapper.findAll('polyline')).toHaveLength(0)
    const yEtiketleri = wrapper.findAll('.buyuk-grafik-y-etiket').map((el) => el.text())
    expect(yEtiketleri.at(-1)).toBe(formatCompactPara(0, 'TRY'))
  })

  it('x ekseninde ilk ve son etiketi kenarlara hizalar', () => {
    const wrapper = mountGrafik()

    const etiketler = wrapper.findAll('.buyuk-grafik-x span')
    expect(etiketler[0].classes()).toContain('buyuk-grafik-x--ilk')
    expect(etiketler.at(-1).classes()).toContain('buyuk-grafik-x--son')
  })

  it('sifir cizgisi ve hedef bandi cizer', () => {
    const wrapper = mountGrafik({
      tip: 'line',
      seriler: [{ ad: 'Projeksiyon', degerler: [-1000, 0, 2000], renk: 'var(--info)', dolgu: true }],
      hedefBand: { alt: 0, ust: 500 },
      sifirCizgisi: true
    })

    expect(wrapper.find('.buyuk-grafik-bant').exists()).toBe(true)
    expect(wrapper.find('.buyuk-grafik-sifir').exists()).toBe(true)
    expect(wrapper.find('polygon').exists()).toBe(true)
  })

  it('uzerine gelinen noktada tooltip gosterir', async () => {
    const wrapper = mountGrafik()

    const vuruslar = wrapper.findAll('rect[fill="transparent"]')
    await vuruslar[1].trigger('mouseenter')

    const ipucu = wrapper.find('.buyuk-grafik-ipucu')
    expect(ipucu.exists()).toBe(true)
    expect(ipucu.text()).toContain('Şub')
    expect(ipucu.text()).toContain('Ciro')
  })

  it('y ekseni etiketleri tek satirda kalir, para birimli kisa bicim ve yuvarlak tik degerleri kullanir', () => {
    const wrapper = mountGrafik({
      etiketler: ['Oca'],
      seriler: [{ ad: 'Ciro', degerler: [417500], renk: 'var(--accent)' }],
      yTikSayisi: 2
    })
    const etiketler = wrapper.findAll('.buyuk-grafik-y-etiket').map((el) => el.text())
    // Tek degerli seride eksen sifirdan baslar; 417.500 -> yuvarlak 500 B tiki.
    expect(etiketler).toEqual([
      formatCompactPara(500000, 'TRY'),
      formatCompactPara(0, 'TRY')
    ])
    expect(etiketler.join(' | ')).toContain('B ₺')

    const kaynak = readFileSync(
      join(process.cwd(), 'src/components/dashboard/kokpit/BuyukGrafik.vue'),
      'utf8'
    )
    const yBlok = kaynak.match(/\.buyuk-grafik-y\s*\{[^}]*\}/)?.[0] || ''
    expect(yBlok).toContain('white-space: nowrap')
  })

  it('negatif degerli serilerde de yuvarlak tikler ve sifir tiki uretir', () => {
    const wrapper = mountGrafik({
      etiketler: ['Oca', 'Şub', 'Mar'],
      seriler: [{ ad: 'Kâr', degerler: [-1200, 300, 800], renk: 'var(--success)' }],
      yTikSayisi: 5,
      sifirCizgisi: true
    })
    const etiketler = wrapper.findAll('.buyuk-grafik-y-etiket').map((el) => el.text())
    expect(etiketler).toEqual(
      [2000, 1000, 0, -1000, -2000].map((deger) => formatCompactPara(deger, 'TRY'))
    )
    expect(etiketler).toContain(formatCompactPara(0, 'TRY'))
    expect(wrapper.find('.buyuk-grafik-sifir').exists()).toBe(true)
  })

  it('etiketAdimi ile x ekseni etiketleri seyreltilir (30 noktali trend)', () => {
    const etiketler = Array.from({ length: 30 }, (_, i) => `G${i + 1}`)
    const seriler = [{ ad: 'Seri', degerler: etiketler.map((_, i) => i + 1), renk: 'var(--accent)' }]

    const tam = mountGrafik({ etiketler, seriler })
    const gorunurTam = tam.findAll('.buyuk-grafik-x span').filter((s) => !s.classes().includes('buyuk-grafik-x--gizli'))
    // Otomatik mod 30 noktada ~10 etiket hedefler; son etikete bir adimdan
    // yakin olan ara tik cakismayi onlemek icin gizlenir.
    expect(gorunurTam).toHaveLength(10)
    expect(gorunurTam.map((s) => s.text())).toEqual([
      'G1', 'G4', 'G7', 'G10', 'G13', 'G16', 'G19', 'G22', 'G25', 'G30'
    ])
    expect(gorunurTam[0].classes()).not.toContain('buyuk-grafik-x--gizli')
    expect(gorunurTam.at(-1).text()).toBe('G30')

    const seyrek = mountGrafik({ etiketler, seriler, etiketAdimi: 10 })
    const gorunurSeyrek = seyrek.findAll('.buyuk-grafik-x span').filter((s) => !s.classes().includes('buyuk-grafik-x--gizli'))
    expect(gorunurSeyrek).toHaveLength(4)
    expect(gorunurSeyrek.map((s) => s.text())).toEqual(['G1', 'G11', 'G21', 'G30'])
  })

  it('dar grafikte 13-20 noktada otomatik etiket adimi en az 3 kalir', () => {
    const etiketler = Array.from({ length: 16 }, (_, i) => `G${i + 1}`)
    const seriler = [{ ad: 'Seri', degerler: etiketler.map((_, i) => i + 1), renk: 'var(--accent)' }]

    const wrapper = mountGrafik({ etiketler, seriler })
    const gorunur = wrapper.findAll('.buyuk-grafik-x span').filter((s) => !s.classes().includes('buyuk-grafik-x--gizli'))
    expect(gorunur.map((s) => s.text())).toEqual(['G1', 'G4', 'G7', 'G10', 'G13', 'G16'])
  })

  it('cizgi grafiginde ilk/son nokta ic boslukla cizilir ve vurus alanlari noktalarla hizalanir', () => {
    const wrapper = mountGrafik()
    const noktalar = wrapper.find('polyline').attributes('points').split(' ')
    const ilkX = parseFloat(noktalar[0].split(',')[0])
    const sonX = parseFloat(noktalar.at(-1).split(',')[0])
    expect(ilkX).toBeGreaterThan(0)
    expect(sonX).toBeLessThan(100)

    const alanlar = wrapper.findAll('rect[fill="transparent"]')
    const x = alanlar.map((a) => parseFloat(a.attributes('x')))
    const w = alanlar.map((a) => parseFloat(a.attributes('width')))
    // Noktalar %4, %50, %96 -> vurus sinirlari 0, 27, 73, 100.
    expect(x[0]).toBeCloseTo(0, 1)
    expect(x[1]).toBeCloseTo(27, 1)
    expect(w[1]).toBeCloseTo(46, 1)
    expect(x[1] + w[1] / 2).toBeCloseTo(50, 1)
    expect(x[2] + w[2]).toBeCloseTo(100, 1)
  })

  it('tooltip tam tarih, seri bilgisi ve ek aciklama satirini gosterir', async () => {
    const wrapper = mountGrafik({
      tamEtiketler: ['1 Ocak 2026', '2 Kasım 2026', '1 Mart 2026'],
      aciklamalar: ['', '5 fatura', '']
    })
    const vuruslar = wrapper.findAll('rect[fill="transparent"]')
    await vuruslar[1].trigger('mouseenter')

    const ipucu = wrapper.find('.buyuk-grafik-ipucu')
    expect(ipucu.text()).toContain('2 Kasım 2026')
    expect(ipucu.text()).not.toContain('Şub')
    expect(ipucu.text()).toContain('Ciro')
    expect(ipucu.find('.buyuk-grafik-ipucu-aciklama').text()).toBe('5 fatura')

    // tamEtiketler/aciklamalar verilmezse kisa etikete duser ve ek satir cizilmez.
    const yedek = mountGrafik()
    await yedek.findAll('rect[fill="transparent"]')[1].trigger('mouseenter')
    expect(yedek.find('.buyuk-grafik-ipucu').text()).toContain('Şub')
    expect(yedek.find('.buyuk-grafik-ipucu-aciklama').exists()).toBe(false)
  })

  it('yTikSayisi ile eksen tik sayisini ayarlar (varsayilan 5)', () => {
    expect(mountGrafik().findAll('.buyuk-grafik-y-etiket')).toHaveLength(5)
    expect(mountGrafik({ yTikSayisi: 3 }).findAll('.buyuk-grafik-y-etiket')).toHaveLength(3)
  })

  it('sonEtiket ile son deger balonu ve noktasini gosterir; dolgu gradyani tanimlidir', () => {
    const wrapper = mountGrafik({
      sonEtiket: true,
      seriler: [{ ad: 'Projeksiyon', degerler: [100, 200, -50], renk: 'var(--danger)', dolgu: true }]
    })

    expect(wrapper.find('.buyuk-grafik-son-etiket').text()).toContain('50,00')
    expect(wrapper.find('.buyuk-grafik-son-nokta').exists()).toBe(true)
    expect(wrapper.find('linearGradient').exists()).toBe(true)
    expect(wrapper.find('polygon').attributes('fill')).toContain('url(#')

    const riskli = mountGrafik({ sonEtiket: true, sonEtiketRiskli: true })
    expect(riskli.find('.buyuk-grafik-son-etiket').classes()).toContain('buyuk-grafik-son-etiket--risk')
  })

  it('son etiket yukselen veya esit seride ustte, dusen seride altta konumlanir', () => {
    const yukselen = mountGrafik({
      sonEtiket: true,
      etiketler: ['Oca', 'Şub', 'Mar'],
      seriler: [{ ad: 'Ciro', degerler: [100, 200, 250], renk: 'var(--accent)' }]
    })
    expect(yukselen.find('.buyuk-grafik-son-etiket').classes()).toContain('buyuk-grafik-son-etiket--ust')
    expect(yukselen.find('.buyuk-grafik-son-etiket').classes()).not.toContain('buyuk-grafik-son-etiket--alt')
    // Nokta yine son noktanin uzerinde kalir (etiket noktayi degistirmez).
    expect(yukselen.find('.buyuk-grafik-son-nokta').exists()).toBe(true)

    const esit = mountGrafik({
      sonEtiket: true,
      etiketler: ['Oca', 'Şub', 'Mar', 'Nis'],
      seriler: [{ ad: 'Ciro', degerler: [100, 300, 200, 200], renk: 'var(--accent)' }]
    })
    expect(esit.find('.buyuk-grafik-son-etiket').classes()).toContain('buyuk-grafik-son-etiket--ust')

    const dusen = mountGrafik({
      sonEtiket: true,
      etiketler: ['Oca', 'Şub', 'Mar'],
      seriler: [{ ad: 'Ciro', degerler: [100, 300, 200], renk: 'var(--accent)' }]
    })
    expect(dusen.find('.buyuk-grafik-son-etiket').classes()).toContain('buyuk-grafik-son-etiket--alt')
    expect(dusen.find('.buyuk-grafik-son-etiket').classes()).not.toContain('buyuk-grafik-son-etiket--ust')

    // Tek noktali seride yukselis karsilastirmasi yok: ustte kalir.
    const tek = mountGrafik({
      sonEtiket: true,
      etiketler: ['Oca'],
      seriler: [{ ad: 'Ciro', degerler: [150], renk: 'var(--accent)' }]
    })
    expect(tek.find('.buyuk-grafik-son-etiket').classes()).toContain('buyuk-grafik-son-etiket--ust')
  })

  it('kenardaki son noktada etiket tasmasin diye yon ters cevrilir', () => {
    // Yukselen seride son deger tepeye yakin -> ust yerine alt.
    const tepede = mountGrafik({
      sonEtiket: true,
      etiketler: ['Oca', 'Şub', 'Mar'],
      seriler: [{ ad: 'Ciro', degerler: [100, 100, 1000], renk: 'var(--accent)' }]
    })
    const tepeEtiket = tepede.find('.buyuk-grafik-son-etiket')
    expect(tepeEtiket.classes()).toContain('buyuk-grafik-son-etiket--alt')
    expect(tepeEtiket.classes()).not.toContain('buyuk-grafik-son-etiket--ust')
    expect(parseFloat(tepeEtiket.attributes('style').match(/top:\s*([\d.]+)%/)[1])).toBeLessThanOrEqual(20)

    // Dusen seride son deger dibe yakin -> alt yerine ust.
    const dipte = mountGrafik({
      sonEtiket: true,
      etiketler: ['Oca', 'Şub', 'Mar'],
      seriler: [{ ad: 'Ciro', degerler: [1000, 1000, 0], renk: 'var(--accent)' }]
    })
    const dipEtiket = dipte.find('.buyuk-grafik-son-etiket')
    expect(dipEtiket.classes()).toContain('buyuk-grafik-son-etiket--ust')
    expect(dipEtiket.classes()).not.toContain('buyuk-grafik-son-etiket--alt')
  })

  it('riskli son etiket sinifi yon sinifiyla birlikte korunur', () => {
    const riskli = mountGrafik({
      sonEtiket: true,
      sonEtiketRiskli: true,
      etiketler: ['Oca', 'Şub', 'Mar'],
      seriler: [{ ad: 'Projeksiyon', degerler: [100, 300, 200], renk: 'var(--danger)' }]
    })
    const etiket = riskli.find('.buyuk-grafik-son-etiket')
    expect(etiket.classes()).toContain('buyuk-grafik-son-etiket--risk')
    expect(etiket.classes()).toContain('buyuk-grafik-son-etiket--alt')

    // Riskli zemin opak olmali (kart zemini + soft ton); yarim saydam tek katman yok.
    const kaynak = readFileSync(
      join(process.cwd(), 'src/components/dashboard/kokpit/BuyukGrafik.vue'),
      'utf8'
    )
    const riskBlok = kaynak.match(/\.buyuk-grafik-son-etiket--risk\s*\{[^}]*\}/)?.[0] || ''
    expect(riskBlok).toContain('background-color: var(--bg-card)')
    expect(riskBlok).toContain('linear-gradient(var(--danger-soft), var(--danger-soft))')
    expect(riskBlok).not.toMatch(/(^|[^-])background:\s*var\(--danger-soft\)/)
  })
})
