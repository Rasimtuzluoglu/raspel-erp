import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import i18n from '../../i18n.js'

const api = vi.hoisted(() => ({
  raporAPI: {
    karlilikAnalizi: vi.fn(),
    karlilikDetay: vi.fn()
  }
}))
vi.mock('../../api/index.js', () => api)
vi.mock('primevue/usetoast', () => ({ useToast: () => ({ add: vi.fn() }) }))
vi.mock('vue-chartjs', () => ({
  Line: { name: 'Line', props: ['data', 'options'], template: '<div class="line-chart" />' },
  Bar: { name: 'Bar', props: ['data', 'options'], template: '<div class="bar-chart" />' },
  Doughnut: { name: 'Doughnut', props: ['data', 'options'], template: '<div class="doughnut-chart" />' }
}))

import KarlilikAnalizi from '../KarlilikAnalizi.vue'

const stubs = {
  PageHeader: { props: ['title'], template: '<header><h1>{{ title }}</h1><slot name="actions" /></header>' },
  TarihAraligiUyarisi: true,
  KpiKart: { props: ['baslik', 'deger'], template: '<div class="kpi">{{ baslik }}:{{ deger }}</div>' },
  EmptyState: true,
  Card: { template: '<div class="card"><slot name="title" /><slot name="content" /></div>' },
  DataTable: true,
  Column: true,
  AppSegment: true,
  DatePicker: true,
  Button: true,
  AppDialog: { props: ['visible'], template: '<div v-if="visible"><slot /></div>' },
  TabView: { template: '<div><slot /></div>' },
  TabPanel: { template: '<div><slot /></div>' },
  Line: true,
  Bar: true,
  Doughnut: true
}

const VERI = {
  grup: 'KATEGORI',
  ozet: { ciro: 1000, maliyet: 600, brutKar: 400, brutKarMarji: 40, kalemSayisi: 3, negatifMarjliAdet: 0, maliyetsizKalem: 2 },
  aylikTrend: [],
  kirilim: [],
  negatifMarjli: []
}

describe('KarlilikAnalizi', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    api.raporAPI.karlilikAnalizi.mockReset()
    api.raporAPI.karlilikDetay.mockReset()
    api.raporAPI.karlilikAnalizi.mockResolvedValue({ data: VERI })
  })

  it('maliyet verisi eksik uyarisi ve rozetini gosterir', async () => {
    const w = mount(KarlilikAnalizi, {
      global: { plugins: [i18n, createPinia()], stubs }
    })
    await flushPromises()
    const uyari = w.find('[data-test="karlilik-maliyet-uyari"]')
    expect(uyari.exists()).toBe(true)
    expect(uyari.text()).toContain('2')
  })
})
