import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import i18n from '../../i18n.js'
import KpiKart from '../../components/KpiKart.vue'
import PanelKart from '../../components/PanelKart.vue'

const KOKPIT_VERISI = {
  yil: 2026,
  ay: 8,
  gerceklesenCiro: 750000,
  hedefCiro: 1000000,
  ciroIlerlemeYuzdesi: 75.0,
  kalanCiro: 250000,
  kalanGun: 10,
  gerceklesenKar: 220000,
  hedefKar: 300000,
  netKarMarji: 29.3,
  kasaBankaToplam: 180000,
  toplamAlacak: 350000,
  vadesiGecenAlacak: 45000,
  toplamBorc: 120000,
  toplamAlisMaliyeti: 400000,
  toplamMasraflar: 130000,
  topMusteriler: [{ cariId: 1, unvan: 'Mega Corp', toplamCiro: 200000, faturaSayisi: 5 }],
  topUrunler: [{ stokId: 1, stokKodu: 'STK-01', stokAdi: 'ERP Lisans', satisMiktari: 10, toplamCiro: 150000 }],
  kritikAlacaklar: [{ cariId: 2, unvan: 'Borçlu Ltd.', bakiye: 45000, gecikmeGunu: 15 }],
  gunlukCiroTrendi: [{ gun: 1, tarih: '01.08', ciro: 25000 }],
  ozet: { ciro: 750000, brutKar: 220000, brutKarMarji: 29.3, negatifMarjliAdet: 0 },
  aylikTrend: [{ ay: 'Oca', brutKar: 10000 }, { ay: 'Şub', brutKar: 20000 }]
}

vi.mock('axios', () => ({
  default: {
    get: vi.fn(() => Promise.resolve({ data: KOKPIT_VERISI })),
    post: vi.fn(() => Promise.resolve({ data: {} })),
    put: vi.fn(() => Promise.resolve({ data: {} })),
    delete: vi.fn(() => Promise.resolve({ data: {} })),
    create: vi.fn(() => ({
      get: vi.fn(() => Promise.resolve({ data: KOKPIT_VERISI })),
      post: vi.fn(() => Promise.resolve({ data: {} })),
      put: vi.fn(() => Promise.resolve({ data: {} })),
      delete: vi.fn(() => Promise.resolve({ data: {} })),
      interceptors: { request: { use: vi.fn() }, response: { use: vi.fn() } }
    }))
  }
}))

vi.mock('vue-chartjs', () => ({
  Bar: { name: 'Bar', props: ['data', 'options'], template: '<div class="stub-bar-chart" />' },
  Doughnut: { name: 'Doughnut', props: ['data', 'options'], template: '<div class="stub-doughnut-chart" />' },
  Line: { name: 'Line', props: ['data', 'options'], template: '<div class="stub-line-chart" />' }
}))

const stubs = {
  DataTable: true,
  Column: true,
  Button: true,
  Dropdown: true,
  ProgressBar: true,
  Dialog: true,
  Textarea: true
}

const CSS_DEGISKENLERI = {
  '--info': '#1155ff',
  '--success': '#11aa11',
  '--warning': '#ffaa00',
  '--danger': '#ff1111',
  '--purple': '#aa11ff',
  '--accent': '#123456',
  '--text-muted': '#778899',
  '--text-secondary': '#cbd5e1',
  '--text-primary': '#f8fafc',
  '--bg-card': '#141b26',
  '--border': 'rgba(148, 163, 184, 0.18)'
}

const mountKokpit = async () => {
  const YoneticiKokpiti = (await import('../YoneticiKokpiti.vue')).default
  const wrapper = mount(YoneticiKokpiti, {
    global: { stubs, plugins: [createPinia(), ToastService, i18n] }
  })
  await flushPromises()
  return wrapper
}

describe('YoneticiKokpiti.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    for (const [ad, deger] of Object.entries(CSS_DEGISKENLERI)) {
      document.documentElement.style.setProperty(ad, deger)
    }
  })

  afterEach(() => {
    for (const ad of Object.keys(CSS_DEGISKENLERI)) {
      document.documentElement.style.removeProperty(ad)
    }
  })

  it('renders executive pulse with PageHeader and shared KPI/panel components', async () => {
    const wrapper = await mountKokpit()

    expect(wrapper.find('.yonetici-kokpiti-sayfasi').exists()).toBe(true)
    expect(wrapper.find('.page-header').exists()).toBe(true)
    expect(wrapper.find('.page-header-heading').text()).toBe('Yönetici Kokpiti')
    expect(wrapper.findAllComponents(KpiKart)).toHaveLength(4)
    expect(wrapper.findAllComponents(PanelKart).length).toBeGreaterThanOrEqual(6)
    expect(wrapper.find('[data-test="yonetici-ai-panel"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Aylık Ciro Gerçekleşme')
  })

  it('karlilik verisinde maliyet verisi eksikse uyari gosterir', async () => {
    KOKPIT_VERISI.ozet.maliyetsizKalem = 4
    try {
      const wrapper = await mountKokpit()
      const uyari = wrapper.find('[data-test="yonetici-maliyet-uyari"]')
      expect(uyari.exists()).toBe(true)
      expect(uyari.text()).toContain('4')
    } finally {
      delete KOKPIT_VERISI.ozet.maliyetsizKalem
    }
  })

  it('AI kullanım/bütçe kartı ikincil konumda, ana KPI ve grafiklerin altında kalır', async () => {
    const wrapper = await mountKokpit()
    const html = wrapper.html()
    const kullanim = wrapper.find('[data-test="ai-kullanim-kart"]')
    expect(kullanim.exists()).toBe(true)
    expect(html.indexOf('yonetici-kpi-ciro')).toBeGreaterThan(-1)
    expect(html.indexOf('ai-kullanim-kart')).toBeGreaterThan(html.indexOf('yonetici-kpi-ciro'))
    expect(html.indexOf('ai-kullanim-kart')).toBeGreaterThan(html.indexOf('yonetici-grafik-trend'))
    // AI degerlendirme + AI yonetici ozeti ayni PanelKart icinde birlesiktir.
    const aiPanel = wrapper.find('[data-test="yonetici-ai-panel"]')
    expect(aiPanel.find('.yk-ai-yorum').exists()).toBe(true)
    expect(aiPanel.find('.ai-ozet-bolum').exists()).toBe(true)
  })

  it('Dashboard\'dan taşınan AI Yönetici Özeti kartını içerir', async () => {
    const wrapper = await mountKokpit()

    expect(wrapper.find('.ai-ozet-bolum').exists()).toBe(true)
    expect(wrapper.text()).toContain('AI Yönetici Özeti')
  })

  it('hedef belirlenmemisse oran yerine hedef yok durumu gosterir', async () => {
    const eski = { hedefCiro: KOKPIT_VERISI.hedefCiro, ciroIlerlemeYuzdesi: KOKPIT_VERISI.ciroIlerlemeYuzdesi }
    KOKPIT_VERISI.hedefCiro = 0
    KOKPIT_VERISI.ciroIlerlemeYuzdesi = 0
    try {
      const wrapper = await mountKokpit()
      const ciro = wrapper.find('[data-test="yonetici-kpi-ciro"]').text()
      expect(ciro).toContain(i18n.global.t('yoneticiKokpiti.hedefYokRozet'))
      expect(ciro).toContain(i18n.global.t('yoneticiKokpiti.hedefBelirlenmediIpucu'))
      expect(ciro).not.toContain('%0.0')
      expect(wrapper.find('[data-test="yonetici-ai-panel"]').text()).toContain('ciro hedefi belirlenmemi')
      expect(wrapper.find('.yk-ilerleme--hedefsiz').exists()).toBe(true)
    } finally {
      KOKPIT_VERISI.hedefCiro = eski.hedefCiro
      KOKPIT_VERISI.ciroIlerlemeYuzdesi = eski.ciroIlerlemeYuzdesi
    }
  })

  it('tutarlari ortak formatPara ile sembol sonda bicimler', async () => {
    const wrapper = await mountKokpit()
    const ciro = wrapper.find('[data-test="yonetici-kpi-ciro"]').text()
    const kar = wrapper.find('[data-test="yonetici-kpi-kar"]').text()

    expect(ciro).toContain('750.000,00 ₺')
    expect(ciro).not.toContain('₺750.000,00')
    expect(kar).toContain('220.000,00 ₺')
    expect(wrapper.text()).toContain('Hedef: 1.000.000,00 ₺')
    expect(wrapper.text()).toContain('200.000,00 ₺')
  })

  it('grafikleri tema paletinden besler, kompakt eksen ve tema duyarli tooltip kullanir', async () => {
    const wrapper = await mountKokpit()
    const bar = wrapper.findComponent({ name: 'Bar' })
    const barVeri = bar.props('data')
    const barSecenek = bar.props('options')

    expect(barVeri.datasets[0].backgroundColor).toBe('#123456')
    expect(barSecenek.scales.y.grid.color).toBe('rgba(148, 163, 184, 0.18)')
    expect(barSecenek.scales.y.ticks.color).toBe('#cbd5e1')
    expect(barSecenek.scales.y.ticks.callback(1300000)).toBe('1,3 Mn')
    expect(barSecenek.plugins.tooltip.backgroundColor).toBe('#141b26')
    expect(barSecenek.plugins.tooltip.titleColor).toBe('#f8fafc')
    expect(barSecenek.plugins.tooltip.bodyColor).toBe('#cbd5e1')
    expect(barSecenek.plugins.tooltip.callbacks.label({ raw: 25000 })).toContain('25.000,00 ₺')

    const doughnut = wrapper.findComponent({ name: 'Doughnut' })
    expect(doughnut.props('data').datasets[0].backgroundColor).toEqual(['#11aa11', '#ffaa00', '#ff1111'])
    expect(doughnut.props('options').plugins.legend.labels.color).toBe('#cbd5e1')

    const lines = wrapper.findAllComponents({ name: 'Line' })
    expect(lines.length).toBeGreaterThanOrEqual(2)
    const nakit = lines[0]
    expect(nakit.props('data').datasets[0].borderColor).toBe('#11aa11')
    expect(nakit.props('options').scales.y.ticks.callback(250000)).toBe('250 B')
    expect(nakit.props('options').plugins.tooltip.backgroundColor).toBe('#141b26')
  })

  it('Tailwind utility karisimi ve sabit renk literali tasimaz', () => {
    const kaynak = readFileSync(join(process.cwd(), 'src/views/YoneticiKokpiti.vue'), 'utf8')
    expect(kaynak).not.toMatch(/#[0-9a-fA-F]{3,8}\b/)
    expect(kaynak).not.toMatch(/rgba?\(/)
    expect(kaynak).not.toMatch(/class="[^"]*\b(?:grid-cols-\S+|space-y-\S+|text-primary|text-muted|text-secondary|text-xs|text-sm|font-bold|mb-\d|mt-\d|w-full|flex-shrink-0)\b/)
  })
})
