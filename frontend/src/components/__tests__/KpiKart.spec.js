import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import KpiKart from '../KpiKart.vue'
import i18n from '../../i18n.js'

vi.mock('vue-chartjs', () => ({
  Line: { props: ['data', 'options'], template: '<div class="chart-line" />' }
}))
vi.mock('chart.js', () => ({
  Chart: { register: vi.fn() },
  CategoryScale: {},
  LinearScale: {},
  PointElement: {},
  LineElement: {},
  Filler: {}
}))

describe('KpiKart', () => {
  beforeEach(() => {
    window.matchMedia = vi.fn().mockReturnValue({ matches: true, media: '' })
    i18n.global.locale.value = 'tr'
  })

  afterEach(() => {
    i18n.global.locale.value = 'tr'
  })

  it('başlık ve biçimlenmiş değeri gösterir', async () => {
    const wrapper = mount(KpiKart, {
      props: { baslik: 'Toplam', deger: 1250, paraBirimi: true },
      global: { plugins: [i18n] }
    })
    expect(wrapper.text()).toContain('Toplam')
    expect(wrapper.text()).toContain('1.250,00')
  })

  it('trend pozitifse yükseliş sınıfı uygular', () => {
    const wrapper = mount(KpiKart, {
      props: { baslik: 'X', deger: 10, paraBirimi: false, trend: 12.5 },
      global: { plugins: [i18n] }
    })
    expect(wrapper.find('.kpi-trend').classes()).toContain('yukselis')
    expect(wrapper.text()).toContain('12,5%')
  })

  it('trend ve yüzde değerleri EN yerelinde nokta ayırıcı kullanır', () => {
    i18n.global.locale.value = 'en'
    const wrapper = mount(KpiKart, {
      props: { baslik: 'X', deger: 26.6, paraBirimi: false, trend: 12.5, bicim: 'yuzde' },
      global: { plugins: [i18n] }
    })
    expect(wrapper.find('.kpi-trend').text()).toContain('12.5%')
    expect(wrapper.find('.kpi-deger').text()).toContain('26.6%')
  })

  it('kritikEtiket varsayılanı aktif dile göre gelir; verilen prop korunur', () => {
    const tr = mount(KpiKart, {
      props: { varyant: 'premium', baslik: 'X', deger: 10, kritik: true },
      global: { plugins: [i18n] }
    })
    expect(tr.find('.kpi-kritik').attributes('aria-label')).toBe('Kritik')

    i18n.global.locale.value = 'en'
    const en = mount(KpiKart, {
      props: { varyant: 'premium', baslik: 'X', deger: 10, kritik: true },
      global: { plugins: [i18n] }
    })
    expect(en.find('.kpi-kritik').attributes('aria-label')).toBe('Critical')

    const ozel = mount(KpiKart, {
      props: { varyant: 'premium', baslik: 'X', deger: 10, kritik: true, kritikEtiket: 'Acil' },
      global: { plugins: [i18n] }
    })
    expect(ozel.find('.kpi-kritik').attributes('aria-label')).toBe('Acil')
  })

  it('trend negatifse düşüş sınıfı uygular', () => {
    const wrapper = mount(KpiKart, {
      props: { baslik: 'X', deger: 10, paraBirimi: false, trend: -5 },
      global: { plugins: [i18n] }
    })
    expect(wrapper.find('.kpi-trend').classes()).toContain('dusus')
  })

// SparkLine defineAsyncComponent ile yuklendigi icin grafik bir sonraki
// tick'te mount olur; bu, chart-vendor chunk'inin yalnizca gercekten grafik
// cizildiginde cekilmesini saglar.
it('sparkline verisi varsa mini grafik render eder', async () => {
  const wrapper = mount(KpiKart, {
    props: { baslik: 'X', deger: 10, paraBirimi: false, sparkline: [1, 2, 3] },
    global: { plugins: [i18n] }
  })
  // Asenkron bilesen: mount, import cozumlemesi ve render birden fazla
  // tick sonra tamamlanir.
  await vi.waitFor(() => {
    expect(wrapper.find('.chart-line').exists()).toBe(true)
  })
})

it('sparkline yoksa grafik chunk hic yuklenmez', async () => {
  const wrapper = mount(KpiKart, {
    props: { baslik: 'X', deger: 10, paraBirimi: false, sparkline: [] },
    global: { plugins: [i18n] }
  })
  await flushPromises()
  expect(wrapper.find('.chart-line').exists()).toBe(false)
})

it('semantik ton sinifini uygular ve ham renk icin inline stil yazmaz', () => {
  for (const ton of ['vurgu', 'bilgi', 'basari', 'uyari', 'tehlike', 'notr']) {
    const wrapper = mount(KpiKart, {
      props: { baslik: 'X', deger: 10, paraBirimi: false, ton },
      global: { plugins: [i18n] }
    })
    expect(wrapper.classes()).toContain(`kpi-kart--${ton}`)
    expect(wrapper.find('.kpi-ikon').attributes('style')).toBeUndefined()
  }
})

it('compact varyanti 2 sutun icin baslik hizasi ve tasma korumasini tanimlar', () => {
  const wrapper = mount(KpiKart, {
    props: { baslik: 'Uzun KPI basligi', deger: 1021950.5, paraBirimi: true, compact: true, ton: 'bilgi' },
    global: { plugins: [i18n] }
  })
  expect(wrapper.classes()).toContain('kpi-kart--kompakt')
  expect(wrapper.classes()).toContain('kpi-kart--bilgi')
  expect(wrapper.find('.kpi-deger').text()).toContain('1.021.950,50')

  const kaynak = readFileSync(join(process.cwd(), 'src/components/KpiKart.vue'), 'utf8')
  expect(kaynak).toMatch(/\.kpi-kart--kompakt \.kpi-ust\s*\{[^}]*min-height:/)
  expect(kaynak).toMatch(/\.kpi-kart--kompakt \.kpi-deger\s*\{[^}]*text-overflow:\s*ellipsis/)
  expect(kaynak).toMatch(/\.kpi-kart--vurgu\s*\{/)
  expect(kaynak).toMatch(/\.kpi-kart--notr\s*\{/)
})
})
