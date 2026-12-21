/* eslint-disable vue/one-component-per-file */
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { defineComponent, h, inject, provide, nextTick } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import i18n from '../../i18n.js'
import Faturalar from '../Faturalar.vue'

const { pdfMock, faturaList } = vi.hoisted(() => ({
  pdfMock: vi.fn(),
  faturaList: [
    {
      id: 1,
      faturaNumarasi: 'F-001',
      cariHesapAd: 'A Ltd',
      tur: 'SATIS',
      durum: 'KESILDI',
      tarih: '2026-11-01',
      genelToplam: 1000,
      kalanTutar: 400,
      paraBirimi: 'TRY'
    },
    {
      id: 2,
      faturaNumarasi: 'F-002',
      cariHesapAd: 'B Ltd',
      tur: 'SATIS',
      durum: 'KESILDI',
      tarih: '2026-11-05',
      genelToplam: 2500,
      kalanTutar: 500,
      paraBirimi: 'TRY'
    }
  ]
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
  useRoute: () => ({ query: {} })
}))

vi.mock('../../composables/useKisayollar.js', () => ({
  useKisayollar: vi.fn()
}))

vi.mock('../../api/index.js', () => ({
  faturaAPI: {
    getAll: vi.fn().mockResolvedValue({ data: { content: faturaList, totalElements: 2 } }),
    ozet: vi.fn().mockResolvedValue({ data: {} }),
    delete: vi.fn(),
    updateDurum: vi.fn(),
    yazdirmaKaydet: vi.fn(),
    gonderEmail: vi.fn()
  },
  pdfAPI: {
    fatura: pdfMock,
    faturaGorsel: vi.fn(),
    faturaOnizleme: vi.fn()
  },
  excelAPI: { faturalar: vi.fn() }
}))

const ButtonStub = {
  name: 'TestButon',
  props: {
    label: { type: String, default: '' },
    icon: { type: String, default: '' },
    title: { type: String, default: '' },
    ariaLabel: { type: String, default: '' }
  },
  emits: ['click'],
  template: '<button type="button" :title="title" :aria-label="ariaLabel" @click="$emit(\'click\', $event)"><slot /></button>'
}

const satirStubs = () => {
  const SatirKapsayici = defineComponent({
    props: { satir: { type: Object, required: true } },
    setup(props, { slots }) {
      provide('testSatir', props.satir)
      return () => h('div', { class: 'test-tablo-satir' }, slots.default?.())
    }
  })
  const TabloStub = defineComponent({
    props: { value: { type: Array, default: () => [] } },
    setup(props, { slots }) {
      return () => h(
        'div',
        { class: 'test-tablo' },
        (props.value || []).map((satir) => h(
          SatirKapsayici,
          { satir, key: satir.id },
          { default: () => slots.default?.() }
        ))
      )
    }
  })
  const KolonStub = defineComponent({
    setup(_, { slots }) {
      const satir = inject('testSatir', null)
      return () => (satir && slots.body ? slots.body({ data: satir }) : null)
    }
  })
  return { AppDataTable: TabloStub, Column: KolonStub }
}

const stubs = {
  KpiKart: true,
  IconField: { template: '<span><slot /></span>' },
  InputIcon: true,
  InputText: true,
  Dropdown: true,
  AppCip: true,
  Popover: { template: '<div><slot /></div>' },
  ToggleSwitch: true,
  TabloAyarlari: true,
  IlkZiyaretIpuclari: true,
  TarihHizliSecim: true,
  Message: true,
  SkeletonLoader: true,
  Tag: true,
  SatirEylemleri: true,
  EmptyState: true,
  FaturaTasarimModal: true,
  FaturaGecmisDialog: true,
  SoforAtaDialog: true,
  Button: ButtonStub
}

const kur = async () => {
  const wrapper = mount(Faturalar, {
    global: {
      plugins: [createPinia(), ToastService, ConfirmationService, i18n],
      stubs: { ...stubs, ...satirStubs() },
      directives: { permission: () => {} }
    }
  })
  await flushPromises()
  await nextTick()
  return wrapper
}

describe('Faturalar - hizli PDF ve secili toplam', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    i18n.global.locale.value = 'tr'
    vi.clearAllMocks()
    window.URL.createObjectURL = vi.fn(() => 'blob:pdf')
    window.URL.revokeObjectURL = vi.fn()
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
  })

  it('masaustu satirindaki PDF butonuna tiklayinca pdfAPI.fatura cagrilir', async () => {
    pdfMock.mockResolvedValue({ data: new Blob(['pdf'], { type: 'application/pdf' }) })
    const w = await kur()

    const butonlar = w.findAll('[data-test="fatura-pdf-hizli"]')
    expect(butonlar).toHaveLength(2)
    expect(butonlar[0].attributes('title')).toBe(i18n.global.t('faturalar.pdfIndir'))
    expect(butonlar[0].attributes('aria-label')).toBe(i18n.global.t('faturalar.pdfIndir'))

    const zamanlayici = vi.spyOn(globalThis, 'setTimeout').mockImplementation(() => 0)
    await butonlar[0].trigger('click')
    await flushPromises()
    zamanlayici.mockRestore()

    expect(pdfMock).toHaveBeenCalledWith(1)
    expect(window.URL.createObjectURL).toHaveBeenCalled()
    expect(w.findAll('[data-test="fatura-kart-pdf"]')).toHaveLength(2)
  })

  it('secili faturalar varken toplam ve kalan ozeti gosterilir, yoksa gizlenir', async () => {
    const w = await kur()

    expect(w.find('[data-test="fatura-secili-toplam"]').exists()).toBe(false)

    w.vm.selectedItems = [faturaList[0], faturaList[1]]
    await w.vm.$nextTick()

    const ozet = w.find('[data-test="fatura-secili-toplam"]')
    expect(ozet.exists()).toBe(true)
    expect(w.vm.seciliFaturaToplamlari).toEqual({ toplam: 3500, kalan: 900 })
    expect(ozet.text()).toContain('2 seçili')
    expect(ozet.text()).toContain('Toplam: 3.500,00 ₺')
    expect(ozet.text()).toContain('Kalan: 900,00 ₺')

    w.vm.selectedItems = []
    await w.vm.$nextTick()
    expect(w.find('[data-test="fatura-secili-toplam"]').exists()).toBe(false)
  })

  it('tablo basligi sticky ve genis ekranda dikey kaydirma kaplamasi tanimlidir', () => {
    const kaynak = readFileSync(join(process.cwd(), 'src/views/Faturalar.vue'), 'utf8')
    expect(kaynak).toMatch(/\.table-container :deep\(\.p-datatable-thead > tr > th\)\s*\{[^}]*position:\s*sticky/)
    expect(kaynak).toMatch(/\.table-container :deep\(\.p-datatable-thead > tr > th\)\s*\{[^}]*background:\s*var\(--bg-card\)/)
    expect(kaynak).toMatch(/@media \(min-width: 769px\)\s*\{[\s\S]*?\.table-container :deep\(\.p-datatable-wrapper\)\s*\{[^}]*max-height:/)
    expect(kaynak).toContain('@click.stop="pdfIndir(s.data)"')
    expect(kaynak).toContain('data-test="fatura-pdf-hizli"')
    expect(kaynak).toContain('data-test="fatura-secili-toplam"')
  })
})
